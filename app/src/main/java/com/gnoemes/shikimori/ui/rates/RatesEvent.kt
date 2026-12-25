package com.gnoemes.shikimori.ui.rates

import com.gnoemes.shikimori.entity.common.presentation.RateSort
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.domain.RateSwipeAction
import com.gnoemes.shikimori.entity.rates.presentation.RateViewModel

sealed interface RatesEvent {

    object TypeSwitched : RatesEvent

    data class StatusSelected(val status: RateStatus) : RatesEvent

    data class QueryChanged(val query: String) : RatesEvent

    data class SortSelected(val sort: RateSort) : RatesEvent

    object OrderToggled : RatesEvent

    data class ContentClicked(val rate: RateViewModel) : RatesEvent

    data class WatchOnline(val rate: RateViewModel) : RatesEvent

    data class EditRate(val rate: RateViewModel) : RatesEvent

    data class PinRate(val rate: RateViewModel) : RatesEvent

    data class SwipeAction(val rate: RateViewModel, val action: RateSwipeAction) : RatesEvent

    data class Swiped(val rate: RateViewModel, val toLeft: Boolean) : RatesEvent

    object EmptyClicked : RatesEvent

    object Retry : RatesEvent

    object SignIn : RatesEvent

    object SignUp : RatesEvent

    object OpenRandom : RatesEvent

    object Refresh : RatesEvent

    object LoadMore : RatesEvent

    data class MessageCancelled(val taskId: Int, val rateId: Long) : RatesEvent

    object MessageDismissed : RatesEvent

    data class StatusDialogResult(val id: Long, val newStatus: RateStatus) : RatesEvent

    object StatusDialogClosed : RatesEvent

    object EditDialogClosed : RatesEvent

    object SortDialogToggled : RatesEvent

    object DrawerToggled : RatesEvent
}