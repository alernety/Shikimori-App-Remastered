package com.gnoemes.shikimori.utils

import android.content.Context
import android.content.SharedPreferences
import com.gnoemes.shikimori.entity.app.domain.ThemeExtras
import io.mockk.every
import io.mockk.mockk
import org.joda.time.DateTimeZone
import org.joda.time.LocalTime
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ThemeNightTimeTest {

    private val defaultZone = DateTimeZone.getDefault()

    @AfterEach
    fun restoreZone() {
        DateTimeZone.setDefault(defaultZone)
    }

    private fun contextWith(startMillis: Int?, endMillis: Int?): Context {
        val prefs = mockk<SharedPreferences>()
        every {
            prefs.getInt(ThemeExtras.NIGHT_THEME_START_KEY, any())
        } answers { startMillis ?: secondArg() }
        every {
            prefs.getInt(ThemeExtras.NIGHT_THEME_END_KEY, any())
        } answers { endMillis ?: secondArg() }
        val context = mockk<Context>()
        every { context.packageName } returns "test"
        every { context.getSharedPreferences(any(), any()) } returns prefs
        return context
    }

    @Test
    fun `persisted start time reads back as wall clock on any device zone`() {
        val persisted = LocalTime(20, 0, 0, 0).millisOfDay
        for (offset in listOf(3, -4, 0)) {
            DateTimeZone.setDefault(DateTimeZone.forOffsetHours(offset))
            val context = contextWith(persisted, null)
            assertEquals("20:00", context.getNightThemeStartTime.toString("HH:mm"), "offset $offset")
        }
    }

    @Test
    fun `defaults stay 20-00 to 8-00 regardless of device zone`() {
        DateTimeZone.setDefault(DateTimeZone.forOffsetHours(3))
        val context = contextWith(null, null)
        assertEquals("20:00", context.getNightThemeStartTime.toString("HH:mm"))
        assertEquals("08:00", context.getNightThemeEndTime.toString("HH:mm"))
    }
}