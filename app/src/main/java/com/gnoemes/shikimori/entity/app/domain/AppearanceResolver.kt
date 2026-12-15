package com.gnoemes.shikimori.entity.app.domain

data class ResolvedAppearance(
    val theme: Theme,
    val ascent: AscentTheme,
)

object AppearanceResolver {
    fun resolve(
        theme: Theme,
        nightTheme: Theme?,
        isNightTime: Boolean,
        ascent: AscentTheme,
    ): ResolvedAppearance = ResolvedAppearance(
        theme = if (nightTheme != null && isNightTime) nightTheme else theme,
        ascent = ascent,
    )
}