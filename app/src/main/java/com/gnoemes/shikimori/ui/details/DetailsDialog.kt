package com.gnoemes.shikimori.ui.details

import com.gnoemes.shikimori.entity.common.domain.Link
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.domain.UserRate
import com.gnoemes.shikimori.entity.user.presentation.UserStatisticItem

sealed class DetailsDialog {
    data class Rate(val title: String, val isAnime: Boolean, val rate: UserRate?) : DetailsDialog()
    data class Status(val title: String, val isAnime: Boolean, val currentStatus: RateStatus?) : DetailsDialog()
    data class Links(val links: List<Link>) : DetailsDialog()
    data class Statistic(
            val title: String,
            val scores: List<UserStatisticItem>,
            val statuses: List<UserStatisticItem>
    ) : DetailsDialog()
}