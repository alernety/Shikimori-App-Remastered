package com.gnoemes.shikimori.ui.clubs

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.club.domain.Club
import com.gnoemes.shikimori.entity.club.domain.ClubCommentPolicy
import com.gnoemes.shikimori.entity.club.domain.ClubPolicy
import com.gnoemes.shikimori.ui.common.ListUiState
import com.gnoemes.shikimori.ui.common.NavigationEvent
import com.gnoemes.shikimori.ui.common.toListFailure
import dagger.hilt.android.lifecycle.HiltViewModel
import io.reactivex.disposables.CompositeDisposable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class UserClubsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val interactor: UserInteractor,
    private val context: Context,
) : ViewModel() {

    private val userId: Long = savedStateHandle[AppExtras.ARGUMENT_USER_ID] ?: 0L

    private val _navigationEvents = Channel<NavigationEvent>(Channel.UNLIMITED)
    val navigationEvents: Channel<NavigationEvent> = _navigationEvents

    fun onClubClicked(id: Long) {
        _navigationEvents.trySend(NavigationEvent.ClubDetails(id))
    }

    private val _state = MutableStateFlow<ListUiState<ClubItem>>(ListUiState.Loading)
    val state: StateFlow<ListUiState<ClubItem>> = _state.asStateFlow()

    private val disposables = CompositeDisposable()

    init {
        load()
    }

    fun refresh() = load()

    private fun load() {
        _state.value = ListUiState.Loading
        disposables.add(
            interactor.getClubs(userId)
                .subscribe(
                    { clubs -> _state.value = ListUiState.Content(clubs.map { it.toItem() }) },
                    { error -> _state.value = error.toListFailure() },
                ),
        )
    }

    private fun Club.toItem(): ClubItem {
        val descriptionBuilder = StringBuilder()
        if (isCensored) descriptionBuilder.append("18+")
        if (descriptionBuilder.isNotEmpty()) descriptionBuilder.append(" • ")
        descriptionBuilder.append(localizedPolicy(policyJoin, policyComment))
        return ClubItem(
            id = id,
            image = image.original,
            name = name,
            description = descriptionBuilder.toString(),
            isCensored = isCensored,
        )
    }

    private fun localizedPolicy(join: ClubPolicy, disc: ClubCommentPolicy): String = when {
        join == ClubPolicy.FREE && disc == ClubCommentPolicy.FREE -> context.getString(R.string.club_free)
        join == ClubPolicy.FREE && disc == ClubCommentPolicy.MEMBERS -> context.getString(R.string.club_free_join)
        disc == ClubCommentPolicy.FREE -> context.getString(R.string.club_free_discussion)
        join != ClubPolicy.FREE -> context.getString(R.string.club_invite)
        else -> ""
    }

    override fun onCleared() {
        disposables.clear()
        super.onCleared()
    }
}