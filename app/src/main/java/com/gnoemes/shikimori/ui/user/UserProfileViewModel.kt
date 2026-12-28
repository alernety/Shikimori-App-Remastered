package com.gnoemes.shikimori.ui.user

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.auth.AuthType
import com.gnoemes.shikimori.entity.club.domain.Club
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.main.BottomScreens
import com.gnoemes.shikimori.entity.manga.presentation.MangaNavigationData
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.presentation.RateNavigationData
import com.gnoemes.shikimori.entity.user.domain.FavoriteList
import com.gnoemes.shikimori.entity.user.domain.FavoriteType
import com.gnoemes.shikimori.entity.user.domain.Statistic
import com.gnoemes.shikimori.entity.user.domain.Status
import com.gnoemes.shikimori.entity.user.domain.UserBrief
import com.gnoemes.shikimori.entity.user.domain.UserDetails
import com.gnoemes.shikimori.entity.user.domain.UserStats
import com.gnoemes.shikimori.entity.user.domain.UserStatus
import com.gnoemes.shikimori.entity.user.presentation.RateProgressStatus
import com.gnoemes.shikimori.entity.user.presentation.UserContentItem
import com.gnoemes.shikimori.entity.user.presentation.UserContentType
import com.gnoemes.shikimori.entity.user.presentation.UserContentViewModel
import com.gnoemes.shikimori.entity.user.presentation.UserHeadViewModel
import com.gnoemes.shikimori.entity.user.presentation.UserHistoryNavigationData
import com.gnoemes.shikimori.entity.user.presentation.UserInfoViewModel
import com.gnoemes.shikimori.entity.user.presentation.UserProfileAction
import com.gnoemes.shikimori.entity.user.presentation.UserRateViewModel
import com.gnoemes.shikimori.entity.user.presentation.UserStatisticItem
import com.gnoemes.shikimori.presentation.presenter.common.provider.CommonResourceProvider
import com.gnoemes.shikimori.ui.common.toListFailure
import com.gnoemes.shikimori.utils.appendHostIfNeed
import dagger.hilt.android.lifecycle.HiltViewModel
import io.reactivex.Completable
import io.reactivex.Single
import io.reactivex.disposables.CompositeDisposable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.math.MathContext
import java.math.RoundingMode
import javax.inject.Inject

@HiltViewModel
class UserProfileViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val interactor: UserInteractor,
    private val resourceProvider: CommonResourceProvider,
    private val analyticInteractor: AnalyticInteractor,
    private val context: Context,
) : ViewModel() {

    companion object {
        private const val FRIENDS_INITIAL = 5
        private const val CLUBS_INITIAL = 5
        private const val FAVORITES_INITIAL = 3
    }

    private var userId: Long = savedStateHandle[AppExtras.ARGUMENT_USER_ID] ?: Constants.NO_ID
    val isTabMode: Boolean = userId == Constants.NO_ID

    private var wasGuest = false
    private var currentUser: UserDetails? = null

    private val _state = MutableStateFlow(UserProfileUiState())
    val state: StateFlow<UserProfileUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<KeyScreen>(extraBufferCapacity = 1)
    val events: SharedFlow<KeyScreen> = _events.asSharedFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _openUrls = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val openUrls: SharedFlow<String> = _openUrls.asSharedFlow()

    private val disposables = CompositeDisposable()

    init {
        initData()
    }

    override fun onCleared() {
        disposables.clear()
        super.onCleared()
    }

    private fun initData() {
        if (isTabMode) {
            if (isGuest()) {
                wasGuest = true
                _state.value = _state.value.copy(loading = false, showAuth = true)
            } else loadMyUser()
        } else loadData()
    }

    private fun loadMyUser() {
        disposables.add(
            interactor.getMyUserId()
                .doOnSuccess { userId = it }
                .doOnSuccess { wasGuest = false }
                .subscribe({ loadData() }, ::onProcessError)
        )
    }

    private fun loadData() {
        _state.value = _state.value.copy(loading = true, failure = null)
        disposables.add(
            loadUserDetails().subscribe({ loadSections() }, ::onProcessError)
        )
    }

    private fun loadUserDetails(): Single<UserDetails> =
        interactor.getDetails(userId)
            .doOnSuccess { details ->
                currentUser = details
                _state.value = _state.value.copy(
                    loading = false,
                    failure = null,
                    head = convertHead(details),
                    info = convertInfo(details),
                    animeRate = convertAnimeRate(details.stats),
                    mangaRate = convertMangaRate(details.stats),
                )
            }

    private fun loadSections() {
        disposables.add(
            interactor.getFavorites(userId)
                .map { convertFavorites(it) }
                .subscribe({ _state.value = _state.value.copy(favorites = it) }, ::onProcessError)
        )
        disposables.add(
            interactor.getFriends(userId)
                .map { convertFriends(it) }
                .subscribe({ _state.value = _state.value.copy(friends = it) }, ::onProcessError)
        )
        disposables.add(
            interactor.getClubs(userId)
                .map { convertClubs(it) }
                .subscribe({ _state.value = _state.value.copy(clubs = it) }, ::onProcessError)
        )
    }

    fun refresh() = loadData()

    fun onViewReattached() {
        if (!wasGuest) return
        if (isGuest()) {
            _state.value = _state.value.copy(loading = false, showAuth = true)
        } else loadMyUser()
    }

    private fun onProcessError(throwable: Throwable) {
        _state.value = _state.value.copy(
            loading = false,
            showAuth = false,
            failure = throwable.toListFailure(),
        )
    }

    fun onArrowClicked(isAnime: Boolean) {
        _state.value = if (isAnime) {
            _state.value.copy(animeExpanded = !_state.value.animeExpanded)
        } else {
            _state.value.copy(mangaExpanded = !_state.value.mangaExpanded)
        }
    }

    fun onSettingsClicked() {
        _events.tryEmit(KeyScreen(Screens.SETTINGS))
    }

    fun onEditProfileClicked() {
        _openUrls.tryEmit("users/edit".appendHostIfNeed())
    }

    fun onAction(action: UserProfileAction) {
        when (action) {
            is UserProfileAction.History -> onHistoryClicked()
            is UserProfileAction.Bans -> onBansClicked()
            is UserProfileAction.About -> onAboutClicked()
            is UserProfileAction.Message -> onMessageClicked()
            is UserProfileAction.MessageBox -> onMessageBoxClicked()
            is UserProfileAction.More -> onMoreClicked(action.type)
            is UserProfileAction.ChangeIgnoreStatus -> onIgnoreStatusChanged(action.newStatus)
            is UserProfileAction.ChangeFriendshipStatus -> onFriendshipStatusChanged(action.newStatus)
            is UserProfileAction.RateClicked -> onRateClicked(action.isAnime, action.status)
        }
    }

    private fun onRateClicked(anime: Boolean, status: RateStatus) {
        val data = RateNavigationData(userId, if (anime) Type.ANIME else Type.MANGA, status)
        _events.tryEmit(KeyScreen(BottomScreens.RATES, data))
    }

    private fun onFriendshipStatusChanged(newStatus: Boolean) {
        if (checkUserStatus()) return

        updateUserData(if (newStatus) interactor.addToFriends(userId) else interactor.removeFriend(userId))
    }

    private fun onIgnoreStatusChanged(newStatus: Boolean) {
        if (checkUserStatus()) return

        updateUserData(if (newStatus) interactor.ignore(userId) else interactor.unignore(userId))
    }

    private fun onMoreClicked(type: UserContentType) {
        when (type) {
            UserContentType.FRIENDS -> {
                _events.tryEmit(KeyScreen(Screens.USER_FRIENDS, userId))
                analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_USER_FRIENDS)
            }
            UserContentType.CLUBS -> {
                _events.tryEmit(KeyScreen(Screens.USER_CLUBS, userId))
                analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_USER_CLUBS)
            }
            UserContentType.FAVORITES -> {
                _events.tryEmit(KeyScreen(Screens.USER_FAVORITES, userId))
                analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_USER_FAVORITES)
            }
        }
    }

    private fun onMessageBoxClicked() {
        if (checkUserStatus()) return
        _openUrls.tryEmit("messages".appendHostIfNeed())
    }

    private fun onMessageClicked() {
        checkUserStatus()
    }

    private fun onAboutClicked() {
        val url = currentUser?.nickname?.appendHostIfNeed() ?: return
        _openUrls.tryEmit(url)
    }

    private fun onBansClicked() {
        _events.tryEmit(KeyScreen(Screens.USER_BANS, userId))
        analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_USER_BANS)
    }

    private fun onHistoryClicked() {
        _events.tryEmit(KeyScreen(Screens.USER_HISTORY, UserHistoryNavigationData(userId, currentUser?.nickname)))
        analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_USER_HISTORY)
    }

    private fun updateUserData(action: Completable) {
        disposables.add(
            action.andThen(loadUserDetails())
                .subscribe({ }, ::onProcessError)
        )
    }

    private fun checkUserStatus(): Boolean =
        if (isGuest()) {
            _messages.tryEmit(resourceProvider.needAuth)
            true
        } else false

    private fun isGuest(): Boolean = interactor.getUserStatus() == UserStatus.GUEST

    fun onSignIn() = openAuth(AuthType.SIGN_IN)

    fun onSignUp() = openAuth(AuthType.SIGN_UP)

    private fun openAuth(type: AuthType) {
        _events.tryEmit(KeyScreen(Screens.AUTHORIZATION, type))
        analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_AUTHORIZATION)
    }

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

    private fun convertHead(t: UserDetails): UserHeadViewModel =
        UserHeadViewModel(
            t.nickname,
            t.lastOnline,
            t.image
        )

    private fun convertInfo(t: UserDetails): UserInfoViewModel =
        UserInfoViewModel(
            t.commonInfo,
            t.isFriend,
            t.isIgnored,
            t.isMe
        )

    private fun convertFriends(t: List<UserBrief>): UserContentViewModel {
        val friends = t.map { UserContentItem(it.id, Type.USER, it.image.x160) }
        return convertContentViewModel(UserContentType.FRIENDS, friends)
    }

    private fun convertFavorites(t: FavoriteList): UserContentViewModel {
        val items = t
            .all
            .map { UserContentItem(it.id, convertFavoriteType(it.type), it.image) }
        return convertContentViewModel(UserContentType.FAVORITES, items)
    }

    private fun convertClubs(t: List<Club>): UserContentViewModel {
        val clubs = t.map { UserContentItem(it.id, it.linkedType, it.image.original) }
        return convertContentViewModel(UserContentType.CLUBS, clubs)
    }

    private fun convertAnimeRate(stats: UserStats): UserRateViewModel = UserRateViewModel(
        true,
        convertRate(stats.animeStatuses),
        countAvgScore(stats.scores.anime),
        convertScores(stats.scores.anime),
        convertTypes(true, stats.types.anime),
        convertRatings(stats.ratings.anime)
    )

    private fun convertMangaRate(stats: UserStats): UserRateViewModel = UserRateViewModel(
        false,
        convertRate(stats.mangaStatuses),
        countAvgScore(stats.scores.manga ?: emptyList()),
        convertScores(stats.scores.manga ?: emptyList()),
        convertTypes(false, stats.types.manga ?: emptyList()),
        emptyList()
    )

    private fun countAvgScore(scores: List<Statistic>): Float {
        if (scores.isEmpty()) return 0f

        val sum = scores.sumOf { it.value }
        return scores
            .sumOf { it.name.toInt() * it.value }
            .toFloat()
            .div(sum)
            .toBigDecimal(MathContext(3, RoundingMode.UP))
            .toFloat()
    }

    private fun convertRatings(ratings: List<Statistic>): List<UserStatisticItem> {
        val items = mutableListOf(
            UserStatisticItem("G", 0, 0f),
            UserStatisticItem("PG", 0, 0f),
            UserStatisticItem("PG-13", 0, 0f),
            UserStatisticItem("R-17", 0, 0f),
            UserStatisticItem("R+", 0, 0f),
            UserStatisticItem("Rx", 0, 0f)
        )
        val sum = ratings.sumOf { it.value }

        return ratings
            .mapNotNull { stat ->
                val item = items.find { it.category == stat.name }
                item?.copy(count = stat.value, progress = stat.value / sum.toFloat())
            }
    }

    private fun convertTypes(isAnime: Boolean, types: List<Statistic>): List<UserStatisticItem> {
        val items = if (isAnime) mutableListOf(
            Pair("TV Series|Сериал", UserStatisticItem(context.getString(R.string.type_tv_long_translatable), 0, 0f)),
            Pair("Movie|Фильм", UserStatisticItem(context.getString(R.string.type_movie_translatable), 0, 0f)),
            Pair("OVA", UserStatisticItem(context.getString(R.string.type_ova), 0, 0f)),
            Pair("ONA", UserStatisticItem(context.getString(R.string.type_ona), 0, 0f)),
            Pair("Special|Спешл", UserStatisticItem(context.getString(R.string.type_special_translatable), 0, 0f)),
            Pair("Music|Клип", UserStatisticItem(context.getString(R.string.type_music_translatable), 0, 0f))
        ) else mutableListOf(
            Pair("Manga|Манга", UserStatisticItem(context.getString(R.string.type_manga_translatable), 0, 0f)),
            Pair("Manhwa|Манхва", UserStatisticItem(context.getString(R.string.type_manhwa_translatable), 0, 0f)),
            Pair("Manhua|Маньхуа", UserStatisticItem(context.getString(R.string.type_manhua_translatable), 0, 0f)),
            Pair("Light Novel|Ранобэ", UserStatisticItem(context.getString(R.string.type_novel_translatable), 0, 0f)),
            Pair("One Shot|Ваншот", UserStatisticItem(context.getString(R.string.type_one_shot_translatable), 0, 0f)),
            Pair("Doujin|Додзинси", UserStatisticItem(context.getString(R.string.type_doujin_translatable), 0, 0f))
        )

        val sum = types.sumOf { it.value }

        return types
            .mapNotNull { statistic ->
                val item = items.find { it.first.split("|").contains(statistic.name) }
                item?.second?.copy(count = statistic.value, progress = statistic.value / sum.toFloat())
            }
    }

    private fun convertScores(scores: List<Statistic>): List<UserStatisticItem> {
        val sum = scores.sumOf { it.value }

        return scores
            .asSequence()
            .map { UserStatisticItem(it.name, it.value, it.value / sum.toFloat()) }
            .sortedByDescending { it.category.toInt() }
            .toMutableList()
    }

    private fun convertRate(statuses: List<Status>?): Map<RateProgressStatus, Int> {
        if (statuses.isNullOrEmpty()) return emptyMap()

        return mapOf(
            Pair(RateProgressStatus.PLANNED, statuses.countRate { it.name == RateStatus.PLANNED }),
            Pair(RateProgressStatus.COMPLETED, statuses.countRate { it.name == RateStatus.COMPLETED }),
            Pair(RateProgressStatus.IN_PROGRESS, statuses.countRate { it.name == RateStatus.WATCHING }),
            Pair(RateProgressStatus.DROPPED, statuses.countRate { it.name == RateStatus.DROPPED })
        )
    }

    private inline fun List<Status>.countRate(crossinline block: (Status) -> Boolean): Int = sumBy { if (block.invoke(it)) it.size else 0 }

    private fun convertContentViewModel(type: UserContentType, items: List<UserContentItem>): UserContentViewModel {
        val initialCount = getInitial(type)

        val isNeedMore = isNeedMoreItem(type, items.size)

        return UserContentViewModel(
            type,
            if (isNeedMore) items.take(initialCount) else items,
            isNeedMore,
            items.size - initialCount
        )
    }

    private fun getInitial(type: UserContentType): Int =
        when (type) {
            UserContentType.CLUBS -> CLUBS_INITIAL
            UserContentType.FAVORITES -> FAVORITES_INITIAL
            UserContentType.FRIENDS -> FRIENDS_INITIAL
        }

    private fun isNeedMoreItem(type: UserContentType, size: Int): Boolean =
        when (type) {
            UserContentType.FAVORITES -> size > 12
            else -> size > 15
        }

    private fun convertFavoriteType(type: FavoriteType): Type =
        when (type) {
            FavoriteType.ANIME -> Type.ANIME
            FavoriteType.CHARACTERS -> Type.CHARACTER
            FavoriteType.MANGA -> Type.MANGA
            FavoriteType.MANGAKAS -> Type.PERSON
            FavoriteType.PEOPLE -> Type.PERSON
            FavoriteType.PRODUCERS -> Type.PERSON
            FavoriteType.SEYU -> Type.PERSON
        }
}