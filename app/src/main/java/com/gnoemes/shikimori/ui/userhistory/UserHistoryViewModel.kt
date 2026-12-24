package com.gnoemes.shikimori.ui.userhistory

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.anime.domain.Anime
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.manga.domain.Manga
import com.gnoemes.shikimori.entity.manga.presentation.MangaNavigationData
import com.gnoemes.shikimori.entity.user.domain.UserHistory
import com.gnoemes.shikimori.entity.user.presentation.UserHistoryHeaderViewModel
import com.gnoemes.shikimori.entity.user.presentation.UserHistoryViewModel as HistoryEntry
import com.gnoemes.shikimori.ui.common.toListFailure
import com.gnoemes.shikimori.utils.date.DateTimeConverter
import com.gnoemes.shikimori.utils.date.DateTimeUtils
import com.gnoemes.shikimori.utils.nullIfEmpty
import dagger.hilt.android.lifecycle.HiltViewModel
import io.reactivex.disposables.CompositeDisposable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import org.joda.time.DateTime
import org.joda.time.Days
import org.joda.time.Months
import org.joda.time.Weeks
import org.joda.time.Years
import javax.inject.Inject

@HiltViewModel
class UserHistoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val interactor: UserInteractor,
    private val settings: SettingsSource,
    private val dateTimeUtils: DateTimeUtils,
    private val dateConverter: DateTimeConverter,
    private val analyticInteractor: AnalyticInteractor,
) : ViewModel() {

    private val userId: Long = savedStateHandle[AppExtras.ARGUMENT_USER_ID] ?: Constants.NO_ID

    private val _state = MutableStateFlow<UserHistoryUiState>(UserHistoryUiState.Loading)
    val state: StateFlow<UserHistoryUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<KeyScreen>(extraBufferCapacity = 1)
    val events: SharedFlow<KeyScreen> = _events.asSharedFlow()

    private var page = 1
    private var finished = false

    private val disposables = CompositeDisposable()

    init {
        refresh()
    }

    override fun onCleared() {
        disposables.clear()
        super.onCleared()
    }

    fun refresh() {
        page = 1
        finished = false
        loadPage()
    }

    fun loadMore() {
        val current = _state.value
        if (finished || current !is UserHistoryUiState.Content || current.loadingMore) return
        page += 1
        loadPage()
    }

    private fun loadPage() {
        _state.value = if (page == 1) {
            UserHistoryUiState.Loading
        } else {
            val current = _state.value
            if (current is UserHistoryUiState.Content) current.copy(loadingMore = true) else UserHistoryUiState.Loading
        }

        disposables.add(
            interactor.getHistory(userId, page)
                .subscribe(
                    { history ->
                        val entries = history.map { convertHistory(it) }
                        when {
                            entries.isEmpty() && page == 1 -> {
                                finished = true
                                _state.value = UserHistoryUiState.Empty
                            }
                            entries.isEmpty() -> {
                                finished = true
                                val current = _state.value
                                if (current is UserHistoryUiState.Content) {
                                    _state.value = current.copy(loadingMore = false)
                                }
                            }
                            else -> {
                                val rows = groupItems(entries)
                                finished = entries.size < Constants.DEFAULT_LIMIT
                                _state.value = if (page == 1) {
                                    UserHistoryUiState.Content(rows)
                                } else {
                                    val current = _state.value
                                    if (current is UserHistoryUiState.Content) {
                                        current.copy(rows = current.rows + rows, loadingMore = false)
                                    } else {
                                        UserHistoryUiState.Content(rows)
                                    }
                                }
                            }
                        }
                    },
                    { throwable ->
                        val failure = throwable.toListFailure()
                        _state.value = UserHistoryUiState.Failure(failure.message, failure.showNetworkView)
                    },
                ),
        )
    }

    private fun convertHistory(it: UserHistory): HistoryEntry {
        val name = if (it.target is Anime) {
            if (settings.isRussianNaming) it.target.nameRu.nullIfEmpty() ?: it.target.name else it.target.name
        } else {
            if (settings.isRussianNaming) (it.target as Manga).nameRu.nullIfEmpty() ?: it.target.name else it.target?.linkedName
        }

        return HistoryEntry(
            it.id,
            it.description,
            dateConverter.convertDateAgoToString(it.dateCreated),
            it.dateCreated,
            name,
            it.target,
        )
    }

    private fun groupItems(items: List<HistoryEntry>): List<HistoryRow> {
        val newList = mutableListOf<HistoryRow>()

        var prevDate: DateTime? = null
        var prevWeeks = 0
        var prevMonths = 0
        val now = dateTimeUtils.nowDateTime
        items.forEach { item ->
            val hasDate = prevDate != null

            val days = !hasDate || (isSameWeek(item.actionDateTime, now) && (!dateTimeUtils.isSameDay(item.actionDateTime, prevDate) && isHalfWeek(item.actionDateTime, now) || (!isHalfWeek(item.actionDateTime, now) && isHalfWeek(now, prevDate!!))))
            val weeks = hasDate && (isSameMonth(item.actionDateTime, now) && (!isSameWeek(item.actionDateTime, now) && Weeks.weeksBetween(item.actionDateTime, now).weeks != prevWeeks))
            val months = hasDate && (isSameYear(item.actionDateTime, now) && (!isSameMonth(item.actionDateTime, now) && Months.monthsBetween(item.actionDateTime, now).months != prevMonths))
            val years = hasDate && !dateTimeUtils.isSameYear(item.actionDateTime, prevDate)

            val isNeedCategory = days || weeks || months || years

            if (isNeedCategory) {
                newList.add(HistoryRow.Header(convertHeader(item)))
                prevDate = item.actionDateTime
            }

            prevWeeks = Weeks.weeksBetween(item.actionDateTime, now).weeks
            prevMonths = Months.monthsBetween(item.actionDateTime, now).months
            newList.add(HistoryRow.Entry(item))
        }

        return newList
    }

    private fun convertHeader(item: HistoryEntry): String =
        dateConverter.convertHistoryDateToString(item.actionDateTime)

    private fun isHalfWeek(first: DateTime, second: DateTime): Boolean {
        return Math.abs(Days.daysBetween(first.toLocalDateTime(), second.toLocalDateTime()).days) < 2
    }

    private fun isSameWeek(first: DateTime, second: DateTime): Boolean =
        Weeks.weeksBetween(first.toLocalDateTime(), second.toLocalDateTime()).weeks == 0

    private fun isSameMonth(first: DateTime, second: DateTime): Boolean =
        Months.monthsBetween(first, second).months == 0

    private fun isSameYear(first: DateTime, second: DateTime): Boolean =
        Years.yearsBetween(first, second).years == 0

    fun onContentClicked(type: Type, id: Long) {
        when (type) {
            Type.ANIME -> {
                _events.tryEmit(KeyScreen(Screens.ANIME_DETAILS, id))
                analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_DETAILS_ANIME)
            }
            Type.MANGA -> {
                _events.tryEmit(KeyScreen(Screens.MANGA_DETAILS, MangaNavigationData(id, Type.MANGA)))
                analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_DETAILS_MANGA)
            }
            Type.RANOBE -> {
                _events.tryEmit(KeyScreen(Screens.MANGA_DETAILS, MangaNavigationData(id, Type.RANOBE)))
                analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_DETAILS_RANOBE)
            }
            Type.CHARACTER -> {
                _events.tryEmit(KeyScreen(Screens.CHARACTER_DETAILS, id))
                analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_DETAILS_CHARACTER)
            }
            Type.USER -> {
                _events.tryEmit(KeyScreen(Screens.USER_DETAILS, id))
                analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_DETAILS_USER)
            }
            Type.PERSON -> {
                _events.tryEmit(KeyScreen(Screens.PERSON_DETAILS, id))
                analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_DETAILS_PERSON)
            }
            Type.TOPIC -> {
                _events.tryEmit(KeyScreen(Screens.TOPIC_DETAILS, id))
                analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_DETAILS_TOPIC)
            }
            Type.CLUB -> {
                _events.tryEmit(KeyScreen(Screens.CLUB_DETAILS, id))
                analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_DETAILS_CLUB)
            }
            else -> Unit
        }
    }
}