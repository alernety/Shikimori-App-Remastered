package com.gnoemes.shikimori.data.repository.series.shikimori.parser

import com.gnoemes.shikimori.entity.app.domain.exceptions.HostingChallengeException
import com.gnoemes.shikimori.entity.series.domain.Track
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("VkParserImpl")
class VkParserImplTest {

    private val parser = VkParserImpl()

    @Test
    fun `reads every rendition from the player data and orders them by quality`() {
        // recorded from the vk video page player blob
        val html = """
            <html><body><script>
            playerData = {"url240": "https://cs108.vk.com/a/240.m3u8",
            "url480": "https://cs108.vk.com/a/480.m3u8",
            "url720": "https://cs108.vk.com/a/720.m3u8",
            "url360": "https://cs108.vk.com/a/360.m3u8",
            "url1080": "https://cs108.vk.com/a/1080.m3u8"};
            </script></body></html>
        """.trimIndent()

        assertEquals(
            listOf(
                Track("1080", "https://cs108.vk.com/a/1080.m3u8"),
                Track("720", "https://cs108.vk.com/a/720.m3u8"),
                Track("480", "https://cs108.vk.com/a/480.m3u8"),
                Track("360", "https://cs108.vk.com/a/360.m3u8"),
                Track("240", "https://cs108.vk.com/a/240.m3u8")
            ),
            parser.tracks(html)
        )
    }

    @Test
    fun `gives up on a page without player data`() {
        assertTrue(parser.tracks("""<html><body>Video blocked</body></html>""".trimIndent()).isEmpty())
        assertTrue(parser.tracks(null).isEmpty())
    }

    @Test
    fun `reports the captcha page as a hosting challenge instead of an empty track list`() {
        val html = """<html><body>challenge.html?hash429=0a1b2c</body></html>"""

        assertThrows(HostingChallengeException::class.java) { parser.tracks(html) }
    }
}