package com.gnoemes.shikimori.utils.network

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class ShikimoriRateLimiterTest {

    private val millis = 1_000_000L
    private val minute = 60_000 * millis

    private var nowNanos = 0L
    private val sleeps = mutableListOf<Long>()

    private lateinit var client: OkHttpClient

    @BeforeEach
    fun setUp() {
        nowNanos = 0L
        sleeps.clear()
        val limiter = ShikimoriRateLimiter(
                nowNanos = { nowNanos },
                sleepNanos = { wait ->
                    sleeps.add(wait)
                    nowNanos += wait
                }
        )
        // the terminating interceptor stands in for the network: the limiter is an
        // application interceptor, so everything it controls happens before proceed()
        client = OkHttpClient.Builder()
                .addInterceptor(limiter)
                .addInterceptor { chain ->
                    Response.Builder()
                            .request(chain.request())
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("ok")
                            .body("ok".toResponseBody("text/plain".toMediaType()))
                            .build()
                }
                .build()
    }

    private fun call() {
        client.newCall(Request.Builder().url("https://shikimori.one/api/animes/1").build())
                .execute().close()
    }

    @Test
    @DisplayName("a burst of calls is spaced 200ms apart")
    fun burstSpacing() {
        repeat(5) { call() }

        // every call after the first waits exactly one burst interval
        assertEquals(List(4) { 200 * millis }, sleeps)

        // which means the five departures land 200ms apart, starting immediately
        val departures = sleeps.runningFold(0L) { acc, wait -> acc + wait }
        assertEquals(listOf(0L, 200 * millis, 400 * millis, 600 * millis, 800 * millis), departures)
    }

    @Test
    @DisplayName("the 91st call in a window waits until the oldest departure ages out")
    fun windowCap() {
        repeat(91) { call() }

        val expectedLastWait = minute - 89 * 200 * millis
        assertEquals(List(89) { 200 * millis } + listOf(expectedLastWait), sleeps)
    }
}