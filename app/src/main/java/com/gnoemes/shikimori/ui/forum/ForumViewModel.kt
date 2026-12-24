package com.gnoemes.shikimori.ui.forum

import android.util.Log
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.topic.TopicInteractor
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.app.domain.exceptions.BaseException
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.app.domain.exceptions.ServiceCodeException
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.forum.domain.Forum
import com.gnoemes.shikimori.entity.forum.domain.ForumType
import com.gnoemes.shikimori.ui.forum.converter.ForumConverter
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.terrakok.cicerone.Router

data class ForumUiState(
        val loading: Boolean = false,
        val forums: List<Forum> = emptyList(),
        val networkError: Boolean = false
)

class ForumViewModel(
        private val interactor: TopicInteractor,
        private val converter: ForumConverter,
        private val router: Router,
        private val analytics: AnalyticInteractor,
        private val showMessage: (String?) -> Unit = {}
) {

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
        router.navigateTo(KeyScreen(Screens.TOPICS, type))
        analytics.logEvent(AnalyticEvent.NAVIGATION_TOPIC_LIST)
    }

    fun onDestroy() {
        compositeDisposable.clear()
    }

    private fun processErrors(throwable: Throwable) {
        when ((throwable as? BaseException)?.tag) {
            NetworkException.TAG -> {
                _state.update { it.copy(networkError = true) }
                showMessage(throwable.localizedMessage)
            }
            ServiceCodeException.TAG -> {
                _state.update { it.copy(networkError = true) }
                showMessage("HTTP error ${(throwable as ServiceCodeException).serviceCode}")
            }
            else -> {
                Log.e("Error", "Error processing request", throwable)
                showMessage("Something went wrong")
            }
        }
    }
}