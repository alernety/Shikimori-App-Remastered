package com.gnoemes.shikimori.ui.theme

import android.content.Intent
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatActivity
import com.gnoemes.shikimori.entity.app.domain.ThemeExtras
import com.gnoemes.shikimori.utils.getThemeSharedPreferences
import com.gnoemes.shikimori.utils.setTheme
import com.gnoemes.shikimori.utils.themeHandler

class ThemeDelegate(private val activity: AppCompatActivity) {

    var applyTheme: Boolean = true

    private val recreateRunnable by lazy { Runnable { activity.recreate() } }

    private val themeChangeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == ThemeExtras.THEME_KEY || key == ThemeExtras.ASCENT_KEY || key == ThemeExtras.NIGHT_THEME_KEY || key == ThemeExtras.NIGHT_THEME_START_KEY || key == ThemeExtras.NIGHT_THEME_END_KEY) {
            activity.finish()
            val intent = activity.intent
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            activity.startActivity(intent)
        }
    }

    fun onCreate() {
        if (applyTheme) activity.setTheme(recreateRunnable)
        activity.getThemeSharedPreferences().registerOnSharedPreferenceChangeListener(themeChangeListener)
    }

    fun onDestroy() {
        activity.getThemeSharedPreferences().unregisterOnSharedPreferenceChangeListener(themeChangeListener)
        themeHandler.removeCallbacks(recreateRunnable)
    }
}