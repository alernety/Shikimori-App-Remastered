package com.gnoemes.shikimori.entity.anime.domain

import com.google.gson.Gson
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AnimeTypeTest {

    private val gson = Gson()

    private fun parse(kind: String): AnimeType = gson.fromJson("\"$kind\"", AnimeType::class.java)

    @Test
    fun `gson parses the kinds the api sends`() {
        assertEquals(AnimeType.TV, parse("tv"))
        assertEquals(AnimeType.TV_SPECIAL, parse("tv_special"))
        assertEquals(AnimeType.PV, parse("pv"))
        assertEquals(AnimeType.CM, parse("cm"))
    }
}