package com.gnoemes.shikimori.ui.series

import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.entity.series.domain.TranslationType
import com.gnoemes.shikimori.entity.series.presentation.TranslationViewModel

enum class SeriesEmptyAuthors { AUTHORS, EPISODE }

data class SeriesUiState(
        val title: String = "",
        val background: Image? = null,
        val items: List<TranslationViewModel> = emptyList(),
        val loading: Boolean = true,
        val contentVisible: Boolean = false,
        val networkError: Boolean = false,
        val emptyAuthors: SeriesEmptyAuthors? = null,
        val searchEmpty: Boolean = false,
        val episode: Int? = null,
        val episodeChipVisible: Boolean = false,
        val nextEpisodeVisible: Boolean = false,
        val episodeLoading: Boolean = false,
        val translationType: TranslationType? = null,
        val searchVisible: Boolean = false,
        val fabVisible: Boolean = true,
        val scrollToTop: Int = 0
)