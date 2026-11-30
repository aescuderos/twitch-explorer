package com.perflyst.twire.explorer

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.perflyst.twire.R
import com.perflyst.twire.tasks.GetStreamURL
import java.util.concurrent.Executors

class PlayerActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var playerView: PlayerView
    private lateinit var status: TextView
    private lateinit var controls: LinearLayout
    private lateinit var toggle: ImageButton
    private var player: ExoPlayer? = null
    private var generation = 0
    private var started = false
    private val ui = Handler(Looper.getMainLooper())
    private val hideControls = Runnable { controls.visibility = View.GONE }
    private val login get() = intent.getStringExtra("login") ?: ""

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        if (login.isEmpty()) { finish(); return }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        playerView = layoutInflater.inflate(R.layout.explorer_player, root, false) as PlayerView
        playerView.setOnClickListener { showControls() }
        root.addView(playerView, FrameLayout.LayoutParams(-1, -1))
        controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(0xCC101626.toInt())
            gravity = Gravity.CENTER_VERTICAL
        }
        val selectable = TypedValue().also {
            theme.resolveAttribute(android.R.attr.selectableItemBackground, it, true)
        }.resourceId
        val size = (56 * resources.displayMetrics.density + 0.5f).toInt()
        controls.addView(ImageButton(this).apply {
            setImageResource(R.drawable.explorer_back)
            contentDescription = "Volver"
            setBackgroundResource(selectable)
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(size, size))
        toggle = ImageButton(this).apply {
            setImageResource(R.drawable.explorer_pause)
            contentDescription = "Pausar"
            setBackgroundResource(selectable)
            setOnClickListener {
                player?.let {
                    if (it.playWhenReady) {
                        it.pause()
                        setImageResource(R.drawable.explorer_play)
                        contentDescription = "Reproducir"
                    } else {
                        it.play()
                        setImageResource(R.drawable.explorer_pause)
                        contentDescription = "Pausar"
                    }
                    showControls()
                }
            }
        }
        controls.addView(toggle, LinearLayout.LayoutParams(size, size))
        status = TextView(this).apply {
            text = "Conectando..."
            textSize = 16f
            setTextColor(Color.WHITE)
        }
        controls.addView(status)
        root.addView(controls, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))
        setContentView(root)
        toggle.requestFocus()
    }

    override fun onStart() {
        super.onStart()
        if (login.isEmpty()) return
        started = true
        connect()
    }

    private fun connect() {
        val requestGeneration = ++generation
        status.text = "Conectando..."
        toggle.setImageResource(R.drawable.explorer_pause)
        toggle.contentDescription = "Pausar"
        showControls()
        worker.execute {
            try {
                val qualities = GetStreamURL(login, null, "site", "", false).call()
                val url = qualities[GetStreamURL.QUALITY_AUTO]?.url
                    ?: throw IllegalStateException("No se encontró la emisión")
                runOnUiThread {
                    if (!started || isFinishing || requestGeneration != generation) return@runOnUiThread
                    player = ExoPlayer.Builder(this).build().also { playback ->
                        playerView.player = playback
                        playback.setAudioAttributes(AudioAttributes.Builder()
                            .setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), true)
                        playback.addListener(object : Player.Listener {
                            override fun onPlayerError(error: PlaybackException) {
                                Log.e("TwitchExplorer", "Error de reproducción", error)
                                status.text = "No se pudo reproducir el directo."
                                showControls()
                            }
                            override fun onPlaybackStateChanged(state: Int) {
                                if (state == Player.STATE_READY) {
                                    status.text = intent.getStringExtra("name") ?: login
                                    showControls()
                                }
                            }
                        })
                        playback.setMediaItem(MediaItem.fromUri(url))
                        playback.prepare()
                        playback.playWhenReady = true
                    }
                }
            } catch (e: Exception) {
                Log.e("TwitchExplorer", "No se pudo abrir la emisión", e)
                runOnUiThread {
                    if (started && !isFinishing && requestGeneration == generation) {
                        status.text = "No se pudo abrir el directo."
                        showControls()
                    }
                }
            }
        }
    }

    private fun showControls() {
        controls.visibility = View.VISIBLE
        ui.removeCallbacks(hideControls)
        if (player?.playWhenReady == true && player?.playerError == null)
            ui.postDelayed(hideControls, 5000)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode in listOf(KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT)) {
            if (controls.visibility != View.VISIBLE) {
                showControls()
                toggle.requestFocus()
                return true
            }
            showControls()
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onStop() {
        started = false
        generation++
        ui.removeCallbacks(hideControls)
        playerView.player = null
        player?.release()
        player = null
        super.onStop()
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }
}
