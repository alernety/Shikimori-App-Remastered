package com.gnoemes.shikimori.ui.search

import com.gnoemes.shikimori.entity.common.domain.FilterItem
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.search.presentation.FilterCategory
import com.gnoemes.shikimori.entity.search.presentation.SearchItem

enum class NestedFilter { GENRES, SEASONS }

enum class FilterCategoryAction { CLEAR, SELECT_ALL, INVERT }

data class SearchUiState(
        val type: Type = Type.ANIME,
        val items: List<SearchItem> = emptyList(),
        val allLoading: Boolean = true,
        val refreshing: Boolean = false,
        val pageLoading: Boolean = false,
        val hasMore: Boolean = true,
        val contentVisible: Boolean = true,
        val emptyVisible: Boolean = false,
        val simpleEmpty: Boolean = false,
        val networkError: Boolean = false,
        val errorMessage: String? = null,
        val inputOpen: Boolean = false,
        val backVisible: Boolean = false,
        val filterButtonVisible: Boolean = false,
        val hasAppliedFilters: Boolean = false,
        val filterDialogOpen: Boolean = false,
        val dialogCategories: List<FilterCategory> = emptyList(),
        val dialogSorts: List<FilterItem> = emptyList(),
        val dialogSelectedSort: FilterItem? = null,
        val dialogFilters: Map<String, List<FilterItem>> = emptyMap(),
        val sortDialogOpen: Boolean = false,
        val nestedOpen: NestedFilter? = null,
        val filterResetEnabled: Boolean = false
)