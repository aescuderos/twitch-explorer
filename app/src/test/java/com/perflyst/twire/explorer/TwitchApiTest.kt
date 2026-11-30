package com.perflyst.twire.explorer

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class TwitchApiTest {
    private fun api(body: String, code: Int = 200, inspect: (Request) -> Unit = {}): TwitchApi {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            inspect(chain.request())
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("Test response")
                .body(body.toResponseBody("application/json".toMediaType()))
                .build()
        }.build()
        return TwitchApi(client)
    }

    @Test
    fun catalogueSendsQueryAndVariablesWithoutAccount() {
        val query = "query(\$game: String!) { game(name: \$game) { name } }"
        val api = api("""{"data":{"game":{"name":"Music"}}}""") { request ->
            val body = JSONObject(Buffer().also { request.body!!.writeTo(it) }.readUtf8())
            assertEquals(query, body.getString("query"))
            assertEquals("Music", body.getJSONObject("variables").getString("game"))
            assertEquals("POST", request.method)
            assertFalse(request.header("Client-ID").isNullOrEmpty())
            assertEquals(null, request.header("Authorization"))
        }
        assertEquals("Music", api.graphQL(query, JSONObject().put("game", "Music"))
            .getJSONObject("game").getString("name"))
    }

    @Test
    fun livePlaybackPreservesTokenAndSignatureInHlsUrl() {
        val token = """{"channel":"example","value":"a+b&c=/é"}"""
        val signature = "sig+&=/"
        val response = JSONArray().put(JSONObject().put("data", JSONObject()
            .put("streamPlaybackAccessToken", JSONObject()
                .put("value", token).put("signature", signature)))).toString()
        val api = api(response) { request ->
            val operation = JSONArray(Buffer().also { request.body!!.writeTo(it) }.readUtf8())
                .getJSONObject(0)
            assertEquals("PlaybackAccessToken", operation.getString("operationName"))
            val variables = operation.getJSONObject("variables")
            assertEquals("example", variables.getString("login"))
            assertTrue(variables.getBoolean("isLive"))
            assertFalse(variables.getBoolean("isVod"))
            assertEquals("", variables.getString("vodID"))
            assertEquals("site", variables.getString("playerType"))
            assertEquals(1, operation.getJSONObject("extensions")
                .getJSONObject("persistedQuery").getInt("version"))
            assertEquals(null, request.header("Authorization"))
        }
        val url = api.streamUrl("example").toHttpUrl()
        assertEquals("https", url.scheme)
        assertEquals("usher.ttvnw.net", url.host)
        assertEquals("/api/channel/hls/example.m3u8", url.encodedPath)
        assertEquals(token, url.queryParameter("token"))
        assertEquals(signature, url.queryParameter("sig"))
        assertEquals("true", url.queryParameter("allow_source"))
    }

    @Test
    fun integrityFailureKeepsTheAnonymousPaginationWarning() {
        val api = api("""{"errors":[{"extensions":{"code":"IntegrityCheckFailed"}}]}""")
        val error = assertThrows(IOException::class.java) {
            api.graphQL("query { streams { edges { cursor } } }", JSONObject())
        }
        assertTrue(error.message!!.startsWith("Twitch limita"))
    }

    @Test
    fun missingOrEmptyPlaybackTokenFailsInsteadOfReturningAPlaylist() {
        for (token in listOf("null", """{"value":"","signature":"sig"}""")) {
            val api = api("""[{"data":{"streamPlaybackAccessToken":$token}}]""")
            assertThrows(IOException::class.java) { api.streamUrl("offline") }
        }
    }

    @Test
    fun networkAndApiErrorsAreNotTreatedAsSuccessfulResponses() {
        for ((body, code) in listOf(
            """{"data":{}}""" to 401,
            "" to 200,
            """{"errors":[{"message":"Denied"}]}""" to 200
        )) {
            assertThrows(IOException::class.java) {
                api(body, code).graphQL("query { games { edges { cursor } } }", JSONObject())
            }
        }
    }
}
