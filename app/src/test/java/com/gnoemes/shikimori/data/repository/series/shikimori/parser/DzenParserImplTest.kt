package com.gnoemes.shikimori.data.repository.series.shikimori.parser

import com.gnoemes.shikimori.entity.series.domain.Track
import com.gnoemes.shikimori.entity.series.domain.TranslationType
import com.gnoemes.shikimori.entity.series.domain.VideoHosting
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("DzenParserImpl")
class DzenParserImplTest {

    private val parser = DzenParserImpl()

    private fun translationVideo(url: String?) = TranslationVideo(
            videoId = 1L,
            animeId = 2L,
            episodeIndex = 3,
            language = "ru",
            author = "author",
            authorSimple = "author",
            type = TranslationType.VOICE_RU,
            videoHosting = VideoHosting.DZEN(),
            webPlayerUrl = url
    )

    @Test
    fun `reads the progressive ladder from the params block and keeps only known qualities`() {
        // recorded shape: the first _params block is unrelated, the streams live in the second one;
        // adaptive and url-less entries are not files the quality menu can play
        val html = """
            <html><body><script>
            var _params={"locale":"ru"};
            var _params={"ssrData":{"exportResponse":{"content":{"streams":[
            {"url":"https://st.dzen.ru/v1/1080.mp4","type":"fullhd"},
            {"url":"https://st.dzen.ru/v1/720.mp4","type":"high"},
            {"url":"https://st.dzen.ru/v1/480.mp4","type":"medium"},
            {"url":"https://st.dzen.ru/v1/adaptive.m3u8","type":"hls"},
            {"url":null,"type":"high"}
            ]}}}};
            </script></body></html>
        """.trimIndent()

        assertEquals(
                listOf(
                        Track("1080", "https://st.dzen.ru/v1/1080.mp4"),
                        Track("720", "https://st.dzen.ru/v1/720.mp4"),
                        Track("480", "https://st.dzen.ru/v1/480.mp4")
                ),
                parser.tracks(html)
        )
    }

    @Test
    fun `builds the video around the player url and the parsed tracks`() {
        val tracks = listOf(Track("720", "https://st.dzen.ru/v1/720.mp4"))

        val video = parser.video(translationVideo("https://dzen.ru/embed/123"), tracks)

        assertEquals(2L, video.animeId)
        assertEquals(3L, video.episodeId)
        assertEquals("https://dzen.ru/embed/123", video.player)
        assertEquals(VideoHosting.DZEN(), video.hosting)
        assertEquals(tracks, video.tracks)
    }

    @Test
    fun `gives up without a params block holding streams`() {
        assertTrue(parser.tracks(null).isEmpty())
        assertTrue(parser.tracks("").isEmpty())
        assertTrue(parser.tracks("<html><body>Видео недоступно</body></html>".trimIndent()).isEmpty())
        assertTrue(parser.tracks("""<script>var _params={"locale":"ru"};</script>""".trimIndent()).isEmpty())
    }
}