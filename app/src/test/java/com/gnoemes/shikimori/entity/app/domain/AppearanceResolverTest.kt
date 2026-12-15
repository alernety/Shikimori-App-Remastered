package com.gnoemes.shikimori.entity.app.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AppearanceResolverTest {

    @Test
    fun `every theme x ascent combination resolves to itself`() {
        for (theme in Theme.values()) {
            for (ascent in AscentTheme.values()) {
                val resolved = AppearanceResolver.resolve(theme, null, false, ascent, dynamicColorsSupported = false)
                assertEquals(theme, resolved.theme)
                assertEquals(ascent, resolved.ascent)
            }
        }
    }

    @Test
    fun `night theme unset keeps the day theme`() {
        for (theme in Theme.values()) {
            assertEquals(theme, AppearanceResolver.resolve(theme, null, false, AscentTheme.ORANGE, false).theme)
            assertEquals(theme, AppearanceResolver.resolve(theme, null, true, AscentTheme.ORANGE, false).theme)
        }
    }

    @Test
    fun `night theme set but not night time keeps the day theme`() {
        assertEquals(Theme.DEFAULT, AppearanceResolver.resolve(Theme.DEFAULT, Theme.DARK, false, AscentTheme.ORANGE, false).theme)
        assertEquals(Theme.AMOLED, AppearanceResolver.resolve(Theme.AMOLED, Theme.DEFAULT, false, AscentTheme.ORANGE, false).theme)
    }

    @Test
    fun `night time applies the night theme`() {
        assertEquals(Theme.DARK, AppearanceResolver.resolve(Theme.DEFAULT, Theme.DARK, true, AscentTheme.ORANGE, false).theme)
        assertEquals(Theme.DEFAULT, AppearanceResolver.resolve(Theme.AMOLED, Theme.DEFAULT, true, AscentTheme.ORANGE, false).theme)
        assertEquals(Theme.AMOLED, AppearanceResolver.resolve(Theme.DARK, Theme.AMOLED, true, AscentTheme.ORANGE, false).theme)
    }

    @Test
    fun `ascent passes through unchanged in every night case`() {
        for (ascent in AscentTheme.values()) {
            assertEquals(ascent, AppearanceResolver.resolve(Theme.DEFAULT, Theme.DARK, true, ascent, false).ascent)
        }
    }

    @Test
    fun `auto ascent with dynamic colors follows the effective theme`() {
        assertEquals(
            Palette.Dynamic(PaletteVariant.LIGHT),
            AppearanceResolver.resolve(Theme.DEFAULT, null, false, AscentTheme.AUTO, true).palette
        )
        assertEquals(
            Palette.Dynamic(PaletteVariant.DARK),
            AppearanceResolver.resolve(Theme.DARK, null, false, AscentTheme.AUTO, true).palette
        )
        assertEquals(
            Palette.Dynamic(PaletteVariant.DARK),
            AppearanceResolver.resolve(Theme.AMOLED, null, false, AscentTheme.AUTO, true).palette
        )
    }

    @Test
    fun `night override picks the dynamic variant of the effective theme`() {
        assertEquals(
            Palette.Dynamic(PaletteVariant.DARK),
            AppearanceResolver.resolve(Theme.DEFAULT, Theme.DARK, true, AscentTheme.AUTO, true).palette
        )
        assertEquals(
            Palette.Dynamic(PaletteVariant.LIGHT),
            AppearanceResolver.resolve(Theme.DARK, Theme.DEFAULT, true, AscentTheme.AUTO, true).palette
        )
    }

    @Test
    fun `auto ascent without dynamic colors falls back to the seeded palette`() {
        for (theme in Theme.values()) {
            assertEquals(Palette.SeededStatic, AppearanceResolver.resolve(theme, null, false, AscentTheme.AUTO, false).palette)
        }
    }

    @Test
    fun `explicit ascent always beats dynamic colors`() {
        for (theme in Theme.values()) {
            for (ascent in AscentTheme.values().filter { it != AscentTheme.AUTO }) {
                assertEquals(Palette.SeededStatic, AppearanceResolver.resolve(theme, null, false, ascent, true).palette)
            }
        }
    }
}
