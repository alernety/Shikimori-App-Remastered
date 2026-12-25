package com.gnoemes.shikimori.ui.similar

import com.gnoemes.shikimori.entity.rates.domain.RateStatus

sealed interface SimilarEvent {
    data class SystemMessage(val text: String?) : SimilarEvent

    data class ShowStatusDialog(
            val rateId: Long,
            val title: String,
            val status: RateStatus?,
            val anime: Boolean
    ) : SimilarEvent
}