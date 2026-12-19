package com.gnoemes.shikimori.data.repository.series.shikimori.parser

import com.gnoemes.shikimori.entity.series.domain.Track
import com.gnoemes.shikimori.entity.series.domain.TranslationType
import com.gnoemes.shikimori.entity.series.domain.VideoHosting
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("CdaParserImpl")
class CdaParserImplTest {

    private val parser = CdaParserImpl()

    private fun translationVideo(url: String?) = TranslationVideo(
            videoId = 1L,
            animeId = 2L,
            episodeIndex = 3,
            language = "ru",
            author = "author",
            authorSimple = "author",
            type = TranslationType.VOICE_RU,
            videoHosting = VideoHosting.CDA(),
            webPlayerUrl = url
    )

    @Test
    fun `reads the manifest url out of the player_data attribute`() {
        // recorded shape: the player page keeps its configuration in a player_data attribute and
        // "file" is long gone, the manifest is what the api answers with
        val html = """
            <html><body>
            <div class="brdPlayer"><div player_data='{"video":{"id":"123","qualities":{"360p":"a","480p":"b","720p":"c","1080p":"d"},"ts":1,"hash2":"e","manifest":"https://www.cda.pl/manifest/123.mpd"}}'></div></div>
            </body></html>
        """.trimIndent()

        assertEquals("https://www.cda.pl/manifest/123.mpd", parser.getManifestUrl(html))
    }

    @Test
    fun `reads the quality ladder from the manifest and points every track at the audio file`() {
        // recorded shape of the dash manifest: video-only representations plus a separate audio one
        val manifest = """
            <?xml version="1.0"?>
            <MPD type="static"><Period>
            <AdaptationSet contentType="video">
            <Representation id="1" height="1080" bandwidth="4000000"><BaseURL>1080.mp4</BaseURL></Representation>
            <Representation id="2" height="720" bandwidth="2000000"><BaseURL>720.mp4</BaseURL></Representation>
            </AdaptationSet>
            <AdaptationSet contentType="audio">
            <Representation id="3" bandwidth="128000"><BaseURL>audio.mp4</BaseURL></Representation>
            </AdaptationSet>
            </Period></MPD>
        """.trimIndent()

        assertEquals(
                listOf(
                        Track("1080", "https://www.cda.pl/manifest/1080.mp4", "https://www.cda.pl/manifest/audio.mp4"),
                        Track("720", "https://www.cda.pl/manifest/720.mp4", "https://www.cda.pl/manifest/audio.mp4")
                ),
                parser.tracks(manifest, "https://www.cda.pl/manifest/123.mpd")
        )
    }

    @Test
    fun `builds the video around the player url and the parsed tracks`() {
        val tracks = listOf(Track("720", "https://www.cda.pl/manifest/720.mp4", "https://www.cda.pl/manifest/audio.mp4"))

        val video = parser.video(translationVideo("https://www.cda.pl/video/123"), tracks)

        assertEquals(2L, video.animeId)
        assertEquals(3L, video.episodeId)
        assertEquals("https://www.cda.pl/video/123", video.player)
        assertEquals(VideoHosting.CDA(), video.hosting)
        assertEquals(tracks, video.tracks)
    }

    @Test
    fun `gives up without a player element or a manifest`() {
        assertNull(parser.getManifestUrl(null))
        assertNull(parser.getManifestUrl("<html><body>Видео удалено</body></html>".trimIndent()))

        assertTrue(parser.tracks(null, "https://www.cda.pl/manifest/123.mpd").isEmpty())
        assertTrue(parser.tracks("<MPD/>", null).isEmpty())
    }
}