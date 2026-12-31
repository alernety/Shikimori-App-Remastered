package com.gnoemes.shikimori.ui.calendar

import android.util.Log
import com.gnoemes.shikimori.domain.calendar.CalendarInteractor
import com.gnoemes.shikimori.entity.app.domain.exceptions.BaseException
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.app.domain.exceptions.ServiceCodeException
import com.gnoemes.shikimori.entity.calendar.domain.CalendarItem
import com.gnoemes.shikimori.entity.calendar.presentation.CalendarViewModel
import com.gnoemes.shikimori.ui.common.NavigationEvent
import io.reactivex.disposables.CompositeDisposable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface CalendarUiState {
    data object Loading : CalendarUiState
    data class Content(val groups: List<CalendarViewModel>) : CalendarUiState
    data object NetworkError : CalendarUiState
}

class CalendarStateHolder(
        private val interactor: CalendarInteractor,
        private val converter: CalendarViewModelConverter
) {

    private val _events = Channel<NavigationEvent>(Channel.UNLIMITED)
    val events: Channel<NavigationEvent> = _events

    private val items = mutableListOf<CalendarItem>()
    private var query: String? = null
    private val disposables = CompositeDisposable()

    private val _state = MutableStateFlow<CalendarUiState>(CalendarUiState.Loading)
    val state: StateFlow<CalendarUiState> = _state.asStateFlow()

    fun start() = load()

    fun load() {
        _state.value = CalendarUiState.Loading
        disposables.add(
                interactor.getCalendarData()
                        .subscribe({
                            items.clear()
                            items.addAll(it)
                            convertAndSet(items)
                        }, { processError(it) })
        )
    }

    fun onQueryChanged(newText: String?) {
        query = newText
        if (query.isNullOrBlank()) convertAndSet(items)
        else convertAndSet(items.filter {
            it.anime.name.contains(query ?: "", true) || it.anime.nameRu?.contains(query ?: "", true) ?: false
        })
    }

    fun onAnimeClicked(id: Long) {
        _events.tryEmit(NavigationEvent.AnimeDetails(id))
    }

    fun dispose() = disposables.dispose()

    private fun convertAndSet(source: List<CalendarItem>) {
        _state.value = CalendarUiState.Content(converter.apply(source))
    }

    private fun processError(throwable: Throwable) {
        when ((throwable as? BaseException)?.tag) {
            NetworkException.TAG, ServiceCodeException.TAG -> _state.value = CalendarUiState.NetworkError
            else -> {
                Log.e("Error", "Error processing request", throwable)
                _state.value = CalendarUiState.Content(emptyList())
            }
        }
    }
}