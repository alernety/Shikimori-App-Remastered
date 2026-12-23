package com.gnoemes.shikimori.presentation.view.player.embedded

import android.annotation.SuppressLint
import android.annotation.TargetApi
import android.app.PictureInPictureParams
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.support.v4.media.session.MediaSessionCompat
import android.text.SpannableStringBuilder
import android.util.Log
import android.view.*
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import android.widget.ArrayAdapter
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.core.graphics.ColorUtils
import androidx.transition.Fade
import androidx.transition.TransitionManager
import moxy.presenter.InjectPresenter
import moxy.presenter.ProvidePresenter
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.data.local.preference.PlayerSettingsSource
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.series.domain.Track
import com.gnoemes.shikimori.entity.series.domain.VideoFormat
import com.gnoemes.shikimori.entity.series.presentation.EmbeddedPlayerNavigationData
import com.gnoemes.shikimori.presentation.presenter.player.EmbeddedPlayerPresenter
import com.gnoemes.shikimori.presentation.view.base.activity.BaseActivity
import com.gnoemes.shikimori.presentation.view.common.widget.CustomSpinner
import com.gnoemes.shikimori.presentation.view.common.widget.ReSpinner
import com.gnoemes.shikimori.utils.*
import com.gnoemes.shikimori.utils.exoplayer.MediaSourceHelper
import com.google.android.exoplayer2.*
import com.google.android.exoplayer2.ext.mediasession.MediaSessionConnector
import com.google.android.exoplayer2.source.MediaSource
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector
import com.google.android.exoplayer2.ui.AspectRatioFrameLayout
import com.google.android.exoplayer2.ui.DefaultTimeBar
import com.google.android.exoplayer2.ui.PlayerControlView
import com.google.android.exoplayer2.ui.TimeBar
import com.google.android.exoplayer2.upstream.DefaultBandwidthMeter
import com.google.android.exoplayer2.upstream.DefaultHttpDataSource
import com.google.android.exoplayer2.util.MimeTypes
import com.gnoemes.shikimori.databinding.ActivityEmbeddedPlayerBinding
import org.joda.time.Duration
import ru.terrakok.cicerone.Navigator
import ru.terrakok.cicerone.NavigatorHolder
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlin.math.absoluteValue
import kotlin.math.roundToInt


@AndroidEntryPoint
class EmbeddedPlayerActivity : BaseActivity<EmbeddedPlayerPresenter, EmbeddedPlayerView>(),
    EmbeddedPlayerView {

    @InjectPresenter
    lateinit var playerPresenter: EmbeddedPlayerPresenter

    @ProvidePresenter
    fun providePresenter(): EmbeddedPlayerPresenter =
        presenterProvider.get()
            .apply { navigationData = intent.getParcelableExtra<EmbeddedPlayerNavigationData>(AppExtras.ARGUMENT_PLAYER_DATA)!! }

    @Inject
    lateinit var localNavigatorHolder: NavigatorHolder

    @Inject
    lateinit var settingsSource: PlayerSettingsSource

    companion object {
        private const val DEFAULT_USER_AGENT = "sap"
        const val CONTROLLER_HIDE_DELAY = 3500L
        const val UNLOCK_HIDE_DELAY = 2000L
        const val FORWARD_REWIND_HIDE_DELAY = 750L
    }

    override var applyTheme: Boolean
        get() = false
        set(value) {}

    private val controller by lazy { PlayerController(this, settingsSource) }

    internal val smallOffsetText by lazy { "${settingsSource.forwardRewindOffset / 1000} ${getString(R.string.player_seconds_short)}" }
    internal val bigOffsetText by lazy { "${settingsSource.forwardRewindOffsetBig / 1000} ${getString(R.string.player_seconds_short)}" }
    private val brightnessIcon by lazy { drawable(R.drawable.ic_brightness) }
    private val volumeIcon by lazy { drawable(R.drawable.ic_volume) }
    private val offsetColor by lazy { color(R.color.player_unlock_background) }

    private var currentVolume: Int = 0
    private var currentBrightness: Int = 0

    internal lateinit var binding: ActivityEmbeddedPlayerBinding

    internal val forwardView: TextView by lazy { findViewById(R.id.forwardView) }
    internal val rewindView: TextView by lazy { findViewById(R.id.rewindView) }

    internal val exoProgress: DefaultTimeBar by lazy { binding.playerView.findViewById(R.id.exo_progress) }
    internal val dragProgress: TextView by lazy { binding.playerView.findViewById(R.id.dragProgress) }
    internal val prev: ImageButton by lazy { binding.playerView.findViewById(R.id.prev) }
    internal val next: ImageButton by lazy { binding.playerView.findViewById(R.id.next) }
    internal val playPause: ImageButton by lazy { binding.playerView.findViewById(R.id.playPauseView) }
    private val lockView: ImageButton by lazy { binding.playerView.findViewById(R.id.lockView) }
    private val pipView: ImageButton by lazy { binding.playerView.findViewById(R.id.pipView) }
    private val rotationView: ImageButton by lazy { binding.playerView.findViewById(R.id.rotationView) }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.ShikimoriAppTheme_Player)
        theme.applyStyle(getCurrentAscentTheme, true)
        super.onCreate(savedInstanceState)
        binding = ActivityEmbeddedPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)

        currentVolume = audioManager().getStreamVolume(AudioManager.STREAM_MUSIC)
        currentBrightness = (window.attributes.screenBrightness / 2.55f).toInt()

        binding.includedToolbar.toolbar.addBackButton(icon = R.drawable.ic_arrow_back_player) { onBackPressed() }

        if (settingsSource.isOpenLandscape) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        forwardView.text = smallOffsetText
        forwardView.setCompoundDrawablesWithIntrinsicBounds(0, R.drawable.ic_forward, 0, 0)
        rewindView.text = smallOffsetText
        rewindView.setCompoundDrawablesWithIntrinsicBounds(0, R.drawable.ic_rewind, 0, 0)

        exoProgress.setBufferedColor(ColorUtils.setAlphaComponent(colorAttr(R.attr.colorSecondaryTransparent), 153))
        binding.includedToolbar.resolutionSpinnerView.background.tint(color(R.color.player_controls))

        binding.includedToolbar.speedSpinnerView.apply {
            background.tint(color(R.color.player_controls))
            adapter = ArrayAdapter(
                this@EmbeddedPlayerActivity,
                R.layout.item_spinner_player,
                resources.getStringArray(R.array.player_speed_rates)
            )
            setOnItemClickListener { _, _, position, _ -> controller.changePlaySpeed(position) }
            setSelection(2, false)
        }

        binding.includedToolbar.root.gone()
        binding.unlockView.hide()

        pipView.visibleIf { hasPip }

        prev.onClick { presenter.loadPrevEpisode() }
        next.onClick { presenter.loadNextEpisode() }
        playPause.onClick { controller.togglePlayPause() }
        rotationView.onClick { toggleOrientation() }
        lockView.onClick { controller.lock() }
        binding.unlockView.onClick { controller.unlock() }
        pipView.onClick { enterPip() }
    }

    private fun enterPip() {
        if (hasPip) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) enterPictureInPictureMode(PictureInPictureParams.Builder().build())
            else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) enterPictureInPictureMode()
        }
    }


    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (settingsSource.isAutoPip)
            enterPip()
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
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                hideSystemUi()
            }
        }
    }

    private fun hideSystemUi() {
        WindowInsetsControllerCompat(window, window.decorView).let { controller ->
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)

        if (isAutoRotationEnabled) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        binding.playerView.useController = !isInPictureInPictureMode
    }

    private fun toggleOrientation() {
        val orientation = this.resources.configuration.orientation

        when (orientation) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT -> requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, ActivityInfo.SCREEN_ORIENTATION_USER -> requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    internal fun updateOrientation() {
        val orientation = this.resources.configuration.orientation

        when (orientation) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT -> requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, ActivityInfo.SCREEN_ORIENTATION_USER -> requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }

        if (!controller.isLocked && isAutoRotationEnabled) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }

    internal fun changeBrightness(percent: Int) {
        currentBrightness += percent

        if (currentBrightness > 100) currentBrightness = 100
        else if (currentBrightness < 1) currentBrightness = 1

        val text = "$currentBrightness%"
        showParamChanges(text, brightnessIcon)

        window.attributes = window.attributes.apply { screenBrightness = 2.55f * currentBrightness / 255f }
    }

    internal fun changeVolume(percent: Int) {
        val manager = audioManager()

        val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        currentVolume += percent

        if (currentVolume > max) currentVolume = max
        else if (currentVolume < 0) currentVolume = 0

        manager.setStreamVolume(AudioManager.STREAM_MUSIC, currentVolume, 0)
        val percentVolume = if (currentVolume == 0) 0 else (currentVolume / (max * 0.01f)).roundToInt()
        val text = "$percentVolume%"
        showParamChanges(text, volumeIcon)
    }

    internal fun changeProgressSlide(current: Long, max: Long, offset: Long) {
        val validatedOffset = when {
            current + offset < 0 -> current
            current + offset > max -> max - current
            else -> offset
        }

        val validatedCurrent = when {
            current + offset < 0 -> 0
            current + offset > max -> max
            else -> current + offset
        }

        val offsetText = toMinutesAndSecond(validatedOffset)?.let { timeOffset ->
            (if (offset > 0) "+" else "-").plus(timeOffset)
        }
        val maxTimeOffset = toMinutesAndSecond(max)
        val validatedCurrentTimeOffset = toMinutesAndSecond(validatedCurrent)

        if (maxTimeOffset == null || validatedCurrentTimeOffset == null || offsetText == null) return

        val text = "$validatedCurrentTimeOffset / $maxTimeOffset "

        val spanString = SpannableStringBuilder(text)
                .append(offsetText.colorSpan(offsetColor))

        showParamChanges(spanString, null)
    }

    private fun showParamChanges(text: CharSequence, icon: Drawable?) {
        binding.paramChangesView.text = text
        binding.paramChangesView.setCompoundDrawablesWithIntrinsicBounds(icon, null, null, null)
        binding.paramChangesView.visible()
    }


    override fun getLayoutActivity(): Int = R.layout.activity_embedded_player

    override fun getNavigator(): Navigator = Navigator { }

    override fun getNavigatorHolder(): NavigatorHolder = localNavigatorHolder

    override val presenter: EmbeddedPlayerPresenter
        get() = playerPresenter


    override fun setTitle(title: String) {
        binding.includedToolbar.toolbar.title = title
    }

    override fun setEpisodeSubtitle(currentEpisode: Int) {
        val subTitle = String.format(getString(R.string.episode_number), currentEpisode)
        binding.includedToolbar.toolbar.subtitle = subTitle
    }

    override fun setResolutions(resolutions: List<String>) {
        binding.includedToolbar.resolutionSpinnerView.visibleIf { resolutions.isNotEmpty() }
        if (resolutions.isNotEmpty()) {
            binding.includedToolbar.resolutionSpinnerView.adapter = ArrayAdapter(this, R.layout.item_spinner_player, resolutions)
            binding.includedToolbar.resolutionSpinnerView.setOnItemClickListener { _, _, position, _ -> presenter.onResolutionChanged(resolutions[position]) }
        }
    }

    override fun onBackPressed() {
        super.finish()
    }

    override fun selectTrack(currentTrack: Int) = controller.selectTrack(currentTrack)
    override fun enableNextButton(enable: Boolean) = controller.enableNextButton(enable)
    override fun enablePrevButton(enable: Boolean) = controller.enablePrevButton(enable)
    override fun onShowLoading() = binding.progressBar.visible()
    override fun onHideLoading() = binding.progressBar.gone()
    override fun onShowLightLoading() = binding.bufferingProgressBar.visible()
    override fun onHideLightLoading() = binding.bufferingProgressBar.gone()

    override fun showMessage(s: String, exit: Boolean) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show()
        if (exit) onBackPressed()
    }

    override fun playVideo(
        it: Track,
        subtitles: String?,
        needReset: Boolean,
        headers: Map<String, String>
    ) {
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
                if (it.url.contains("m3u8")) withFormat(VideoFormat.HLS)
                else withFormat(VideoFormat.MP4)
            }
            .withVideoUrl(it.url)
            .withAudioUrl(it.audioUrl)
            .withSubtitles(
                subtitles,
                Format.Builder().setSampleMimeType(MimeTypes.TEXT_SSA).build()
            )
            .get()

        if (needReset) controller.addMediaSource(source, true)
        else controller.updateTrack(source)
    }


    internal fun toMinutesAndSecond(value: Long): String? {
        if (value.absoluteValue !in 0..Int.MAX_VALUE) return null

        return Duration.millis(Math.abs(value)).toMinutesAndSeconds()
    }

    private val hasPip: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    private val isAutoRotationEnabled: Boolean
        get() = android.provider.Settings.System.getInt(contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
}

