package com.perflyst.twire.explorer

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.TextUtils
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.bumptech.glide.Glide
import com.perflyst.twire.R
import com.perflyst.twire.misc.SecretKeys
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.json.JSONArray
import java.io.IOException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class ExplorerActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private val client = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS).build()
    private lateinit var grid: GridLayout
    private lateinit var status: TextView
    private lateinit var retry: Button
    private lateinit var categoryButton: Button
    private lateinit var languageButton: Button
    private lateinit var searchButton: ImageButton
    private lateinit var favoritesButton: ImageButton
    private var cursor: String? = null
    private var hasMore = true
    private var loading = false
    private var generation = 0
    private var category: String? = null
    private var language: String? = null
    private var search: String? = null
    private var favoritesOnly = false
    private val favorites = mutableSetOf<String>()
    private val seen = mutableSetOf<String>()
    private val columns get() = if (resources.configuration.screenWidthDp >= 700) 4 else 2
    private fun dp(value: Int) = (value * resources.displayMetrics.density + 0.5f).toInt()
    private fun selectableBackground(): Int = TypedValue().also {
        theme.resolveAttribute(android.R.attr.selectableItemBackground, it, true)
    }.resourceId

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        category = state?.getString("category")
        language = state?.getString("language")
        search = state?.getString("search")
        favoritesOnly = state?.getBoolean("favoritesOnly") ?: false
        favorites.addAll(getPreferences(MODE_PRIVATE).getStringSet("favorites", emptySet()) ?: emptySet())
        window.statusBarColor = Color.rgb(16, 22, 38)
        window.navigationBarColor = Color.BLACK
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(16, 22, 38))
            setPadding(dp(16), dp(12), dp(16), dp(8))
        }
        val heading = TextView(this).apply {
            text = "TWITCH EXPLORER"
            setTextColor(Color.rgb(117, 171, 255))
            textSize = 23f
            setTypeface(null, Typeface.BOLD)
        }
        root.addView(heading)
        root.addView(TextView(this).apply {
            text = "Directos"
            textSize = 16f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(8), 0, dp(8))
        })
        val filterRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        categoryButton = Button(this).apply {
            minWidth = 0
            minimumWidth = 0
            isSingleLine = true
            ellipsize = TextUtils.TruncateAt.END
            setOnClickListener { chooseCategory() }
        }
        languageButton = Button(this).apply {
            minWidth = 0
            minimumWidth = 0
            isSingleLine = true
            ellipsize = TextUtils.TruncateAt.END
            setOnClickListener { chooseLanguage() }
        }
        searchButton = ImageButton(this).apply {
            setImageResource(R.drawable.explorer_search)
            setBackgroundResource(selectableBackground())
            setOnClickListener { searchChannels() }
        }
        favoritesButton = ImageButton(this).apply {
            setImageResource(R.drawable.explorer_heart)
            setBackgroundResource(selectableBackground())
            setOnClickListener { favoritesOnly = !favoritesOnly; resetResults() }
        }
        filterRow.addView(categoryButton, LinearLayout.LayoutParams(0, dp(48), 1f))
        filterRow.addView(languageButton, LinearLayout.LayoutParams(0, dp(48), 1f))
        filterRow.addView(searchButton, LinearLayout.LayoutParams(dp(48), dp(48)))
        filterRow.addView(favoritesButton, LinearLayout.LayoutParams(dp(48), dp(48)))
        root.addView(filterRow)
        updateFilterLabels()
        val scroll = ScrollView(this).apply { isFillViewport = true }
        grid = GridLayout(this).apply { columnCount = columns }
        scroll.addView(grid)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        status = TextView(this).apply {
            setTextColor(Color.LTGRAY)
            textSize = 14f
            setPadding(0, dp(6), 0, dp(6))
        }
        root.addView(status)
        retry = Button(this).apply {
            text = "Reintentar"
            visibility = View.GONE
            setOnClickListener { loadPage() }
        }
        root.addView(retry)
        setContentView(root)
        scroll.viewTreeObserver.addOnScrollChangedListener {
            if (retry.visibility != View.VISIBLE && scroll.scrollY + scroll.height >= grid.height - dp(200)) loadPage()
        }
        loadPage()
    }

    private fun updateFilterLabels() {
        categoryButton.text = category ?: "Categorías"
        languageButton.text = when (language) {
            "ES" -> "Español"
            "EN" -> "Inglés"
            "PT" -> "Portugués"
            "FR" -> "Francés"
            "DE" -> "Alemán"
            "IT" -> "Italiano"
            "JA" -> "Japonés"
            "KO" -> "Coreano"
            else -> "Idiomas"
        }
        searchButton.contentDescription = if (search == null) "Buscar canal" else "Buscar: $search"
        searchButton.imageTintList = ColorStateList.valueOf(if (search == null) Color.WHITE else Color.rgb(91, 157, 255))
        favoritesButton.contentDescription = if (favoritesOnly) "Ver todos" else "Favoritos"
        favoritesButton.imageTintList = ColorStateList.valueOf(if (favoritesOnly) Color.rgb(91, 157, 255) else Color.WHITE)
    }

    private fun chooseLanguage() {
        val names = arrayOf("Todos los idiomas", "Español", "Inglés", "Portugués",
            "Francés", "Alemán", "Italiano", "Japonés", "Coreano")
        val codes = arrayOf(null, "ES", "EN", "PT", "FR", "DE", "IT", "JA", "KO")
        AlertDialog.Builder(this).setTitle("Idioma")
            .setSingleChoiceItems(names, codes.indexOf(language)) { dialog, which ->
                language = codes[which]
                dialog.dismiss()
                resetResults()
            }.setNegativeButton("Cancelar", null).show()
    }

    private fun chooseCategory() {
        categoryButton.isEnabled = false
        worker.execute {
            try {
                val data = graphQL("query { games(first: 100) { edges { node { name displayName } } } }", JSONObject())
                val edges = data.getJSONObject("games").getJSONArray("edges")
                val names = mutableListOf("Todas las categorías")
                val values = mutableListOf<String?>(null)
                for (i in 0 until edges.length()) {
                    val game = edges.getJSONObject(i).getJSONObject("node")
                    names.add(game.getString("displayName"))
                    values.add(game.getString("name"))
                }
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    categoryButton.isEnabled = true
                    AlertDialog.Builder(this).setTitle("Categorías populares")
                        .setItems(names.toTypedArray()) { _, which ->
                            category = values[which]
                            resetResults()
                        }.setNegativeButton("Cancelar", null).show()
                }
            } catch (e: Exception) {
                Log.e("TwitchExplorer", "No se pudieron cargar las categorías", e)
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    categoryButton.isEnabled = true
                    status.text = "No se pudieron cargar las categorías."
                }
            }
        }
    }

    private fun searchChannels() {
        val input = EditText(this).apply {
            setSingleLine()
            hint = "Nombre del canal"
            setText(search ?: "")
        }
        AlertDialog.Builder(this).setTitle("Buscar canal").setView(input)
            .setPositiveButton("Buscar") { _, _ ->
                search = input.text.toString().trim().ifEmpty { null }
                resetResults()
            }.setNeutralButton("Borrar búsqueda") { _, _ ->
                search = null
                resetResults()
            }.setNegativeButton("Cancelar", null).show()
    }

    private fun resetResults() {
        generation++
        loading = false
        cursor = null
        hasMore = true
        seen.clear()
        grid.removeAllViews()
        updateFilterLabels()
        loadPage()
    }

    private fun graphQL(query: String, variables: JSONObject): JSONObject {
        val body = JSONObject().put("query", query).put("variables", variables)
            .toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder().url("https://gql.twitch.tv/gql")
            .header("Client-ID", SecretKeys.TWITCH_WEB_CLIENT_ID).post(body).build()
        val response = client.newCall(request).execute().use {
            if (!it.isSuccessful) throw IOException("HTTP ${it.code}")
            JSONObject(it.body?.string() ?: throw IOException("Respuesta vacía"))
        }
        if (response.has("errors")) {
            val error = response.getJSONArray("errors").getJSONObject(0)
            if (error.optJSONObject("extensions")?.optString("code") == "IntegrityCheckFailed")
                throw IOException("Twitch limita páginas adicionales sin iniciar sesión.")
            throw IOException("Error del catálogo de Twitch.")
        }
        return response.getJSONObject("data")
    }

    private fun loadPage() {
        if (loading || !hasMore || isFinishing) return
        loading = true
        retry.visibility = View.GONE
        status.text = "Cargando directos..."
        val requestGeneration = generation
        val after = cursor
        val selectedCategory = category
        val selectedLanguage = language
        val searchText = search
        val savedFavorites = if (favoritesOnly) favorites.sorted() else null
        worker.execute {
            try {
                val streams = mutableListOf<StreamCard>()
                val nextCursor: String?
                val nextPage: Boolean
                if (savedFavorites != null) {
                    val query = """
                        query(${'$'}logins: [String!]) {
                          users(logins: ${'$'}logins) {
                            login displayName broadcastSettings { language }
                            stream { title viewersCount previewImageURL(width: 440, height: 248) game { name } }
                          }
                        }
                    """.trimIndent()
                    for (chunk in savedFavorites.chunked(30)) {
                        val users = graphQL(query, JSONObject().put("logins", JSONArray(chunk))).getJSONArray("users")
                        val found = mutableSetOf<String>()
                        for (i in 0 until users.length()) {
                            val user = users.optJSONObject(i) ?: continue
                            val login = user.getString("login")
                            found.add(login)
                            val name = user.getString("displayName")
                            val stream = user.optJSONObject("stream")
                            val game = stream?.optJSONObject("game")?.optString("name") ?: ""
                            if (searchText != null && !login.contains(searchText, true) && !name.contains(searchText, true)) continue
                            if (selectedCategory != null && selectedCategory != game) continue
                            if (selectedLanguage != null && selectedLanguage != user.optJSONObject("broadcastSettings")?.optString("language")) continue
                            streams.add(StreamCard(login, name, stream?.optString("title") ?: "Sin emisión en directo",
                                stream?.optInt("viewersCount") ?: 0, game,
                                stream?.optString("previewImageURL") ?: "", stream != null))
                        }
                        if (selectedCategory == null && selectedLanguage == null) {
                            for (login in chunk.filterNot { it in found }) {
                                if (searchText == null || login.contains(searchText, true))
                                    streams.add(StreamCard(login, login, "Canal no disponible", 0, "", "", false))
                            }
                        }
                    }
                    streams.sortByDescending { it.live }
                    nextCursor = null
                    nextPage = false
                } else if (searchText != null) {
                    val query = """
                        query(${'$'}q: String!) {
                          searchFor(userQuery: ${'$'}q, platform: "web", options: {}) {
                            channels { edges { item { ... on User {
                              login displayName broadcastSettings { language }
                              stream { title viewersCount previewImageURL(width: 440, height: 248) game { name } }
                            } } } }
                          }
                        }
                    """.trimIndent()
                    val edges = graphQL(query, JSONObject().put("q", searchText))
                        .getJSONObject("searchFor").getJSONObject("channels").getJSONArray("edges")
                    for (i in 0 until edges.length()) {
                        val user = edges.getJSONObject(i).getJSONObject("item")
                        val stream = user.optJSONObject("stream") ?: continue
                        val game = stream.optJSONObject("game")?.optString("name") ?: ""
                        if (selectedCategory != null && selectedCategory != game) continue
                        if (selectedLanguage != null && selectedLanguage != user.optJSONObject("broadcastSettings")?.optString("language")) continue
                        streams.add(StreamCard(user.getString("login"), user.getString("displayName"),
                            stream.optString("title"), stream.optInt("viewersCount"), game,
                            stream.optString("previewImageURL"), true))
                    }
                    nextCursor = null
                    nextPage = false
                } else {
                    val languageOption = if (selectedLanguage == null) "" else ", options: {broadcasterLanguages: [$selectedLanguage]}"
                    val selection = """
                        streams(first: 30, after: ${'$'}after$languageOption) {
                          edges { cursor node { title viewersCount
                            previewImageURL(width: 440, height: 248)
                            broadcaster { login displayName } game { name } } }
                          pageInfo { hasNextPage }
                        }
                    """.trimIndent()
                    val query = if (selectedCategory == null) "query(${'$'}after: Cursor) { $selection }"
                        else "query(${'$'}after: Cursor, ${'$'}game: String!) { game(name: ${'$'}game) { $selection } }"
                    val variables = JSONObject().put("after", after ?: JSONObject.NULL)
                    if (selectedCategory != null) variables.put("game", selectedCategory)
                    val result = graphQL(query, variables)
                    val directory = if (selectedCategory == null) result else result.getJSONObject("game")
                    val data = directory.getJSONObject("streams")
                    val edges = data.getJSONArray("edges")
                    for (i in 0 until edges.length()) {
                        val stream = edges.getJSONObject(i).getJSONObject("node")
                        val user = stream.getJSONObject("broadcaster")
                        streams.add(StreamCard(user.getString("login"), user.getString("displayName"),
                            stream.optString("title"), stream.optInt("viewersCount"),
                            stream.optJSONObject("game")?.optString("name") ?: "",
                            stream.optString("previewImageURL"), true))
                    }
                    nextCursor = if (edges.length() > 0) edges.getJSONObject(edges.length() - 1).getString("cursor") else null
                    nextPage = data.getJSONObject("pageInfo").getBoolean("hasNextPage") && nextCursor != null
                }
                runOnUiThread {
                    if (isFinishing || isDestroyed || requestGeneration != generation) return@runOnUiThread
                    for (stream in streams) {
                        if (seen.add(stream.login)) addStream(stream.login, stream.name, stream.title,
                            stream.viewers, stream.game, stream.image, stream.live)
                    }
                    cursor = nextCursor
                    hasMore = nextPage
                    loading = false
                    status.text = if (savedFavorites != null && seen.isEmpty())
                        "No hay favoritos que coincidan con los filtros."
                    else if (savedFavorites != null) ""
                    else if (searchText != null)
                        "Twitch limita la búsqueda anónima a los primeros resultados."
                    else if (seen.isEmpty()) "No hay directos disponibles." else ""
                }
            } catch (e: Exception) {
                Log.e("TwitchExplorer", "No se pudo cargar el catálogo", e)
                runOnUiThread {
                    if (isFinishing || isDestroyed || requestGeneration != generation) return@runOnUiThread
                    loading = false
                    status.text = if (e is IOException && e.message?.startsWith("Twitch limita") == true)
                        e.message else "No se pudieron cargar los directos. Comprueba la conexión."
                    retry.visibility = View.VISIBLE
                }
            }
        }
    }

    private data class StreamCard(val login: String, val name: String, val title: String,
                                  val viewers: Int, val game: String, val image: String, val live: Boolean)

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("category", category)
        outState.putString("language", language)
        outState.putString("search", search)
        outState.putBoolean("favoritesOnly", favoritesOnly)
        super.onSaveInstanceState(outState)
    }

    private fun addStream(login: String, name: String, title: String, viewers: Int, game: String, image: String, live: Boolean) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            isFocusable = true
            isClickable = true
            setPadding(dp(5), dp(5), dp(5), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.rgb(29, 43, 65))
                cornerRadius = dp(5).toFloat()
            }
            contentDescription = if (live) "$name. $title. $viewers espectadores" else "$name. $title"
            setOnFocusChangeListener { _, focused ->
                (background as GradientDrawable).setStroke(dp(if (focused) 3 else 0), Color.rgb(91, 157, 255))
            }
            setOnClickListener {
                if (live) startActivity(Intent(this@ExplorerActivity, PlayerActivity::class.java)
                    .putExtra("login", login).putExtra("name", name))
            }
        }
        val preview = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(Color.BLACK)
        }
        val cardWidth = (resources.displayMetrics.widthPixels - dp(32 + 8 * columns)) / columns
        card.addView(preview, LinearLayout.LayoutParams(-1, cardWidth * 9 / 16))
        if (image.startsWith("https://")) Glide.with(this).load(image).into(preview)
        val nameRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        nameRow.addView(TextView(this).apply {
            text = name
            setTextColor(Color.WHITE)
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            maxLines = 1
            setPadding(dp(4), dp(6), dp(4), 0)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        nameRow.addView(ImageButton(this).apply {
            setBackgroundResource(selectableBackground())
            fun update() {
                val saved = login in favorites
                setImageResource(if (saved) R.drawable.explorer_heart else R.drawable.explorer_heart_outline)
                imageTintList = ColorStateList.valueOf(if (saved) Color.rgb(91, 157, 255) else Color.WHITE)
                contentDescription = if (saved) "Quitar $name de favoritos" else "Añadir $name a favoritos"
            }
            update()
            setOnClickListener {
                if (!favorites.add(login)) favorites.remove(login)
                getPreferences(MODE_PRIVATE).edit().putStringSet("favorites", favorites.toSet()).apply()
                if (favoritesOnly && login !in favorites) resetResults() else update()
            }
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        card.addView(nameRow)
        card.addView(TextView(this).apply {
            text = title
            setTextColor(Color.LTGRAY)
            textSize = 13f
            maxLines = 2
            setPadding(dp(4), dp(3), dp(4), 0)
        })
        card.addView(TextView(this).apply {
            text = if (!live) "Sin conexión" else if (game.isEmpty()) "$viewers espectadores" else "$viewers espectadores · $game"
            setTextColor(Color.rgb(133, 186, 255))
            textSize = 12f
            maxLines = 1
            setPadding(dp(4), dp(4), dp(4), 0)
        })
        val params = GridLayout.LayoutParams().apply {
            width = 0
            columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            setMargins(dp(4), dp(4), dp(4), dp(4))
            setGravity(Gravity.TOP)
        }
        grid.addView(card, params)
    }

    override fun onDestroy() {
        generation++
        worker.shutdownNow()
        super.onDestroy()
    }
}
