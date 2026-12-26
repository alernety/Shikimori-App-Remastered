package com.gnoemes.shikimori.ui.chronology

import com.gnoemes.shikimori.entity.chronology.ChronologyViewModel
import com.gnoemes.shikimori.entity.rates.domain.RateStatus

sealed interface ChronologyEvent {
    data class ContentClicked(val item: ChronologyViewModel) : ChronologyEvent
    data class StatusRequested(val id: Long) : ChronologyEvent
    data class StatusChanged(val id: Long, val newStatus: RateStatus) : ChronologyEvent
    object StatusDialogClosed : ChronologyEvent
    object WebClicked : ChronologyEvent
    object ShareClicked : ChronologyEvent
    object Refresh : ChronologyEvent
}