package com.gnoemes.shikimori.data.local.services.impl

import android.content.Context
import android.content.SharedPreferences
import com.gnoemes.shikimori.entity.download.PendingMux
import com.gnoemes.shikimori.utils.getDefaultSharedPreferences
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class PendingMuxStoreTest {

    private val values = mutableMapOf<String, String?>()
    private val prefs = mockk<SharedPreferences>()
    private val editor = mockk<SharedPreferences.Editor>()
    private val context = mockk<Context>()

    @BeforeEach
    fun setup() {
        mockkStatic("com.gnoemes.shikimori.utils.PreferenceKt")

        every { context.getDefaultSharedPreferences() } returns prefs
        every { prefs.getString(any(), any()) } answers { values[firstArg()] ?: secondArg() }
        every { prefs.edit() } returns editor
        every { editor.putString(any(), any()) } answers {
            values[firstArg()] = secondArg()
            editor
        }
        every { editor.apply() } returns Unit
    }

    @Test
    fun `empty preferences yield no jobs`() {
        assertTrue(PendingMuxStore(context).all().isEmpty())
    }

    @Test
    fun `added job is readable by a fresh store instance`() {
        val job = PendingMux("/v.mp4", "/a.m4a", "/out.mp4")

        PendingMuxStore(context).add(job)

        assertEquals(listOf(job), PendingMuxStore(context).all())
    }

    @Test
    fun `removed job is gone and its siblings survive`() {
        val job = PendingMux("/v.mp4", "/a.m4a", "/out.mp4")
        val sibling = PendingMux("/v2.mp4", "/a2.m4a", "/out2.mp4")
        PendingMuxStore(context).add(job)
        PendingMuxStore(context).add(sibling)

        PendingMuxStore(context).remove(job)

        assertEquals(listOf(sibling), PendingMuxStore(context).all())
    }

    @Test
    fun `corrupted stored value yields no jobs`() {
        values["PENDING_MUX_JOBS"] = "not json"

        assertTrue(PendingMuxStore(context).all().isEmpty())
    }
}