package com.perflyst.twire.explorer

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.random.Random

class TwitchApi(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    fun graphQL(query: String, variables: JSONObject): JSONObject {
        val body = JSONObject().put("query", query).put("variables", variables)
        val response = JSONObject(request(body.toString(), WEB_CLIENT_ID))
        return data(response)
    }

    fun streamUrl(login: String): String {
        val variables = JSONObject()
            .put("isLive", true)
            .put("isVod", false)
            .put("login", login)
            .put("vodID", "")
            .put("playerType", "site")
        val operation = JSONObject()
            .put("operationName", "PlaybackAccessToken")
            .put("variables", variables)
            .put("extensions", JSONObject().put("persistedQuery", JSONObject()
                .put("version", 1)
                .put("sha256Hash", "0828119ded1c13477966434e15800ff57ddacf13ba1911c129dc2200705b0712")))
        val response = JSONArray(request(JSONArray().put(operation).toString(), GRAPHQL_CLIENT_ID))
        val token = data(response.getJSONObject(0)).optJSONObject("streamPlaybackAccessToken")
            ?: throw IOException("No se encontró la emisión.")
        val value = token.getString("value")
        val signature = token.getString("signature")
        if (value.isBlank() || signature.isBlank()) throw IOException("Token de reproducción vacío.")
        return "https://usher.ttvnw.net/api/channel/hls/".toHttpUrl().newBuilder()
            .addPathSegment("$login.m3u8")
            .addQueryParameter("player", "twitchweb")
            .addQueryParameter("token", value)
            .addQueryParameter("sig", signature)
            .addQueryParameter("allow_audio_only", "true")
            .addQueryParameter("allow_source", "true")
            .addQueryParameter("type", "any")
            .addQueryParameter("fast_bread", "true")
            .addQueryParameter("p", Random.nextInt(6).toString())
            .build().toString()
    }

    private fun request(body: String, clientId: String): String {
        val request = Request.Builder().url("https://gql.twitch.tv/gql")
            .header("Client-ID", clientId)
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
        return client.newCall(request).execute().use {
            if (!it.isSuccessful) throw IOException("HTTP ${it.code}")
            val text = it.body?.string()
            if (text.isNullOrBlank()) throw IOException("Respuesta vacía.")
            text
        }
    }

    private fun data(response: JSONObject): JSONObject {
        if (response.has("errors")) {
            val error = response.getJSONArray("errors").getJSONObject(0)
            if (error.optJSONObject("extensions")?.optString("code") == "IntegrityCheckFailed")
                throw IOException("Twitch limita páginas adicionales sin iniciar sesión.")
            throw IOException("Error de la API de Twitch.")
        }
        return response.getJSONObject("data")
    }

    private companion object {
        const val WEB_CLIENT_ID = "kimne78kx3ncx6brgo4mv6wki5h1ko"
        const val GRAPHQL_CLIENT_ID = "kd1unb4b3q4t58fwlpcbzcbnm76a8fp"
    }
}
