package com.gnoemes.shikimori.ui.series

import com.gnoemes.shikimori.entity.series.presentation.EpisodesNavigationData
import com.gnoemes.shikimori.entity.series.presentation.SeriesDownloadItem
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo

sealed interface SeriesEvent {
    data class SystemMessage(val text: String?) : SeriesEvent
    object ShowPlayerDialog : SeriesEvent
    data class ShowDownloadDialog(val title: String, val items: List<SeriesDownloadItem>) : SeriesEvent
    data class ShowDownloadHostingDialog(val videos: List<TranslationVideo>, val hasUnsupported: Boolean) : SeriesEvent
    data class ShowAuthorDialog(val author: String) : SeriesEvent
    data class ShowEpisodesDialog(val data: EpisodesNavigationData) : SeriesEvent
    data class ShowQualityChooser(val items: List<Pair<String, String>>) : SeriesEvent
    object ShowTracksNotFoundError : SeriesEvent
    object ShowHostingChallengeError : SeriesEvent
    object CheckStoragePermissions : SeriesEvent
    object ShowFolderChooser : SeriesEvent
}