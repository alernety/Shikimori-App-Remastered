package com.gnoemes.shikimori.ui.rates

import com.gnoemes.shikimori.entity.common.presentation.RateSort
import com.gnoemes.shikimori.entity.rates.domain.Rate
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.presentation.RateViewModel
import io.reactivex.Single
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.schedulers.Schedulers

internal fun RatesStateHolder.onSortChanged(sort: RateSort) {
    onSortChanged(sort, isDescendingSort)
}

internal fun RatesStateHolder.onSortChanged(sort: RateSort, desc: Boolean, resetScroll: Boolean = false) {
    isDescendingSort = desc
    this.sort = sort
    pendingScrollReset = resetScroll
    sortSource.saveSort(type, sort)
    sortSource.saveOrder(type, desc)
    setState { copy(sort = sort, descending = desc) }

    when (sort) {
        is RateSort.Id -> sortAndShow { it.idSort(isDescendingSort) }
        is RateSort.DateAired -> sortAndShow { it.dateAiredSort(isDescendingSort) }
        is RateSort.DateCreated -> sortAndShow { it.dateCreatedSort(isDescendingSort) }
        is RateSort.DateUpdated -> sortAndShow { it.dateUpdatedSort(isDescendingSort) }
        is RateSort.Episodes -> sortAndShow { it.episodesSort(isDescendingSort) }
        is RateSort.Progress -> sortAndShow { it.episodesWatchedSort(isDescendingSort) }
        is RateSort.Type -> sortAndShow { it.typeSort(isDescendingSort) }
        is RateSort.Status -> sortAndShow { it.statusSort(isDescendingSort) }
        is RateSort.Score -> sortAndShow { it.scoreSort(isDescendingSort) }
        is RateSort.Name -> sortAndShow { it.nameSort(isDescendingSort, settingsSource.isRussianNaming) }
    }
}

internal fun RatesStateHolder.onQueryChanged(newText: String?) {
    query = newText
    setState { copy(query = newText) }
    localRefresh()
}

internal fun RatesStateHolder.localRefresh() {
    onSortChanged(sort)
}

internal fun RatesStateHolder.removeFromListAndRefresh(item: Rate) {
    localRemovedItems.add(item.id)
    items.remove(item)
    localRefresh()
}

internal fun RatesStateHolder.setData(list: List<RateViewModel>) {
    if (query.isNullOrBlank()) pinnedRates = list.count { rate -> rate.isPinned }
    val emptySearch = !query.isNullOrBlank() && list.isEmpty()
    val resetScroll = pendingScrollReset
    pendingScrollReset = false
    // Reset after the swap: before it, the key-anchor remap re-shifts the viewport mid-card.
    setState {
        copy(
            rates = list, emptySearch = emptySearch, contentVisible = !emptySearch,
            scrollToTopTick = if (resetScroll) scrollToTopTick + 1 else scrollToTopTick
        )
    }
}

internal inline fun RatesStateHolder.sortAndShow(crossinline sortAction: (MutableList<Rate>) -> MutableList<Rate>) {
    Single.just(items)
            .subscribeOn(Schedulers.single())
            .observeOn(AndroidSchedulers.mainThread())
            .map { sortAction.invoke(it) }
            .map { items = it; items }
            .map { if (!query.isNullOrBlank()) it.searchItems(query!!) else it }
            .flatMap { rates ->
                pinInteractor.getPinnedRates(type, rateStatus ?: RateStatus.WATCHING)
                        .map { converter.apply(rates, it) }
            }
            .map { list ->
                list.filterIsInstance<RateViewModel>()
                        .filter { !localRemovedItems.contains(it.id) }
            }
            .subscribe({ setData(it) }, this::processErrors)
            .addToDisposables()
}