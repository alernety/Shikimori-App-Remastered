package com.gnoemes.shikimori.ui.similar

import com.gnoemes.shikimori.entity.similar.presentation.SimilarViewModel

interface SimilarViewModelConverter {
    fun apply(it: List<Any>, isGuest: Boolean): List<SimilarViewModel>
}