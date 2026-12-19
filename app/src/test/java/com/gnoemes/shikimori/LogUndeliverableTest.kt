package com.gnoemes.shikimori

import android.util.Log
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import io.reactivex.exceptions.UndeliverableException
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.io.IOException
import java.net.SocketException

@DisplayName("logUndeliverable")
class LogUndeliverableTest {

    @BeforeEach
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.e(any(), any(), any()) } returns 0
    }

    @AfterEach
    fun tearDown() {
        unmockkStatic(Log::class)
    }

    @Test
    fun `an error orphaned by dispose drops at debug level`() {
        logUndeliverable(UndeliverableException(SocketException("socket closed")))

        verify { Log.d("RxUndeliverable", match<String> { "socket closed" in it }) }
        verify(exactly = 0) { Log.e(any(), any(), any()) }
    }

    @Test
    fun `an unexpected undeliverable error is logged loud, not rethrown`() {
        logUndeliverable(UndeliverableException(IllegalStateException("parser gave up")))

        verify { Log.e("RxUndeliverable", any(), match { it is IllegalStateException }) }
    }

    @Test
    fun `a bare error never escapes the handler`() {
        logUndeliverable(NullPointerException())

        verify { Log.e("RxUndeliverable", any(), any()) }
    }
}