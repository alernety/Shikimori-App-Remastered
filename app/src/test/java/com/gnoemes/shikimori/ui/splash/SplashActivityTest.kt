package com.gnoemes.shikimori.ui.splash

import android.os.Looper
import com.gnoemes.shikimori.ui.main.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
class SplashActivityTest {

    @Test
    fun `launch hands off to the main activity and finishes`() {
        val activity = Robolectric.buildActivity(SplashActivity::class.java).setup().get()
        shadowOf(Looper.getMainLooper()).idleFor(1_000, TimeUnit.MILLISECONDS)
        val next = shadowOf(activity).nextStartedActivity

        assertEquals(MainActivity::class.java.name, next.component?.className)
        assertTrue(activity.isFinishing)
    }

    @Test
    fun `system splash is released once the themed window has focus`() {
        val activity = Robolectric.buildActivity(SplashActivity::class.java).setup().get()
        activity.onWindowFocusChanged(true)
        shadowOf(Looper.getMainLooper()).idleFor(1_000, TimeUnit.MILLISECONDS)

        assertTrue(activity.isFinishing)
    }
}