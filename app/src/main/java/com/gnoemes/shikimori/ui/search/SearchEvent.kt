package com.gnoemes.shikimori.ui.search

import com.gnoemes.shikimori.entity.common.domain.FilterItem
import com.gnoemes.shikimori.entity.search.presentation.SearchItem

sealed interface SearchEvent {
    data class TypeChanged(val position: Int) : SearchEvent
    data class QuerySubmitted(val query: String) : SearchEvent
    object InputToggled : SearchEvent
    object InputExpanded : SearchEvent
    object LoadMore : SearchEvent
    object Refresh : SearchEvent
    data class ContentClicked(val item: SearchItem) : SearchEvent
    object BackClicked : SearchEvent
    object FilterClicked : SearchEvent
    object FilterDialogClosed : SearchEvent
    data class FilterChipClicked(val key: String, val item: FilterItem) : SearchEvent
    data class FilterChipInverted(val key: String, val item: FilterItem) : SearchEvent
    data class CategoryAction(val key: String, val action: FilterCategoryAction) : SearchEvent
    data class NestedOpened(val nested: NestedFilter) : SearchEvent
    object NestedClosed : SearchEvent
    data class CustomSeasonAdded(val value: String) : SearchEvent
    data class CustomSeasonRemoved(val value: String) : SearchEvent
    object SortClicked : SearchEvent
    data class SortSelected(val item: FilterItem) : SearchEvent
    object SortDialogClosed : SearchEvent
    object FilterReset : SearchEvent
    object FilterApplied : SearchEvent
}