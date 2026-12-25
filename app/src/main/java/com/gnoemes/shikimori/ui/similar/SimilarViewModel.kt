package com.gnoemes.shikimori.ui.similar

import android.util.Log
import androidx.lifecycle.ViewModel
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.rates.RatesInteractor
import com.gnoemes.shikimori.domain.similar.SimilarInteractor
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.app.domain.exceptions.BaseException
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.app.domain.exceptions.ServiceCodeException
import com.gnoemes.shikimori.entity.common.domain.CommonNavigationData
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.manga.presentation.MangaNavigationData
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.presentation.presenter.common.provider.CommonResourceProvider
import com.gnoemes.shikimori.presentation.presenter.similar.converter.SimilarViewModelConverter
import com.gnoemes.shikimori.utils.rx.GraphQLFallbackNotifier
import dagger.hilt.android.lifecycle.HiltViewModel
import io.reactivex.Single
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import ru.terrakok.cicerone.Router
import javax.inject.Inject
import com.gnoemes.shikimori.entity.similar.presentation.SimilarViewModel as SimilarItem

@HiltViewModel
class SimilarViewModel @Inject constructor(
        private val interactor: SimilarInteractor,
        private val ratesInteractor: RatesInteractor,
        private val userInteractor: UserInteractor,
        private val converter: SimilarViewModelConverter,
        private val resourceProvider: CommonResourceProvider,
        private val analyticInteractor: AnalyticInteractor,
        private val graphQLFallbackNotifier: GraphQLFallbackNotifier
) : ViewModel() {

    private val _state = MutableStateFlow(SimilarUiState())
    val state: StateFlow<SimilarUiState> = _state

    private val _events = Channel<SimilarEvent>(Channel.UNLIMITED)
    val events: Flow<SimilarEvent> = _events.receiveAsFlow()

    var localRouter: Router? = null

    private lateinit var navigationData: CommonNavigationData
    private var userId: Long? = null
    private var selectedItem: SimilarItem? = null
    private var started = false
    private val compositeDisposable = CompositeDisposable()

    fun start(data: CommonNavigationData) {
        if (started) return
        started = true
        navigationData = data
        loadData()
        loadUser()
        graphQLFallbackNotifier.observe()
                .subscribe { throwable -> emitEvent(SimilarEvent.SystemMessage(throwable.localizedMessage ?: "Something went wrong")) }
                .addTo(compositeDisposable)
    }

    fun onBack() {
        localRouter?.exit()
    }

    fun onRefresh() {
        loadData()
    }

    fun onContentClicked(type: Type, id: Long) {
        when (type) {
            Type.ANIME -> {
                localRouter?.navigateTo(KeyScreen(Screens.ANIME_DETAILS, id))
                logEvent(AnalyticEvent.NAVIGATION_DETAILS_ANIME)
            }
            Type.MANGA -> {
                localRouter?.navigateTo(KeyScreen(Screens.MANGA_DETAILS, MangaNavigationData(id, Type.MANGA)))
                logEvent(AnalyticEvent.NAVIGATION_DETAILS_MANGA)
            }
            Type.RANOBE -> {
                localRouter?.navigateTo(KeyScreen(Screens.MANGA_DETAILS, MangaNavigationData(id, Type.RANOBE)))
                logEvent(AnalyticEvent.NAVIGATION_DETAILS_RANOBE)
            }
            else -> Unit
        }
    }

    fun onShowStatusDialog(id: Long) {
        val item = _state.value.items.find { it.id == id }
        if (item != null) {
            selectedItem = item
            emitEvent(SimilarEvent.ShowStatusDialog(item.rateId, item.title, item.status, item.type == Type.ANIME))
        }
    }

    fun onChangeRateStatus(id: Long, newStatus: RateStatus) {
        if (selectedItem != null) when (id) {
            Constants.NO_ID -> createRate(selectedItem!!, newStatus)
            else -> changeRate(id, newStatus)
        }
    }

    private fun changeRate(id: Long, newStatus: RateStatus) {
        ratesInteractor.changeRateStatus(id, newStatus)
                .subscribe(this::onRefresh, this::processErrors)
                .addTo(compositeDisposable)
        logEvent(AnalyticEvent.RATE_DROP_MENU)
    }

    private fun createRate(item: SimilarItem, newStatus: RateStatus) {
        if (userId != Constants.NO_ID) {
            ratesInteractor.createRateWithResult(item.id, item.type, newStatus)
                    .ignoreElement()
                    .subscribe(this::onRefresh, this::processErrors)
                    .addTo(compositeDisposable)
        } else {
            emitEvent(SimilarEvent.SystemMessage(resourceProvider.needAuth))
        }
    }

    private fun loadData() {
        (when (navigationData.type) {
            Type.ANIME -> interactor.getAnimes(navigationData.id).map { converter.apply(it, userId == null) }
            Type.MANGA -> interactor.getMangas(navigationData.id).map { converter.apply(it, userId == null) }
            Type.RANOBE -> interactor.getRanobes(navigationData.id).map { converter.apply(it, userId == null) }
            else -> throw IllegalArgumentException("${navigationData.type} is not supporting")
        }).withLoading()
                .subscribe(this::setData, this::processErrors)
                .addTo(compositeDisposable)
    }

    private fun loadUser() = userInteractor.getMyUserId()
            .subscribe({ userId = it }, { it.printStackTrace() })
            .addTo(compositeDisposable)

    private fun setData(data: List<SimilarItem>) {
        _state.update { it.copy(items = data, empty = data.isEmpty()) }
    }

    private fun processErrors(throwable: Throwable) {
        when ((throwable as? BaseException)?.tag) {
            NetworkException.TAG -> {
                _state.update { it.copy(networkError = true) }
                emitEvent(SimilarEvent.SystemMessage(throwable.localizedMessage.orEmpty()))
            }
            ServiceCodeException.TAG -> {
                _state.update { it.copy(networkError = true) }
                emitEvent(SimilarEvent.SystemMessage("HTTP error ${(throwable as ServiceCodeException).serviceCode}"))
            }
            else -> {
                Log.e("Error", "Error processing request", throwable)
                _state.update { it.copy(loading = false) }
                emitEvent(SimilarEvent.SystemMessage("Something went wrong"))
            }
        }
    }

    private fun <T> Single<T>.withLoading(): Single<T> =
            observeOn(AndroidSchedulers.mainThread())
                    .doOnSubscribe { _state.update { it.copy(loading = true, networkError = false, empty = false) } }
                    .doOnSuccess { _state.update { it.copy(loading = false) } }
                    .doOnError { _state.update { it.copy(loading = false) } }

    private fun logEvent(event: AnalyticEvent) {
        analyticInteractor.logEvent(event)
    }

    private fun emitEvent(event: SimilarEvent) {
        _events.trySend(event)
    }

    override fun onCleared() {
        compositeDisposable.clear()
        super.onCleared()
    }

    private fun io.reactivex.disposables.Disposable.addTo(compositeDisposable: CompositeDisposable): io.reactivex.disposables.Disposable {
        compositeDisposable.add(this)
        return this
    }
}