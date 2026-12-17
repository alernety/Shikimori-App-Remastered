package com.gnoemes.shikimori.utils

fun compareVersions(version: String?, other: String?): Int {
    val left = version.toVersionParts()
    val right = other.toVersionParts()

    for (i in 0 until maxOf(left.size, right.size)) {
        val diff = left.getOrElse(i) { 0 } - right.getOrElse(i) { 0 }
        if (diff != 0) return diff
    }

    return 0
}

private fun String?.toVersionParts(): List<Int> {
    if (this == null) return emptyList()
    return replace(Regex("[^0-9.]"), "")
            .split('.')
            .map { it.toIntOrNull() ?: 0 }
}