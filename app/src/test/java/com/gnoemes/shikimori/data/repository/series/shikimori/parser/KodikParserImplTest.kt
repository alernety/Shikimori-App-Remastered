package com.gnoemes.shikimori.data.repository.series.shikimori.parser

import com.gnoemes.shikimori.entity.series.domain.Track
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("KodikParserImpl")
class KodikParserImplTest {

    private val parser = KodikParserImpl(mockk())

    @Test
    fun `collects the signed request context and the video info from the embed page`() {
        // recorded from a kodik embed page: six signed vars plus the vInfo triple
        val html = """
            <html><body><script>
            var domain = "kodik.to";
            var d_sign = "signd";
            var pd = "pdvalue";
            var pd_sign = "signpd";
            var ref = "";
            var ref_sign = "signref";
            vInfo.type = 'anime';
            vInfo.hash = 'hashvalue';
            vInfo.id = 'videoid';
            </script></body></html>
        """.trimIndent()

        assertEquals(
            mapOf(
                "d" to "kodik.to",
                "d_sign" to "signd",
                "pd" to "pdvalue",
                "pd_sign" to "signpd",
                "ref" to "",
                "ref_sign" to "signref",
                "type" to "anime",
                "hash" to "hashvalue",
                "id" to "videoid",
                "bad_user" to "false",
                "cdn_is_working" to "true",
                "info" to "{}"
            ),
            parser.linkRequestParams(html)
        )
    }

    @Test
    fun `gives up unless every signed var and the whole vInfo triple are present`() {
        val withoutPdSign = """
            <html><script>
            var domain = "kodik.to";
            var d_sign = "signd";
            var pd = "pdvalue";
            var ref = "";
            var ref_sign = "signref";
            vInfo.type = 'anime';
            vInfo.hash = 'hashvalue';
            vInfo.id = 'videoid';
            </script></html>
        """.trimIndent()

        assertTrue(parser.linkRequestParams(withoutPdSign).isEmpty())
        assertTrue(parser.linkRequestParams(null).isEmpty())
    }

    @Test
    fun `passes the parsed tracks through unchanged`() {
        val tracks = listOf(Track("720", "https://s4.kodik.to/720.m3u8"))

        assertEquals(tracks, parser.video(videoPayload(), tracks).tracks)
    }

    private fun videoPayload(): com.gnoemes.shikimori.entity.series.presentation.TranslationVideo =
        com.gnoemes.shikimori.entity.series.presentation.TranslationVideo(
            videoId = 1L,
            animeId = 2L,
            episodeIndex = 3,
            language = "ru",
            author = "author",
            authorSimple = "author",
            type = com.gnoemes.shikimori.entity.series.domain.TranslationType.VOICE_RU,
            videoHosting = com.gnoemes.shikimori.entity.series.domain.VideoHosting.KODIK(),
            webPlayerUrl = "https://kodik.to/embed/123"
        )
}