package com.gnoemes.shikimori.data.repository.series.shikimori.parser

import android.net.Uri
import com.google.gson.Gson
import com.gnoemes.shikimori.entity.series.data.anime365.Anime365VideoResponse
import com.gnoemes.shikimori.entity.series.domain.Track
import com.gnoemes.shikimori.entity.series.domain.TranslationType
import com.gnoemes.shikimori.entity.series.domain.VideoHosting
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Anime365ParserImpl")
class Anime365ParserImplTest {

    private val parser = Anime365ParserImpl()

    private fun stubHost(host: String) {
        val uri = mockk<Uri>()
        every { uri.host } returns host
        mockkStatic(Uri::class)
        every { Uri.parse(any()) } returns uri
    }

    private fun translationVideo(url: String?) = TranslationVideo(
            videoId = 1L,
            animeId = 2L,
            episodeIndex = 3,
            language = "ru",
            author = "author",
            authorSimple = "author",
            type = TranslationType.VOICE_RU,
            videoHosting = VideoHosting.SMOTRET_ANIME(),
            webPlayerUrl = url
    )

    private fun response(json: String) = Gson().fromJson(json, Anime365VideoResponse::class.java)

    @Test
    fun `takes the first non-blank url per quality, drops streams without one, sorts descending`() {
        val json = """
            {"data":{"embedUrl":"x","subtitlesUrl":null,"stream":[
                {"height":1080,"urls":["https://cdn.a/1080.mp4","https://cdn.a/1080b.mp4"]},
                {"height":720,"urls":[null,"https://cdn.a/720.mp4"]},
                {"height":480,"urls":["https://cdn.a/480.mp4"]},
                {"height":360,"urls":[]}
            ]},"error":null}
        """.trimIndent()

        assertEquals(
                listOf(
                        Track("1080", "https://cdn.a/1080.mp4"),
                        Track("720", "https://cdn.a/720.mp4"),
                        Track("480", "https://cdn.a/480.mp4")
                ),
                parser.tracks(response(json))
        )
    }

    @Test
    fun `answers no tracks and no subtitles for the api error object`() {
        // recorded shape: anime365 reports "not logged in" and "no subscription" alike as a 200
        // carrying an error object instead of data
        val json = """{"data":null,"error":{"code":401,"message":"not logged in"}}"""

        assertTrue(parser.tracks(response(json)).isEmpty())
        assertNull(parser.subtitles(response(json), "http://smotret-anime.org/translations/embed/828439"))
    }

    @Test
    fun `builds the api url from the embed link host and token`() {
        stubHost("smotret-anime.org")

        assertEquals(
                "https://smotret-anime.org/api/translations/embed/828439?access_token=tok",
                parser.apiUrl("http://smotret-anime.org/translations/embed/828439", "tok")
        )
    }

    @Test
    fun `produces no api url without a token or without an embed id`() {
        stubHost("smotret-anime.net")

        assertNull(parser.apiUrl("http://smotret-anime.net/translations/embed/828439", null))
        assertNull(parser.apiUrl("http://smotret-anime.net/translations/embed/828439", " "))
        assertNull(parser.apiUrl("http://smotret-anime.net/watch/anime/123", "tok"))
    }

    @Test
    fun `joins the relative subtitles path to the embed host`() {
        stubHost("smotret-anime.org")

        assertEquals(
                "https://smotret-anime.org/subs/828439.vtt",
                parser.subtitles(response("""{"data":{"subtitlesUrl":"/subs/828439.vtt"}}"""), "http://smotret-anime.org/translations/embed/828439")
        )
    }

    @Test
    fun `the no-token path produces a video with no tracks and no subtitles`() {
        // what the repository hands the web player when there is no token: no tracks, no crash
        val video = parser.video(translationVideo("http://smotret-anime.org/translations/embed/828439"), emptyList(), null)

        assertTrue(video.tracks.isEmpty())
        assertNull(video.subAss)
        assertNull(video.subVtt)
    }

    @Test
    fun `builds the video around the player url, tracks and subtitles`() {
        val tracks = listOf(Track("720", "https://cdn.a/720.mp4"))

        val video = parser.video(translationVideo("http://smotret-anime.org/translations/embed/828439"), tracks, "https://smotret-anime.org/subs/828439.vtt")

        assertEquals(2L, video.animeId)
        assertEquals(3L, video.episodeId)
        assertEquals("http://smotret-anime.org/translations/embed/828439", video.player)
        assertEquals(tracks, video.tracks)
        assertEquals("https://smotret-anime.org/subs/828439.vtt", video.subAss)
    }
}