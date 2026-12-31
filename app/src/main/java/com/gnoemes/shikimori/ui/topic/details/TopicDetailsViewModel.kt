package com.gnoemes.shikimori.ui.topic.details

import android.util.Log
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.comment.CommentInteractor
import com.gnoemes.shikimori.domain.topic.TopicInteractor
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.comment.domain.CommentableType
import com.gnoemes.shikimori.entity.comment.presentation.CommentViewModel
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.topic.domain.Topic
import com.gnoemes.shikimori.entity.topic.presentation.TopicViewModel
import com.gnoemes.shikimori.ui.common.NavigationEvent
import com.gnoemes.shikimori.ui.common.contentEvent
import com.gnoemes.shikimori.ui.common.toListFailure
import com.gnoemes.shikimori.ui.topic.converter.TopicViewModelConverter
import com.gnoemes.shikimori.ui.topic.details.converter.CommentViewModelConverter
import com.gnoemes.shikimori.ui.topic.provider.TopicResourceProvider
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.schedulers.Schedulers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class TopicDetailsUiState(
        val loading: Boolean = false,
        val topic: TopicViewModel? = null,
        val comments: List<CommentViewModel> = emptyList(),
        val commentsText: String? = null,
        val showCommentsMore: Boolean = false,
        val commentsLoading: Boolean = false,
        val commentsEmpty: Boolean = false,
        val desc: Int = 1,
        val allData: Boolean = false,
        val networkError: Boolean = false
)

class TopicDetailsViewModel(
        private val interactor: TopicInteractor,
        private val commentInteractor: CommentInteractor,
        private val converter: TopicViewModelConverter,
        private val resourceProvider: TopicResourceProvider,
        private val commentConverter: CommentViewModelConverter,
        private val id: Long,
        private val analytics: AnalyticInteractor? = null,
        private val showMessage: (String?) -> Unit = {}
) {

    private val _events = Channel<NavigationEvent>(Channel.UNLIMITED)
    val events: Channel<NavigationEvent> = _events

    private val _state = MutableStateFlow(TopicDetailsUiState())
    val state: StateFlow<TopicDetailsUiState> = _state.asStateFlow()

    private var topic: Topic? = null
    private var page = 1
    private var commentsPage = 0
    private val compositeDisposable = CompositeDisposable()

    fun loadData() {
        topic = null
        page = 1
        commentsPage = 0
        _state.update { TopicDetailsUiState(loading = true) }
        loadTopic()
        loadComments(1)
    }

    fun loadNextPage() {
        val state = _state.value
        if (state.loading || state.commentsLoading || state.allData || state.networkError) return
        page += 1
        loadComments(page)
    }

    fun onMoreClicked() = loadNextPage()

    fun onOrderClicked() {
        page = 1
        _state.update { it.copy(desc = if (it.desc == 1) 0 else 1, allData = false) }
        loadComments(1)
    }

    fun onContentClicked(type: Type, contentId: Long) {
        contentEvent(type, contentId)?.let { (analytic, event) ->
            analytics?.logEvent(analytic)
            _events.tryEmit(event)
        }
    }

    fun onDestroy() {
        compositeDisposable.clear()
    }

    private fun loadTopic() {
        interactor.getDetails(id)
                .observeOn(Schedulers.computation())
                .map { it to converter.convertTopic(it) }
                .observeOn(AndroidSchedulers.mainThread())
                .doOnSubscribe { _state.update { it.copy(networkError = false) } }
                .doAfterTerminate { _state.update { it.copy(loading = false) } }
                .doOnSuccess { (loaded, _) ->
                    topic = loaded
                    if (commentsPage > 0) countComments(commentsPage, Constants.DEFAULT_LIMIT)
                }
                .subscribe(
                        { (_, item) -> _state.update { it.copy(topic = item) } },
                        { throwable -> processErrors(throwable) }
                )
                .let { compositeDisposable.add(it) }
    }

    private fun loadComments(page: Int) {
        commentInteractor.getList(id, CommentableType.TOPIC, page, desc = _state.value.desc)
                .observeOn(Schedulers.computation())
                .map(commentConverter)
                .observeOn(AndroidSchedulers.mainThread())
                .doOnSubscribe { _state.update { it.copy(commentsLoading = true) } }
                .doAfterTerminate { _state.update { it.copy(commentsLoading = false) } }
                .doOnSuccess { comments -> onCommentsLoaded(page, comments) }
                .subscribe(
                        { },
                        { throwable -> processErrors(throwable) }
                )
                .let { compositeDisposable.add(it) }
    }

    private fun onCommentsLoaded(page: Int, comments: List<CommentViewModel>) {
        commentsPage = page
        when {
            comments.isEmpty() && page == 1 -> _state.update {
                it.copy(commentsEmpty = true, showCommentsMore = false)
            }
            comments.isEmpty() -> _state.update { it.copy(allData = true) }
            page == 1 -> _state.update { it.copy(comments = comments, commentsEmpty = false) }
            else -> _state.update { it.copy(comments = it.comments + comments) }
        }
        countComments(page, Constants.DEFAULT_LIMIT)
    }

    private fun countComments(page: Int, limit: Int) {
        val commentsSize = topic?.commentsCount ?: 0L
        var showMore = _state.value.showCommentsMore
        if (commentsSize > 0L) showMore = true
        val commentsLoaded = page * limit
        if (commentsLoaded >= commentsSize) showMore = false
        else {
            val diff = (commentsSize - commentsLoaded).toInt().let { if (it - limit <= 0) null else it }
            val load = if (diff == null) (commentsSize - commentsLoaded).toInt() else limit
            val text = resourceProvider.getCommentsMoreText(load, diff)
            showMore = true
            _state.update { it.copy(commentsText = text) }
        }
        _state.update { it.copy(showCommentsMore = showMore) }
    }

    private fun processErrors(throwable: Throwable) {
        val failure = throwable.toListFailure()
        if (!failure.showNetworkView) Log.e("Error", "Error processing request", throwable)
        _state.update { it.copy(networkError = failure.showNetworkView) }
        showMessage(failure.message)
    }
}