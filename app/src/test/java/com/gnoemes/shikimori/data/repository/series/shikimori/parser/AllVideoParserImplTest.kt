package com.gnoemes.shikimori.data.repository.series.shikimori.parser

import com.gnoemes.shikimori.entity.series.domain.Track
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("AllVideoParserImpl")
class AllVideoParserImplTest {

    private val parser = AllVideoParserImpl()

    @Test
    fun `reads the file ladder from the player script and sorts it by quality`() {
        val html = """
            <html><body>
            <script>var isMobile = false; file:"[480p]https://fs.csst.online/1/480.mp4,[1080p]https://fs.csst.online/1/1080.mp4,[720p]https://fs.csst.online/1/720.mp4";</script>
            </body></html>
        """.trimIndent()

        assertEquals(
            listOf(
                Track("1080", "https://fs.csst.online/1/1080.mp4"),
                Track("720", "https://fs.csst.online/1/720.mp4"),
                Track("480", "https://fs.csst.online/1/480.mp4")
            ),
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