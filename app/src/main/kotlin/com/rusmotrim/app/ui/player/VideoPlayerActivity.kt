package com.rusmotrim.app.ui.player

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.rusmotrim.app.R
import com.rusmotrim.app.data.api.SmotrimPlatformRepository
import com.rusmotrim.app.data.diagnostics.AppDebugLog
import com.rusmotrim.app.data.model.PlayableMediaItem
import com.rusmotrim.app.data.model.PlaybackSession
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.NextRenderersFactory
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

internal object VideoPlaybackBridge {
    @Volatile
    var session: PlaybackSession? = null

    @Volatile
    var onSaveProgress: ((item: PlayableMediaItem, positionMs: Long, durationMs: Long) -> Unit)? = null

    @Volatile
    var onOpenInExternalPlayer: ((PlayableMediaItem) -> Unit)? = null
}

@OptIn(UnstableApi::class)
class VideoPlayerActivity : AppCompatActivity() {

    private var exoPlayer: ExoPlayer? = null
    private lateinit var rootContainer: FrameLayout
    private lateinit var playerView: PlayerView
    private lateinit var topBar: LinearLayout
    private lateinit var titleView: TextView
    private lateinit var subtitleView: TextView

    private var session: PlaybackSession? = null
    private var currentIdx: Int = 0

    private val handler = Handler(Looper.getMainLooper())
    private var backPressedDown = false
    private var backLongPressConsumed = false
    private val longBackExitRunnable = Runnable {
        if (backPressedDown) {
            backLongPressConsumed = true
            saveCurrentProgress()
            finishAffinity()
        }
    }
    private val progressRunnable = object : Runnable {
        override fun run() {
            saveCurrentProgress()
            handler.postDelayed(this, 5_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()

        val activeSession = VideoPlaybackBridge.session
        if (activeSession == null || activeSession.items.isEmpty()) {
            finish()
            return
        }
        session = activeSession
        currentIdx = activeSession.initialIndex.coerceIn(0, activeSession.items.lastIndex)

        buildUi(activeSession)
        initPlayer(activeSession)
        handler.postDelayed(progressRunnable, 5_000L)
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    private fun isArcOrPcEnvironment(): Boolean {
        val pm = packageManager
        if (pm.hasSystemFeature("org.chromium.arc") || pm.hasSystemFeature("android.hardware.type.pc")) return true
        val hw = "${Build.BRAND} ${Build.DEVICE} ${Build.HARDWARE}".lowercase()
        return hw.contains("fydeos") || hw.contains("chromeos") || hw.contains("ranchu")
    }

    private fun buildUi(activeSession: PlaybackSession) {
        rootContainer = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }

        playerView = if (isArcOrPcEnvironment()) {
            (layoutInflater.inflate(R.layout.player_view_texture, rootContainer, false) as PlayerView)
        } else {
            PlayerView(this)
        }.apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            useController = true
            controllerShowTimeoutMs = 4_000
            setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
            setControllerVisibilityListener(
                PlayerView.ControllerVisibilityListener { visibility ->
                    if (::topBar.isInitialized) {
                        topBar.visibility = visibility
                    }
                },
            )
        }
        rootContainer.addView(playerView)

        topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(18))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xCC000000.toInt(), 0x00000000),
            )
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP,
            )
        }

        val backBtn = ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_menu_revert)
            setColorFilter(Color.WHITE)
            background = null
            setPadding(dp(8), dp(8), dp(12), dp(8))
            setOnClickListener {
                saveCurrentProgress()
                finish()
            }
        }
        topBar.addView(backBtn)

        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleView = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 16f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        subtitleView = TextView(this).apply {
            setTextColor(0xFFB3C7E6.toInt())
            textSize = 12.5f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        textCol.addView(titleView)
        textCol.addView(subtitleView)
        topBar.addView(textCol)

        val extBtn = TextView(this).apply {
            text = "Внешний плеер"
            setTextColor(0xFF4FC3F7.toInt())
            textSize = 12.5f
            setPadding(dp(12), dp(8), dp(12), dp(8))
            isFocusable = true
            setOnClickListener {
                val curItem = activeSession.items.getOrNull(currentIdx) ?: return@setOnClickListener
                val pos = exoPlayer?.currentPosition ?: 0L
                saveCurrentProgress()
                val updated = if (!curItem.isLive && pos > 2_000L) curItem.copy(startPositionMs = pos) else curItem
                VideoPlaybackBridge.onOpenInExternalPlayer?.invoke(updated)
                finish()
            }
        }
        topBar.addView(extBtn)

        rootContainer.addView(topBar)
        setContentView(rootContainer)
        updateHeaderText()
    }

    private fun updateHeaderText() {
        val item = session?.items?.getOrNull(currentIdx) ?: return
        titleView.text = item.title
        subtitleView.text = item.subtitle
        subtitleView.visibility = if (item.subtitle.isBlank()) View.GONE else View.VISIBLE
    }

    private fun initPlayer(activeSession: PlaybackSession) {
        val okHttp = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()

        val httpFactory = OkHttpDataSource.Factory(okHttp)
            .setUserAgent(SmotrimPlatformRepository.SMOTRIM_USER_AGENT)
            .setDefaultRequestProperties(SmotrimPlatformRepository.SMOTRIM_HTTP_HEADERS)

        val dataSourceFactory = DefaultDataSource.Factory(this, httpFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(this).setDataSourceFactory(dataSourceFactory)

        val renderersFactory = runCatching {
            NextRenderersFactory(this)
                .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
        }.getOrElse {
            DefaultRenderersFactory(this)
        }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 60_000, 2_000, 4_000)
            .build()

        val player = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()

        val mediaItems = activeSession.items.map { item ->
            MediaItem.fromUri(Uri.parse(item.streamUrl))
        }
        val startItem = activeSession.items[currentIdx]
        val startPos = if (startItem.isLive) C.TIME_UNSET else startItem.startPositionMs.coerceAtLeast(0L)

        player.setMediaItems(mediaItems, currentIdx, startPos)
        player.addListener(
            object : Player.Listener {
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    currentIdx = player.currentMediaItemIndex
                    updateHeaderText()
                }

                override fun onPlayerError(error: PlaybackException) {
                    AppDebugLog.e("ExoPlayer", "Playback error: ${error.message}", error)
                    val item = session?.items?.getOrNull(currentIdx)
                    // Automatic fallback from HLS to direct MP4 if available
                    if (item != null && item.directMp4OrMp3Url.isNotBlank() && item.directMp4OrMp3Url != item.streamUrl) {
                        val pos = player.currentPosition.coerceAtLeast(0L)
                        player.setMediaItem(MediaItem.fromUri(Uri.parse(item.directMp4OrMp3Url)), pos)
                        player.prepare()
                        player.play()
                        return
                    }
                    if (!isFinishing) {
                        AlertDialog.Builder(this@VideoPlayerActivity)
                            .setTitle("Ошибка воспроизведения")
                            .setMessage(error.localizedMessage ?: "Не удалось открыть поток")
                            .setPositiveButton("Внешний плеер") { _, _ ->
                                item?.let { VideoPlaybackBridge.onOpenInExternalPlayer?.invoke(it) }
                                finish()
                            }
                            .setNegativeButton("Закрыть") { _, _ -> finish() }
                            .show()
                    }
                }
            },
        )

        playerView.player = player
        player.prepare()
        player.playWhenReady = true
        exoPlayer = player
    }

    private fun saveCurrentProgress() {
        val p = exoPlayer ?: return
        val item = session?.items?.getOrNull(currentIdx) ?: return
        if (item.isLive) return
        val pos = p.currentPosition
        val dur = p.duration.takeIf { it > 0L } ?: (item.durationSec * 1000L)
        if (pos >= 2_000L) {
            VideoPlaybackBridge.onSaveProgress?.invoke(item, pos, dur)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK || event.keyCode == KeyEvent.KEYCODE_ESCAPE) {
            when (event.action) {
                KeyEvent.ACTION_DOWN -> {
                    if (event.repeatCount == 0) {
                        backPressedDown = true
                        backLongPressConsumed = false
                        handler.removeCallbacks(longBackExitRunnable)
                        handler.postDelayed(longBackExitRunnable, 520L)
                    } else if (!backLongPressConsumed &&
                        ((event.flags and KeyEvent.FLAG_LONG_PRESS) != 0 || (event.eventTime - event.downTime) >= 500L)
                    ) {
                        backLongPressConsumed = true
                        handler.removeCallbacks(longBackExitRunnable)
                        saveCurrentProgress()
                        finishAffinity()
                        return true
                    }
                    if (backLongPressConsumed) return true
                }
                KeyEvent.ACTION_UP -> {
                    backPressedDown = false
                    handler.removeCallbacks(longBackExitRunnable)
                    if (backLongPressConsumed) {
                        backLongPressConsumed = false
                        return true
                    }
                }
            }
        }
        if (event.action == KeyEvent.ACTION_DOWN) {
            val p = exoPlayer
            if (p != null && !playerView.isControllerFullyVisible) {
                when (event.keyCode) {
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                        if (p.isPlaying) p.pause() else p.play()
                        playerView.showController()
                        return true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (!p.isCurrentMediaItemLive) {
                            p.seekTo((p.currentPosition + 15_000L).coerceAtMost(p.duration.coerceAtLeast(0L)))
                            playerView.showController()
                            return true
                        }
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        if (!p.isCurrentMediaItemLive) {
                            p.seekTo((p.currentPosition - 15_000L).coerceAtLeast(0L))
                            playerView.showController()
                            return true
                        }
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onPause() {
        saveCurrentProgress()
        super.onPause()
    }

    override fun onStop() {
        saveCurrentProgress()
        exoPlayer?.pause()
        super.onStop()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        saveCurrentProgress()
        playerView.player = null
        exoPlayer?.release()
        exoPlayer = null
        super.onDestroy()
    }
}
