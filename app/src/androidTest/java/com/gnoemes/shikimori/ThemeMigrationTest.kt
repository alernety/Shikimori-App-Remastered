package com.gnoemes.shikimori

import android.app.Activity
import android.content.Context
import android.util.TypedValue
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gnoemes.shikimori.entity.app.domain.AscentTheme
import com.gnoemes.shikimori.entity.app.domain.Theme
import com.gnoemes.shikimori.entity.app.domain.ThemeExtras
import com.gnoemes.shikimori.presentation.view.main.MainActivity
import com.gnoemes.shikimori.utils.getThemeSharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThemeMigrationTest {

    private val target: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun themeColor(activity: Activity, attr: Int): Int {
        val value = TypedValue()
        assertTrue(activity.theme.resolveAttribute(attr, value, true))
        return value.data
    }

    private fun seedPrefs(ascent: AscentTheme, theme: Theme) {
        target.getThemeSharedPreferences().edit()
            .putInt(ThemeExtras.ASCENT_KEY, ascent.index)
            .putInt(ThemeExtras.THEME_KEY, theme.index)
            .commit()
    }

    @Test
    fun themeSwitchAppliesNewAppearanceToLiveScreen() {
        seedPrefs(AscentTheme.RED, Theme.DEFAULT)
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        var background = 0
        scenario.onActivity { background = themeColor(it, android.R.attr.colorBackground) }
        assertEquals(target.resources.getColor(R.color.seed_light_background, null), background)

        target.getThemeSharedPreferences().edit()
            .putInt(ThemeExtras.THEME_KEY, Theme.AMOLED.index)
            .commit()
        val deadline = System.currentTimeMillis() + 5_000
        while (scenario.state != Lifecycle.State.DESTROYED && System.currentTimeMillis() < deadline) {
            Thread.sleep(100)
        }
        assertEquals(Lifecycle.State.DESTROYED, scenario.state)

        val relaunched = ActivityScenario.launch(MainActivity::class.java)
        var amoledBackground = 0
        relaunched.onActivity { amoledBackground = themeColor(it, android.R.attr.colorBackground) }
        relaunched.close()
        assertEquals(0xFF000000.toInt(), amoledBackground)
    }

    @Test
    fun explicitAscentPickOverridesDynamicPalette() {
        seedPrefs(AscentTheme.BLUE, Theme.DEFAULT)
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        var primary = 0
        scenario.onActivity { primary = themeColor(it, com.google.android.material.R.attr.colorPrimary) }
        scenario.close()
        assertEquals(target.resources.getColor(R.color.colorAccentLight_blue, null), primary)

        seedPrefs(AscentTheme.AUTO, Theme.DEFAULT)
        val dynamic = ActivityScenario.launch(MainActivity::class.java)
        var dynamicPrimary = 0
        dynamic.onActivity { dynamicPrimary = themeColor(it, com.google.android.material.R.attr.colorPrimary) }
        dynamic.close()
        assertNotEquals(target.resources.getColor(R.color.colorAccentLight_blue, null), dynamicPrimary)
    }

    @Test
    fun mainScreenContentRespectsWindowInsets() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario.onActivity { activity ->
            val bars = ViewCompat.getRootWindowInsets(activity.window.decorView)!!
                .getInsets(WindowInsetsCompat.Type.systemBars())
            assertTrue(bars.top > 0)
            val appBar = activity.findViewById<View>(R.id.appBarLayout)
            val location = IntArray(2)
            appBar.getLocationInWindow(location)
            assertTrue(location[1] >= bars.top)
            val nav = activity.findViewById<View>(R.id.included_layout_bottom_bar)
            assertTrue(nav.paddingBottom >= bars.bottom)
        }
        scenario.close()
    }
}
