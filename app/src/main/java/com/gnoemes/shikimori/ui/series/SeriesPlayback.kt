package com.gnoemes.shikimori.ui.series

import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.app.domain.exceptions.HostingChallengeException
import com.gnoemes.shikimori.entity.series.domain.EpisodeChanges
import com.gnoemes.shikimori.entity.series.domain.PlayerType
import com.gnoemes.shikimori.entity.series.domain.Track
import com.gnoemes.shikimori.entity.series.domain.TranslationSetting
import com.gnoemes.shikimori.entity.series.domain.Video
import com.gnoemes.shikimori.entity.series.presentation.EmbeddedPlayerNavigationData
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo
import com.gnoemes.shikimori.ui.common.ActivityRequest
import com.gnoemes.shikimori.ui.common.NavigationEvent
import io.reactivex.Completable

internal fun SeriesViewModel.openVideo(payload: TranslationVideo, playerType: PlayerType) {
    if (playerType == PlayerType.EMBEDDED) openPlayer(playerType, EmbeddedPlayerNavigationData(navigationData.name, navigationData.rateId, items.firstOrNull()!!.episodesSize, payload, navigationData.nameEng))
    else if (playerType == PlayerType.WEB && payload.webPlayerUrl != null) openPlayer(playerType, payload)
    else getVideoAndExecute(payload) { selectedPlayer = playerType; showQualityChooser(it.tracks) }
}

internal fun SeriesViewModel.showQualityChooser(tracks: List<Track>) {
    if (tracks.isEmpty()) {
        emitEvent(SeriesEvent.ShowTracksNotFoundError)
        return
    }
    if (tracks.size == 1 || settingsSource.isExternalBestQuality) openPlayer(selectedPlayer!!, tracks.firstOrNull()?.url)
    else emitEvent(SeriesEvent.ShowQualityChooser(tracks.map { Pair(it.quality, it.url) }))
}

internal fun SeriesViewModel.openPlayer(playerType: PlayerType, payload: Any?) {
    isWatchSession = true
    saveSettingsAndIncrementOptional(playerType != PlayerType.EMBEDDED, selectedVideo)

    when (playerType) {
        PlayerType.EMBEDDED -> openEmbeddedPlayer(payload)
        PlayerType.WEB -> openWebPlayer(payload)
        PlayerType.EXTERNAL -> openExternalPlayer(payload)
    }
}

internal fun SeriesViewModel.openEmbeddedPlayer(payload: Any?) {
    (payload as? EmbeddedPlayerNavigationData)?.let {
        navigationEvents.trySend(NavigationEvent.OpenActivity(ActivityRequest.EmbeddedPlayer(it)))
    }
    logEvent(AnalyticEvent.PLAYER_OPENED_EMBEDDED)
}

internal fun SeriesViewModel.openWebPlayer(payload: Any?) {
    when (payload) {
        is TranslationVideo -> navigationEvents.trySend(NavigationEvent.OpenActivity(ActivityRequest.WebPlayer(payload)))
        is String -> navigationEvents.trySend(NavigationEvent.OpenActivity(ActivityRequest.WebUrl(payload)))
        else -> return
    }
    logEvent(AnalyticEvent.PLAYER_OPENED_WEB)
}

internal fun SeriesViewModel.openExternalPlayer(payload: Any?) {
    episodeId?.let { epId ->
        seriesSyncInteractor
                .setEpisodeWatched(selectedVideo.animeId, epId.toInt(), onlyLocal = false)
                .subscribe({}, this::processErrors)
                .let { backgroundDisposable.add(it) }
    }
    (payload as? String)?.let {
        navigationEvents.trySend(NavigationEvent.OpenActivity(ActivityRequest.ExternalPlayer(it)))
    }
    logEvent(AnalyticEvent.PLAYER_OPENED_EXTERNAL)
}

internal fun SeriesViewModel.saveSettingsAndIncrementOptional(increment: Boolean, payload: TranslationVideo) {
    (if (settingsSource.isAutoIncrement && increment) interactor.sendEpisodeChanges(EpisodeChanges.Changes(rateId, payload.animeId, episode!!, true))
    else Completable.complete())
            .andThen(interactor.saveTranslationSettings(TranslationSetting(payload.animeId, payload.author, payload.type)))
            .subscribe({}, this::processErrors)
            .addTo(compositeDisposable)
}

internal fun SeriesViewModel.getVideoAndExecute(payload: TranslationVideo, onSubscribe: (Video) -> Unit) {
    interactor.getVideo(payload)
            .withLoading()
            .subscribe(onSubscribe::invoke, this::processVideoErrors)
            .addTo(compositeDisposable)
}

internal fun SeriesViewModel.processVideoErrors(throwable: Throwable) {
    if (throwable is HostingChallengeException) emitEvent(SeriesEvent.ShowHostingChallengeError)
    else processErrors(throwable)
}