package com.gnoemes.shikimori.data.repository.series.shikimori.parser

import com.gnoemes.shikimori.entity.series.domain.Track
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("OkParserImpl")
class OkParserImplTest {

    private val parser = OkParserImpl()

    @Test
    fun `reads the progressive ladder from the player element and drops unknown qualities`() {
        // recorded from the ok.ru watch page: metadata nested as an object, one rendition per name
        val html = """
            <html><body>
            <div data-module="OKVideo" data-options='{"flashvars":{"metadata":{"videos":[
            {"name":"full","url":"https://vod.ok.ru/1080.m3u8"},
            {"name":"hd","url":"https://vod.ok.ru/720.m3u8"},
            {"name":"sd","url":"https://vod.ok.ru/480.m3u8"},
            {"name":"mobile","url":"https://vod.ok.ru/144.m3u8"},
            {"name":"unknown","url":"https://vod.ok.ru/skip.m3u8"}]}}}'></div>
            </body></html>
        """.trimIndent()

        assertEquals(
            listOf(
                Track("1080", "https://vod.ok.ru/1080.m3u8"),
                Track("720", "https://vod.ok.ru/720.m3u8"),
                Track("480", "https://vod.ok.ru/480.m3u8"),
                Track("144", "https://vod.ok.ru/144.m3u8")
            ),
            parser.tracks(html)
        )
    }

    @Test
    fun `gives up on a page without a player element`() {
        // a blocked video still answers 200 with the message in the body and no player
        assertTrue(parser.tracks("""<html><body>Видео заблокировано из-за нарушений авторских прав</body></html>""".trimIndent()).isEmpty())
        assertTrue(parser.tracks(null).isEmpty())
    }

    @Test
    fun `reads the full ladder from the master playlist and resolves relative variant uris`() {
        // recorded shape of ok.ru ondemandHls: LENIENT parse, non-standard QUALITY= attribute present
        val master = "https://vod.ok.ru/vod/123/master.m3u8"
        val m3u = """
            #EXTM3U
            #EXT-X-INDEPENDENT-SEGMENTS
            #EXT-X-STREAM-INF:BANDWIDTH=4000000,RESOLUTION=1920x1080,QUALITY=fullhd
            1080/playlist.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=2000000,RESOLUTION=1280x720,QUALITY=high
            720/playlist.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=500000,RESOLUTION=640x360,QUALITY=medium
            360/playlist.m3u8
        """.trimIndent()

        assertEquals(
            listOf(
                Track("1080", "https://vod.ok.ru/vod/123/1080/playlist.m3u8"),
                Track("720", "https://vod.ok.ru/vod/123/720/playlist.m3u8"),
                Track("360", "https://vod.ok.ru/vod/123/360/playlist.m3u8")
            ),
            parser.tracks(m3u, master)
        )
    }

    @Test
    fun `gives up when there is no master playlist`() {
        assertTrue(parser.tracks(null, null).isEmpty())
        assertTrue(parser.tracks("#EXTM3U\n", null).isEmpty())
    }
}