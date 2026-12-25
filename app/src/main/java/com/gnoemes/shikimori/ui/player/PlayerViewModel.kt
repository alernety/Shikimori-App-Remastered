package com.gnoemes.shikimori.ui.player

import android.content.Context
import android.util.Log
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.domain.series.SeriesInteractor
import com.gnoemes.shikimori.domain.series.SeriesSyncInteractor
import com.gnoemes.shikimori.entity.app.domain.exceptions.HostingChallengeException
import com.gnoemes.shikimori.entity.series.domain.Track
import com.gnoemes.shikimori.entity.series.domain.TranslationType
import com.gnoemes.shikimori.entity.series.domain.Video
import com.gnoemes.shikimori.entity.series.presentation.EmbeddedPlayerNavigationData
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo
import com.gnoemes.shikimori.utils.Utils
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.disposables.Disposable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

class PlayerViewModel @Inject constructor(
    private val interactor: SeriesInteractor,
    private val settingsSource: SettingsSource,
    private val syncInteractor: SeriesSyncInteractor,
    private val context: Context,
) {

    lateinit var navigationData: EmbeddedPlayerNavigationData

    var onPlayVideo: ((Track, String?, Boolean, Map<String, String>) -> Unit)? = null
    var onMessage: ((String, Boolean) -> Unit)? = null

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state

    private var currentEpisode = -1
    private var currentTrack = 0
    private lateinit var payload: TranslationVideo
    private var pendingEpisode: Int? = null
    private var episodeDisposable: Disposable? = null
    private val videos = hashSetOf<Video>()
    private val backgroundDisposable = CompositeDisposable()

    fun start() {
        currentEpisode = navigationData.payload.episodeIndex
        payload = navigationData.payload
        _state.update { it.copy(title = navigationData.animeName) }
        loadEpisodeVideo(currentEpisode, payload)
        updateControls()
    }

    fun onDestroy() {
        episodeDisposable?.dispose()
        backgroundDisposable.clear()
    }

    fun setPlaying(playing: Boolean) {
        _state.update { it.copy(isPlaying = playing) }
    }

    fun updatePosition(positionMs: Long, durationMs: Long) {
        _state.update { it.copy(positionMs = positionMs, durationMs = durationMs) }
    }

    fun setSpeedIndex(index: Int) {
        _state.update { it.copy(speedIndex = index) }
    }

    fun setPipSupported(supported: Boolean) {
        _state.update { it.copy(hasPip = supported) }
    }

    fun setForwardRewindLabel(label: String) {
        _state.update { it.copy(forwardRewindLabel = label) }
    }

    private fun loadTranslations(type: TranslationType, episodeId: Long) = interactor
        .getTranslations(type, animeId, episodeId, navigationData.nameEng)

    private fun updateVideo(video: Video, needReset: Boolean = true) {
        videos.add(video)
        if (!Utils.isHostingSupports(video.hosting)) {
            onMessage?.invoke(context.getString(R.string.player_hosting_error), false)
        } else if (video.tracks.isNotEmpty()) {
            setTrack(video, needReset)
        } else {
            onMessage?.invoke(context.getString(R.string.player_error), true)
        }
    }

    private fun setTrack(video: Video, needReset: Boolean) {
        val track = video.tracks.getOrNull(currentTrack)
        track?.let {
            _state.update { state ->
                state.copy(
                    episodeNumber = currentEpisode,
                    resolutions = video.tracks.asSequence()
                        .filter { it.quality != "unknown" }
                        .map { it.quality }
                        .toList(),
                    selectedResolution = currentTrack,
                )
            }
            onPlayVideo?.invoke(it, video.subAss, needReset, Utils.getRequestHeadersForHosting(video))
            currentTrack = 0
            setEpisodeWatched()
        } ?: onMessage?.invoke(context.getString(R.string.player_error), false)
    }

    private fun updateControls() {
        _state.update {
            it.copy(
                nextEnabled = currentEpisode < navigationData.episodesSize,
                prevEnabled = currentEpisode > 1,
            )
        }
    }

    private fun setEpisodeWatched() {
        if (!settingsSource.isAutoIncrement) return
        syncInteractor
            .setEpisodeWatched(animeId, currentEpisode, onlyLocal = false)
            .subscribe({}, this::processErrors)
            .let { backgroundDisposable.add(it) }
    }

    fun loadNextEpisode() = loadEpisode((pendingEpisode ?: currentEpisode) + 1)

    fun loadPrevEpisode() = loadEpisode((pendingEpisode ?: currentEpisode) - 1)

    private fun loadEpisode(episode: Int) {
        if (episode < 1 || episode > navigationData.episodesSize) return

        episodeDisposable?.dispose()
        pendingEpisode = episode

        val video = videos.find { it.episodeId.toInt() == episode }
        if (video != null) {
            showEpisode(episode, video)
            return
        }

        episodeDisposable = loadTranslations(navigationData.payload.type, episode.toLong())
            .subscribe({ translations ->
                val translation = translations.find {
                    if (payload.author.isNotEmpty()) it.author == payload.author && it.hosting == payload.videoHosting
                    else it.author.isEmpty() && it.hosting == payload.videoHosting
                }

                if (translation != null) {
                    loadEpisodeVideo(
                        episode,
                        payload.copy(
                            videoId = translation.videoId,
                            episodeIndex = episode,
                            webPlayerUrl = translation.webPlayerUrl,
                        )
                    )
                } else {
                    pendingEpisode = null
                    onMessage?.invoke(context.getString(R.string.translation_not_found), false)
                }
            }, { processVideoErrors(episode, it) })
    }

    private fun loadEpisodeVideo(episode: Int, newPayload: TranslationVideo) {
        episodeDisposable = interactor.getVideo(newPayload)
            .subscribe({
                payload = newPayload
                showEpisode(episode, it)
            }, { processVideoErrors(episode, it) })
    }

    private fun showEpisode(episode: Int, video: Video) {
        pendingEpisode = null
        currentEpisode = episode
        updateVideo(video)
        updateControls()
    }

    private fun processVideoErrors(episode: Int, throwable: Throwable) {
        pendingEpisode = null
        Log.w(TAG, "loading episode $episode failed", throwable)
        if (throwable is HostingChallengeException) {
            onMessage?.invoke(context.getString(R.string.series_hosting_challenge), false)
        } else {
            onMessage?.invoke(context.getString(R.string.player_error), false)
        }
    }

    fun onResolutionChanged(newResolution: String) {
        val video = videos.find { it.episodeId.toInt() == currentEpisode }
        val track = video?.tracks?.find { it.quality == newResolution }
        track?.let {
            currentTrack = video.tracks.indexOf(it)
            updateVideo(video, false)
        }
    }

    private fun processErrors(throwable: Throwable) {
        Log.e(TAG, "Error processing request", throwable)
        onMessage?.invoke(context.getString(R.string.player_error), false)
    }

    private val animeId: Long
        get() = navigationData.payload.animeId

    companion object {
        private const val TAG = "Player"
    }
}