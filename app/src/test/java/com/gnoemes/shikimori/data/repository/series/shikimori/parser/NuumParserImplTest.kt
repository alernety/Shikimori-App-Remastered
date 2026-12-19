package com.gnoemes.shikimori.data.repository.series.shikimori.parser

import com.gnoemes.shikimori.entity.series.data.NuumStreamsMetadataResponse
import com.gnoemes.shikimori.entity.series.domain.Track
import com.gnoemes.shikimori.entity.series.domain.TranslationType
import com.gnoemes.shikimori.entity.series.domain.VideoHosting
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo
import com.google.gson.Gson
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("NuumParserImpl")
class NuumParserImplTest {

    private val parser = NuumParserImpl()

    private fun translationVideo(url: String?) = TranslationVideo(
            videoId = 1L,
            animeId = 2L,
            episodeIndex = 3,
            language = "ru",
            author = "author",
            authorSimple = "author",
            type = TranslationType.VOICE_RU,
            videoHosting = VideoHosting.NUUM(),
            webPlayerUrl = url
    )

    @Test
    fun `derives the metadata url from the player url and drops the trailing slash`() {
        assertEquals(
                "https://nuum.ru/api/v2/media-containers/12345",
                parser.getMetadataUrl("https://nuum.ru/video/12345///")
        )
    }

    @Test
    fun `picks the master playlist out of the streams metadata`() {
        // recorded shape of nuum.ru/api/v2/media-containers/{id}: several media files per stream,
        // only one of them the master playlist
        val json = """
            {"result":{"media_container_streams":[
                {"stream_media":[
                    {"media_meta":{"media_archive_url":"https://cdn.nuum.ru/v/1/preview.m3u8"}},
                    {"media_meta":{"media_archive_url":"https://cdn.nuum.ru/v/1/master.m3u8"}}
                ]}
            ]}}
        """.trimIndent()

        val metadata = Gson().fromJson(json, NuumStreamsMetadataResponse::class.java)

        assertEquals("https://cdn.nuum.ru/v/1/master.m3u8", parser.getMasterPlaylistUrl(metadata))
        assertNull(parser.getMasterPlaylistUrl(null))
    }

    @Test
    fun `reads the quality ladder from the master playlist and sorts it by quality`() {
        val m3u = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=2000000,RESOLUTION=1280x720
            720/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=4000000,RESOLUTION=1920x1080
            1080/index.m3u8
        """.trimIndent()

        assertEquals(
                listOf(
                        Track("1080", "1080/index.m3u8"),
                        Track("720", "720/index.m3u8")
                ),
                parser.tracks(m3u)
        )
    }

    @Test
    fun `builds the video around the player url and the parsed tracks`() {
        val tracks = listOf(Track("720", "720/index.m3u8"))

        val video = parser.video(translationVideo("https://nuum.ru/video/12345"), tracks)

        assertEquals(2L, video.animeId)
        assertEquals(3L, video.episodeId)
        assertEquals("https://nuum.ru/video/12345", video.player)
        assertEquals(VideoHosting.NUUM(), video.hosting)
        assertEquals(tracks, video.tracks)
    }

    @Test
    fun `gives up without playlist content`() {
        assertTrue(parser.tracks(null).isEmpty())
        assertTrue(parser.tracks("").isEmpty())
    }
}