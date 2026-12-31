package com.gnoemes.shikimori.ui.forum

import android.util.Log
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.topic.TopicInteractor
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.forum.domain.Forum
import com.gnoemes.shikimori.entity.forum.domain.ForumType
import com.gnoemes.shikimori.ui.common.NavigationEvent
import com.gnoemes.shikimori.ui.common.toListFailure
import com.gnoemes.shikimori.ui.forum.converter.ForumConverter
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ForumUiState(
        val loading: Boolean = false,
        val forums: List<Forum> = emptyList(),
        val networkError: Boolean = false
)

class ForumViewModel(
        private val interactor: TopicInteractor,
        private val converter: ForumConverter,
        private val analytics: AnalyticInteractor,
        private val showMessage: (String?) -> Unit = {}
) {

    private val _events = Channel<NavigationEvent>(Channel.UNLIMITED)
    val events: Channel<NavigationEvent> = _events

    private val _state = MutableStateFlow(ForumUiState())
    val state: StateFlow<ForumUiState> = _state.asStateFlow()

    private val compositeDisposable = CompositeDisposable()

    fun loadData() {
        interactor.getForums()
                .observeOn(AndroidSchedulers.mainThread())
                .doOnSubscribe { _state.update { it.copy(loading = true) } }
                .doAfterTerminate { _state.update { it.copy(loading = false) } }
                .map(converter)
                .subscribe(
                        { forums -> _state.update { it.copy(forums = forums, networkError = false) } },
                        { throwable -> processErrors(throwable) }
                )
                .let { compositeDisposable.add(it) }
    }

    fun onForumClicked(type: ForumType) {
        analytics.logEvent(AnalyticEvent.NAVIGATION_TOPIC_LIST)
        _events.tryEmit(NavigationEvent.Topics(type))
    }

    fun onDestroy() {
        compositeDisposable.clear()
    }

    private fun processErrors(throwable: Throwable) {
        val failure = throwable.toListFailure()
        if (!failure.showNetworkView) Log.e("Error", "Error processing request", throwable)
        _state.update { it.copy(networkError = failure.showNetworkView) }
        showMessage(failure.message)
    }
}