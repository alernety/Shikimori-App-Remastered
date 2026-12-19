package com.gnoemes.shikimori.data.repository.series.shikimori.parser

import com.gnoemes.shikimori.entity.series.domain.Track
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("MyviParserImpl")
class MyviParserImplTest {

    private val parser = MyviParserImpl()

    @Test
    fun `decodes the playlist url out of the CreatePlayer call`() {
        val html = "<html><body><script>CreatePlayer(\"v=https%3a%2f%2fpl.myvi.top%2f123%2fmaster.m3u8\\u0026tp=video\")</script></body></html>"

        assertEquals(
            listOf(Track("unknown", "https://pl.myvi.top/123/master.m3u8")),
            parser.tracks(html)
        )
    }

    @Test
    fun `gives up on a page without the player script`() {
        assertTrue(parser.tracks("""<html><body>Video unavailable</body></html>""".trimIndent()).isEmpty())
        assertTrue(parser.tracks(null).isEmpty())
        assertTrue(parser.tracks("").isEmpty())
    }
}