package com.gnoemes.shikimori.data.local.services.impl

import android.util.Log
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class VideoFileDownloaderTest {

    private val server = MockWebServer()
    private val downloader = VideoFileDownloader()

    @TempDir
    lateinit var tempDir: File

    @BeforeEach
    fun setup() {
        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0
        every { Log.e(any(), any(), any()) } returns 0
        server.start()
    }

    @AfterEach
    fun teardown() {
        server.shutdown()
        unmockkAll()
    }

    private fun progress(allow: (Int) -> Boolean = { true }) = object : VideoFileDownloader.Progress {
        override fun onProgress(percent: Int) = allow(percent)
    }

    @Test
    fun `plain file bytes land in the target`() {
        val body = "video-bytes".repeat(5000)
        server.enqueue(MockResponse().setBody(body))

        val target = File(tempDir, "out.mp4")
        val result = downloader.download(server.url("/video.mp4").toString(), emptyMap(), target, progress())

        assertTrue(result)
        assertEquals(body, target.readText())
    }

    @Test
    fun `media playlist segments concatenate in order`() {
        server.enqueue(MockResponse().setBody("#EXTM3U\n#EXTINF:5.0,\nseg1.ts\n#EXTINF:5.0,\nseg2.ts\n"))
        server.enqueue(MockResponse().setBody("FIRST"))
        server.enqueue(MockResponse().setBody("SECOND"))

        val target = File(tempDir, "out.ts")
        val result = downloader.download(server.url("/playlist.m3u8").toString(), emptyMap(), target, progress())

        assertTrue(result)
        assertEquals("FIRSTSECOND", target.readText())
    }

    @Test
    fun `master playlist follows the first variant`() {
        server.enqueue(MockResponse().setBody("#EXTM3U\n#EXT-X-STREAM-INF:PROGRAM-ID=1,BANDWIDTH=1000\nvariant/playlist.m3u8\n"))
        server.enqueue(MockResponse().setBody("#EXTM3U\n#EXTINF:5.0,\na.ts\n#EXTINF:5.0,\nb.ts\n"))
        server.enqueue(MockResponse().setBody("A"))
        server.enqueue(MockResponse().setBody("B"))

        val target = File(tempDir, "out.ts")
        val result = downloader.download(server.url("/master.m3u8").toString(), emptyMap(), target, progress())

        assertTrue(result)
        assertEquals("AB", target.readText())
    }

    @Test
    fun `progress returning false aborts and deletes the target`() {
        server.enqueue(MockResponse().setBody("data"))

        val target = File(tempDir, "out.mp4")
        val result = downloader.download(server.url("/file.mp4").toString(), emptyMap(), target, progress { false })

        assertFalse(result)
        assertFalse(target.exists())
    }

    @Test
    fun `http error returns false and leaves no file`() {
        server.enqueue(MockResponse().setResponseCode(404))

        val target = File(tempDir, "out.mp4")
        val result = downloader.download(server.url("/missing.mp4").toString(), emptyMap(), target, progress())

        assertFalse(result)
        assertFalse(target.exists())
    }
}