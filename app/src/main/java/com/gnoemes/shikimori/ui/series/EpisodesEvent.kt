package com.gnoemes.shikimori.ui.series

sealed interface EpisodesEvent {
    data class SystemMessage(val text: String?) : EpisodesEvent
    data class EpisodeSelected(val episodeId: Long, val episode: Int) : EpisodesEvent
    data class RateCreated(val id: Long) : EpisodesEvent
}