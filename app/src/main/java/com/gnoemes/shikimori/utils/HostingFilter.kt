package com.gnoemes.shikimori.utils

import java.util.Locale

object HostingFilter {

    private val DOMAIN = Regex("[a-z0-9]([a-z0-9-]*[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]*[a-z0-9])?)+")

    fun normalize(raw: String?): String? {
        if (raw == null) return null

        var value = raw.trim().lowercase(Locale.ROOT)
        if (value.isEmpty()) return null

        value = value.substringAfter("://")
        value = value.substringAfterLast('@')
        value = value.substringBefore('/')
        value = value.substringBefore('?')
        value = value.substringBefore('#')
        value = value.substringBefore(':')
        value = value.removePrefix("www.")

        return if (DOMAIN.matches(value)) value else null
    }

    fun isHidden(hosting: String?, hidden: Set<String>): Boolean {
        if (hosting.isNullOrBlank() || hidden.isEmpty()) return false

        val value = hosting.lowercase(Locale.ROOT)

        return hidden.any { entry -> value == entry || value.endsWith(".$entry") }
    }
}