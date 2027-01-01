package com.gnoemes.shikimori.ui.update

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.unit.sp
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ChangelogMarkdownTest {

    private fun render(markdown: String?) = renderChangelogMarkdown(markdown, Color.Red, 16.sp)

    @Test
    fun `headings and bullets are rendered`() {
        val text = render("# Title\n## Sub\n- item").text

        assertTrue(text.contains("Title"))
        assertTrue(text.contains("Sub"))
        assertTrue(text.contains("• item"))
    }

    @Test
    fun `bold text is rendered`() {
        assertTrue(render("**bold**").text.contains("bold"))
    }

    @Test
    fun `markdown links carry a url annotation`() {
        val annotated = render("[docs](https://d.io)")

        assertEquals("docs", annotated.text)
        assertEquals("https://d.io", annotated.linkAt(2))
    }

    @Test
    fun `bare urls are trimmed of trailing punctuation`() {
        val annotated = render("go https://a.io.")

        assertEquals("https://a.io", annotated.linkAt(5))
    }

    private fun AnnotatedString.linkAt(offset: Int): String =
            getLinkAnnotations(offset, offset + 1)
                    .map { it.item }
                    .filterIsInstance<LinkAnnotation.Url>()
                    .first().url

    @Test
    fun `blank input renders nothing`() {
        assertEquals("", render("").text)
        assertEquals("", render(null).text)
    }
}