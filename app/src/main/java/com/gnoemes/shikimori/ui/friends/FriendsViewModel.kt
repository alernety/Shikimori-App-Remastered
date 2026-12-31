package com.gnoemes.shikimori.ui.friends

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.user.domain.UserBrief
import com.gnoemes.shikimori.ui.common.ListUiState
import com.gnoemes.shikimori.ui.common.NavigationEvent
import com.gnoemes.shikimori.ui.common.toListFailure
import com.gnoemes.shikimori.utils.date.DateTimeConverter
import dagger.hilt.android.lifecycle.HiltViewModel
import io.reactivex.disposables.CompositeDisposable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class FriendsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val interactor: UserInteractor,
    private val dateConverter: DateTimeConverter,
    private val context: Context,
) : ViewModel() {

    private val userId: Long = savedStateHandle[AppExtras.ARGUMENT_USER_ID] ?: 0L

    private val _navigationEvents = Channel<NavigationEvent>(Channel.UNLIMITED)
    val navigationEvents: Channel<NavigationEvent> = _navigationEvents

    fun onUserClicked(id: Long) {
        _navigationEvents.trySend(NavigationEvent.UserDetails(id))
    }

    private val _state = MutableStateFlow<ListUiState<FriendItem>>(ListUiState.Loading)
    val state: StateFlow<ListUiState<FriendItem>> = _state.asStateFlow()

    private val disposables = CompositeDisposable()

    init {
        load()
    }

    fun refresh() = load()

    private fun load() {
        _state.value = ListUiState.Loading
        disposables.add(
            interactor.getFriends(userId)
                .subscribe(
                    { friends -> _state.value = ListUiState.Content(friends.map { it.toItem() }) },
                    { error -> _state.value = error.toListFailure() },
                ),
        )
    }

    private fun UserBrief.toItem(): FriendItem {
        val rawLastOnline = context.getString(R.string.common_online) + " " +
                dateConverter.convertDateAgoToString(dateLastOnline)
        val historyNow = context.getString(R.string.history_its_now)
        val lastOnline = if (rawLastOnline.contains(historyNow)) rawLastOnline.replace(historyNow, "") else rawLastOnline
        return FriendItem(
            id = id,
            image = image.x160,
            name = nickname,
            lastOnline = lastOnline,
        )
    }

    override fun onCleared() {
        disposables.clear()
        super.onCleared()
    }
}