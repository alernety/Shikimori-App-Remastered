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
import javax.inject.Inject
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

class PlayerController(
    private val activity: EmbeddedPlayerActivity,
    private val settingsSource: PlayerSettingsSource
) : Player.Listener, PlayerControlView.VisibilityListener {

    private val player: ExoPlayer

    var isLocked: Boolean = false
    private var controlsVisibility = View.GONE
    private val detector: GestureDetector
    private val scaleDetector: ScaleGestureDetector
    private val gestureListener = ExoPlayerGestureListener()
    private val playerMargin by lazy { activity.dimenAttr(android.R.attr.actionBarSize) }

    private val smallOffset by lazy { settingsSource.forwardRewindOffset }
    private val bigOffset by lazy { settingsSource.forwardRewindOffsetBig }
    private val isGesturesEnabled by lazy { settingsSource.isGesturesEnabled }
    private val isVolumeAndBrightnessGesturesEnabled by lazy { settingsSource.isVolumeAndBrightnessGesturesEnabled }
    private val isVolumeAndBrightnessInverted by lazy { settingsSource.isVolumeAndBrightnessInverted }
    private val isSlideControl by lazy { settingsSource.isForwardRewindSlide }
    private val isZoomProportional by lazy { settingsSource.isZoomProportional }

    private val speedRates = listOf(0.25f, 0.5f, 1f, 1.25f, 1.5f, 2f)
    private var controlsInAction: Boolean = false

    private val connector: MediaSessionConnector

    private val progressListener = object : TimeBar.OnScrubListener {
        private var prevPosition = 0L

        override fun onScrubStart(timeBar: TimeBar, position: Long) {
            prevPosition = position
            controlsInAction = true
        }

        override fun onScrubStop(timeBar: TimeBar, position: Long, canceled: Boolean) {
            prevPosition = if (!canceled) position else 0L
            onActionEnd()
        }

        override fun onScrubMove(timeBar: TimeBar, position: Long) {
            val dragText = (if (prevPosition < position) "+" else "-").plus(" ${activity.toMinutesAndSecond(prevPosition - position)}")
            activity.dragProgress.apply {
                text = dragText
                visible()
                removeCallbacks(dragPostHideRunnable)
                postDelayed(dragPostHideRunnable, EmbeddedPlayerActivity.CONTROLLER_HIDE_DELAY)
            }
        }
    }

    private val spinnerOpenListener = object : CustomSpinner.OnSpinnerEventsListener {
        override fun onSpinnerOpened(spinner: ReSpinner?) {
            controlsInAction = true
        }

        override fun onSpinnerClosed(spinner: ReSpinner?) = onActionEnd()
    }

    init {
        val trackSelector = DefaultTrackSelector(activity)
        player = ExoPlayer.Builder(activity)
            .setTrackSelector(trackSelector)
            .build()
        player.addListener(this)
        activity.binding.playerView.player = player
        activity.binding.playerView.setControllerVisibilityListener(this)
        activity.binding.playerView.controllerAutoShow = false
        detector = GestureDetector(activity, gestureListener)
        scaleDetector = ScaleGestureDetector(activity, gestureListener)
        activity.binding.playerView.setOnTouchListener(gestureListener)
        activity.exoProgress.addListener(progressListener)
        activity.binding.includedToolbar.resolutionSpinnerView.setSpinnerEventsListener(spinnerOpenListener)
        activity.binding.includedToolbar.speedSpinnerView.setSpinnerEventsListener(spinnerOpenListener)

        val mediaSession = MediaSessionCompat(activity, activity.packageName)
        connector = MediaSessionConnector(mediaSession)
    }

    val isVisible
        get() = controlsVisibility == View.VISIBLE

    fun togglePlayPause() {
        player.playWhenReady = !player.playWhenReady
    }

    fun enableNextButton(enable: Boolean) {
        val alpha =
                if (!enable) 0.3f
                else 1f
        activity.next.alpha = alpha
        activity.next.isEnabled = enable
    }

    fun enablePrevButton(enable: Boolean) {
        val alpha =
                if (!enable) 0.3f
                else 1f
        activity.prev.alpha = alpha
        activity.prev.isEnabled = enable
    }

    fun selectTrack(currentTrack: Int) {
        activity.binding.includedToolbar.resolutionSpinnerView.setSelection(currentTrack, false)
    }

    fun changePlaySpeed(currentSpeed: Int) {
        player.playbackParameters = PlaybackParameters(speedRates[currentSpeed])
        activity.binding.includedToolbar.speedSpinnerView.setSelection(currentSpeed, false)
    }

    fun addMediaSource(source: MediaSource?, playWhenReady : Boolean) {
        player.playWhenReady = playWhenReady
        if (source != null) player.prepare(source)
    }

    fun updateTrack(source: MediaSource?) {
        player.playWhenReady = true
        if (source != null) player.prepare(source, false, false)
    }

    fun onStart() {
        connector.setPlayer(player)
        connector.mediaSession.isActive = true
    }

    fun onStop() {
        player.playWhenReady = false
        connector.setPlayer(null)
        connector.mediaSession.isActive = false
    }

    fun destroy() {
        player.stop()
        player.release()
        connector.mediaSession.release()
    }

    fun lock() {
        isLocked = true
        activity.updateOrientation()
        onLockedScreenTouch()
    }

    fun unlock() {
        isLocked = false
        TransitionManager.beginDelayedTransition(activity.binding.container, Fade(Fade.MODE_OUT))
        activity.binding.unlockSurface.gone()
        activity.binding.unlockView.hide()
        activity.updateOrientation()
    }

    fun onFastForward(): Boolean {
        activity.forwardView.text = activity.smallOffsetText
        seek(smallOffset)
        hideForwardAfterTimeout()
        return true
    }

    fun onRewind(): Boolean {
        activity.rewindView.text = activity.smallOffsetText
        seek(-smallOffset)
        hideRewindAfterTimeout()
        return true
    }

    fun onBigForward() {
        activity.forwardView.text = activity.bigOffsetText
        seek(bigOffset)
        hideForwardAfterTimeout()
    }

    fun onBigRewind() {
        activity.rewindView.text = activity.bigOffsetText
        seek(-bigOffset)
        hideRewindAfterTimeout()
    }

    fun play() {
        player.playWhenReady = true
    }

    private fun seek(pos: Long) {
        var mills = pos
        if (mills >= 0 || player.currentPosition != 0L) {
            mills += player.currentPosition

            if (mills < 0) mills = 0
            if (mills > player.duration) mills = player.duration

            player.seekTo(mills)
        }
    }

    override fun onVisibilityChange(visibility: Int) {
        controlsVisibility = visibility

        if (isVisible && !controlsInAction) {
            hideAfterTimeout()
            activity.binding.includedToolbar.root.visible()
        } else if (!controlsInAction) {
            activity.binding.includedToolbar.root.gone()
        }
    }

    override fun onPlayerError(error: PlaybackException) {
        error?.printStackTrace()
        activity.showMessage(activity.getString(R.string.player_error))
    }

    override fun onPlayerStateChanged(playWhenReady: Boolean, playbackState: Int) {
        when (playbackState) {
            Player.STATE_BUFFERING -> activity.onShowLightLoading()
            else -> activity.onHideLightLoading()
        }
        activity.playPause.setImageResource(
            if (playWhenReady) R.drawable.ic_pause else R.drawable.ic_play
        )
    }

    private fun toggleControllerVisibility(): Boolean {
        if (isVisible && !controlsInAction) activity.binding.playerView.hideController()
        else if (!controlsInAction) activity.binding.playerView.showController()
        return true
    }

    private fun onActionEnd() {
        controlsInAction = false
        hideAfterTimeout()
    }

    private fun onLockedScreenTouch(): Boolean {
        activity.binding.unlockView.show()
        TransitionManager.beginDelayedTransition(activity.binding.container, Fade(Fade.MODE_IN))
        activity.binding.unlockSurface.visible()
        activity.binding.playerView.hideController()
        hideUnlockAfterTimeout()
        return false
    }

    private fun hideForwardAfterTimeout() {
        activity.forwardView.apply {
            removeCallbacks(delayedForwardHide)
            visible()
            postDelayed(delayedForwardHide, EmbeddedPlayerActivity.FORWARD_REWIND_HIDE_DELAY)
        }
    }

    private fun hideRewindAfterTimeout() {
        activity.rewindView.apply {
            removeCallbacks(delayedRewindHide)
            visible()
            postDelayed(delayedRewindHide, EmbeddedPlayerActivity.FORWARD_REWIND_HIDE_DELAY)
        }
    }

    private fun hideAfterTimeout() {
        activity.binding.playerView.removeCallbacks(postHideRunnable)
        activity.binding.playerView.postDelayed(postHideRunnable, EmbeddedPlayerActivity.CONTROLLER_HIDE_DELAY)
    }

    private fun hideUnlockAfterTimeout() {
        activity.binding.unlockView.removeCallbacks(delayedUnlockHide)
        activity.binding.unlockView.postDelayed(delayedUnlockHide, EmbeddedPlayerActivity.UNLOCK_HIDE_DELAY)
    }

    private val postHideRunnable = Runnable { if (!controlsInAction) activity.binding.playerView.hideController() }
    private val delayedForwardHide = Runnable { activity.forwardView.gone() }
    private val delayedRewindHide = Runnable { activity.rewindView.gone() }
    private val delayedUnlockHide = Runnable { activity.binding.unlockView.hide(); TransitionManager.beginDelayedTransition(activity.binding.container, Fade(Fade.MODE_OUT)); activity.binding.unlockSurface.gone() }
    private val delayedParamChangesHide = Runnable { TransitionManager.beginDelayedTransition(activity.binding.container, Fade(Fade.MODE_OUT)); activity.binding.paramChangesView.gone() }
    private val dragPostHideRunnable = Runnable { activity.dragProgress.gone(); activity.dragProgress.text = null }

    private inner class ExoPlayerGestureListener : GestureDetector.SimpleOnGestureListener(), View.OnTouchListener, ScaleGestureDetector.OnScaleGestureListener {

        private var isDrag: Boolean = false
        private var isSlide: Boolean = false
        private var slideOffset = 0L
        private var lastTapMills = 0L
        private var scaleFactor = 0.5f
        private var scrollFirstTapX = 0

        private val MOVEMENT_TH = 30
        private val stepBrightness = 5
        private val stepVolume = 1

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouch(v: View?, event: MotionEvent?): Boolean {
            if (event == null || event.y < playerMargin / 2 || event.x > activity.binding.playerView.width - playerMargin) return false

            return if (!isLocked) {
                if (event.action == MotionEvent.ACTION_UP && isDrag) {
                    isDrag = false
                    onScrollEnd()
                }

                if (isGesturesEnabled) {
                    scaleDetector.onTouchEvent(event)
                    detector.onTouchEvent(event)
                    true
                } else {
                    when {
                        (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_DOWN) && System.currentTimeMillis() - lastTapMills > 500 -> {
                            lastTapMills = System.currentTimeMillis()
                            toggleControllerVisibility()
                        }
                        else -> false
                    }
                }
            } else onLockedScreenTouch()
        }

        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
            return toggleControllerVisibility()
        }

        override fun onLongPress(e: MotionEvent) {
            if (isSlideControl) return

            when {
                e.x > activity.binding.playerView.width - activity.binding.playerView.width / 3 -> onBigForward()
                e.x < activity.binding.playerView.width / 3 -> onBigRewind()
            }
        }

        override fun onDoubleTap(e: MotionEvent): Boolean {
            if (isSlideControl) return false

            return when {
                e.x > activity.binding.playerView.width - activity.binding.playerView.width / 3 -> onFastForward()
                e.x < activity.binding.playerView.width / 3 -> onRewind()
                else -> false
            }
        }

        override fun onScroll(e1: MotionEvent?, e2: MotionEvent, distanceX: Float, distanceY: Float): Boolean {
            if (e1 == null) return false

            return if (isVolumeAndBrightnessGesturesEnabled) {
                val diff = Math.abs(e1.y - e2.y).toInt()
                isDrag = true

                val stepChanged = Math.abs(distanceY).roundToInt() % 3 == 0 && diff > MOVEMENT_TH

                if (stepChanged && (e1.y > playerMargin && e2.y > playerMargin)) when {
                    e1.x < activity.binding.playerView.width / 3 -> leftAreaScroll(distanceY > 0)
                    e1.x > activity.binding.playerView.width - activity.binding.playerView.width / 3 -> rightAreaScroll(distanceY > 0)
                    else -> false
                }
                else false

            } else if (isSlideControl) {
                slideOffset = -(scrollFirstTapX - e2.x).toInt() * 100L
                isDrag = true
                isSlide = true

                activity.changeProgressSlide(player.currentPosition, player.duration, slideOffset)
                Log.i("DEVE", " $slideOffset")
                scrollFirstTapX = e1.x.toInt()

                return true
            } else false
        }

        override fun onScale(detector: ScaleGestureDetector): Boolean {
            scaleFactor *= scaleDetector.scaleFactor

            scaleFactor = Math.max(0.1f, Math.min(scaleFactor, 1.0f))

            if (scaleFactor > 0.5f) activity.binding.playerView.resizeMode = if (isZoomProportional) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FILL
            else activity.binding.playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT

            return true
        }

        override fun onScaleBegin(detector: ScaleGestureDetector): Boolean = true
        override fun onScaleEnd(detector: ScaleGestureDetector) = Unit

        private fun onScrollEnd() {
            activity.binding.paramChangesView.removeCallbacks(delayedParamChangesHide)
            activity.binding.paramChangesView.postDelayed(delayedParamChangesHide, EmbeddedPlayerActivity.UNLOCK_HIDE_DELAY)

            if (isSlide) {
                seek(slideOffset)
                isSlide = false
                slideOffset = 0L
                scrollFirstTapX = 0
            }
        }

        private fun leftAreaScroll(increasing: Boolean): Boolean {
            if (isVolumeAndBrightnessInverted) activity.changeBrightness(if (increasing) stepBrightness else -stepBrightness)
            else activity.changeVolume(if (increasing) stepVolume else -stepVolume)
            return true
        }

        private fun rightAreaScroll(increasing: Boolean): Boolean {
            if (isVolumeAndBrightnessInverted) activity.changeVolume(if (increasing) stepVolume else -stepVolume)
            else activity.changeBrightness(if (increasing) stepBrightness else -stepBrightness)
            return true
        }
    }
}

