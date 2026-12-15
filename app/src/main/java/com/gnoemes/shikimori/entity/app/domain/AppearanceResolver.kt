package com.gnoemes.shikimori.entity.app.domain

enum class PaletteVariant {
    LIGHT,
    DARK
}

sealed interface Palette {
    data object SeededStatic : Palette
    data class Dynamic(val variant: PaletteVariant) : Palette
}

data class ResolvedAppearance(
    val theme: Theme,
    val ascent: AscentTheme,
    val palette: Palette,
)

object AppearanceResolver {
    fun resolve(
        theme: Theme,
        nightTheme: Theme?,
        isNightTime: Boolean,
        ascent: AscentTheme,
        dynamicColorsSupported: Boolean,
    ): ResolvedAppearance {
        val effectiveTheme = if (nightTheme != null && isNightTime) nightTheme else theme
        val palette = if (ascent == AscentTheme.AUTO && dynamicColorsSupported) {
            Palette.Dynamic(
                variant = if (effectiveTheme == Theme.DEFAULT) PaletteVariant.LIGHT else PaletteVariant.DARK
            )
        } else {
            Palette.SeededStatic
        }
        return ResolvedAppearance(
            theme = effectiveTheme,
            ascent = ascent,
            palette = palette,
        )
    }
}
