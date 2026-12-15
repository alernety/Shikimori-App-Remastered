package com.gnoemes.shikimori.entity.app.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AppearanceResolverTest {

    @Test
    fun `every theme x ascent combination resolves to itself`() {
        for (theme in Theme.values()) {
            for (ascent in AscentTheme.values()) {
                val resolved = AppearanceResolver.resolve(theme, null, false, ascent)
                assertEquals(theme, resolved.theme)
                assertEquals(ascent, resolved.ascent)
            }
        }
    }

    @Test
    fun `night theme unset keeps the day theme`() {
        for (theme in Theme.values()) {
            assertEquals(theme, AppearanceResolver.resolve(theme, null, false, AscentTheme.ORANGE).theme)
            assertEquals(theme, AppearanceResolver.resolve(theme, null, true, AscentTheme.ORANGE).theme)
        }
    }

    @Test
    fun `night theme set but not night time keeps the day theme`() {
        assertEquals(Theme.DEFAULT, AppearanceResolver.resolve(Theme.DEFAULT, Theme.DARK, false, AscentTheme.ORANGE).theme)
        assertEquals(Theme.AMOLED, AppearanceResolver.resolve(Theme.AMOLED, Theme.DEFAULT, false, AscentTheme.ORANGE).theme)
    }

    @Test
    fun `night time applies the night theme`() {
        assertEquals(Theme.DARK, AppearanceResolver.resolve(Theme.DEFAULT, Theme.DARK, true, AscentTheme.ORANGE).theme)
        assertEquals(Theme.DEFAULT, AppearanceResolver.resolve(Theme.AMOLED, Theme.DEFAULT, true, AscentTheme.ORANGE).theme)
        assertEquals(Theme.AMOLED, AppearanceResolver.resolve(Theme.DARK, Theme.AMOLED, true, AscentTheme.ORANGE).theme)
    }

    @Test
    fun `ascent passes through unchanged in every night case`() {
        for (ascent in AscentTheme.values()) {
            assertEquals(ascent, AppearanceResolver.resolve(Theme.DEFAULT, Theme.DARK, true, ascent).ascent)
        }
    }
}