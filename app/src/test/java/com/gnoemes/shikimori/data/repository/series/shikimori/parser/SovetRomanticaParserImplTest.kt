package com.gnoemes.shikimori.data.repository.series.shikimori.parser

import com.gnoemes.shikimori.entity.series.domain.Track
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("SovetRomanticaParserImpl")
class SovetRomanticaParserImplTest {

    private val parser = SovetRomanticaParserImpl()

    @Test
    fun `extracts the master playlist url from the player script`() {
        val html = """
            <html><body>
            <script>var playerData={"file":"https://pl.sovetromantica.com/123/master.m3u8","autoplay":1};</script>
            </body></html>
        """.trimIndent()

        assertEquals("https://pl.sovetromantica.com/123/master.m3u8", parser.getMasterPlaylistUrl(html))
    }

    @Test
    fun `reads the resolution ladder from the master playlist`() {
        val m3u = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=4000000,RESOLUTION=1920x1080
            1080/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=2000000,RESOLUTION=1280x720
            720/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=800000,RESOLUTION=854x480
            480/index.m3u8
        """.trimIndent()

        assertEquals(
            listOf(
                Track("1080", "https://pl.sovetromantica.com/123/1080/index.m3u8"),
                Track("720", "https://pl.sovetromantica.com/123/720/index.m3u8"),
                Track("480", "https://pl.sovetromantica.com/123/480/index.m3u8")
            ),
            parser.tracks(m3u, "https://pl.sovetromantica.com/123/master.m3u8")
        )
    }

    @Test
    fun `gives up on missing input`() {
        assertTrue(parser.tracks(null, "https://pl.sovetromantica.com/123/master.m3u8").isEmpty())
        assertTrue(parser.tracks("#EXTM3U\n", null).isEmpty())
        assertNull(parser.getMasterPlaylistUrl(null))
        assertTrue(parser.getMasterPlaylistUrl("""<html><body>Video unavailable</body></html>""".trimIndent()).isNullOrEmpty())
    }
}