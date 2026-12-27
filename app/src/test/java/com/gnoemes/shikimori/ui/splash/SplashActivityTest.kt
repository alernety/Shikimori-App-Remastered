package com.gnoemes.shikimori.ui.splash

import android.os.Looper
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.gnoemes.shikimori.ui.main.MainActivity
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SplashActivityTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `launch hands off to the main activity and finishes`() {
        val activity = Robolectric.buildActivity(SplashActivity::class.java).setup().get()
        shadowOf(Looper.getMainLooper()).idleFor(1_000, TimeUnit.MILLISECONDS)
        val next = shadowOf(activity).nextStartedActivity

        assertEquals(MainActivity::class.java.name, next.component?.className)
        assertTrue(activity.isFinishing)
    }

    @Test
    fun `splash screen renders the launch logo`() {
        composeRule.setContent { ShikimoriAppTheme { SplashScreen() } }

        composeRule.onNodeWithTag(SPLASH_LOGO_TAG).assertExists()
    }

    @Test
    fun `splash screen reports content ready once composed`() {
        var ready = false
        composeRule.setContent { ShikimoriAppTheme { SplashScreen(onContentReady = { ready = true }) } }
        composeRule.waitForIdle()

        assertTrue(ready)
    }
}