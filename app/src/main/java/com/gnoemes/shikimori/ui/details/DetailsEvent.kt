package com.gnoemes.shikimori.ui.details

import com.gnoemes.shikimori.entity.common.domain.Link
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.domain.UserRate
import com.gnoemes.shikimori.entity.user.presentation.UserStatisticItem

sealed class DetailsEvent {
    data class SystemMessage(val message: String) : DetailsEvent()
    data class ShowRateDialog(val title: String, val rate: UserRate?) : DetailsEvent()
    data class ShowStatusDialog(val id: Long, val title: String, val currentStatus: RateStatus?) : DetailsEvent()
    data class ShowLinks(val links: List<Link>) : DetailsEvent()
    data class ShowStatistic(
            val title: String,
            val scores: List<UserStatisticItem>,
            val statuses: List<UserStatisticItem>
    ) : DetailsEvent()
}