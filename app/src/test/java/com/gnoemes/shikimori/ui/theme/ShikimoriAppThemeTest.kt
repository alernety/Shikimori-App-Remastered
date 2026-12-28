package com.gnoemes.shikimori.ui.theme

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.gnoemes.shikimori.entity.app.domain.AscentTheme
import com.gnoemes.shikimori.entity.app.domain.Theme
import com.gnoemes.shikimori.entity.app.domain.ThemeExtras
import com.gnoemes.shikimori.utils.getThemeSharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShikimoriAppThemeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `composition local reflects stored theme and ascent`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getThemeSharedPreferences().edit()
            .putInt(ThemeExtras.THEME_KEY, Theme.DARK.index)
            .putInt(ThemeExtras.ASCENT_KEY, AscentTheme.BLUE.index)
            .commit()

        var scheme: ColorScheme? = null
        composeRule.setContent {
            ShikimoriAppTheme {
                scheme = LocalShikimoriColorScheme.current
            }
        }
        composeRule.waitForIdle()

        assertEquals(Color(0xFF2196F3.toInt()), scheme?.primary)
        assertEquals(Color(0xFF1E100C.toInt()), scheme?.surface)
    }

    @Test
    fun `amoled surface rows keep onSurface content color`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getThemeSharedPreferences().edit()
            .putInt(ThemeExtras.THEME_KEY, Theme.AMOLED.index)
            .commit()

        var scheme: ColorScheme? = null
        var contentColor: Color? = null
        composeRule.setContent {
            ShikimoriAppTheme {
                scheme = LocalShikimoriColorScheme.current
                Surface(color = scheme?.surface ?: Color.Unspecified, onClick = {}) {
                    contentColor = LocalContentColor.current
                }
            }
        }
        composeRule.waitForIdle()

        assertEquals(scheme?.onSurface, contentColor)
    }

    @Test
    fun `dark theme provides readable default content color`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getThemeSharedPreferences().edit()
            .putInt(ThemeExtras.THEME_KEY, Theme.DARK.index)
            .commit()

        var scheme: ColorScheme? = null
        var contentColor: Color? = null
        composeRule.setContent {
            ShikimoriAppTheme {
                scheme = LocalShikimoriColorScheme.current
                contentColor = LocalContentColor.current
            }
        }
        composeRule.waitForIdle()

        assertEquals(scheme?.onSurface, contentColor)
    }
}