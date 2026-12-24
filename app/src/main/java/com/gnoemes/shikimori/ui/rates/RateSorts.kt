package com.gnoemes.shikimori.ui.rates

import com.gnoemes.shikimori.data.graphql.type.SortOrderEnum
import com.gnoemes.shikimori.data.graphql.type.UserRateOrderFieldEnum
import com.gnoemes.shikimori.data.graphql.type.UserRateOrderInputType
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.common.presentation.RateSort
import com.gnoemes.shikimori.entity.rates.domain.Rate

internal fun <R : Comparable<R>> MutableList<Rate>.rateSort(desc: Boolean, selector: (Rate) -> R?): MutableList<Rate> =
        if (desc) this.asSequence()
                .sortedByDescending { selector.invoke(it) }
                .toMutableList()
        else this.asSequence()
                .sortedBy { selector.invoke(it) }
                .toMutableList()

internal fun MutableList<Rate>.idSort(desc: Boolean): MutableList<Rate> =
        rateSort(desc) { if (it.type == Type.ANIME) it.anime?.id else it.manga?.id }

internal fun MutableList<Rate>.dateAiredSort(desc: Boolean): MutableList<Rate> =
        rateSort(desc) { if (it.type == Type.ANIME) it.anime?.dateAired else it.manga?.dateAired }

internal fun MutableList<Rate>.dateCreatedSort(desc: Boolean): MutableList<Rate> =
        rateSort(desc) { it.createdDateTime }

internal fun MutableList<Rate>.dateUpdatedSort(desc: Boolean): MutableList<Rate> =
        rateSort(desc) { it.updatedDateTime }

internal fun MutableList<Rate>.episodesSort(desc: Boolean): MutableList<Rate> =
        rateSort(desc) { if (it.type == Type.ANIME) it.anime?.episodes else it.manga?.chapters }

internal fun MutableList<Rate>.episodesWatchedSort(desc: Boolean): MutableList<Rate> =
        rateSort(desc) { if (it.type == Type.ANIME) it.episodes else it.chapters }

internal fun MutableList<Rate>.scoreSort(desc: Boolean): MutableList<Rate> =
        rateSort(desc) { it.score }

internal fun MutableList<Rate>.typeSort(desc: Boolean): MutableList<Rate> =
        rateSort(desc) { if (it.type == Type.ANIME) it.anime?.type?.ordinal else it.manga?.type?.ordinal }

internal fun MutableList<Rate>.statusSort(desc: Boolean): MutableList<Rate> =
        rateSort(desc) { if (it.type == Type.ANIME) it.anime?.status?.ordinal else it.manga?.status?.ordinal }

internal fun MutableList<Rate>.nameSort(desc: Boolean, russianNaming: Boolean): MutableList<Rate> =
        rateSort(desc) {
            if (it.type == Type.ANIME) if (russianNaming) it.anime?.nameRu else it.anime?.name
            else if (russianNaming) it.manga?.nameRu else it.manga?.name
        }

internal fun MutableList<Rate>.searchItems(query: String): MutableList<Rate> =
        filter {
            if (it.type == Type.ANIME) it.anime?.name?.contains(query, ignoreCase = true) ?: false || it.anime?.nameRu?.contains(query, ignoreCase = true) ?: false
            else it.manga?.name?.contains(query, ignoreCase = true) ?: false || it.manga?.nameRu?.contains(query, ignoreCase = true) ?: false
        }.toMutableList()

internal fun RateSort.toUserRateOrderInputType(desc: Boolean): UserRateOrderInputType? {
    return when (this) {
        is RateSort.DateUpdated -> UserRateOrderInputType(
                field = UserRateOrderFieldEnum.updated_at,
                order = if (desc) SortOrderEnum.desc else SortOrderEnum.asc
        )
        is RateSort.Id -> UserRateOrderInputType(
                field = UserRateOrderFieldEnum.id,
                order = if (desc) SortOrderEnum.desc else SortOrderEnum.asc
        )
        else -> null
    }
}