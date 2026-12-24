package com.gnoemes.shikimori.ui.update

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit

const val CHANGELOG_LINK_TAG = "url"

private val BOLD = Regex("\\*\\*(.+?)\\*\\*")
private val CODE = Regex("`([^`]+)`")
private val LINK = Regex("\\[([^\\]]+)]\\((\\S+?)\\)")
private val BARE_URL = Regex("https?://[^\\s)\\]]+")

private val URL_TRAILING = charArrayOf('.', ',', ';', ':', '!', '?')

private const val BULLET = "• "

fun renderChangelogMarkdown(markdown: String?, linkColor: Color, baseSize: TextUnit): AnnotatedString {
    return buildAnnotatedString {
        if (markdown.isNullOrBlank()) return@buildAnnotatedString

        val lines = markdown.replace("\r\n", "\n").replace("\r", "\n").split("\n")
        var first = true

        for (raw in lines) {
            val line = raw.trim()

            if (line.isEmpty()) {
                if (!first) append("\n")
                continue
            }

            if (!first) append("\n")
            first = false

            when {
                line.startsWith("### ") -> heading(line.substring(4), 1.05, baseSize, linkColor)
                line.startsWith("## ") -> heading(line.substring(3), 1.15, baseSize, linkColor)
                line.startsWith("# ") -> heading(line.substring(2), 1.25, baseSize, linkColor)
                line.startsWith("- ") || line.startsWith("* ") -> bullet(line.substring(2), linkColor)
                else -> inline(line, linkColor)
            }
        }
    }
}

private fun AnnotatedString.Builder.heading(text: String, scale: Double, baseSize: TextUnit, linkColor: Color) {
    withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = baseSize * scale)) { inline(text, linkColor) }
}

private fun AnnotatedString.Builder.bullet(text: String, linkColor: Color) {
    append(BULLET)
    inline(text, linkColor)
}

private fun AnnotatedString.Builder.inline(text: String, linkColor: Color) {
    var rest = text

    while (rest.isNotEmpty()) {
        val bold = BOLD.find(rest)
        val code = CODE.find(rest)
        val link = LINK.find(rest)
        val url = BARE_URL.find(rest)

        val next = listOfNotNull(bold, code, link, url).minByOrNull { it.range.first }

        if (next == null) {
            append(rest)
            return
        }

        append(rest.substring(0, next.range.first))
        var consumed = next.range.last + 1

        when {
            next === bold -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { inline(next.groupValues[1], linkColor) }
            next === code -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) { append(next.groupValues[1]) }
            next === link -> pushLink(next.groupValues[2], linkColor) { append(next.groupValues[1]) }
            else -> {
                val trimmed = next.value.trimEnd(*URL_TRAILING)
                consumed = next.range.first + trimmed.length
                pushLink(trimmed, linkColor) { append(trimmed) }
            }
        }

        rest = rest.substring(consumed)
    }
}

private fun AnnotatedString.Builder.pushLink(url: String, linkColor: Color, content: AnnotatedString.Builder.() -> Unit) {
    val start = length
    withStyle(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)) { content() }
    addStringAnnotation(CHANGELOG_LINK_TAG, url, start, length)
}