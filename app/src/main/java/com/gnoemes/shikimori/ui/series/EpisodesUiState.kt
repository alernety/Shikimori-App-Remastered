package com.gnoemes.shikimori.ui.series

import com.gnoemes.shikimori.entity.series.presentation.EpisodeViewModel

data class EpisodesUiState(
        val items: List<EpisodeViewModel> = emptyList(),
        val networkError: Boolean = false,
        val empty: Boolean = false,
        val searchEmpty: Boolean = false,
        val searchVisible: Boolean = false,
        val optionsIndex: Int? = null,
        val scrollToIndex: Int = -1,
        val scrollTrigger: Int = 0
)