package com.gnoemes.shikimori.data.network

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import retrofit2.http.GET

class GithubApiTest {

    @Test
    fun `the update check hits this fork's repository`() {
        val method = GithubApi::class.java.getMethod("getLatestRelease")
        val get = method.getAnnotation(GET::class.java)

        assertEquals("repos/alernety/Shikimori-App-Remastered/releases/latest", get?.value)
    }
}