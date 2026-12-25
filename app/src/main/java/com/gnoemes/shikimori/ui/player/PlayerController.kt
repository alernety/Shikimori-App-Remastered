package com.gnoemes.shikimori.ui.player

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.support.v4.media.session.MediaSessionCompat
import com.gnoemes.shikimori.data.local.preference.PlayerSettingsSource
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.PlaybackException
import com.google.android.exoplayer2.PlaybackParameters
import com.google.android.exoplayer2.Player
import com.google.android.exoplayer2.ext.mediasession.MediaSessionConnector
import com.google.android.exoplayer2.source.MediaSource
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector

class PlayerController(
    context: Context,
    private val settingsSource: PlayerSettingsSource,
    private val onStateChanged: (Boolean) -> Unit,
    private val onPosition: (Long, Long) -> Unit,
    private val onError: () -> Unit,
) : Player.Listener {

    companion object {
        private const val POSITION_POLL_INTERVAL_MS = 500L
    }

    val player: ExoPlayer = ExoPlayer.Builder(context)
        .setTrackSelector(DefaultTrackSelector(context))
        .build()

    private val mediaSession = MediaSessionCompat(context, context.packageName)
    private val connector = MediaSessionConnector(mediaSession)
    private val handler = Handler(Looper.getMainLooper())

    private val smallOffset get() = settingsSource.forwardRewindOffset
    private val bigOffset get() = settingsSource.forwardRewindOffsetBig
    private val speedRates = listOf(0.25f, 0.5f, 1f, 1.25f, 1.5f, 2f)

    val currentPosition: Long get() = player.currentPosition
    val duration: Long get() = player.duration

    init {
        player.addListener(this)
    }

    fun togglePlayPause() {
        player.playWhenReady = !player.playWhenReady
    }

    fun changePlaySpeed(index: Int) {
        player.playbackParameters = PlaybackParameters(speedRates[index])
    }

    fun addMediaSource(source: MediaSource?, playWhenReady: Boolean) {
        player.playWhenReady = playWhenReady
        if (source != null) player.prepare(source)
    }

    fun updateTrack(source: MediaSource?) {
        player.playWhenReady = true
        if (source != null) player.prepare(source, false, false)
    }

    fun fastForward(big: Boolean) {
        seek(if (big) bigOffset else smallOffset)
    }

    fun rewind(big: Boolean) {
        seek(if (big) -bigOffset else -smallOffset)
    }

    fun seekTo(positionMs: Long) {
        player.seekTo(positionMs.coerceIn(0, player.duration))
    }

    fun seek(pos: Long) {
        var mills = pos
        if (mills >= 0 || player.currentPosition != 0L) {
            mills += player.currentPosition

            if (mills < 0) mills = 0
            if (mills > player.duration) mills = player.duration

            player.seekTo(mills)
        }
    }

    fun onStart() {
        connector.setPlayer(player)
        connector.mediaSession.isActive = true
        handler.post(positionRunnable)
    }

    fun onStop() {
        player.playWhenReady = false
        connector.setPlayer(null)
        connector.mediaSession.isActive = false
        handler.removeCallbacks(positionRunnable)
    }

    fun destroy() {
        player.stop()
        player.release()
        connector.mediaSession.release()
    }

    override fun onPlayerStateChanged(playWhenReady: Boolean, playbackState: Int) {
        onStateChanged(playWhenReady)
    }

    override fun onPlayerError(error: PlaybackException) {
        onError()
    }

    private val positionRunnable = object : Runnable {
        override fun run() {
            onPosition(player.currentPosition, player.duration)
            handler.postDelayed(this, POSITION_POLL_INTERVAL_MS)
        }
    }
}