package com.gnoemes.shikimori.ui.splash

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.gnoemes.shikimori.presentation.view.main.MainActivity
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SplashActivityTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `launch hands off to the main activity and finishes`() {
        val activity = Robolectric.buildActivity(SplashActivity::class.java).setup().get()
        val next = shadowOf(activity).nextStartedActivity

        assertEquals(MainActivity::class.java.name, next.component?.className)
        assertTrue(activity.isFinishing)
    }

    @Test
    fun `splash screen renders the launch logo`() {
        composeRule.setContent { ShikimoriAppTheme { SplashScreen() } }

        composeRule.onNodeWithTag(SPLASH_LOGO_TAG).assertExists()
    }
}