package com.gnoemes.shikimori.ui.series

import com.gnoemes.shikimori.entity.app.domain.exceptions.HostingChallengeException
import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.entity.download.DownloadVideoData
import com.gnoemes.shikimori.entity.series.domain.PlayerType
import com.gnoemes.shikimori.entity.series.domain.Track
import com.gnoemes.shikimori.entity.series.domain.TranslationMenu
import com.gnoemes.shikimori.entity.series.domain.Video
import com.gnoemes.shikimori.entity.series.domain.VideoHosting
import com.gnoemes.shikimori.entity.series.presentation.SeriesNavigationData
import io.mockk.every
import io.mockk.slot
import io.mockk.verify
import io.reactivex.Completable
import io.reactivex.Single
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SeriesScreenDownloadTest : SeriesScreenTestBase() {

    @Test
    fun `several supported hostings open the picker before resolving any quality`() {
        val vk = videoOf(VideoHosting.VK())
        val sibnet = videoOf(VideoHosting.SIBNET())
        val viewModel = viewModel()

        viewModel.onMenuClicked(TranslationMenu.Download(listOf(vk, sibnet)))

        val event = nextEvent(viewModel)
        assertTrue(event is SeriesEvent.ShowDownloadHostingDialog)
        event as SeriesEvent.ShowDownloadHostingDialog
        assertEquals(listOf(vk, sibnet), event.videos)
        assertFalse(event.hasUnsupported)
        verify(exactly = 0) { interactor.getVideo(any()) }
        assertNull(nextEvent(viewModel))
    }

    @Test
    fun `selecting a hosting resolves only that hosting`() {
        val vk = videoOf(VideoHosting.VK())
        val sibnet = videoOf(VideoHosting.SIBNET())
        every { interactor.getVideo(sibnet) } returns Single.just(resolvedVideoOf(VideoHosting.SIBNET(), "https://sb/720.m3u8"))
        val viewModel = viewModel()

        viewModel.onDownloadHostingSelected(sibnet)

        val event = nextEvent(viewModel)
        assertTrue(event is SeriesEvent.ShowDownloadDialog)
        event as SeriesEvent.ShowDownloadDialog
        assertEquals("author", event.title)
        assertEquals(listOf("https://sb/720.m3u8"), event.items.map { it.url })
        verify(exactly = 0) { interactor.getVideo(vk) }
    }

    @Test
    fun `an unsupported hosting is dropped from the picker and raises the flag`() {
        val vk = videoOf(VideoHosting.VK())
        val sibnet = videoOf(VideoHosting.SIBNET())
        val unknown = videoOf(VideoHosting.UNKNOWN())
        val viewModel = viewModel()

        viewModel.onMenuClicked(TranslationMenu.Download(listOf(vk, sibnet, unknown)))

        val event = nextEvent(viewModel)
        assertTrue(event is SeriesEvent.ShowDownloadHostingDialog)
        event as SeriesEvent.ShowDownloadHostingDialog
        assertEquals(listOf(vk, sibnet), event.videos)
        assertTrue(event.hasUnsupported)
    }

    @Test
    fun `when every hosting fails the not-found state replaces the empty dialog`() {
        val broken = videoOf(VideoHosting.VK())
        every { interactor.getVideo(broken) } returns Single.error(RuntimeException("parse failed"))
        val viewModel = viewModel()

        viewModel.onMenuClicked(TranslationMenu.Download(listOf(broken)))

        assertTrue(nextEvent(viewModel) is SeriesEvent.ShowTracksNotFoundError)
        assertNull(nextEvent(viewModel))
    }

    @Test
    fun `a challenge on every hosting is reported as a challenge, not as a missing video`() {
        val challenged = videoOf(VideoHosting.VK())
        every { interactor.getVideo(challenged) } returns Single.error(HostingChallengeException())
        val viewModel = viewModel()

        viewModel.onMenuClicked(TranslationMenu.Download(listOf(challenged)))

        assertTrue(nextEvent(viewModel) is SeriesEvent.ShowHostingChallengeError)
        assertNull(nextEvent(viewModel))
    }

    @Test
    fun `download dialog leaves tokenless anime365 out of the list`() {
        every { tokenSource.getToken() } returns null
        val smotret = videoOf(VideoHosting.SMOTRET_ANIME())
        val kodik = videoOf(VideoHosting.KODIK()).copy(videoId = 2L)
        every { interactor.getVideo(kodik) } returns Single.just(resolvedVideoOf(VideoHosting.KODIK(), "u"))
        val viewModel = viewModel()

        viewModel.onMenuClicked(TranslationMenu.Download(listOf(smotret, kodik)))

        val event = nextEvent(viewModel)
        assertTrue(event is SeriesEvent.ShowDownloadDialog)
        event as SeriesEvent.ShowDownloadDialog
        assertEquals("author", event.title)
        assertEquals(1, event.items.size)
        verify(exactly = 0) { interactor.getVideo(smotret) }
    }

    @Test
    fun `download dialog stays silent when every video is a tokenless anime365`() {
        every { tokenSource.getToken() } returns null
        val viewModel = viewModel()

        viewModel.onMenuClicked(TranslationMenu.Download(listOf(videoOf(VideoHosting.SMOTRET_ANIME()))))

        assertNull(nextEvent(viewModel))
        verify(exactly = 0) { interactor.getVideo(any()) }
    }

    @Test
    fun `download dialog keeps anime365 once a token exists`() {
        every { tokenSource.getToken() } returns "tok"
        val smotret = videoOf(VideoHosting.SMOTRET_ANIME())
        every { interactor.getVideo(smotret) } returns Single.just(resolvedVideoOf(VideoHosting.SMOTRET_ANIME(), "u"))
        val viewModel = viewModel()

        viewModel.onMenuClicked(TranslationMenu.Download(listOf(smotret)))

        val event = nextEvent(viewModel)
        assertTrue(event is SeriesEvent.ShowDownloadDialog)
        verify(exactly = 1) { interactor.getVideo(smotret) }
    }

    @Test
    fun `download keeps the KODIK playlist url untouched`() {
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
        every { settingsSource.downloadFolder } returns "/storage/emulated/0/Download"
        val dataSlot = slot<DownloadVideoData>()
        every { downloadInteractor.downloadVideo(capture(dataSlot)) } returns Completable.complete()
        val viewModel = viewModel()
        viewModel.start(
            SeriesNavigationData(10L, Image("o.jpg", "p.jpg", "x96.jpg", "x48.jpg"), "name", "nameEng", null, 12, 1)
        )

        viewModel.onTrackForDownloadSelected(url, video)
        viewModel.onStoragePermissionsAccepted()

        assertEquals(url, dataSlot.captured.link)
    }

    @Test
    fun `opening the external player marks the episode watched`() {
        every { settingsSource.playerType } returns PlayerType.EXTERNAL
        every { settingsSource.isAskForPlayer } returns false
        val video = videoOf(VideoHosting.KODIK())
        every { interactor.getVideo(video) } returns Single.just(resolvedVideoOf(VideoHosting.KODIK(), "https://u"))
        val watched = AtomicBoolean(false)
        every { seriesSyncInteractor.setEpisodeWatched(any(), any(), any(), any()) } answers {
            Completable.timer(200, TimeUnit.MILLISECONDS).doOnComplete { watched.set(true) }
        }
        val viewModel = viewModel()
        viewModel.start(
            SeriesNavigationData(10L, Image("o.jpg", "p.jpg", "x96.jpg", "x48.jpg"), "name", "nameEng", null, 12, 1)
        )

        viewModel.onHostingClicked(video)
        Thread.sleep(400)

        assertTrue(watched.get())
    }
}