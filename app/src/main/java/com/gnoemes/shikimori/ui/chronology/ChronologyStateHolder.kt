package com.gnoemes.shikimori.ui.chronology

import android.util.Log
import com.gnoemes.shikimori.BuildConfig
import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.chronology.ChronologyInteractor
import com.gnoemes.shikimori.domain.rates.RatesInteractor
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.app.domain.exceptions.BaseException
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.app.domain.exceptions.ServiceCodeException
import com.gnoemes.shikimori.entity.chronology.ChronologyNavigationData
import com.gnoemes.shikimori.entity.chronology.ChronologyType
import com.gnoemes.shikimori.entity.chronology.ChronologyViewModel
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.ui.chronology.converter.ChronologyViewModelConverter
import com.gnoemes.shikimori.ui.common.ActivityRequest
import com.gnoemes.shikimori.ui.common.NavigationEvent
import com.gnoemes.shikimori.ui.common.contentEvent
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.disposables.Disposable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

class ChronologyStateHolder @Inject constructor(
        private val interactor: ChronologyInteractor,
        private val ratesInteractor: RatesInteractor,
        private val userInteractor: UserInteractor,
        private val converter: ChronologyViewModelConverter,
        private val settings: SettingsSource,
        private val analyticInteractor: AnalyticInteractor
) {

    private lateinit var data: ChronologyNavigationData
    private var userId: Long? = null
    private var selectedItem: ChronologyViewModel? = null
    private var chronologyType: ChronologyType = ChronologyType.MAIN

    private val _events = Channel<NavigationEvent>(Channel.UNLIMITED)
    val events: Channel<NavigationEvent> = _events
    private val disposables = CompositeDisposable()

    private val _state = MutableStateFlow(ChronologyUiState())
    val state: StateFlow<ChronologyUiState> = _state

    fun init(data: ChronologyNavigationData) {
        this.data = data
        chronologyType = settings.chronologyType
        loadMyUser()
    }

    internal fun openContent(type: Type, id: Long) {
        contentEvent(type, id)?.let { (analytic, event) ->
            analyticInteractor.logEvent(analytic)
            _events.tryEmit(event)
        }
    }

    fun destroy() {
        disposables.clear()
    }

    internal fun setState(reducer: ChronologyUiState.() -> ChronologyUiState) {
        _state.update { it.reducer() }
    }

    internal fun Disposable.addToDisposables() {
        disposables.add(this)
    }

    private fun loadMyUser() {
        userInteractor.getMyUserId()
                .subscribe({ id ->
                    userId = id
                    loadData()
                }, {
                    processUserErrors(it)
                    loadData()
                })
                .addToDisposables()
    }

    private fun processUserErrors(throwable: Throwable) {
        throwable.printStackTrace()
    }

    private fun loadData() {
        setState { copy(refreshing = true, empty = false, networkError = false) }
        when (data.type) {
            Type.ANIME -> interactor.getAnimes(data.id, data.franchise, chronologyType)
            Type.MANGA -> interactor.getMangas(data.id, data.franchise, chronologyType)
            Type.RANOBE -> interactor.getRanobes(data.id, data.franchise, chronologyType)
            else -> throw IllegalArgumentException("${data.type} is not supporting")
        }.map { converter.apply(it, userId == null) }
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(this::setData, this::processErrors)
                .addToDisposables()
    }

    private fun setData(newItems: List<ChronologyViewModel>) {
        val scrollPos = if (state.value.items.isEmpty()) newItems.indexOfFirst { it.id == data.id } else 0
        setState {
            copy(
                    items = newItems,
                    empty = newItems.isEmpty(),
                    networkError = false,
                    refreshing = false,
                    scrollToPos = if (newItems.isEmpty() || scrollPos < 0) null else scrollPos
            )
        }
    }

    private fun processErrors(throwable: Throwable) {
        when ((throwable as? BaseException)?.tag) {
            NetworkException.TAG -> setState { copy(networkError = true, refreshing = false) }
            ServiceCodeException.TAG -> setState { copy(networkError = true, refreshing = false) }
            else -> {
                Log.e("Error", "Error processing request", throwable)
                setState { copy(refreshing = false) }
            }
        }
    }

    private fun onShowStatusDialog(id: Long) {
        val item = state.value.items.find { it.id == id }
        if (item != null) {
            selectedItem = item
            setState {
                copy(
                        statusDialogRequest = ChronologyUiState.StatusDialogRequest(
                                item.rateId, item.title, item.status, item.type == Type.ANIME
                        )
                )
            }
        }
    }

    private fun onChangeRateStatus(id: Long, newStatus: RateStatus) {
        val item = selectedItem
        if (item != null) when (id) {
            Constants.NO_ID -> createRate(item, newStatus)
            else -> changeRate(id, newStatus)
        }
    }

    private fun changeRate(id: Long, newStatus: RateStatus) {
        ratesInteractor.changeRateStatus(id, newStatus)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe({ onRefresh() }, this::processErrors)
                .addToDisposables()
        analyticInteractor.logEvent(AnalyticEvent.RATE_DROP_MENU)
    }

    private fun createRate(item: ChronologyViewModel, newStatus: RateStatus) {
        if (userId != Constants.NO_ID) {
            ratesInteractor.createRateWithResult(item.id, item.type, newStatus)
                    .ignoreElement()
                    .observeOn(AndroidSchedulers.mainThread())
                    .subscribe({ onRefresh() }, this::processErrors)
                    .addToDisposables()
        }
    }

    private fun onRefresh() {
        loadData()
    }

    private fun getUrl(): String? {
        val path = when (data.type) {
            Type.ANIME -> "animes"
            Type.MANGA -> "mangas"
            Type.RANOBE -> "ranobes"
            else -> return null
        } + "/${data.id}/franchise"
        return BuildConfig.ShikimoriBaseUrl + path
    }

    fun onEvent(event: ChronologyEvent) {
        when (event) {
            is ChronologyEvent.ContentClicked -> openContent(event.item.type, event.item.id)
            is ChronologyEvent.StatusRequested -> onShowStatusDialog(event.id)
            is ChronologyEvent.StatusChanged -> onChangeRateStatus(event.id, event.newStatus)
            ChronologyEvent.StatusDialogClosed -> setState { copy(statusDialogRequest = null) }
            ChronologyEvent.WebClicked -> getUrl()?.let {
                analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_WEB)
                _events.tryEmit(NavigationEvent.OpenActivity(ActivityRequest.Web(it)))
            }
            ChronologyEvent.ShareClicked -> _events.tryEmit(NavigationEvent.OpenActivity(ActivityRequest.Share(getUrl())))
            ChronologyEvent.Refresh -> onRefresh()
        }
    }
}