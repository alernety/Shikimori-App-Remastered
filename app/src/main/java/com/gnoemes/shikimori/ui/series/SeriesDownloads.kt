package com.gnoemes.shikimori.ui.series

import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.app.domain.exceptions.HostingChallengeException
import com.gnoemes.shikimori.entity.download.DownloadVideoData
import com.gnoemes.shikimori.entity.series.domain.TranslationType
import com.gnoemes.shikimori.entity.series.domain.Video
import com.gnoemes.shikimori.entity.series.domain.VideoHosting
import com.gnoemes.shikimori.entity.series.presentation.SeriesDownloadItem
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo
import com.gnoemes.shikimori.ui.common.ActivityRequest
import com.gnoemes.shikimori.ui.common.NavigationEvent
import com.gnoemes.shikimori.utils.Utils
import io.reactivex.Observable

internal fun SeriesViewModel.onShare(item: SeriesDownloadItem) {
    val details = listOf(
            item.video.author,
            item.video.translationType?.takeIf { it != TranslationType.ALL }?.localizedType.orEmpty(),
            item.quality.orEmpty(),
            item.hosting
    ).filter { it.isNotBlank() }
    val text = shareResourceProvider.getEpisodeShareFormattedMessage(navigationData.name, episode!!, item.url, details)
    _navigationEvents.tryEmit(NavigationEvent.OpenActivity(ActivityRequest.Share(text)))
}

internal fun SeriesViewModel.showDownloadDialog(videos: List<TranslationVideo>) {
    val token = tokenSource.getToken()
    val filteredItems = videos.filter { Utils.isHostingSupports(it.videoHosting) }
            .filterNot { it.videoHosting is VideoHosting.SMOTRET_ANIME && token == null }

    if (filteredItems.isEmpty()) return

    if (filteredItems.size == 1) showDownloadQualities(filteredItems)
    else emitEvent(SeriesEvent.ShowDownloadHostingDialog(filteredItems, filteredItems.size < videos.size))
}

internal fun SeriesViewModel.showDownloadQualities(videos: List<TranslationVideo>) {
    var challenged = false
    Observable.fromIterable(videos)
            .flatMapSingle { payload ->
                interactor.getVideo(payload)
                        .map { video -> video.tracks.map { converter.convertTrack(video, it) } }
                        .onErrorReturn {
                            if (it is HostingChallengeException) challenged = true
                            emptyList<SeriesDownloadItem>()
                        }
            }
            .flatMapIterable { it }
            .toList()
            .withLoading()
            .subscribe({ items ->
                when {
                    items.isNotEmpty() -> emitEvent(SeriesEvent.ShowDownloadDialog(videos.first().author, items))
                    challenged -> emitEvent(SeriesEvent.ShowHostingChallengeError)
                    else -> emitEvent(SeriesEvent.ShowTracksNotFoundError)
                }
            }, this::processErrors)
            .addTo(compositeDisposable)
}

internal fun SeriesViewModel.downloadVideo(url: String?, audioUrl: String?, video: Video?) {
    logEvent(AnalyticEvent.ANIME_TRANSLATIONS_DOWNLOAD)
    val data = DownloadVideoData(
            navigationData.animeId, navigationData.name, episode!!, url,
            Utils.getRequestHeadersForHosting(video),
            author = video?.author.orEmpty(),
            quality = video?.tracks?.find { it.url == url }?.quality
                    ?.takeIf { it.isNotBlank() && it != "unknown" }
                    ?.let { "${it}p" }
                    .orEmpty(),
            kind = video?.translationType?.takeIf { it != TranslationType.ALL }?.localizedType.orEmpty(),
            hosting = video?.hosting?.synonymType.orEmpty(),
            audioLink = audioUrl
    )
    downloadInteractor.downloadVideo(data)
            .subscribe({}, this::processDownloadErrors)
            .addTo(compositeDisposable)
}

internal fun SeriesViewModel.processDownloadErrors(throwable: Throwable) {
}