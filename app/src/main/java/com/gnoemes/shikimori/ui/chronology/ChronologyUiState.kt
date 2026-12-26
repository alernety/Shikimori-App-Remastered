package com.gnoemes.shikimori.ui.chronology

import com.gnoemes.shikimori.entity.chronology.ChronologyViewModel
import com.gnoemes.shikimori.entity.rates.domain.RateStatus

data class ChronologyUiState(
        val items: List<ChronologyViewModel> = emptyList(),
        val refreshing: Boolean = false,
        val empty: Boolean = false,
        val networkError: Boolean = false,
        val scrollToPos: Int? = null,
        val statusDialogRequest: StatusDialogRequest? = null
) {
    data class StatusDialogRequest(
            val id: Long,
            val title: String,
            val currentStatus: RateStatus?,
            val isAnime: Boolean
    )
}