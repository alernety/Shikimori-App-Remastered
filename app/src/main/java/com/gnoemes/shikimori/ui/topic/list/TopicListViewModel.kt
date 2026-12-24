package com.gnoemes.shikimori.ui.topic.list

import android.util.Log
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.topic.TopicInteractor
import com.gnoemes.shikimori.entity.app.domain.exceptions.BaseException
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.app.domain.exceptions.ServiceCodeException
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.forum.domain.ForumType
import com.gnoemes.shikimori.entity.topic.presentation.TopicViewModel
import com.gnoemes.shikimori.ui.common.navigateToContent
import com.gnoemes.shikimori.ui.topic.converter.TopicViewModelConverter
import com.gnoemes.shikimori.ui.topic.provider.TopicResourceProvider
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.schedulers.Schedulers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.terrakok.cicerone.Router

data class TopicListUiState(
        val loading: Boolean = false,
        val refreshing: Boolean = false,
        val topics: List<TopicViewModel> = emptyList(),
        val networkError: Boolean = false,
        val page: Int = 1,
        val allData: Boolean = false
)

class TopicListViewModel(
        private val interactor: TopicInteractor,
        private val converter: TopicViewModelConverter,
        provider: TopicResourceProvider,
        val type: ForumType,
        private val router: Router = Router(),
        private val analytics: AnalyticInteractor? = null,
        private val showMessage: (String?) -> Unit = {}
) {

    val title: String = provider.getTopicName(type)

    private val _state = MutableStateFlow(TopicListUiState())
    val state: StateFlow<TopicListUiState> = _state.asStateFlow()

    private val compositeDisposable = CompositeDisposable()

    fun loadData() {
        _state.update {
            it.copy(
                    loading = true,
                    refreshing = true,
                    networkError = false,
                    page = 1,
                    allData = false
            )
        }
        loadPage(1)
    }

    fun loadNextPage() {
        if (_state.value.loading || _state.value.refreshing
                || _state.value.allData || _state.value.networkError) return
        loadPage(_state.value.page + 1)
    }

    fun onContentClicked(type: Type, id: Long) {
        router.navigateToContent(type, id, analytics)
    }

    fun onDestroy() {
        compositeDisposable.clear()
    }

    private fun loadPage(page: Int) {
        interactor.getList(type, page)
                .observeOn(Schedulers.computation())
                .map(converter)
                .observeOn(AndroidSchedulers.mainThread())
                .doAfterTerminate { _state.update { it.copy(loading = false, refreshing = false) } }
                .subscribe(
                        { topics -> onSuccess(page, topics) },
                        { throwable -> processErrors(throwable) }
                )
                .let { compositeDisposable.add(it) }
    }

    private fun onSuccess(page: Int, topics: List<TopicViewModel>) {
        _state.update { current ->
            when {
                page == 1 -> current.copy(
                        topics = topics,
                        networkError = false,
                        page = 1
                )

                topics.isEmpty() -> current.copy(allData = true, page = page)
                else -> current.copy(topics = current.topics + topics, page = page, networkError = false)
            }
        }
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