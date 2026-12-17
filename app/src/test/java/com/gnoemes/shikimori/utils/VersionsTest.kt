package com.gnoemes.shikimori.utils

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class VersionsTest {

    @Test
    fun `newer, older and equal versions compare correctly`() {
        assertTrue(compareVersions("0.8.9", "0.8.8") > 0)
        assertTrue(compareVersions("0.8.8", "0.8.9") < 0)
        assertEquals(0, compareVersions("0.8.8", "0.8.8"))
    }

    @Test
    fun `differing part counts are padded with zeros`() {
        assertEquals(0, compareVersions("0.8.8", "0.8.8.0"))
        assertEquals(0, compareVersions("0.8.8.0", "0.8.8"))
        assertTrue(compareVersions("0.8.9", "0.8.8.1") > 0)
    }

    @Test
    fun `the v prefix and -SNAPSHOT suffix are ignored`() {
        assertEquals(0, compareVersions("v0.8.8", "0.8.8"))
        assertEquals(0, compareVersions("0.8.8-SNAPSHOT", "0.8.8"))
        assertTrue(compareVersions("v0.9.0-SNAPSHOT", "0.8.8") > 0)
    }

    @Test
    fun `a null on either side compares as empty`() {
        assertEquals(0, compareVersions(null, null))
        assertTrue(compareVersions("0.8.8", null) > 0)
        assertTrue(compareVersions(null, "0.8.8") < 0)
    }
}