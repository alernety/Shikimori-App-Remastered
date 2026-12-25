package com.gnoemes.shikimori.ui.series

import androidx.compose.ui.test.junit4.createComposeRule
import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.data.repository.series.smotretanime.Anime365TokenSource
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.download.DownloadInteractor
import com.gnoemes.shikimori.domain.series.SeriesInteractor
import com.gnoemes.shikimori.domain.series.SeriesSyncInteractor
import com.gnoemes.shikimori.entity.series.domain.Track
import com.gnoemes.shikimori.entity.series.domain.TranslationType
import com.gnoemes.shikimori.entity.series.domain.Video
import com.gnoemes.shikimori.entity.series.domain.VideoHosting
import com.gnoemes.shikimori.entity.series.presentation.SeriesDownloadItem
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo
import com.gnoemes.shikimori.entity.series.presentation.TranslationViewModel
import com.gnoemes.shikimori.presentation.presenter.common.provider.CommonResourceProvider
import com.gnoemes.shikimori.presentation.presenter.common.provider.ShareResourceProvider
import com.gnoemes.shikimori.presentation.presenter.series.translations.converter.TranslationsViewModelConverter
import com.gnoemes.shikimori.utils.rx.GraphQLFallbackNotifier
import io.mockk.every
import io.mockk.mockk
import io.reactivex.Observable
import io.reactivex.Single
import io.reactivex.android.plugins.RxAndroidPlugins
import io.reactivex.plugins.RxJavaPlugins
import io.reactivex.schedulers.Schedulers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Before
import org.junit.Rule

abstract class SeriesScreenTestBase {

    @get:Rule
    val composeRule = createComposeRule()

    protected val interactor: SeriesInteractor = mockk(relaxed = true)
    protected val downloadInteractor: DownloadInteractor = mockk(relaxed = true)
    protected val settingsSource: SettingsSource = mockk(relaxed = true)
    protected val converter: TranslationsViewModelConverter = mockk()
    protected val commonResourceProvider: CommonResourceProvider = mockk(relaxed = true)
    protected val shareResourceProvider: ShareResourceProvider = mockk(relaxed = true)
    protected val tokenSource: Anime365TokenSource = mockk(relaxed = true)
    protected val seriesSyncInteractor: SeriesSyncInteractor = mockk(relaxed = true)
    protected val analyticInteractor: AnalyticInteractor = mockk(relaxed = true)
    protected val graphQLFallbackNotifier: GraphQLFallbackNotifier = mockk(relaxed = true)

    protected fun videoOf(hosting: VideoHosting) = TranslationVideo(
        videoId = 1L,
        animeId = 10L,
        episodeIndex = 1,
        language = "ru",
        author = "author",
        authorSimple = "author",
        type = TranslationType.SUB_RU,
        videoHosting = hosting,
        webPlayerUrl = null
    )

    protected fun viewModel() = SeriesViewModel(
        interactor,
        downloadInteractor,
        settingsSource,
        converter,
        commonResourceProvider,
        shareResourceProvider,
        tokenSource,
        seriesSyncInteractor,
        analyticInteractor,
        graphQLFallbackNotifier
    )

    protected fun resolvedVideoOf(hosting: VideoHosting, url: String) =
        Video(10L, 1L, "", hosting, listOf(Track("720", url)), null, null)

    protected fun nextEvent(viewModel: SeriesViewModel): SeriesEvent? =
        runBlocking { withTimeoutOrNull(1_000) { viewModel.events.first() } }

    @Before
    fun setUp() {
        RxAndroidPlugins.setInitMainThreadSchedulerHandler { Schedulers.trampoline() }
        RxAndroidPlugins.setMainThreadSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setIoSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setNewThreadSchedulerHandler { Schedulers.trampoline() }

        every { settingsSource.translationType } returns TranslationType.SUB_RU
        every { converter.convertTranslations(any(), any()) } returns listOf(
            TranslationViewModel(
                firstVideoId = 1L,
                type = TranslationType.SUB_RU,
                authors = "Kodik Author",
                description = "desc",
                videos = listOf(videoOf(VideoHosting.KODIK()), videoOf(VideoHosting.SIBNET())),
                isSameAuthor = false,
                canBeDownloaded = true,
                episodesSize = 12
            )
        )
        every { interactor.getTranslations(any(), any(), any(), any()) } returns Single.just(emptyList())
        every { converter.convertTrack(any(), any()) } answers {
            val video = firstArg<Video>()
            val track = secondArg<Track>()
            SeriesDownloadItem(video.hosting.synonymType, "${track.quality}p", track.url, video)
        }
        every { graphQLFallbackNotifier.observe() } returns Observable.never()
    }

    @After
    fun tearDown() {
        RxAndroidPlugins.reset()
        RxJavaPlugins.reset()
    }
}