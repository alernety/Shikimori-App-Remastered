package com.gnoemes.shikimori.data.repository.series.shikimori.parser

import android.util.Base64
import com.gnoemes.shikimori.entity.series.domain.Track
import com.gnoemes.shikimori.entity.series.domain.TranslationType
import com.gnoemes.shikimori.entity.series.domain.VideoHosting
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo
import io.mockk.every
import io.mockk.mockkStatic
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("MatreshkaParserImpl")
class MatreshkaParserImplTest {

    private val parser = MatreshkaParserImpl()

    private fun translationVideo(url: String?) = TranslationVideo(
            videoId = 1L,
            animeId = 2L,
            episodeIndex = 3,
            language = "ru",
            author = "author",
            authorSimple = "author",
            type = TranslationType.VOICE_RU,
            videoHosting = VideoHosting.MATRESHKA(),
            webPlayerUrl = url
    )

    @BeforeEach
    fun stubBase64() {
        mockkStatic(Base64::class)
        every { Base64.decode(any<String>(), any()) } answers { java.util.Base64.getDecoder().decode(firstArg<String>()) }
    }

    private fun playlistUrl(description: String) =
            "https://cdn.matreshka.tv/hm/chan/${java.util.Base64.getEncoder().encodeToString(description.toByteArray())}/master.m3u8?expires=1700000000&md5=abc"

    @Test
    fun `keeps one h264 playlist per quality and drops av1, adaptive and duplicates`() {
        // recorded shape: the nuxt payload escapes every slash, and a video with an av1 encode
        // carries the same qualities under both codecs
        val h264_720 = playlistUrl("""{"id":"a","codec":"h264","userQuality":[720]}""")
        val h264_1080 = playlistUrl("""{"id":"b","codec":"h264","userQuality":[1080]}""")
        val av1_720 = playlistUrl("""{"id":"c","codec":"av1","userQuality":[720]}""")
        val adaptive = playlistUrl("""{"id":"d","codec":"h264","userQuality":[]}""")
        val h264_720_dup = playlistUrl("""{"id":"e","codec":"h264","userQuality":[720]}""")

        val html = """
            <html><body><script>
            window.__NUXT__={"props":{"video":{"playlists":["${h264_720.replace("/", "\\u002F")}","${av1_720.replace("/", "\\u002F")}","${h264_1080.replace("/", "\\u002F")}","${adaptive.replace("/", "\\u002F")}","${h264_720_dup.replace("/", "\\u002F")}"]}}};
            </script></body></html>
        """.trimIndent()

        assertEquals(
                listOf(
                        Track("1080", h264_1080),
                        Track("720", h264_720)
                ),
                parser.tracks(html)
        )
    }

    @Test
    fun `builds the video around the player url and the parsed tracks`() {
        val tracks = listOf(Track("720", "https://cdn.matreshka.tv/hm/chan/x/master.m3u8"))

        val video = parser.video(translationVideo("https://matreshka.tv/embed/video/123"), tracks)

        assertEquals(2L, video.animeId)
        assertEquals(3L, video.episodeId)
        assertEquals("https://matreshka.tv/embed/video/123", video.player)
        assertEquals(VideoHosting.MATRESHKA(), video.hosting)
        assertEquals(tracks, video.tracks)
    }

    @Test
    fun `gives up without stream urls in the page`() {
        assertTrue(parser.tracks(null).isEmpty())
        assertTrue(parser.tracks("").isEmpty())
        assertTrue(parser.tracks("<html><body>Видео удалено</body></html>".trimIndent()).isEmpty())
    }
}