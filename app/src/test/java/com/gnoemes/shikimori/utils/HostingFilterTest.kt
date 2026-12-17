package com.gnoemes.shikimori.utils

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HostingFilterTest {

    @Test
    fun `normalize reduces a full link to a bare domain`() {
        assertEquals("kodikplayer.com", HostingFilter.normalize("https://kodikplayer.com/seria/1/a/720p"))
        assertEquals("kodikplayer.com", HostingFilter.normalize("www.KodikPlayer.com"))
        assertEquals("kodikplayer.com", HostingFilter.normalize("https://user@kodikplayer.com:8080/a"))
    }

    @Test
    fun `normalize rejects anything without a domain`() {
        assertNull(HostingFilter.normalize(null))
        assertNull(HostingFilter.normalize("   "))
        assertNull(HostingFilter.normalize("not a domain"))
        assertNull(HostingFilter.normalize("nodot"))
    }

    @Test
    fun `isHidden matches a domain and its subdomains`() {
        val hidden = setOf("alloeclub.com")

        assertTrue(HostingFilter.isHidden("alloeclub.com", hidden))
        assertTrue(HostingFilter.isHidden("arven.as.alloeclub.com", hidden))
        assertTrue(HostingFilter.isHidden("ALLOECLUB.COM", hidden))
        assertFalse(HostingFilter.isHidden("notalloeclub.com", hidden))
        assertFalse(HostingFilter.isHidden("kodikplayer.com", hidden))
        assertFalse(HostingFilter.isHidden(null, hidden))
        assertFalse(HostingFilter.isHidden("alloeclub.com", emptySet()))
    }
}