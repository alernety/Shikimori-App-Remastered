package com.gnoemes.shikimori.utils

import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BulletSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.text.style.URLSpan

object MarkdownRenderer {

    private val BOLD = Regex("\\*\\*(.+?)\\*\\*")
    private val CODE = Regex("`([^`]+)`")
    private val LINK = Regex("\\[([^\\]]+)]\\((\\S+?)\\)")
    private val BARE_URL = Regex("https?://[^\\s)\\]]+")

    private val URL_TRAILING = charArrayOf('.', ',', ';', ':', '!', '?')

    private const val BULLET_GAP = 24

    fun render(markdown: String?): CharSequence {
        if (markdown.isNullOrBlank()) return ""

        val out = SpannableStringBuilder()
        val lines = markdown.replace("\r\n", "\n").replace("\r", "\n").split("\n")

        for (raw in lines) {
            val line = raw.trim()

            if (line.isEmpty()) {
                if (out.isNotEmpty() && !endsWithBlankLine(out)) out.append("\n")
                continue
            }

            when {
                line.startsWith("### ") -> heading(out, line.substring(4), 1.05f)
                line.startsWith("## ") -> heading(out, line.substring(3), 1.15f)
                line.startsWith("# ") -> heading(out, line.substring(2), 1.25f)
                line.startsWith("- ") || line.startsWith("* ") -> bullet(out, line.substring(2))
                else -> {
                    inline(out, line)
                    out.append("\n")
                }
            }
        }

        while (out.isNotEmpty() && out[out.length - 1] == '\n') out.delete(out.length - 1, out.length)

        return out
    }

    private fun endsWithBlankLine(out: SpannableStringBuilder): Boolean =
            out.length >= 2 && out[out.length - 1] == '\n' && out[out.length - 2] == '\n'

    private fun heading(out: SpannableStringBuilder, text: String, scale: Float) {
        val start = out.length
        inline(out, text)
        out.append("\n")

        out.setSpan(StyleSpan(Typeface.BOLD), start, out.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        out.setSpan(RelativeSizeSpan(scale), start, out.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }

    private fun bullet(out: SpannableStringBuilder, text: String) {
        val start = out.length
        inline(out, text)
        out.append("\n")

        out.setSpan(BulletSpan(BULLET_GAP), start, out.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }

    private fun inline(out: SpannableStringBuilder, text: String) {
        var rest = text

        while (rest.isNotEmpty()) {
            val bold = BOLD.find(rest)
            val code = CODE.find(rest)
            val link = LINK.find(rest)
            val url = BARE_URL.find(rest)

            val next = listOfNotNull(bold, code, link, url).minByOrNull { it.range.first }
            if (next == null) {
                out.append(rest)
                return
            }

            out.append(rest.substring(0, next.range.first))
            val start = out.length
            var consumed = next.range.last + 1

            when {
                next === bold -> {
                    inline(out, next.groupValues[1])
                    out.setSpan(StyleSpan(Typeface.BOLD), start, out.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                next === code -> {
                    out.append(next.groupValues[1])
                    out.setSpan(TypefaceSpan("monospace"), start, out.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                next === link -> {
                    out.append(next.groupValues[1])
                    out.setSpan(URLSpan(next.groupValues[2]), start, out.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                else -> {
                    val url = next.value.trimEnd(*URL_TRAILING)
                    consumed = next.range.first + url.length
                    out.append(url)
                    out.setSpan(URLSpan(url), start, out.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }

            rest = rest.substring(consumed)
        }
    }
}