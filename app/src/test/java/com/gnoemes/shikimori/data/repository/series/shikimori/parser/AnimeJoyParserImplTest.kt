package com.gnoemes.shikimori.data.repository.series.shikimori.parser

import android.net.Uri
import com.gnoemes.shikimori.entity.series.domain.Track
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("AnimeJoyParserImpl")
class AnimeJoyParserImplTest {

    private val parser = AnimeJoyParserImpl()

    private fun stubFileParam(value: String?) {
        val uri = mockk<Uri>()
        every { uri.getQueryParameter("file") } returns value
        mockkStatic(Uri::class)
        every { Uri.parse(any()) } returns uri
    }

    @Test
    fun `reads the file ladder from the embed url and sorts it by quality`() {
        stubFileParam("[720p]https://fs.animejoy.ru/123/720.mp4,[480p]https://fs.animejoy.ru/123/480.mp4,[1080p]https://fs.animejoy.ru/123/1080.mp4")

        assertEquals(
            listOf(
                Track("1080", "https://fs.animejoy.ru/123/1080.mp4"),
                Track("720", "https://fs.animejoy.ru/123/720.mp4"),
                Track("480", "https://fs.animejoy.ru/123/480.mp4")
            ),
            parser.tracks("https://animejoy.ru/embed/player?file=[720p]https://fs.animejoy.ru/123/720.mp4,[480p]https://fs.animejoy.ru/123/480.mp4,[1080p]https://fs.animejoy.ru/123/1080.mp4")
        )
    }

    @Test
    fun `gives up without an embed url or a file parameter`() {
        assertTrue(parser.tracks(null).isEmpty())

        stubFileParam(null)
        assertTrue(parser.tracks("https://animejoy.ru/embed/player").isEmpty())
    }
}