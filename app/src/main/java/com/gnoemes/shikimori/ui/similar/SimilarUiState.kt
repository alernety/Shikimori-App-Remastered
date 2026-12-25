package com.gnoemes.shikimori.ui.similar

import com.gnoemes.shikimori.entity.similar.presentation.SimilarViewModel as SimilarItem

data class SimilarUiState(
        val items: List<SimilarItem> = emptyList(),
        val loading: Boolean = true,
        val empty: Boolean = false,
        val networkError: Boolean = false
)