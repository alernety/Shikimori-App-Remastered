package com.gnoemes.shikimori.data.repository.series.shikimori.parser

import com.gnoemes.shikimori.entity.series.domain.Track
import com.gnoemes.shikimori.entity.series.domain.TranslationType
import com.gnoemes.shikimori.entity.series.domain.VideoHosting
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("SibnetParserImpl")
class SibnetParserImplTest {

    private val parser = SibnetParserImpl()

    private fun translationVideo(url: String?) = TranslationVideo(
            videoId = 1L,
            animeId = 2L,
            episodeIndex = 3,
            language = "ru",
            author = "author",
            authorSimple = "author",
            type = TranslationType.VOICE_RU,
            videoHosting = VideoHosting.SIBNET(),
            webPlayerUrl = url
    )

    @Test
    fun `reads the playlist url from the player script and anchors it to the sibnet host`() {
        // recorded shape: the player script assigns a root-relative playlist path
        val html = """
            <html><body>
            <script type="text/javascript">var player = {}; player.src = "/media/987654/playlist.m3u8"; player.start();</script>
            </body></html>
        """.trimIndent()

        assertEquals(
                listOf(Track("unknown", "https://video.sibnet.ru/media/987654/playlist.m3u8")),
                parser.tracks(html)
        )
    }

    @Test
    fun `builds the video around the player url and the parsed tracks`() {
        val tracks = listOf(Track("unknown", "https://video.sibnet.ru/media/987654/playlist.m3u8"))

        val video = parser.video(translationVideo("https://video.sibnet.ru/player/123"), tracks)

        assertEquals(2L, video.animeId)
        assertEquals(3L, video.episodeId)
        assertEquals("https://video.sibnet.ru/player/123", video.player)
        assertEquals(VideoHosting.SIBNET(), video.hosting)
        assertEquals(tracks, video.tracks)
    }

    @Test
    fun `gives up without a player script`() {
        assertTrue(parser.tracks(null).isEmpty())
        assertTrue(parser.tracks("").isEmpty())
        assertTrue(parser.tracks("<html><body>Видео удалено</body></html>".trimIndent()).isEmpty())
    }
}