package com.gnoemes.shikimori.ui.main

import android.os.Handler
import android.os.Looper
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.series.SeriesSyncInteractor
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.main.BottomScreens
import com.gnoemes.shikimori.entity.rates.presentation.RateNavigationData
import com.gnoemes.shikimori.entity.search.presentation.SearchNavigationData
import io.reactivex.disposables.CompositeDisposable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class MainState(
        val selectedTab: String = BottomScreens.RATES,
        val showExitHint: Boolean = false,
        val exitRequested: Boolean = false,
        val pendingSearchData: SearchNavigationData? = null,
        val pendingRateData: RateNavigationData? = null
)

sealed interface MainEvent {
    data class SelectTab(
            val screenKey: String,
            val searchData: SearchNavigationData? = null,
            val rateData: RateNavigationData? = null
    ) : MainEvent
    data class TabRootAction(val screenKey: String) : MainEvent
}

interface TabHost {
    val hasInnerBackStack: Boolean

    fun popInnerBackStack()

    fun invokeTabRootActionOrClearBackStack()
}

class MainStateHolder @Inject constructor(
        private val analyticInteractor: AnalyticInteractor,
        private val syncInteractor: SeriesSyncInteractor
) {

    private val _state = MutableStateFlow(MainState())
    val state: StateFlow<MainState> = _state.asStateFlow()

    private val tabHosts = mutableMapOf<String, TabHost>()
    private val _rootActions = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val rootActions: SharedFlow<String> = _rootActions.asSharedFlow()
    private val syncDisposable = CompositeDisposable()
    private val handler = Handler(Looper.getMainLooper())
    private val resetExitHint = Runnable { _state.update { it.copy(showExitHint = false) } }

    fun start() {
        syncDisposable.add(
                syncInteractor.startSync()
                        .subscribe({}, { FirebaseCrashlytics.getInstance().recordException(it) })
        )
    }

    fun onEvent(event: MainEvent) {
        when (event) {
            is MainEvent.SelectTab -> selectTab(event.screenKey, event.searchData, event.rateData)
            is MainEvent.TabRootAction -> tabHosts[event.screenKey]?.invokeTabRootActionOrClearBackStack()
        }
    }

    fun consumePendingSearchData(): SearchNavigationData? {
        val data = state.value.pendingSearchData
        _state.update { it.copy(pendingSearchData = null) }
        return data
    }

    fun consumePendingRateData(): RateNavigationData? {
        val data = state.value.pendingRateData
        _state.update { it.copy(pendingRateData = null) }
        return data
    }

    fun emitTabRootAction(screenKey: String) {
        _rootActions.tryEmit(screenKey)
    }

    fun registerTabHost(screenKey: String, host: TabHost) {
        tabHosts[screenKey] = host
    }

    fun unregisterTabHost(screenKey: String) {
        tabHosts.remove(screenKey)
    }

    fun onBackPressed() {
        val host = tabHosts[state.value.selectedTab]
        if (host != null && host.hasInnerBackStack) host.popInnerBackStack()
        else confirmExit()
    }

    fun confirmExit() {
        if (state.value.showExitHint) {
            handler.removeCallbacks(resetExitHint)
            _state.update { it.copy(showExitHint = false, exitRequested = true) }
        } else {
            _state.update { it.copy(showExitHint = true) }
            handler.postDelayed(resetExitHint, Constants.EXIT_TIMEOUT)
        }
    }

    fun destroy() {
        syncDisposable.clear()
        handler.removeCallbacks(resetExitHint)
    }

    internal fun selectTab(screenKey: String, searchData: SearchNavigationData?, rateData: RateNavigationData?) {
        _state.update { it.copy(pendingSearchData = searchData, pendingRateData = rateData) }
        if (screenKey == BottomScreens.MORE) {
            tabHosts[screenKey]?.invokeTabRootActionOrClearBackStack()
        }
        when (screenKey) {
            BottomScreens.RATES -> analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_BOTTOM_RATES)
            BottomScreens.CALENDAR -> analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_BOTTOM_CALENDAR)
            BottomScreens.SEARCH -> analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_BOTTOM_SEARCH)
            BottomScreens.MAIN -> analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_BOTTOM_MAIN)
            BottomScreens.MORE -> analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_BOTTOM_MORE)
        }
        _state.update { it.copy(selectedTab = screenKey) }
    }
}