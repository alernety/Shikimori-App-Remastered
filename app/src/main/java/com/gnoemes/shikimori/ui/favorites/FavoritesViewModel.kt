package com.gnoemes.shikimori.ui.favorites

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.user.domain.Favorite
import com.gnoemes.shikimori.entity.user.domain.FavoriteList
import com.gnoemes.shikimori.entity.user.domain.FavoriteType
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.ui.common.ListUiState
import com.gnoemes.shikimori.ui.common.NavigationEvent
import com.gnoemes.shikimori.ui.common.contentEvent
import com.gnoemes.shikimori.ui.common.toListFailure
import dagger.hilt.android.lifecycle.HiltViewModel
import io.reactivex.disposables.CompositeDisposable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val interactor: UserInteractor,
    private val context: Context,
) : ViewModel() {

    private val userId: Long = savedStateHandle[AppExtras.ARGUMENT_USER_ID] ?: 0L

    private val _navigationEvents = Channel<NavigationEvent>(Channel.UNLIMITED)
    val navigationEvents: Channel<NavigationEvent> = _navigationEvents

    fun onContentClicked(type: Type, id: Long) {
        contentEvent(type, id)?.let { (_, event) -> _navigationEvents.trySend(event) }
    }

    private val _state = MutableStateFlow<ListUiState<FavoriteCategory>>(ListUiState.Loading)
    val state: StateFlow<ListUiState<FavoriteCategory>> = _state.asStateFlow()

    private val _favoritesCount = MutableStateFlow<Int?>(null)
    val favoritesCount: StateFlow<Int?> = _favoritesCount.asStateFlow()

    private val disposables = CompositeDisposable()

    init {
        load()
    }

    private fun load() {
        _state.value = ListUiState.Loading
        disposables.add(
            interactor.getFavorites(userId)
                .subscribe(
                    { favorites ->
                        _state.value = ListUiState.Content(favorites.toCategories())
                        _favoritesCount.value = favorites.all.size
                    },
                    { error -> _state.value = error.toListFailure() },
                ),
        )
    }

    private fun FavoriteList.toCategories(): List<FavoriteCategory> = listOf(
        FavoriteType.ANIME to animes,
        FavoriteType.MANGA to mangas,
        FavoriteType.RANOBE to ranobe,
        FavoriteType.CHARACTERS to characters,
        FavoriteType.SEYU to seyu,
        FavoriteType.PRODUCERS to producers,
        FavoriteType.MANGAKAS to mangakas,
        FavoriteType.PEOPLE to people,
    ).map { (type, favorites) ->
        FavoriteCategory(type = type, items = favorites.map { it.toItem() })
    }

    private fun Favorite.toItem(): FavoriteCategoryItem =
        FavoriteCategoryItem(id = id, image = image)

    override fun onCleared() {
        disposables.clear()
        super.onCleared()
    }
}