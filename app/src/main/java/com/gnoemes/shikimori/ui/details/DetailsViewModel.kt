package com.gnoemes.shikimori.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gnoemes.shikimori.BuildConfig
import com.gnoemes.shikimori.domain.anime.AnimeInteractor
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.manga.MangaInteractor
import com.gnoemes.shikimori.domain.ranobe.RanobeInteractor
import com.gnoemes.shikimori.domain.rates.RatesInteractor
import com.gnoemes.shikimori.domain.related.RelatedInteractor
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.anime.domain.AnimeDetails
import com.gnoemes.shikimori.entity.anime.domain.Screenshot
import com.gnoemes.shikimori.entity.anime.domain.ScreenshotsNavigationData
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.chronology.ChronologyNavigationData
import com.gnoemes.shikimori.entity.common.domain.CommonNavigationData
import com.gnoemes.shikimori.entity.common.domain.Genre
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.common.domain.Status
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.common.presentation.ContentItem
import com.gnoemes.shikimori.entity.common.presentation.DetailsAction
import com.gnoemes.shikimori.entity.common.presentation.DetailsActionType
import com.gnoemes.shikimori.entity.common.presentation.DetailsContentType
import com.gnoemes.shikimori.entity.common.presentation.DetailsHeadItem
import com.gnoemes.shikimori.entity.common.presentation.FrameItem
import com.gnoemes.shikimori.entity.main.BottomScreens
import com.gnoemes.shikimori.entity.manga.domain.MangaDetails
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.domain.UserRate
import com.gnoemes.shikimori.entity.roles.domain.Character
import com.gnoemes.shikimori.entity.roles.domain.Person
import com.gnoemes.shikimori.entity.search.presentation.SearchNavigationData
import com.gnoemes.shikimori.entity.search.presentation.SearchPayload
import com.gnoemes.shikimori.entity.series.presentation.SeriesNavigationData
import com.gnoemes.shikimori.presentation.presenter.anime.converter.AnimeDetailsViewModelConverter
import com.gnoemes.shikimori.presentation.presenter.common.converter.DetailsContentViewModelConverter
import com.gnoemes.shikimori.presentation.presenter.common.provider.CommonResourceProvider
import com.gnoemes.shikimori.presentation.presenter.manga.converter.MangaDetailsViewModelConverter
import com.gnoemes.shikimori.ui.common.contentNavigation
import com.gnoemes.shikimori.ui.common.webNavigation
import com.gnoemes.shikimori.ui.components.DetailsSection
import com.gnoemes.shikimori.ui.components.asFlow
import com.gnoemes.shikimori.ui.components.toDetailsError
import com.gnoemes.shikimori.utils.firstUpperCase
import com.gnoemes.shikimori.utils.nullIfEmpty
import dagger.hilt.android.lifecycle.HiltViewModel
import io.reactivex.Completable
import io.reactivex.Single
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class DetailsViewModel @Inject constructor(
        private val animeInteractor: AnimeInteractor,
        private val mangaInteractor: MangaInteractor,
        private val ranobeInteractor: RanobeInteractor,
        private val relatedInteractor: RelatedInteractor,
        private val ratesInteractor: RatesInteractor,
        private val userInteractor: UserInteractor,
        private val resourceProvider: CommonResourceProvider,
        private val contentConverter: DetailsContentViewModelConverter,
        private val animeConverter: AnimeDetailsViewModelConverter,
        private val mangaConverter: MangaDetailsViewModelConverter,
        private val analyticInteractor: AnalyticInteractor
) : ViewModel() {

    private val _state = MutableStateFlow(DetailsUiState())
    val state: StateFlow<DetailsUiState> = _state.asStateFlow()

    private val _events = Channel<DetailsEvent>(Channel.UNLIMITED)
    val events = _events.receiveAsFlow()

    private var started = false
    private var id = Constants.NO_ID
    private var detailsType = Type.ANIME
    private var userId = Constants.NO_ID
    private var rateId = Constants.NO_ID
    private var currentAnime: AnimeDetails? = null
    private var currentManga: MangaDetails? = null
    private var creators: List<Pair<Person, List<String>>> = emptyList()
    private var characters: List<Character> = emptyList()
    private var screenshots: List<Screenshot> = emptyList()

    fun start(id: Long, detailsType: Type) {
        if (started) return
        started = true
        this.id = id
        this.detailsType = detailsType
        _state.update { it.copy(isAnime = detailsType == Type.ANIME) }
        userInteractor.getMyUserId()
                .onErrorReturnItem(Constants.NO_ID)
                .doOnSuccess { userId = it }
                .flatMap { loadContent() }
                .doOnSuccess { _state.update { s -> s.copy(loading = false) } }
                .asFlow()
                .catch { throwable -> _state.update { it.copy(loading = false, error = throwable.toDetailsError()) } }
                .launchIn(viewModelScope)
    }

    private fun loadContent(): Single<Unit> = headFlow()
            .doOnSuccess { head -> _state.update { it.copy(head = head) } }
            .doOnSuccess {
                loadInfo()
                loadActions()
                loadVideo()
                loadDescription()
            }
            .flatMap {
                val sources = if (detailsType == Type.ANIME) {
                    listOf(loadRoles(), loadRelated(), loadScreenshots())
                } else {
                    listOf(loadRoles(), loadRelated())
                }
                Single.merge(sources).toList().map { }
            }

    private fun reloadContent(): Completable = headFlow()
            .doOnSuccess { head -> _state.update { it.copy(head = head) } }
            .doOnSuccess {
                loadInfo()
                loadActions()
                loadVideo()
                loadDescription()
            }
            .flatMap { if (detailsType == Type.ANIME) loadScreenshots() else Single.just(Unit) }
            .toCompletable()

    private fun headFlow(): Single<DetailsHeadItem> = when (detailsType) {
        Type.ANIME -> animeInteractor.getDetails(id)
                .doOnSuccess { currentAnime = it }
                .map { animeConverter.convertHead(it, userId == Constants.NO_ID) }
        Type.MANGA -> mangaInteractor.getDetails(id)
                .doOnSuccess { currentManga = it }
                .map { mangaConverter.convertHead(it, userId == Constants.NO_ID) }
        else -> ranobeInteractor.getDetails(id)
                .doOnSuccess { currentManga = it }
                .map { mangaConverter.convertHead(it, userId == Constants.NO_ID) }
    }.doOnSuccess { rateId = currentUserRate?.id ?: Constants.NO_ID }

    private fun loadRoles(): Single<Unit> = when (detailsType) {
        Type.ANIME -> animeInteractor.getRoles(id)
        Type.MANGA -> mangaInteractor.getRoles(id)
        else -> ranobeInteractor.getRoles(id)
    }.map { roles ->
        creators = roles.persons
        characters = roles.characters
        loadInfo()
        setSection(DetailsContentType.CHARACTERS, roles.characters.toList<Any>())
    }

    private fun loadInfo() {
        val info = when (detailsType) {
            Type.ANIME -> currentAnime?.let { animeConverter.convertInfo(it, creators) }
            else -> currentManga?.let { mangaConverter.convertInfo(it, creators) }
        }
        _state.update { it.copy(info = info) }
    }

    private fun loadActions() {
        val status = currentAnime?.status ?: currentManga?.status
        val actions = status?.let {
            when (detailsType) {
                Type.ANIME -> animeConverter.getActions(it).actions
                else -> mangaConverter.getActions(it).actions
            }
        }.orEmpty()
        _state.update { it.copy(actions = actions) }
    }

    private fun loadVideo() {
        currentAnime?.let { anime -> setSection(DetailsContentType.VIDEO, anime.videos.orEmpty().toList<Any>()) }
    }

    private fun loadDescription() {
        val description = currentAnime?.description ?: currentManga?.description
        val item = when (detailsType) {
            Type.ANIME -> animeConverter.convertDescriptionItem(description)
            else -> mangaConverter.convertDescriptionItem(description)
        }
        _state.update { it.copy(description = item.description) }
    }

    private fun loadScreenshots(): Single<Unit> = animeInteractor.getScreenshots(id)
            .doOnSuccess { screenshots = it }
            .map { setSection(DetailsContentType.SCREENSHOTS, it.toList<Any>()) }

    private fun loadRelated(): Single<Unit> = when (detailsType) {
        Type.ANIME -> relatedInteractor.getAnime(id)
        Type.MANGA -> relatedInteractor.getManga(id)
        else -> relatedInteractor.getRanobe(id)
    }.map { related -> setSection(DetailsContentType.RELATED, related.toList<Any>()) }

    private fun setSection(type: DetailsContentType, raw: List<Any>) {
        val items = contentConverter.apply(raw).items
        val contents = items.filterIsInstance<ContentItem>()
        val frames = items.filterIsInstance<FrameItem>()
        _state.update { s -> s.copy(
                sections = s.sections.filterNot { it.type == type } + DetailsSection(type, contents),
                frameSections = s.frameSections.filterNot { it.type == type } + DetailsFrameSection(type, frames)
        ) }
    }

    private val currentUserRate: UserRate?
        get() = currentAnime?.userRate ?: currentManga?.userRate

    fun title(): String = _state.value.head?.name.orEmpty()

    fun onEditRate() {
        if (detailsType == Type.ANIME) analyticInteractor.logEvent(AnalyticEvent.RATE_DIALOG)
        _state.update { it.copy(dialog = DetailsDialog.Rate(title(), detailsType == Type.ANIME, currentUserRate)) }
    }

    fun onRateStatus() {
        _state.update { it.copy(dialog = DetailsDialog.Status(title(), detailsType == Type.ANIME, currentUserRate?.status)) }
    }

    fun onDismissDialog() {
        _state.update { it.copy(dialog = null) }
    }

    fun onChangeRateStatus(newStatus: RateStatus) {
        if (detailsType == Type.ANIME) analyticInteractor.logEvent(AnalyticEvent.RATE_DROP_MENU)
        when (rateId) {
            Constants.NO_ID -> createRate(null, newStatus)
            else -> changeRateStatus(newStatus)
        }
    }

    fun onUpdateOrCreateRate(rate: UserRate) {
        when (rate.id) {
            Constants.NO_ID -> createRate(rate)
            else -> updateRate(rate)
        }
    }

    fun onDeleteRate(id: Long) {
        ratesInteractor.deleteRate(id)
                .andThen(reloadContent())
                .onErrorComplete()
                .subscribe()
    }

    private fun createRate(rate: UserRate?, newStatus: RateStatus? = null) {
        if (userId != Constants.NO_ID) {
            ratesInteractor.createRate(id, detailsType, rate ?: UserRate(status = newStatus), userId)
                    .andThen(reloadContent())
                    .onErrorComplete()
                    .subscribe()
        } else {
            _events.trySend(DetailsEvent.SystemMessage(resourceProvider.needAuth))
        }
    }

    private fun updateRate(rate: UserRate) {
        ratesInteractor.updateRate(rate)
                .andThen(reloadContent())
                .onErrorComplete()
                .subscribe()
    }

    private fun changeRateStatus(newStatus: RateStatus) {
        ratesInteractor.changeRateStatus(rateId, newStatus)
                .andThen(reloadContent())
                .onErrorComplete()
                .subscribe()
    }

    fun onSearch(text: String?) {
        if (text.isNullOrBlank()) {
            setSection(DetailsContentType.CHARACTERS, characters.toList<Any>())
        } else {
            val filtered = characters.filter { it.name.contains(text, true) || it.nameRu?.contains(text, true) ?: false }
            setSection(DetailsContentType.CHARACTERS, filtered.toList<Any>())
        }
    }

    fun onAction(action: DetailsAction): KeyScreen? = when (action) {
        is DetailsAction.Link -> KeyScreen(if (action.share) Screens.SHARE else Screens.WEB, action.url)
        DetailsAction.Chronology -> onChronology()
        is DetailsAction.WatchOnline -> onWatchOnline()
        DetailsAction.EditRate -> { onEditRate(); null }
        DetailsAction.OpenInBrowser -> null
        DetailsAction.ClearHistory -> null
        is DetailsAction.Video -> openWebPlayer(action.url)
        is DetailsAction.GenreClicked -> onGenreClicked(action.genre)
        is DetailsAction.ChangeRateStatus -> { onChangeRateStatus(action.newStatus); null }
        is DetailsAction.Screenshots -> onScreenshotsClicked(action.pos)
        DetailsAction.Discussion -> onOpenDiscussion()
        is DetailsAction.StudioClicked -> onStudioClicked(action.id)
        DetailsAction.RateStatusDialog -> { onRateStatus(); null }
        DetailsAction.Similar -> onSimilarClicked()
        DetailsAction.Statistic -> { onStatisticClicked(); null }
        DetailsAction.Share -> onShareClicked()
        DetailsAction.AddVideo -> null
        DetailsAction.Links -> { onLinks(); null }
    }

    fun onStudioClicked(id: Long): KeyScreen? {
        if (detailsType == Type.ANIME) analyticInteractor.logEvent(AnalyticEvent.ANIME_DETAILS_STUDIO)
        return KeyScreen(BottomScreens.SEARCH, SearchNavigationData(SearchPayload(studioId = id), Type.ANIME))
    }

    fun onGenreClicked(genre: Genre): KeyScreen? {
        if (detailsType == Type.ANIME) analyticInteractor.logEvent(AnalyticEvent.ANIME_DETAILS_GENRE)
        return KeyScreen(BottomScreens.SEARCH, SearchNavigationData(SearchPayload(genre), detailsType))
    }

    fun onOpenInBrowser(): String = when (detailsType) {
        Type.ANIME -> "${BuildConfig.ShikimoriBaseUrl}/animes/$id"
        Type.RANOBE -> "${BuildConfig.ShikimoriBaseUrl}/ranobes/$id"
        else -> "${BuildConfig.ShikimoriBaseUrl}/mangas/$id"
    }

    fun onContentClicked(item: ContentItem): KeyScreen? = navigate(contentNavigation(item))

    fun onInfoClicked(type: Type, id: Long): KeyScreen? = navigate(contentNavigation(type, id))

    fun onLinkClicked(type: Type, id: Long): KeyScreen? = navigate(contentNavigation(type, id))

    private fun onChronology(): KeyScreen? {
        val data = ChronologyNavigationData(id, detailsType, currentAnime?.franchise ?: currentManga?.franchise)
        analyticInteractor.logEvent(AnalyticEvent.ANIME_DETAILS_CHRONOLOGY)
        return KeyScreen(Screens.CHRONOLOGY, data)
    }

    private fun onWatchOnline(): KeyScreen? {
        val anime = currentAnime ?: return null
        val data = SeriesNavigationData(
                anime.id,
                anime.image,
                anime.nameRu.nullIfEmpty() ?: anime.name,
                anime.name,
                anime.userRate?.id,
                if (anime.status == Status.RELEASED) anime.episodes else anime.episodesAired,
                null
        )
        analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_ANIME_TRANSLATIONS)
        return KeyScreen(Screens.SERIES, data)
    }

    private fun onSimilarClicked(): KeyScreen? {
        val type = if (detailsType == Type.ANIME) Type.ANIME else Type.MANGA
        return KeyScreen(Screens.SIMILAR, CommonNavigationData(id, type))
    }

    private fun onShareClicked(): KeyScreen? {
        val url = currentAnime?.url ?: currentManga?.url ?: return null
        return KeyScreen(Screens.SHARE, url)
    }

    private fun onOpenDiscussion(): KeyScreen? {
        if (detailsType == Type.ANIME) analyticInteractor.logEvent(AnalyticEvent.ANIME_DETAILS_DISCUSSION)
        val topicId = currentAnime?.topicId ?: currentManga?.topicId
        return if (topicId != null) {
            analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_DETAILS_TOPIC)
            KeyScreen(Screens.TOPIC_DETAILS, topicId)
        } else {
            _events.trySend(DetailsEvent.SystemMessage(resourceProvider.topicNotFound))
            null
        }
    }

    private fun onScreenshotsClicked(pos: Int): KeyScreen? =
            KeyScreen(Screens.SCREENSHOTS, ScreenshotsNavigationData(pos, screenshots))

    private fun openWebPlayer(url: String): KeyScreen? {
        analyticInteractor.logEvent(AnalyticEvent.PLAYER_OPENED_WEB)
        return KeyScreen(Screens.WEB_PLAYER, url)
    }

    private fun onStatisticClicked() {
        val scores = when (detailsType) {
            Type.ANIME -> currentAnime?.rateScoresStats?.let { animeConverter.convertScores(it) }
            else -> currentManga?.rateScoresStats?.let { mangaConverter.convertScores(it) }
        }.orEmpty()
        val statuses = when (detailsType) {
            Type.ANIME -> currentAnime?.rateStatusesStats?.let { animeConverter.convertStatuses(it) }
            else -> currentManga?.rateStatusesStats?.let { mangaConverter.convertStatuses(it) }
        }.orEmpty()
        _state.update { it.copy(dialog = DetailsDialog.Statistic(title(), scores, statuses)) }
    }

    private fun onLinks() {
        if (detailsType == Type.ANIME) analyticInteractor.logEvent(AnalyticEvent.ANIME_DETAILS_LINKS)
        val links = when (detailsType) {
            Type.ANIME -> animeInteractor.getLinks(id)
            Type.MANGA -> mangaInteractor.getLinks(id)
            else -> ranobeInteractor.getLinks(id)
        }.map { items -> items.map { it.copy(name = it.name?.replace("_", " ")?.firstUpperCase() ?: "") } }
        links.flatMapCompletable { items ->
            if (items.isNotEmpty()) {
                Completable.fromAction { _state.update { it.copy(dialog = DetailsDialog.Links(items)) } }
            } else {
                Completable.fromAction { _events.trySend(DetailsEvent.SystemMessage(resourceProvider.emptyMessage)) }
            }
        }.onErrorComplete().subscribe()
    }

    private fun navigate(navigation: Pair<AnalyticEvent, KeyScreen>?): KeyScreen? {
        navigation ?: return null
        analyticInteractor.logEvent(navigation.first)
        return navigation.second
    }
}