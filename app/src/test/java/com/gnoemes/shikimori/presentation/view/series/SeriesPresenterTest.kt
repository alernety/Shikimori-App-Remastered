package com.gnoemes.shikimori.presentation.view.series

import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.data.repository.series.smotretanime.Anime365TokenSource
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.download.DownloadInteractor
import com.gnoemes.shikimori.domain.series.SeriesInteractor
import com.gnoemes.shikimori.domain.series.SeriesSyncInteractor
import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.entity.download.DownloadVideoData
import com.gnoemes.shikimori.entity.series.domain.PlayerType
import com.gnoemes.shikimori.entity.series.domain.Track
import com.gnoemes.shikimori.entity.series.domain.TranslationMenu
import com.gnoemes.shikimori.entity.series.domain.TranslationType
import com.gnoemes.shikimori.entity.series.domain.Video
import com.gnoemes.shikimori.entity.series.domain.VideoHosting
import com.gnoemes.shikimori.entity.series.presentation.SeriesDownloadItem
import com.gnoemes.shikimori.entity.series.presentation.SeriesNavigationData
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo
import com.gnoemes.shikimori.presentation.presenter.series.SeriesPresenter
import com.gnoemes.shikimori.presentation.presenter.common.provider.CommonResourceProvider
import com.gnoemes.shikimori.presentation.presenter.common.provider.ShareResourceProvider
import com.gnoemes.shikimori.presentation.presenter.series.translations.converter.TranslationsViewModelConverter
import com.gnoemes.shikimori.utils.rx.GraphQLFallbackNotifier
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.reactivex.Completable
import io.reactivex.Single
import io.reactivex.android.plugins.RxAndroidPlugins
import io.reactivex.schedulers.Schedulers
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import ru.terrakok.cicerone.Router
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

@DisplayName("SeriesPresenter")
class SeriesPresenterTest {


    private val interactor: SeriesInteractor = mockk()
    private val downloadInteractor: DownloadInteractor = mockk()
    private val settingsSource: SettingsSource = mockk()
    private val converter: TranslationsViewModelConverter = mockk()
    private val commonResourceProvider: CommonResourceProvider = mockk()
    private val shareResourceProvider: ShareResourceProvider = mockk()
    private val tokenSource: Anime365TokenSource = mockk()
    private val seriesSyncInteractor: SeriesSyncInteractor = mockk()
    private val analyticInteractor: AnalyticInteractor = mockk(relaxed = true)
    private val router: Router = mockk(relaxed = true)
    private val graphQLFallbackNotifier: GraphQLFallbackNotifier = mockk(relaxed = true)


    private val view: SeriesView = mockk(relaxed = true)


    private lateinit var presenter: SeriesPresenter


    private val translationVideo = TranslationVideo(
        videoId = 1L,
        animeId = 1L,
        episodeIndex = 1,
        language = "ru",
        author = "Test Author",
        authorSimple = "Test",
        type = TranslationType.VOICE_RU,
        videoHosting = VideoHosting.SMOTRET_ANIME(),
        webPlayerUrl = null
    )

    @BeforeEach
    fun setup() {
        RxAndroidPlugins.setInitMainThreadSchedulerHandler { Schedulers.trampoline() }

        every { settingsSource.translationType } returns TranslationType.VOICE_RU
        every { settingsSource.useLocalTranslationSettings } returns false
        every { settingsSource.playerType } returns PlayerType.EXTERNAL
        every { settingsSource.isAskForPlayer } returns false
        every { settingsSource.isExternalBestQuality } returns false
        every { settingsSource.isAutoIncrement } returns false

        every { interactor.getTranslations(any(), any(), any(), any()) } returns Single.just(emptyList())
        every { converter.convertTranslations(any(), any()) } returns emptyList()

        presenter = SeriesPresenter(
            interactor = interactor,
            downloadInteractor = downloadInteractor,
            settingsSource = settingsSource,
            converter = converter,
            commonResourceProvider = commonResourceProvider,
            shareResourceProvider = shareResourceProvider,
            tokenSource = tokenSource
        )

        presenter.seriesSyncInteractor = seriesSyncInteractor
        presenter.analyticInteractor = analyticInteractor
        presenter.localRouter = router
        presenter.graphQLFallbackNotifier = graphQLFallbackNotifier

        presenter.navigationData = SeriesNavigationData(
            animeId = 1L,
            image = Image(null, null, null, null),
            name = "Test Anime",
            nameEng = "test_anime",
            rateId = 1L,
            episodesAired = 12,
            episode = 1
        )

        val selectedVideoField = SeriesPresenter::class.java.getDeclaredField("selectedVideo")
        selectedVideoField.isAccessible = true
        selectedVideoField.set(presenter, translationVideo)

        presenter.attachView(view)
    }

    @AfterEach
    fun teardown() {
        RxAndroidPlugins.reset()
    }

    @Test
    fun `setEpisodeWatched should complete even after view detachment during external player navigation`() {
        val watchedCompleted = AtomicBoolean(false)

        every {
            seriesSyncInteractor.setEpisodeWatched(any(), any(), any(), any())
        } answers {
            Completable
                .timer(200, TimeUnit.MILLISECONDS)
                .doOnComplete { watchedCompleted.set(true) }
        }

        presenter.openExternalPlayer("test_payload")

        presenter.detachView(view)

        Thread.sleep(500)

        assertTrue(watchedCompleted.get()) {
            "setEpisodeWatched should complete even after view detachment. " +
            "Before fix: compositeDisposable.clear() cancels the async chain " +
            "(Room DB insert / network API call never completes). " +
            "After fix: the operation should survive view detachment."
        }
    }

    @Test
    fun `onTrackForDownloadSelected should keep the KODIK url untouched`() {
        val url = "https://aniqit.com/playlist/720.mp4/master.m3u8"
        val video = Video(
            animeId = 1L,
            episodeId = 1L,
            player = "https://aniqit.com",
            hosting = VideoHosting.KODIK(),
            tracks = listOf(Track(quality = "720", url = url)),
            subAss = null,
            subVtt = null
        )

        val dataSlot = slot<DownloadVideoData>()
        every { settingsSource.downloadFolder } returns "/storage/emulated/0/Download"
        every { downloadInteractor.downloadVideo(capture(dataSlot)) } returns Completable.complete()

        presenter.onTrackForDownloadSelected(url, video)
        presenter.onStoragePermissionsAccepted()

        assertEquals(url, dataSlot.captured.link)
    }

    @Test
    fun `showDownloadDialog leaves tokenless anime365 out of the download list`() {
        every { tokenSource.getToken() } returns null
        val kodikVideo = translationVideo.copy(videoId = 2L, videoHosting = VideoHosting.KODIK())
        val resolved = Video(
            animeId = 1L,
            episodeId = 1L,
            player = "https://aniqit.com",
            hosting = VideoHosting.KODIK(),
            tracks = listOf(Track(quality = "720", url = "u")),
            subAss = null,
            subVtt = null
        )
        val item = mockk<SeriesDownloadItem>()
        every { interactor.getVideo(kodikVideo) } returns Single.just(resolved)
        every { converter.convertTrack(resolved, any()) } returns item

        presenter.onMenuClicked(TranslationMenu.Download(listOf(translationVideo, kodikVideo)))

        verify(exactly = 0) { interactor.getVideo(translationVideo) }
        verify(exactly = 1) { view.showDownloadDialog("Test Author", listOf(item)) }
    }

    @Test
    fun `showDownloadDialog stays silent when every video is a tokenless anime365`() {
        every { tokenSource.getToken() } returns null

        presenter.onMenuClicked(TranslationMenu.Download(listOf(translationVideo)))

        verify(exactly = 0) { interactor.getVideo(any()) }
        verify(exactly = 0) { view.showDownloadDialog(any(), any()) }
    }

    @Test
    fun `showDownloadDialog keeps anime365 once a token exists`() {
        every { tokenSource.getToken() } returns "tok"
        val resolved = Video(
            animeId = 1L,
            episodeId = 1L,
            player = "https://smotret-anime.org",
            hosting = VideoHosting.SMOTRET_ANIME(),
            tracks = listOf(Track(quality = "720", url = "u")),
            subAss = null,
            subVtt = null
        )
        val item = mockk<SeriesDownloadItem>()
        every { interactor.getVideo(translationVideo) } returns Single.just(resolved)
        every { converter.convertTrack(resolved, any()) } returns item

        presenter.onMenuClicked(TranslationMenu.Download(listOf(translationVideo)))

        verify(exactly = 1) { interactor.getVideo(translationVideo) }
        verify(exactly = 1) { view.showDownloadDialog("Test Author", listOf(item)) }
    }
}
