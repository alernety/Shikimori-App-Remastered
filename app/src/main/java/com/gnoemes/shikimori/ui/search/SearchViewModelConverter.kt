package com.gnoemes.shikimori.ui.search

import com.gnoemes.shikimori.entity.search.presentation.SearchItem
import io.reactivex.functions.Function

interface SearchViewModelConverter : Function<List<Any>, List<SearchItem>>