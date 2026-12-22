package com.gnoemes.shikimori.presentation.presenter.series

import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.data.repository.series.smotretanime.Anime365TokenSource
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.download.DownloadInteractor
import com.gnoemes.shikimori.domain.series.SeriesInteractor
import com.gnoemes.shikimori.entity.app.domain.exceptions.HostingChallengeException
import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.entity.series.domain.Track
import com.gnoemes.shikimori.entity.series.domain.TranslationMenu
import com.gnoemes.shikimori.entity.series.domain.TranslationType
import com.gnoemes.shikimori.entity.series.domain.Video
import com.gnoemes.shikimori.entity.series.domain.VideoHosting
import com.gnoemes.shikimori.entity.series.presentation.SeriesDownloadItem
import com.gnoemes.shikimori.entity.series.presentation.SeriesNavigationData
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo
import com.gnoemes.shikimori.presentation.presenter.common.provider.CommonResourceProvider
import com.gnoemes.shikimori.presentation.presenter.common.provider.ShareResourceProvider
import com.gnoemes.shikimori.presentation.presenter.series.translations.converter.TranslationsViewModelConverter
import com.gnoemes.shikimori.presentation.view.series.SeriesView
import com.gnoemes.shikimori.utils.rx.GraphQLFallbackNotifier
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.reactivex.Single
import io.reactivex.android.plugins.RxAndroidPlugins
import io.reactivex.plugins.RxJavaPlugins
import io.reactivex.schedulers.Schedulers
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("SeriesPresenter download list")
class SeriesPresenterDownloadTest {

    private val interactor: SeriesInteractor = mockk(relaxed = true)
    private val downloadInteractor: DownloadInteractor = mockk(relaxed = true)
    private val settingsSource: SettingsSource = mockk(relaxed = true)
    private val converter: TranslationsViewModelConverter = mockk()
    private val commonResourceProvider: CommonResourceProvider = mockk(relaxed = true)
    private val shareResourceProvider: ShareResourceProvider = mockk(relaxed = true)
    private val tokenSource: Anime365TokenSource = mockk(relaxed = true)
    private val analyticInteractor: AnalyticInteractor = mockk(relaxed = true)
    private val graphQLFallbackNotifier: GraphQLFallbackNotifier = mockk(relaxed = true)
    private val view: SeriesView = mockk(relaxed = true)

    private lateinit var presenter: SeriesPresenter

    private fun translationOf(hosting: VideoHosting) = TranslationVideo(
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

    private fun videoOf(hosting: VideoHosting, url: String) =
        Video(10L, 1L, "", hosting, listOf(Track("720", url)), null, null)

    @BeforeEach
    fun setUp() {
        RxAndroidPlugins.setInitMainThreadSchedulerHandler { Schedulers.trampoline() }
        RxAndroidPlugins.setMainThreadSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setIoSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setNewThreadSchedulerHandler { Schedulers.trampoline() }

        every { settingsSource.translationType } returns TranslationType.SUB_RU
        every { converter.convertTrack(any(), any()) } answers {
            val video = firstArg<Video>()
            val track = secondArg<Track>()
            SeriesDownloadItem(video.hosting.synonymType, "${track.quality}p", track.url, video)
        }

        presenter = SeriesPresenter(
            interactor = interactor,
            downloadInteractor = downloadInteractor,
            settingsSource = settingsSource,
            converter = converter,
            commonResourceProvider = commonResourceProvider,
            shareResourceProvider = shareResourceProvider,
            tokenSource = tokenSource
        )
        presenter.analyticInteractor = analyticInteractor
        presenter.graphQLFallbackNotifier = graphQLFallbackNotifier
        presenter.navigationData = SeriesNavigationData(10L, Image("o.jpg", "p.jpg", "x96.jpg", "x48.jpg"), "name", "nameEng", null, 0, null)
        presenter.attachView(view)
    }

    @AfterEach
    fun tearDown() {
        RxAndroidPlugins.reset()
        RxJavaPlugins.reset()
    }

    @Test
    fun `several supported hostings open the picker before resolving any quality`() {
        val vk = translationOf(VideoHosting.VK())
        val sibnet = translationOf(VideoHosting.SIBNET())

        presenter.onMenuClicked(TranslationMenu.Download(listOf(vk, sibnet)))

        val picked = slot<List<TranslationVideo>>()
        val unsupported = slot<Boolean>()
        verify { view.showDownloadHostingDialog(capture(picked), capture(unsupported)) }
        assertEquals(listOf(vk, sibnet), picked.captured)
        assertFalse(unsupported.captured)
        verify(exactly = 0) { interactor.getVideo(any()) }
        verify(exactly = 0) { view.showDownloadDialog(any(), any()) }
    }

    @Test
    fun `selecting a hosting resolves only that hosting`() {
        val vk = translationOf(VideoHosting.VK())
        val sibnet = translationOf(VideoHosting.SIBNET())
        every { interactor.getVideo(sibnet) } returns Single.just(videoOf(VideoHosting.SIBNET(), "https://sb/720.m3u8"))

        presenter.onDownloadHostingSelected(sibnet)

        val shown = slot<List<SeriesDownloadItem>>()
        verify { view.showDownloadDialog("author", capture(shown)) }
        assertEquals(listOf("https://sb/720.m3u8"), shown.captured.map { it.url })
        verify(exactly = 0) { interactor.getVideo(vk) }
    }

    @Test
    fun `an unsupported hosting is dropped from the picker and raises the flag`() {
        val vk = translationOf(VideoHosting.VK())
        val sibnet = translationOf(VideoHosting.SIBNET())
        val unknown = translationOf(VideoHosting.UNKNOWN())

        presenter.onMenuClicked(TranslationMenu.Download(listOf(vk, sibnet, unknown)))

        val picked = slot<List<TranslationVideo>>()
        val unsupported = slot<Boolean>()
        verify { view.showDownloadHostingDialog(capture(picked), capture(unsupported)) }
        assertEquals(listOf(vk, sibnet), picked.captured)
        assertTrue(unsupported.captured)
    }

    @Test
    fun `when every hosting fails the not-found state replaces the empty dialog`() {
        val broken = translationOf(VideoHosting.VK())
        every { interactor.getVideo(broken) } returns Single.error(RuntimeException("parse failed"))

        presenter.onMenuClicked(TranslationMenu.Download(listOf(broken)))

        verify(exactly = 1) { view.showTracksNotFoundError() }
        verify(exactly = 0) { view.showDownloadDialog(any(), any()) }
    }

    @Test
    fun `a challenge on every hosting is reported as a challenge, not as a missing video`() {
        val challenged = translationOf(VideoHosting.VK())
        every { interactor.getVideo(challenged) } returns Single.error(HostingChallengeException())

        presenter.onMenuClicked(TranslationMenu.Download(listOf(challenged)))

        verify(exactly = 1) { view.showHostingChallengeError() }
        verify(exactly = 0) { view.showTracksNotFoundError() }
    }
}