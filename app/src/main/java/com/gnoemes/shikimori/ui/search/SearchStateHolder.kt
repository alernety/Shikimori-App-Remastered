package com.gnoemes.shikimori.ui.search

import android.util.Log
import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.search.SearchInteractor
import com.gnoemes.shikimori.domain.search.filter.FilterInteractor
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.common.domain.FilterItem
import com.gnoemes.shikimori.entity.common.domain.SearchConstants
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.search.presentation.FilterCategory
import com.gnoemes.shikimori.entity.search.presentation.SearchItem
import com.gnoemes.shikimori.entity.search.presentation.SearchNavigationData
import com.gnoemes.shikimori.entity.search.presentation.SearchPayload
import com.gnoemes.shikimori.presentation.presenter.common.paginator.PageOffsetPaginator
import com.gnoemes.shikimori.ui.common.NavigationEvent
import com.gnoemes.shikimori.ui.common.contentEvent
import com.gnoemes.shikimori.ui.common.toListFailure
import com.gnoemes.shikimori.presentation.presenter.common.paginator.ViewController
import io.reactivex.Single
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.disposables.Disposable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

class SearchStateHolder @Inject constructor(
        private val searchInteractor: SearchInteractor,
        private val filterInteractor: FilterInteractor,
        private val converter: SearchViewModelConverter,
        private val analyticInteractor: AnalyticInteractor,
        private val settingsSource: SettingsSource
) : ViewController<SearchItem> {

    var type: Type = Type.ANIME
        private set

    var filters = HashMap<String, MutableList<FilterItem>>()
        private set

    private var payload: SearchPayload? = null
    private var paginator: PageOffsetPaginator<SearchItem>? = null
    private val _events = Channel<NavigationEvent>(Channel.UNLIMITED)
    val events: Channel<NavigationEvent> = _events
    private val disposables = CompositeDisposable()

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state

    fun init(data: SearchNavigationData?) {
        if (data != null) {
            payload = data.payload
            type = data.type
        } else if (settingsSource.listsType == Type.MANGA) {
            type = Type.MANGA
        }
        val initialType = type
        setState {
            copy(
                    type = initialType,
                    backVisible = payload != null,
                    filterButtonVisible = isPagination()
            )
        }
        payload?.let { onPayloadSearch(it) }
        loadData()
    }

    fun destroy() {
        destroyPaginator()
        disposables.clear()
    }

    internal fun openContent(type: Type, id: Long) {
        contentEvent(type, id)?.let { (analytic, event) ->
            analyticInteractor.logEvent(analytic)
            _events.tryEmit(event)
        }
    }

    internal fun setState(reducer: SearchUiState.() -> SearchUiState) {
        _state.update { it.reducer() }
    }

    fun onEvent(event: SearchEvent) {
        when (event) {
            is SearchEvent.TypeChanged -> onTypeChanged(event.position)
            is SearchEvent.QuerySubmitted -> onQuerySearch(event.query)
            SearchEvent.InputToggled -> onInputToggled()
            SearchEvent.InputExpanded -> onInputExpanded()
            SearchEvent.LoadMore -> loadNextPage()
            SearchEvent.Refresh -> onRefresh()
            is SearchEvent.ContentClicked -> openContent(event.item.type, event.item.id)
            SearchEvent.BackClicked -> _events.tryEmit(NavigationEvent.PopBack)
            SearchEvent.FilterClicked -> onFilterClicked()
            SearchEvent.FilterDialogClosed -> closeFilterDialog()
            is SearchEvent.FilterChipClicked -> onFilterChipClicked(event.key, event.item)
            is SearchEvent.FilterChipInverted -> onFilterChipInverted(event.key, event.item)
            is SearchEvent.CategoryAction -> onCategoryAction(event.key, event.action)
            is SearchEvent.NestedOpened -> onNestedOpened(event.nested)
            SearchEvent.NestedClosed -> setState { copy(nestedOpen = null) }
            is SearchEvent.CustomSeasonAdded -> onCustomSeasonAdded(event.value)
            is SearchEvent.CustomSeasonRemoved -> onCustomSeasonRemoved(event.value)
            SearchEvent.SortClicked -> setState { copy(sortDialogOpen = true) }
            is SearchEvent.SortSelected -> onSortSelected(event.item)
            SearchEvent.SortDialogClosed -> setState { copy(sortDialogOpen = false) }
            SearchEvent.FilterReset -> onFilterReset()
            SearchEvent.FilterApplied -> onFilterApplied()
        }
    }

    private fun isPagination(): Boolean =
            type == Type.ANIME || type == Type.MANGA || type == Type.RANOBE

    private fun loadData() {
        if (isPagination()) loadWithPaginator() else loadSimple()
    }

    private fun loadWithPaginator() {
        if (paginator == null) paginator = PageOffsetPaginator(getPaginatorRequestFactory(), this)
        paginator?.refresh()
    }

    private fun loadSimple() {
        if (filters.isEmpty()) {
            setState { copy(simpleEmpty = true, emptyVisible = true, contentVisible = false, allLoading = false, refreshing = false, items = emptyList()) }
        } else {
            setState { copy(allLoading = true, emptyVisible = false, simpleEmpty = false, networkError = false, errorMessage = null) }
            getSimpleRequestFactory()
                    .subscribe({ showData(true, it) }, this::processErrors)
                    .addToDisposables()
        }
    }

    private fun getPaginatorRequestFactory(): (Int) -> Single<List<SearchItem>> = when (type) {
        Type.ANIME -> { page -> searchInteractor.loadAnimeListWithFilters(filters, page).map { converter.apply(it) } }
        Type.MANGA -> { page -> searchInteractor.loadMangaListWithFilters(filters, page).map { converter.apply(it) } }
        else -> { page -> searchInteractor.loadRanobeListWithFilters(filters, page).map { converter.apply(it) } }
    }

    private fun getSimpleRequestFactory(): Single<List<SearchItem>> = when (type) {
        Type.CHARACTER -> searchInteractor.loadCharacterListWithFilters(filters).map { converter.apply(it) }
        else -> searchInteractor.loadPersonListWithFilters(filters).map { converter.apply(it) }
    }

    private fun destroyPaginator() {
        paginator?.release()
        paginator = null
    }

    private fun onRefresh() {
        setState { copy(hasMore = true) }
        if (paginator != null) paginator?.refresh() else loadData()
    }

    private fun loadNextPage() {
        paginator?.loadNewPage()
    }

    private fun onTypeChanged(position: Int) {
        val newType = typeOf(position)
        type = newType
        destroyPaginator()
        filters.clear()
        setState {
            copy(
                    type = newType,
                    items = emptyList(),
                    hasAppliedFilters = false,
                    simpleEmpty = false,
                    emptyVisible = false,
                    networkError = false,
                    errorMessage = null,
                    hasMore = true,
                    filterButtonVisible = isPagination()
            )
        }
        loadData()
    }

    private fun typeOf(position: Int): Type = when (position) {
        0 -> Type.ANIME
        1 -> Type.MANGA
        2 -> Type.RANOBE
        3 -> Type.CHARACTER
        4 -> Type.PERSON
        else -> Type.ANIME
    }

    private fun onQuerySearch(query: String) {
        setState { copy(inputOpen = false) }
        putFilter(FilterItem(SearchConstants.SEARCH, query, null))
        onRefresh()
    }

    private fun putFilter(item: FilterItem) {
        filters[item.action] = mutableListOf(item)
    }

    private fun onInputToggled() {
        val opening = !_state.value.inputOpen
        if (opening) analyticInteractor.logEvent(AnalyticEvent.SEARCH_SEARCH_OPENED)
        setState { copy(inputOpen = opening) }
    }

    private fun onInputExpanded() {
        if (!_state.value.inputOpen) analyticInteractor.logEvent(AnalyticEvent.SEARCH_SEARCH_OPENED)
        setState { copy(inputOpen = true) }
    }

    private fun onPayloadSearch(payload: SearchPayload) {
        payload.genre?.let { genre ->
            val id = if (type == Type.ANIME) genre.animeId else genre.mangaId
            putFilter(FilterItem(SearchConstants.GENRE, id, genre.russianName))
        } ?: payload.studioId?.let { studioId ->
            putFilter(FilterItem(SearchConstants.STUDIO, studioId.toString(), null))
        }
    }

    private fun onFilterClicked() {
        analyticInteractor.logEvent(AnalyticEvent.SEARCH_FILTER_OPENED)
        setState { copy(filterDialogOpen = true, dialogFilters = copyFilters(filters)) }
        loadFilterData()
    }

    private fun closeFilterDialog() {
        setState { copy(filterDialogOpen = false, nestedOpen = null, sortDialogOpen = false) }
    }

    private fun loadFilterData() {
        Single.zip(getFilterCategories(), getFilterSorts()) { categories, sorts -> categories to sorts }
                .subscribe({ (categories, sorts) -> applyFilterData(categories, sorts) }, this::processErrors)
                .addToDisposables()
    }

    private fun applyFilterData(categories: List<FilterCategory>, sorts: List<FilterItem>) {
        val current = _state.value.dialogFilters
        val selected = sorts.firstOrNull { sort -> current[SearchConstants.ORDER]?.firstOrNull()?.value == sort.value }
                ?: sorts.firstOrNull()
        setState {
            copy(
                    dialogCategories = categories,
                    dialogSorts = sorts,
                    dialogSelectedSort = selected,
                    dialogFilters = if (selected != null) current + (SearchConstants.ORDER to listOf(selected)) else current,
                    filterResetEnabled = current.isNotEmpty() || selected != null
            )
        }
    }

    private fun getFilterCategories(): Single<List<FilterCategory>> = when (type) {
        Type.MANGA -> filterInteractor.getMangaFilters()
        Type.RANOBE -> filterInteractor.getRanobeFilters()
        else -> filterInteractor.getAnimeFilters()
    }

    private fun getFilterSorts(): Single<List<FilterItem>> = when (type) {
        Type.MANGA -> filterInteractor.getMangaSortFilters()
        else -> filterInteractor.getAnimeSortFilters()
    }

    private fun onFilterChipClicked(key: String, item: FilterItem) {
        mutateDialogFilters { current ->
            val list = current[key].orEmpty().toMutableList()
            val existing = list.indexOfFirst { it.value == item.value }
            if (existing >= 0) list.removeAt(existing) else list.add(item)
            if (list.isEmpty()) current - key else current + (key to list)
        }
    }

    private fun onFilterChipInverted(key: String, item: FilterItem) {
        mutateDialogFilters { current ->
            val value = item.value ?: return@mutateDialogFilters current
            val list = current[key].orEmpty().toMutableList()
            val existing = list.firstOrNull { it.value == value }
            list.removeAll { it.value == value }
            val inverted = item.copy(value = "!$value")
            if (existing == null || existing.value?.startsWith("!") != true) list.add(inverted)
            if (list.isEmpty()) current - key else current + (key to list)
        }
    }

    private fun onCategoryAction(key: String, action: FilterCategoryAction) {
        val items = _state.value.dialogCategories.firstOrNull { it.filterType.value == key }?.filters.orEmpty()
        mutateDialogFilters { current ->
            when (action) {
                FilterCategoryAction.CLEAR -> current - key
                FilterCategoryAction.SELECT_ALL -> {
                    val selected = items.map { FilterItem(key, it.value, it.localizedText) }
                    if (selected.isEmpty()) current - key else current + (key to selected)
                }

                FilterCategoryAction.INVERT -> {
                    val applied = current[key].orEmpty()
                    val result = items.mapNotNull { item ->
                        val value = item.value ?: return@mapNotNull null
                        val appliedItem = applied.firstOrNull { it.value == value || it.value == "!$value" }
                        if (appliedItem == null) FilterItem(key, "!$value", item.localizedText)
                        else if (appliedItem.value?.startsWith("!") == true) null
                        else FilterItem(key, "!$value", item.localizedText)
                    }
                    if (result.isEmpty()) current - key else current + (key to result)
                }
            }
        }
    }

    private fun onNestedOpened(nested: NestedFilter) {
        val event = if (nested == NestedFilter.GENRES) AnalyticEvent.FILTER_GENRES_OPENED else AnalyticEvent.FILTER_SEASONS_OPENED
        analyticInteractor.logEvent(event)
        setState { copy(nestedOpen = nested) }
    }

    private fun onCustomSeasonAdded(value: String) {
        mutateDialogFilters { current ->
            val list = current[SearchConstants.SEASON].orEmpty().toMutableList()
            list.add(FilterItem(SearchConstants.SEASON, value, ""))
            current + (SearchConstants.SEASON to list)
        }
    }

    private fun onCustomSeasonRemoved(value: String) {
        mutateDialogFilters { current ->
            val list = current[SearchConstants.SEASON].orEmpty().toMutableList()
            list.removeAll { it.value == value }
            if (list.isEmpty()) current - SearchConstants.SEASON else current + (SearchConstants.SEASON to list)
        }
    }

    private fun onSortSelected(item: FilterItem) {
        setState { copy(sortDialogOpen = false, dialogSelectedSort = item) }
        mutateDialogFilters { current -> current + (SearchConstants.ORDER to listOf(item)) }
    }

    private fun onFilterReset() {
        val first = _state.value.dialogSorts.firstOrNull()
        setState {
            copy(
                    dialogFilters = if (first != null) mapOf(SearchConstants.ORDER to listOf(first)) else emptyMap(),
                    dialogSelectedSort = first,
                    filterResetEnabled = false
            )
        }
    }

    private fun onFilterApplied() {
        filters = HashMap(_state.value.dialogFilters.mapValues { it.value.toMutableList() })
        setState { copy(filterDialogOpen = false, nestedOpen = null, sortDialogOpen = false, hasAppliedFilters = filters.isNotEmpty()) }
        onRefresh()
    }

    private fun mutateDialogFilters(transform: (Map<String, List<FilterItem>>) -> Map<String, List<FilterItem>>) {
        setState {
            val updated = transform(dialogFilters)
            copy(dialogFilters = updated, filterResetEnabled = updated.isNotEmpty())
        }
    }

    private fun copyFilters(source: Map<String, List<FilterItem>>): Map<String, List<FilterItem>> =
            source.mapValues { it.value.toMutableList() }

    internal fun processErrors(throwable: Throwable) {
        val failure = throwable.toListFailure()
        if (!failure.showNetworkView) Log.e("Error", "Error processing request", throwable)
        setState {
            copy(
                    networkError = failure.showNetworkView,
                    allLoading = false,
                    refreshing = false,
                    errorMessage = failure.message,
            )
        }
    }

    override fun showEmptyError(show: Boolean, throwable: Throwable?) {
        setState { copy(allLoading = false) }
        if (show) processErrors(throwable!!)
        else setState { copy(networkError = false) }
    }

    override fun showEmptyView(show: Boolean) {
        setState { copy(allLoading = false, emptyVisible = show, contentVisible = !show) }
    }

    override fun showData(show: Boolean, data: List<SearchItem>) {
        setState { copy(allLoading = false, items = data) }
        if (show) setState { copy(emptyVisible = false, simpleEmpty = false, contentVisible = true, networkError = false, errorMessage = null) }
        else setState { copy(contentVisible = false) }
    }

    override fun showRefreshProgress(show: Boolean) {
        setState { copy(refreshing = show) }
    }

    override fun showEmptyProgress(show: Boolean) {
        setState { copy(refreshing = show) }
    }

    override fun showPageProgress(show: Boolean) {
        setState { copy(pageLoading = show) }
    }

    override fun showError(throwable: Throwable) {
        processErrors(throwable)
    }

    override fun onAllData() {
        setState { copy(hasMore = false) }
    }

    internal fun Disposable.addToDisposables() {
        disposables.add(this)
    }
}