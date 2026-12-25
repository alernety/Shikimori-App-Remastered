package com.gnoemes.shikimori.ui.player

import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.data.local.preference.PlayerSettingsSource
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.series.domain.Track
import com.gnoemes.shikimori.entity.series.domain.VideoFormat
import com.gnoemes.shikimori.entity.series.presentation.EmbeddedPlayerNavigationData
import com.gnoemes.shikimori.utils.exoplayer.MediaSourceHelper
import com.gnoemes.shikimori.utils.toMinutesAndSeconds
import com.google.android.exoplayer2.Format
import com.google.android.exoplayer2.ui.PlayerView
import com.google.android.exoplayer2.upstream.DefaultHttpDataSource
import com.google.android.exoplayer2.util.MimeTypes
import dagger.hilt.android.AndroidEntryPoint
import org.joda.time.Duration
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt

@AndroidEntryPoint
class PlayerActivity : ComponentActivity(), PlayerCommands, PlayerGestureEvents {

    companion object {
        private const val DEFAULT_USER_AGENT = "sap"
        private const val MOVEMENT_THRESHOLD_PX = 30f
        private const val STEP_BRIGHTNESS = 5
        private const val STEP_VOLUME = 1
        private const val SLIDE_OFFSET_SCALE = 100L
        private const val ONE_THIRD = 1f / 3f
        private const val TWO_THIRDS = 2f / 3f
    }

    @Inject
    lateinit var viewModel: PlayerViewModel

    @Inject
    lateinit var settingsSource: PlayerSettingsSource

    private val controlsState: PlayerControlsState by lazy {
        PlayerControlsState(HandlerControlsScheduler()) { controlsSnapshot = controlsState.snapshot() }
    }

    private var controlsSnapshot by mutableStateOf(PlayerControlsUiState())

    private val controller by lazy {
        PlayerController(
            context = this,
            settingsSource = settingsSource,
            onStateChanged = viewModel::setPlaying,
            onPosition = viewModel::updatePosition,
            onError = { showMessage(getString(R.string.player_error), false) },
        )
    }

    private val smallOffsetText by lazy { "${settingsSource.forwardRewindOffset / 1000} ${getString(R.string.player_seconds_short)}" }

    private var currentVolume = 0
    private var currentBrightness = 0

    private var isSlide = false
    private var slideOffset = 0L
    private var scrubbing = false
    private var scrubPosition = 0L
    private var dragAccum = 0f

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.ShikimoriAppTheme_Player)
        super.onCreate(savedInstanceState)
        window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)

        currentVolume = audioManager().getStreamVolume(AudioManager.STREAM_MUSIC)
        currentBrightness = (window.attributes.screenBrightness / 2.55f).toInt()

        if (settingsSource.isOpenLandscape) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        viewModel.navigationData = intent.getParcelableExtra(AppExtras.ARGUMENT_PLAYER_DATA, EmbeddedPlayerNavigationData::class.java)!!
        viewModel.setPipSupported(hasPip)
        viewModel.setForwardRewindLabel(smallOffsetText)
        viewModel.onPlayVideo = ::playVideo
        viewModel.onMessage = { text, exit -> showMessage(text, exit) }
        viewModel.start()

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                val uiState by viewModel.state.collectAsState()
                PlayerScreen(
                    uiState = uiState,
                    controlsState = controlsSnapshot,
                    commands = this@PlayerActivity,
                    gestures = this@PlayerActivity,
                    onBack = { finish() },
                    videoContent = {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { PlayerView(it).apply { useController = false } },
                            update = { it.player = controller.player },
                        )
                    },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        controller.onStart()
    }

    override fun onStop() {
        super.onStop()
        controller.onStop()
    }

    override fun onDestroy() {
        controller.destroy()
        viewModel.onDestroy()
        super.onDestroy()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (settingsSource.isAutoPip) enterPip()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUi()
    }

    private fun hideSystemUi() {
        WindowInsetsControllerCompat(window, window.decorView).let { controller ->
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (isAutoRotationEnabled) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }

    private fun enterPipInternal() {
        if (!hasPip) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            enterPictureInPictureMode(PictureInPictureParams.Builder().build())
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            @Suppress("DEPRECATION")
            enterPictureInPictureMode()
        }
    }

    override fun toggleOrientation() {
        when (resources.configuration.orientation) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT -> requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, ActivityInfo.SCREEN_ORIENTATION_USER -> requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    private fun updateOrientation() {
        when (resources.configuration.orientation) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT -> requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, ActivityInfo.SCREEN_ORIENTATION_USER -> requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }

        if (!controlsSnapshot.isLocked && isAutoRotationEnabled) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }

    private fun changeBrightness(percent: Int) {
        currentBrightness += percent
        if (currentBrightness > 100) currentBrightness = 100
        else if (currentBrightness < 1) currentBrightness = 1

        controlsState.showParamChanges("$currentBrightness%", ParamIcon.BRIGHTNESS)
        window.attributes = window.attributes.apply { screenBrightness = 2.55f * currentBrightness / 255f }
    }

    private fun changeVolume(percent: Int) {
        val manager = audioManager()
        val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        currentVolume += percent
        if (currentVolume > max) currentVolume = max
        else if (currentVolume < 0) currentVolume = 0

        manager.setStreamVolume(AudioManager.STREAM_MUSIC, currentVolume, 0)
        val percentVolume = if (currentVolume == 0) 0 else (currentVolume / (max * 0.01f)).roundToInt()
        controlsState.showParamChanges("$percentVolume%", ParamIcon.VOLUME)
    }

    private fun changeProgressSlide(current: Long, max: Long, offset: Long) {
        val validatedOffset = when {
            current + offset < 0 -> current
            current + offset > max -> max - current
            else -> offset
        }
        val validatedCurrent = when {
            current + offset < 0 -> 0L
            current + offset > max -> max
            else -> current + offset
        }
        val offsetText = toMinutesAndSecond(validatedOffset)?.let { timeOffset ->
            (if (offset > 0) "+" else "-").plus(timeOffset)
        }
        val maxTimeOffset = toMinutesAndSecond(max)
        val validatedCurrentTimeOffset = toMinutesAndSecond(validatedCurrent)
        if (maxTimeOffset == null || validatedCurrentTimeOffset == null || offsetText == null) return

        controlsState.showParamChanges("$validatedCurrentTimeOffset / $maxTimeOffset $offsetText", ParamIcon.NONE)
    }

    private fun toMinutesAndSecond(value: Long): String? {
        if (abs(value) > Int.MAX_VALUE) return null
        return Duration.millis(Math.abs(value)).toMinutesAndSeconds()
    }

    private fun showMessage(text: String, exit: Boolean) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show()
        if (exit) finish()
    }

    private fun playVideo(track: Track, subtitles: String?, needReset: Boolean, headers: Map<String, String>) {
        //some hostings sign their links for a specific user agent, so it has to win over the default
        val factory = DefaultHttpDataSource.Factory()
            .setUserAgent(headers["User-Agent"] ?: DEFAULT_USER_AGENT)
            .setConnectTimeoutMs(Constants.LONG_TIMEOUT * 1000)
            .setReadTimeoutMs(Constants.LONG_TIMEOUT * 1000)
            .setAllowCrossProtocolRedirects(true)
        factory.setDefaultRequestProperties(headers)

        val source = MediaSourceHelper
            .withFactory(factory)
            .apply {
                if (track.url.contains("m3u8")) withFormat(VideoFormat.HLS)
                else withFormat(VideoFormat.MP4)
            }
            .withVideoUrl(track.url)
            .withAudioUrl(track.audioUrl)
            .withSubtitles(subtitles, Format.Builder().setSampleMimeType(MimeTypes.TEXT_SSA).build())
            .get()

        if (needReset) controller.addMediaSource(source, true)
        else controller.updateTrack(source)
    }

    private val hasPip: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    private val isAutoRotationEnabled: Boolean
        get() = Settings.System.getInt(contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1

    private fun audioManager(): AudioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

    override fun togglePlayPause() = controller.togglePlayPause()

    override fun loadNextEpisode() = viewModel.loadNextEpisode()

    override fun loadPrevEpisode() = viewModel.loadPrevEpisode()

    override fun lock() {
        controlsState.lock()
        updateOrientation()
    }

    override fun unlock() {
        controlsState.unlock()
        updateOrientation()
    }

    override fun enterPip() = enterPipInternal()

    override fun changePlaySpeed(index: Int) {
        controller.changePlaySpeed(index)
        viewModel.setSpeedIndex(index)
    }

    override fun selectResolution(quality: String) = viewModel.onResolutionChanged(quality)

    override fun onSingleTap() {
        if (controlsSnapshot.isLocked) controlsState.onLockedTouch()
        else controlsState.onRawTap()
    }

    override fun onDoubleTap(xFraction: Float) {
        if (controlsSnapshot.isLocked || !settingsSource.isGesturesEnabled || settingsSource.isForwardRewindSlide) return
        if (xFraction > TWO_THIRDS) {
            controller.fastForward(false)
            controlsState.showForward()
        } else if (xFraction < ONE_THIRD) {
            controller.rewind(false)
            controlsState.showRewind()
        }
    }

    override fun onLongPress(xFraction: Float) {
        if (controlsSnapshot.isLocked || !settingsSource.isGesturesEnabled || settingsSource.isForwardRewindSlide) return
        if (xFraction > TWO_THIRDS) {
            controller.fastForward(true)
            controlsState.showForward()
        } else if (xFraction < ONE_THIRD) {
            controller.rewind(true)
            controlsState.showRewind()
        }
    }

    override fun onDragStart() {
        if (controlsSnapshot.isLocked) return
        controlsState.beginAction()
        isSlide = false
        slideOffset = 0L
        scrubbing = false
        dragAccum = 0f
    }

    override fun onVerticalDrag(deltaY: Float, xFraction: Float) {
        if (controlsSnapshot.isLocked || !settingsSource.isGesturesEnabled || !settingsSource.isVolumeAndBrightnessGesturesEnabled) return
        dragAccum += abs(deltaY)
        if (dragAccum < MOVEMENT_THRESHOLD_PX) return
        dragAccum = 0f

        val increasing = deltaY > 0
        val step = if (increasing) 1 else -1
        when {
            xFraction < ONE_THIRD -> if (settingsSource.isVolumeAndBrightnessInverted) changeBrightness(step * STEP_BRIGHTNESS) else changeVolume(step * STEP_VOLUME)
            xFraction > TWO_THIRDS -> if (settingsSource.isVolumeAndBrightnessInverted) changeVolume(step * STEP_VOLUME) else changeBrightness(step * STEP_BRIGHTNESS)
        }
    }

    override fun onHorizontalDrag(deltaX: Float, xFraction: Float) {
        if (controlsSnapshot.isLocked) return
        if (settingsSource.isForwardRewindSlide) {
            if (!settingsSource.isGesturesEnabled || settingsSource.isVolumeAndBrightnessGesturesEnabled) return
            isSlide = true
            slideOffset += (deltaX * SLIDE_OFFSET_SCALE).toLong()
            changeProgressSlide(controller.currentPosition, controller.duration, slideOffset)
            return
        }
        if (!controlsSnapshot.controlsVisible) return
        if (!scrubbing) {
            scrubbing = true
            controlsState.onScrubStart(controller.currentPosition)
        }
        scrubPosition = (xFraction * controller.duration).toLong()
        controlsState.onScrubMove(scrubPosition)
    }

    override fun onDragEnd() {
        if (controlsSnapshot.isLocked) return
        if (isSlide) {
            controller.seek(slideOffset)
            isSlide = false
            slideOffset = 0L
        } else if (scrubbing) {
            controller.seekTo(scrubPosition)
            controlsState.onScrubStop()
        }
        controlsState.onScrollEnd()
        controlsState.endAction()
    }
}