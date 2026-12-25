package com.gnoemes.shikimori.ui.series

import android.util.Log
import androidx.lifecycle.ViewModel
import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.data.repository.series.smotretanime.Anime365TokenSource
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.download.DownloadInteractor
import com.gnoemes.shikimori.domain.series.SeriesInteractor
import com.gnoemes.shikimori.domain.series.SeriesSyncInteractor
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.app.domain.exceptions.BaseException
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.app.domain.exceptions.ServiceCodeException
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.series.domain.Episode
import com.gnoemes.shikimori.entity.series.domain.PlayerType
import com.gnoemes.shikimori.entity.series.domain.TranslationMenu
import com.gnoemes.shikimori.entity.series.domain.TranslationSetting
import com.gnoemes.shikimori.entity.series.domain.TranslationType
import com.gnoemes.shikimori.entity.series.domain.Video
import com.gnoemes.shikimori.entity.series.presentation.EpisodesNavigationData
import com.gnoemes.shikimori.entity.series.presentation.SeriesNavigationData
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo
import com.gnoemes.shikimori.entity.series.presentation.TranslationViewModel
import com.gnoemes.shikimori.presentation.presenter.common.provider.CommonResourceProvider
import com.gnoemes.shikimori.presentation.presenter.common.provider.ShareResourceProvider
import com.gnoemes.shikimori.presentation.presenter.series.translations.converter.TranslationsViewModelConverter
import com.gnoemes.shikimori.utils.Utils
import com.gnoemes.shikimori.utils.rx.GraphQLFallbackNotifier
import dagger.hilt.android.lifecycle.HiltViewModel
import io.reactivex.Single
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import ru.terrakok.cicerone.Router
import javax.inject.Inject

@HiltViewModel
class SeriesViewModel @Inject constructor(
        internal val interactor: SeriesInteractor,
        internal val downloadInteractor: DownloadInteractor,
        internal val settingsSource: SettingsSource,
        internal val converter: TranslationsViewModelConverter,
        private val commonResourceProvider: CommonResourceProvider,
        internal val shareResourceProvider: ShareResourceProvider,
        internal val tokenSource: Anime365TokenSource,
        internal val seriesSyncInteractor: SeriesSyncInteractor,
        private val analyticInteractor: AnalyticInteractor,
        private val graphQLFallbackNotifier: GraphQLFallbackNotifier
) : ViewModel() {

    internal val _state = MutableStateFlow(SeriesUiState())
    val state: StateFlow<SeriesUiState> = _state

    private val _events = Channel<SeriesEvent>(Channel.UNLIMITED)
    val events: Flow<SeriesEvent> = _events.receiveAsFlow()

    var localRouter: Router? = null

    internal lateinit var navigationData: SeriesNavigationData
    private lateinit var type: TranslationType
    internal var episode: Int? = null
    internal var episodeId: Long? = null
    private var setting: TranslationSetting? = null
    private var query: String? = null
    internal var rateId: Long = Constants.NO_ID

    internal val items = mutableListOf<TranslationViewModel>()
    internal lateinit var selectedVideo: TranslationVideo
    private var selectedDownloadUrl: String? = null
    private var selectedDownloadAudioUrl: String? = null
    private var selectedDownloadVideo: Video? = null
    internal var selectedPlayer: PlayerType? = null

    internal var isWatchSession = false

    internal val compositeDisposable = CompositeDisposable()
    internal val backgroundDisposable = CompositeDisposable()

    private var started = false

    fun start(data: SeriesNavigationData) {
        if (started) return
        started = true

        navigationData = data
        type = settingsSource.translationType
        episode = if (navigationData.episodesAired < navigationData.episode ?: 0) navigationData.episodesAired else navigationData.episode
        episodeId = episode?.toLong()
        rateId = navigationData.rateId ?: rateId

        _state.update {
            it.copy(
                    background = navigationData.image,
                    title = navigationData.name
            )
        }

        if (episode != null) {
            _state.update {
                it.copy(
                        episode = episode,
                        episodeChipVisible = true,
                        nextEpisodeVisible = episode != navigationData.episodesAired
                )
            }
        } else _state.update { it.copy(fabVisible = false) }

        if (navigationData.episodesAired == 1) {
            _state.update { it.copy(episodeChipVisible = false, nextEpisodeVisible = false) }
        }

        loadWithEpisode()
        analyzeType(type)

        graphQLFallbackNotifier.observe()
                .subscribe { throwable -> emitEvent(SeriesEvent.SystemMessage(throwable.localizedMessage ?: "Something went wrong")) }
                .addTo(compositeDisposable)
    }

    fun onViewAttached() {
        if (isWatchSession) loadWithEpisode()
    }

    fun onBack() = localRouter?.exit()

    fun onRefresh() = loadWithEpisode()

    fun onSearchClicked() {
        _state.update { it.copy(searchVisible = true) }
        logEvent(AnalyticEvent.ANIME_TRANSLATIONS_SEARCH_OPENED)
    }

    fun onSearchClose() {
        _state.update { it.copy(searchVisible = false) }
    }

    fun onMenuClicked(category: TranslationMenu) = when (category) {
        is TranslationMenu.Download -> showDownloadDialog(category.videos)
        is TranslationMenu.Author -> showAuthorDialog(category.author)
    }

    fun onEpisodeSelected(episodeId: Long, episode: Int) {
        this.episodeId = episodeId
        this.episode = episode

        _state.update {
            it.copy(
                    episode = episode,
                    episodeChipVisible = true,
                    nextEpisodeVisible = episode != navigationData.episodesAired
            )
        }

        loadWithEpisode()
    }

    fun onNextEpisode() = interactor.getEpisodes(navigationData.animeId, navigationData.nameEng)
            .map { it.take(navigationData.episodesAired) }
            .observeOn(AndroidSchedulers.mainThread())
            .doOnSubscribe { _state.update { it.copy(episodeLoading = true) } }
            .doOnSuccess { _state.update { it.copy(episodeLoading = false) } }
            .subscribe(this::loadNextEpisode, this::processErrors)
            .addTo(compositeDisposable)

    fun onTypeChanged(newType: TranslationType) {
        if (type == newType) return
        this.type = newType
        loadWithEpisode()
        analyzeType(newType)
    }

    fun onRateCreated(rateId: Long) {
        this.rateId = rateId
    }

    fun onDiscussionClicked() {
        if (episode != null) {
            logEvent(AnalyticEvent.ANIME_TRANSLATIONS_DISCUSSION)
            interactor.getTopic(navigationData.animeId, episode!!)
                    .observeOn(AndroidSchedulers.mainThread())
                    .subscribe(this::onTopicClicked, this::onDiscussionNotExist)
                    .addTo(compositeDisposable)
        }
    }

    fun onQueryChanged(newText: String?) {
        query = newText

        if (newText.isNullOrBlank()) showData(items)
        else {
            val searchItems = items.filter { it.authors.contains(newText, true) }
            showData(searchItems)
        }

        _state.update { it.copy(scrollToTop = it.scrollToTop + 1) }
    }

    fun onPlayerSelected(playerType: PlayerType) {
        openVideo(selectedVideo, playerType)
    }

    fun onHostingClicked(video: TranslationVideo) {
        this.selectedVideo = video
        if (!Utils.isHostingSupports(video.videoHosting)) openVideo(video, PlayerType.WEB)
        else if (!settingsSource.isAskForPlayer) openVideo(video, settingsSource.playerType)
        else emitEvent(SeriesEvent.ShowPlayerDialog)
    }

    fun onDownloadHostingSelected(video: TranslationVideo) = showDownloadQualities(listOf(video))

    fun showEpisodes() {
        val data = EpisodesNavigationData(navigationData.animeId, navigationData.nameEng, episode!!, rateId)
        emitEvent(SeriesEvent.ShowEpisodesDialog(data))
    }

    fun onQualityChoosed(url: String?) {
        openPlayer(selectedPlayer!!, url)
    }

    fun onTrackForDownloadSelected(url: String, video: Video) {
        selectedDownloadUrl = url
        selectedDownloadAudioUrl = video.tracks.find { it.url == url }?.audioUrl
        selectedDownloadVideo = video
        emitEvent(SeriesEvent.CheckStoragePermissions)
    }

    fun onStoragePermissionsAccepted() {
        val downloadPath = settingsSource.downloadFolder

        if (downloadPath.isNotEmpty()) downloadVideo(selectedDownloadUrl, selectedDownloadAudioUrl, selectedDownloadVideo)
        else emitEvent(SeriesEvent.ShowFolderChooser)
    }

    override fun onCleared() {
        compositeDisposable.clear()
        backgroundDisposable.clear()
        super.onCleared()
    }

    private fun loadWithEpisode() {
        if (episodeId != null) loadData(episodeId!!)
        else loadEpisodes()
    }

    private fun loadData(episodeId: Long) =
            loadSettingsIfNeed()
                    .flatMap { loadTranslations(it, episodeId) }
                    .withLoading()
                    .doOnSubscribe { _state.update { it.copy(emptyAuthors = null) } }
                    .subscribe(this::setData, this::processErrors)
                    .addTo(compositeDisposable)

    private fun loadEpisodes() = interactor.getEpisodes(navigationData.animeId, navigationData.nameEng)
            .map { it.take(navigationData.episodesAired) }
            .observeOn(AndroidSchedulers.mainThread())
            .doOnSubscribe { _state.update { it.copy(episodeLoading = true) } }
            .doOnSuccess { _state.update { it.copy(episodeLoading = false) } }
            .subscribe(this::openPriorityEpisode, this::processErrors)
            .addTo(compositeDisposable)

    private fun loadTranslations(type: TranslationType, episodeId: Long) = interactor
            .getTranslations(type, navigationData.animeId, episodeId, navigationData.nameEng)
            .doOnSubscribe { _state.update { it.copy(translationType = type) } }
            .map { converter.convertTranslations(it, setting) }

    private fun loadSettingsIfNeed(): Single<TranslationType> = (if (setting == null && settingsSource.useLocalTranslationSettings) loadSettings() else Single.just(type))

    private fun loadSettings() =
            interactor.getTranslationSettings(navigationData.animeId)
                    .doOnSuccess { setting = it }
                    .map { type = it.lastType ?: settingsSource.translationType; type }

    private fun openPriorityEpisode(episodes: List<Episode>) {
        if (episode == null) episode = if (!isWatchSession) episodes.firstOrNull { !it.isWatched }?.index ?: episodes.lastOrNull { it.isWatched }?.index else episodes.lastOrNull { it.isWatched }?.index ?: episodes.firstOrNull()?.index
        episodeId = episode?.toLong()
        isWatchSession = false
        if (episode != null && episodeId != null) {
            _state.update {
                it.copy(
                        episode = episode,
                        episodeChipVisible = true,
                        nextEpisodeVisible = episode != navigationData.episodesAired
                )
            }
            loadData(episodeId!!)
            _state.update { it.copy(fabVisible = true) }
        } else if (navigationData.episodesAired > 0) {
            if (episode == null) episode = 1
            _state.update {
                it.copy(
                        episode = episode,
                        episodeChipVisible = true,
                        nextEpisodeVisible = episode != navigationData.episodesAired,
                        loading = false,
                        emptyAuthors = SeriesEmptyAuthors.AUTHORS,
                        contentVisible = false,
                        fabVisible = true
                )
            }
        } else {
            _state.update {
                it.copy(
                        loading = false,
                        emptyAuthors = SeriesEmptyAuthors.EPISODE,
                        episodeChipVisible = false,
                        nextEpisodeVisible = false,
                        fabVisible = false,
                        contentVisible = false
                )
            }
        }
    }

    private fun loadNextEpisode(episodes: List<Episode>) {
        episode = episodes.firstOrNull { it.index == episode?.plus(1) }?.index ?: episode
        episodeId = episode?.toLong()
        if (episode != null && episodeId != null) {
            _state.update {
                it.copy(
                        episode = episode,
                        episodeChipVisible = true,
                        nextEpisodeVisible = episode != navigationData.episodesAired
                )
            }
            loadData(episodeId!!)
            _state.update { it.copy(fabVisible = true) }
        } else if (navigationData.episodesAired > 0) {
            if (episode == null) episode = 0
            episode = episode?.plus(1)
            _state.update {
                it.copy(
                        episode = episode,
                        episodeChipVisible = true,
                        nextEpisodeVisible = episode != navigationData.episodesAired,
                        loading = false,
                        emptyAuthors = SeriesEmptyAuthors.AUTHORS,
                        contentVisible = false,
                        fabVisible = true
                )
            }
        } else {
            _state.update {
                it.copy(
                        loading = false,
                        emptyAuthors = SeriesEmptyAuthors.EPISODE,
                        episodeChipVisible = false,
                        nextEpisodeVisible = false,
                        fabVisible = false,
                        contentVisible = false
                )
            }
        }
    }

    private fun setData(data: List<TranslationViewModel>) {
        val list = data.toMutableList()
        if (list.find { it.isSameAuthor } != null) {
            val priorityItem = list[list.indexOfFirst { it.isSameAuthor }]
            list.remove(priorityItem)
            list.add(0, priorityItem)
        }
        items.clear()
        items.addAll(list)
        showData(list)
    }

    private fun showData(list: List<TranslationViewModel>) {
        _state.update {
            when {
                !query.isNullOrBlank() && list.isEmpty() -> it.copy(items = emptyList(), searchEmpty = true, emptyAuthors = null)
                list.isEmpty() -> it.copy(items = emptyList(), searchEmpty = false, emptyAuthors = SeriesEmptyAuthors.AUTHORS, contentVisible = false)
                else -> it.copy(items = list, searchEmpty = false, emptyAuthors = null)
            }
        }
    }

    private fun showAuthorDialog(author: String) {
        logEvent(AnalyticEvent.ANIME_TRANSLATIONS_AUTHORS)
        emitEvent(SeriesEvent.ShowAuthorDialog(author))
    }

    private fun onTopicClicked(id: Long) {
        localRouter?.navigateTo(KeyScreen(Screens.TOPIC_DETAILS, id))
        logEvent(AnalyticEvent.NAVIGATION_DETAILS_TOPIC)
    }

    private fun onDiscussionNotExist(throwable: Throwable) {
        emitEvent(SeriesEvent.SystemMessage(commonResourceProvider.topicNotFound))
        _state.update { it.copy(fabVisible = false) }
    }

    private fun analyzeType(type: TranslationType) = when (type) {
        TranslationType.VOICE_RU -> logEvent(AnalyticEvent.ANIME_TRANSLATIONS_TYPE_VOICE_RU)
        TranslationType.SUB_RU -> logEvent(AnalyticEvent.ANIME_TRANSLATIONS_TYPE_SUB_RU)
        TranslationType.RAW -> logEvent(AnalyticEvent.ANIME_TRANSLATIONS_TYPE_ORIGINAL)
        else -> Unit
    }

    internal fun logEvent(event: AnalyticEvent) = analyticInteractor.logEvent(event)

    internal fun emitEvent(event: SeriesEvent) {
        _events.trySend(event)
    }

    internal fun processErrors(throwable: Throwable) {
        when ((throwable as? BaseException)?.tag) {
            NetworkException.TAG -> {
                _state.update { it.copy(networkError = true, contentVisible = false) }
                emitEvent(SeriesEvent.SystemMessage(throwable.localizedMessage.orEmpty()))
            }
            ServiceCodeException.TAG -> {
                _state.update { it.copy(networkError = true, contentVisible = false) }
                emitEvent(SeriesEvent.SystemMessage("HTTP error ${(throwable as ServiceCodeException).serviceCode}"))
            }
            else -> {
                Log.e("Error", "Error processing request", throwable)
                _state.update { it.copy(loading = false, contentVisible = true) }
                emitEvent(SeriesEvent.SystemMessage("Something went wrong"))
            }
        }
    }

    internal fun <T> Single<T>.withLoading(): Single<T> =
            observeOn(AndroidSchedulers.mainThread())
                    .doOnSubscribe { _state.update { it.copy(loading = true, networkError = false, contentVisible = false) } }
                    .doOnSuccess { _state.update { it.copy(loading = false, contentVisible = true) } }
                    .doOnError { _state.update { it.copy(loading = false, contentVisible = true) } }

    internal fun io.reactivex.disposables.Disposable.addTo(compositeDisposable: CompositeDisposable): io.reactivex.disposables.Disposable {
        compositeDisposable.add(this)
        return this
    }
}