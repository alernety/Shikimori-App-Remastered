package com.gnoemes.shikimori.ui.rates

import android.util.Log
import com.gnoemes.shikimori.data.local.preference.RateSortSource
import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.app.CancelableTaskInteractor
import com.gnoemes.shikimori.domain.rates.PinnedRateInteractor
import com.gnoemes.shikimori.domain.rates.RateChangesInteractor
import com.gnoemes.shikimori.domain.rates.RatesInteractor
import com.gnoemes.shikimori.domain.series.SeriesInteractor
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.app.domain.exceptions.BaseException
import com.gnoemes.shikimori.entity.app.domain.exceptions.ContentException
import com.gnoemes.shikimori.entity.auth.AuthType
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.common.presentation.RateSort
import com.gnoemes.shikimori.entity.rates.domain.Rate
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.presentation.RateCategory
import com.gnoemes.shikimori.entity.rates.presentation.RateNavigationData
import com.gnoemes.shikimori.entity.series.presentation.SeriesNavigationData
import com.gnoemes.shikimori.presentation.presenter.common.paginator.PageOffsetPaginator
import com.gnoemes.shikimori.presentation.presenter.common.paginator.ViewController
import com.gnoemes.shikimori.presentation.presenter.common.provider.CommonResourceProvider
import com.gnoemes.shikimori.ui.common.ActivityRequest
import com.gnoemes.shikimori.ui.common.NavigationEvent
import com.gnoemes.shikimori.ui.common.contentEvent
import com.gnoemes.shikimori.ui.common.toListFailure
import com.gnoemes.shikimori.presentation.presenter.common.provider.SortResourceProvider
import com.gnoemes.shikimori.ui.rates.converter.RateCountConverter
import com.gnoemes.shikimori.ui.rates.converter.RateViewModelConverter
import com.gnoemes.shikimori.ui.rates.provider.RateResourceProvider
import com.gnoemes.shikimori.utils.applyErrorHandlerAndSchedulers
import io.reactivex.Observable
import io.reactivex.Single
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.disposables.Disposable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class RatesStateHolder @Inject constructor(
        private val userInteractor: UserInteractor,
        internal val ratesInteractor: RatesInteractor,
        internal val seriesInteractor: SeriesInteractor,
        private val sortResourceProvider: SortResourceProvider,
        internal val changesInteractor: RateChangesInteractor,
        internal val taskInteractor: CancelableTaskInteractor,
        internal val pinInteractor: PinnedRateInteractor,
        internal val resourceProvider: CommonResourceProvider,
        internal val settingsSource: SettingsSource,
        internal val sortSource: RateSortSource,
        private val rateCountConverter: RateCountConverter,
        internal val rateResourceProvider: RateResourceProvider,
        internal val converter: RateViewModelConverter,
        private val analyticInteractor: AnalyticInteractor
) : ViewController<Rate> {

    var type: Type = Type.ANIME
        private set

    var userId: Long = Constants.NO_ID
        private set

    var rateStatus: RateStatus? = null
        private set

    private var priorityStatus: RateStatus? = null

    private val isAnime: Boolean
        get() = type == Type.ANIME

    private val isUserExist: Boolean
        get() = userId != Constants.NO_ID

    internal var isDescendingSort: Boolean = false
    internal var items = mutableListOf<Rate>()
    internal var sort: RateSort = RateSort.Id
    internal var query: String? = null
    internal var pendingScrollReset = false
    internal var pinnedRates: Int = 0
    internal var localRemovedItems = mutableListOf<Long>()
    private var rateCategories: List<RateCategory> = emptyList()
    private var paginator: PageOffsetPaginator<Rate>? = null

    private val _events = Channel<NavigationEvent>(Channel.UNLIMITED)
    val events: Channel<NavigationEvent> = _events
    private val disposables = CompositeDisposable()

    private val _state = MutableStateFlow(
        RatesUiState(
            leftSwipeAction = settingsSource.rateSwipeToLeftAction,
            rightSwipeAction = settingsSource.rateSwipeToRightAction
        )
    )
    val state: StateFlow<RatesUiState> = _state

    fun init(data: RateNavigationData?) {
        if (data != null) {
            userId = data.userId
            type = data.type
            priorityStatus = data.status
        } else {
            type = settingsSource.listsType
        }
        sort = sortSource.getSort(type)
        isDescendingSort = sortSource.getOrder(type)
        updateSorts()
        val initialType = type
        setState { copy(type = initialType, sort = sort, descending = isDescendingSort) }
        loadMyUser()
    }

    fun destroy() {
        destroyPaginator()
        disposables.clear()
    }

    internal fun openContent(type: Type, id: Long) {
        contentEvent(type, id)?.let { (analytic, event) ->
            analyticInteractor.logEvent(analytic)
            _events.trySend(event)
        }
    }

    internal fun openSeries(data: SeriesNavigationData) {
        analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_ANIME_TRANSLATIONS_FROM_RATES)
        _events.trySend(NavigationEvent.Series(data))
    }

    internal fun openAuth(authType: AuthType) {
        analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_AUTHORIZATION)
        _events.trySend(NavigationEvent.OpenActivity(ActivityRequest.Authorization(authType)))
    }

    internal fun logEvent(event: AnalyticEvent) {
        analyticInteractor.logEvent(event)
    }

    fun onViewReattached() {
        loadUserOrCategories()
        if (rateStatus != null) onRefresh()
    }

    fun initData() {
        sort = sortSource.getSort(type)
        isDescendingSort = sortSource.getOrder(type)
        updateSorts()
        val currentType = type
        setState {
            copy(
                type = currentType,
                sort = sort,
                descending = isDescendingSort,
                categories = emptyList(),
                rates = emptyList(),
                emptySearch = false
            )
        }
        loadUserOrCategories()
    }

    private fun updateSorts() {
        val sorts = if (isAnime) sortResourceProvider.getAnimeRateSorts() else sortResourceProvider.getMangaRateSorts()
        setState { copy(sorts = sorts) }
    }

    internal fun setState(reducer: RatesUiState.() -> RatesUiState) {
        _state.update { it.reducer() }
    }

    internal fun Disposable.addToDisposables() {
        disposables.add(this)
    }

    internal fun loadUserOrCategories() {
        if (isUserExist) loadRateCategories()
        else loadMyUser()
    }

    private fun loadRateCategories() {
        userInteractor.getDetails(userId)
                .map {
                    if (isAnime) rateCountConverter.countAnimeRates(it)
                    else rateCountConverter.countMangaRates(it)
                }
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(this::setRateData, this::processErrors)
                .addToDisposables()
    }

    private fun loadMyUser() {
        userInteractor.getMyUserId()
                .doOnSuccess { if (!isUserExist) userId = it }
                .doOnSuccess { loadRateCategories() }
                .subscribe({ }, this::processUserErrors)
                .addToDisposables()
    }

    private fun setRateData(items: List<RateCategory>) {
        rateCategories = items
        setState { copy(categories = items, needAuth = false, emptyRates = items.isEmpty(), networkError = false, contentVisible = items.isNotEmpty()) }
        if (items.isNotEmpty()) {
            if (rateStatus == null) onChangeStatus(priorityStatus ?: items.first().status)
            priorityStatus = null
        }
    }

    private fun processUserErrors(throwable: Throwable) {
        when ((throwable as? BaseException)?.tag) {
            ContentException.TAG -> setState { copy(needAuth = true, contentVisible = false) }
        }
    }

    internal fun processErrors(throwable: Throwable) {
        val failure = throwable.toListFailure()
        if (!failure.showNetworkView) Log.e("Error", "Error processing request", throwable)
        setState {
            copy(
                    networkError = failure.showNetworkView,
                    contentVisible = !failure.showNetworkView,
                    refreshing = refreshing && failure.showNetworkView,
                    errorMessage = failure.message,
            )
        }
    }

    private fun onChangeType() {
        if (isUserExist) {
            destroyPaginator()
            rateStatus = null
            val newType = if (type == Type.ANIME) Type.MANGA else Type.ANIME
            type = newType
            settingsSource.listsType = newType
            localRemovedItems.clear()
            updateSorts()
            setState { copy(type = newType) }
            loadRateCategories()
        }
    }

    private fun onChangeStatus(rateStatus: RateStatus) {
        if (isUserExist) {
            this.rateStatus = rateStatus
            setState { copy(status = rateStatus, scrollToTopTick = scrollToTopTick + 1) }
            localRemovedItems.clear()
            loadData()
        }
    }

    private fun loadData() {
        setState { copy(allLoading = true) }
        if (sort.toUserRateOrderInputType(isDescendingSort) != null) {
            if (paginator == null) {
                paginator = PageOffsetPaginator(getPaginatorRequestFactory(), this)
            }
            paginator?.refresh()
        } else {
            loadAllRates()
        }
    }

    private fun destroyPaginator() {
        paginator?.release()
        paginator = null
    }

    fun onRefresh() {
        loadData()
    }

    fun loadNextPage() {
        paginator?.loadNewPage()
    }

    private fun loadAllRates() {
        val totalCount = rateCategories.find { it.status == rateStatus }?.count ?: run {
            showEmptyView(true)
            return
        }
        if (totalCount == 0) {
            showEmptyView(true)
            return
        }

        val totalPages = (totalCount + 49) / 50
        if (totalPages <= 1) {
            if (paginator == null) {
                paginator = PageOffsetPaginator(getPaginatorRequestFactory(), this)
            }
            paginator?.refresh()
            return
        }

        Observable.range(1, totalPages)
                .concatMapSingle { page ->
                    val request = if (isAnime) ratesInteractor.getAnimeRates(userId, page, 50, rateStatus!!)
                    else ratesInteractor.getMangaRates(userId, page, 50, rateStatus!!)
                    request.delay(700, TimeUnit.MILLISECONDS)
                }
                .toList()
                .map { arrays ->
                    @Suppress("UNCHECKED_CAST")
                    arrays.flatMap { it as List<Rate> }
                }
                .doAfterTerminate { setState { copy(allLoading = false) } }
                .applyErrorHandlerAndSchedulers()
                .subscribe({ allRates ->
                    items = allRates.toMutableList()
                    showData(true, allRates)
                }, { error ->
                    processErrors(error)
                })
                .addToDisposables()
    }

    private fun getPaginatorRequestFactory(): (Int) -> Single<List<Rate>> {
        val orderInput = sort.toUserRateOrderInputType(isDescendingSort)
        return if (rateStatus == null) { page: Int -> Single.error(IllegalStateException()) }
        else if (isAnime) { page: Int -> ratesInteractor.getAnimeRates(userId, page, 50, rateStatus!!, orderInput) }
        else { page: Int -> ratesInteractor.getMangaRates(userId, page, 50, rateStatus!!, orderInput) }
    }

    override fun showEmptyError(show: Boolean, throwable: Throwable?) {
        setState { copy(allLoading = false) }
        if (show) processErrors(throwable!!)
        else setState { copy(networkError = false, emptyRates = false) }
    }

    override fun showData(show: Boolean, data: List<Rate>) {
        setState { copy(allLoading = false) }
        items = data.toMutableList()
        if (show) onSortChanged(sort, isDescendingSort)
        else setState { copy(contentVisible = false) }
    }

    override fun showEmptyView(show: Boolean) {
        setState { copy(allLoading = false) }
        if (show) {
            rateStatus = null
            loadUserOrCategories()
        }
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

    fun onEvent(event: RatesEvent) {
        when (event) {
            RatesEvent.TypeSwitched -> onChangeType()
            is RatesEvent.StatusSelected -> onChangeStatus(event.status)
            is RatesEvent.QueryChanged -> onQueryChanged(event.query)
            is RatesEvent.SortSelected -> {
                setState { copy(sortDialogOpen = false) }
                // Re-picking the active sort flips the direction instead of being a no-op
                if (event.sort == sort) onSortChanged(sort, !isDescendingSort, true)
                else onSortChanged(event.sort, isDescendingSort, true)
            }
            RatesEvent.OrderToggled -> onSortChanged(sort, !isDescendingSort, true)
            is RatesEvent.ContentClicked -> openContent(event.rate.type, event.rate.contentId)
            is RatesEvent.WatchOnline -> onWatchOnline(event.rate.id)
            is RatesEvent.EditRate -> onEditRate(event.rate)
            is RatesEvent.PinRate -> onPinRate(event.rate)
            is RatesEvent.SwipeAction -> onRateSwipeAction(event.rate, event.action)
            is RatesEvent.Swiped -> onRateSwiped(event.rate, event.toLeft)
            RatesEvent.Retry -> initData()
            RatesEvent.SignIn -> openAuth(AuthType.SIGN_IN)
            RatesEvent.SignUp -> openAuth(AuthType.SIGN_UP)
            RatesEvent.OpenRandom -> onOpenRandom()
            RatesEvent.Refresh -> onRefresh()
            RatesEvent.LoadMore -> loadNextPage()
            is RatesEvent.MessageCancelled -> onTaskCanceled(event.taskId, event.rateId)
            RatesEvent.MessageDismissed -> setState { copy(errorMessage = null, taskId = null, rateId = null, pinLimitMessage = false) }
            is RatesEvent.StatusDialogResult -> onChangeRateStatus(event.id, event.newStatus)
            RatesEvent.StatusDialogClosed -> setState { copy(statusDialogRequest = null) }
            RatesEvent.EditDialogClosed -> setState { copy(editRateRequest = null) }
            RatesEvent.SortDialogToggled -> setState { copy(sortDialogOpen = !sortDialogOpen) }
            RatesEvent.DrawerToggled -> setState { copy(drawerOpen = !drawerOpen) }
        }
    }
}