package com.gnoemes.shikimori.ui.series

import android.util.Log
import androidx.lifecycle.ViewModel
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.rates.RatesInteractor
import com.gnoemes.shikimori.domain.series.SeriesInteractor
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.app.domain.exceptions.BaseException
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.app.domain.exceptions.ServiceCodeException
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.series.domain.EpisodeChanges
import com.gnoemes.shikimori.entity.series.presentation.EpisodeViewModel
import com.gnoemes.shikimori.entity.series.presentation.EpisodesNavigationData
import com.gnoemes.shikimori.entity.user.domain.UserStatus
import com.gnoemes.shikimori.presentation.presenter.common.provider.CommonResourceProvider
import com.gnoemes.shikimori.ui.series.converter.EpisodeViewModelConverter
import com.gnoemes.shikimori.utils.clearAndAddAll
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
import javax.inject.Inject

@HiltViewModel
class EpisodesViewModel @Inject constructor(
        private val interactor: SeriesInteractor,
        private val ratesInteractor: RatesInteractor,
        private val userInteractor: UserInteractor,
        private val converter: EpisodeViewModelConverter,
        private val resourceProvider: CommonResourceProvider,
        private val analyticInteractor: AnalyticInteractor,
        private val graphQLFallbackNotifier: GraphQLFallbackNotifier
) : ViewModel() {

    internal val _state = MutableStateFlow(EpisodesUiState())
    val state: StateFlow<EpisodesUiState> = _state

    private val _events = Channel<EpisodesEvent>(Channel.UNLIMITED)
    val events: Flow<EpisodesEvent> = _events.receiveAsFlow()

    internal lateinit var navigationData: EpisodesNavigationData
    private var rateId: Long = Constants.NO_ID
    internal val items = mutableListOf<EpisodeViewModel>()
    private var query: String? = null
    internal val compositeDisposable = CompositeDisposable()
    private var started = false

    fun init(data: EpisodesNavigationData) {
        if (started) return
        started = true

        navigationData = data
        rateId = data.rateId ?: rateId

        load()
        subscribeToChanges()

        graphQLFallbackNotifier.observe()
                .subscribe { throwable -> emitEvent(EpisodesEvent.SystemMessage(throwable.localizedMessage ?: "Something went wrong")) }
                .addTo(compositeDisposable)
    }

    fun onRefresh() {
        _state.update { it.copy(networkError = false) }
        load()
    }

    private fun load() {
        loadEpisodes()
                .observeOn(AndroidSchedulers.mainThread())
                .doOnSubscribe { _state.update { it.copy(networkError = false, empty = false, searchEmpty = false) } }
                .subscribe(this::setData, this::processErrors)
                .addTo(compositeDisposable)
    }

    private fun loadEpisodes(): Single<List<EpisodeViewModel>> =
            interactor.getEpisodes(navigationData.animeId, navigationData.name)
                    .map { converter.convert(it, navigationData.currentEpisode, userInteractor.getUserStatus()) }

    private fun setData(newItems: List<EpisodeViewModel>) {
        val first = items.isEmpty()
        items.clearAndAddAll(newItems)

        showData(items)

        if (first) scrollToPenultimate()
    }

    private fun showData(newItems: List<EpisodeViewModel>) {
        when {
            !query.isNullOrBlank() && newItems.isEmpty() -> _state.update { it.copy(items = emptyList(), searchEmpty = true, empty = false) }
            newItems.isEmpty() -> _state.update { it.copy(items = emptyList(), searchEmpty = false, empty = true) }
            else -> _state.update { it.copy(items = newItems, searchEmpty = false, empty = false) }
        }
    }

    private fun scrollToPenultimate() {
        var lastWatchedWithIgnoredGaps = 0
        kotlin.run loop@{
            items.forEachIndexed { index, episodeViewModel ->
                if (episodeViewModel.isWatched) lastWatchedWithIgnoredGaps = index
                if (!episodeViewModel.isWatched && lastWatchedWithIgnoredGaps != 0) return@loop
            }
        }
        scrollTo(lastWatchedWithIgnoredGaps - 1)
    }

    private fun scrollTo(position: Int) {
        _state.update { it.copy(scrollToIndex = position, scrollTrigger = it.scrollTrigger + 1) }
    }

    fun onEpisodeClicked(item: EpisodeViewModel) {
        emitEvent(EpisodesEvent.EpisodeSelected(item.index.toLong(), item.index))
    }

    fun onEpisodeLongClick(item: EpisodeViewModel) {
        if (userInteractor.getUserStatus() == UserStatus.GUEST) {
            emitEvent(EpisodesEvent.SystemMessage(resourceProvider.needAuthRates))
            return
        }

        _state.update { it.copy(optionsIndex = item.index) }
    }

    fun onOptionsClosed() {
        _state.update { it.copy(optionsIndex = null) }
    }

    fun onCheckAllPrevious(index: Int) {
        items.take(index).forEach { onEpisodeStatusChanged(it, true) }
    }

    fun onEpisodeStatusChanged(item: EpisodeViewModel, newStatus: Boolean) {
        if (userInteractor.getUserStatus() == UserStatus.GUEST) {
            emitEvent(EpisodesEvent.SystemMessage(resourceProvider.needAuthRates))
            return
        }

        logEvent(AnalyticEvent.ANIME_EPISODES_CHECKED_MANUALLY)

        createRateIfNotExist(rateId)
                .observeOn(AndroidSchedulers.mainThread())
                .doOnSuccess { emitEvent(EpisodesEvent.RateCreated(it)) }
                .flatMapCompletable { interactor.sendEpisodeChanges(EpisodeChanges.Changes(it, item.animeId, item.index, newStatus)) }
                .doOnSubscribe { showEpisodeLoading(item, newStatus) }
                .subscribe({}, this::processErrors)
                .addTo(compositeDisposable)
    }

    private fun showEpisodeLoading(item: EpisodeViewModel, newStatus: Boolean) {
        val index = items.indexOf(item)
        if (index < 0) return

        items[index] = item.copy(isWatched = newStatus, state = EpisodeViewModel.State.Loading)
        _state.update { it.copy(items = items.toList()) }
    }

    private fun createRateIfNotExist(rateId: Long): Single<Long> = when (rateId) {
        Constants.NO_ID -> ratesInteractor.createRateWithResult(navigationData.animeId, Type.ANIME, RateStatus.WATCHING)
                .map { it.id!! }
                .doOnSuccess { this@EpisodesViewModel.rateId = it }
        else -> Single.just(rateId)
    }

    fun onSearchClicked() {
        _state.update { it.copy(searchVisible = true) }
        logEvent(AnalyticEvent.ANIME_EPISODES_SEARCH_OPENED)
    }

    fun onSearchClose() {
        _state.update { it.copy(searchVisible = false) }
    }

    fun onQueryChanged(newText: String?) {
        query = newText

        if (query.isNullOrBlank()) showData(items)
        else showData(items.filter { it.index.toString().contains(query ?: "") })

        scrollTo(0)
    }

    private fun subscribeToChanges() {
        interactor.getEpisodeChanges()
                .filter { it is EpisodeChanges.Success || it is EpisodeChanges.Error }
                .flatMapSingle {
                    if (it is EpisodeChanges.Error) Single.error(it.exception)
                    else loadEpisodes()
                }
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(this::setData, this::processErrors)
                .addTo(compositeDisposable)
    }

    override fun onCleared() {
        compositeDisposable.clear()
        super.onCleared()
    }

    internal fun logEvent(event: AnalyticEvent) = analyticInteractor.logEvent(event)

    internal fun emitEvent(event: EpisodesEvent) {
        _events.trySend(event)
    }

    internal fun processErrors(throwable: Throwable) {
        when ((throwable as? BaseException)?.tag) {
            NetworkException.TAG -> {
                _state.update { it.copy(networkError = true, empty = false, searchEmpty = false) }
                emitEvent(EpisodesEvent.SystemMessage(throwable.localizedMessage.orEmpty()))
            }
            ServiceCodeException.TAG -> {
                _state.update { it.copy(networkError = true, empty = false, searchEmpty = false) }
                emitEvent(EpisodesEvent.SystemMessage("HTTP error ${(throwable as ServiceCodeException).serviceCode}"))
            }
            else -> {
                Log.e("Error", "Error processing request", throwable)
                emitEvent(EpisodesEvent.SystemMessage("Something went wrong"))
            }
        }
    }

    internal fun io.reactivex.disposables.Disposable.addTo(compositeDisposable: CompositeDisposable): io.reactivex.disposables.Disposable {
        compositeDisposable.add(this)
        return this
    }
}