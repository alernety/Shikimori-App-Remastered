package com.gnoemes.shikimori.ui.similar

sealed interface SimilarEvent {
    data class SystemMessage(val text: String?) : SimilarEvent
}