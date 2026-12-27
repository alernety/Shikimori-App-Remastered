package com.gnoemes.shikimori.ui.splash

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.app.domain.AscentTheme
import com.gnoemes.shikimori.entity.app.domain.Palette
import com.gnoemes.shikimori.entity.app.domain.Theme
import com.gnoemes.shikimori.ui.main.MainActivity
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.applyDynamicPalette
import com.gnoemes.shikimori.utils.ascentStyle
import com.gnoemes.shikimori.utils.resolveAppearance
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : ComponentActivity() {

    private val contentReady = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        applySplashTheme()
        // Hold the system splash until the themed window has a frame drawn, so the
        // empty task surface never shows through between the two beats.
        installSplashScreen().setKeepOnScreenCondition { !contentReady.value }
        super.onCreate(savedInstanceState)

        setContent {
            ShikimoriAppTheme { SplashScreen(onContentReady = { contentReady.value = true }) }
        }

        // On API 31+ the system splash ends at the first frame; without this hold the
        // themed splash would never be visible before MainActivity takes over.
        lifecycleScope.launch {
            delay(SPLASH_HOLD_MS)
            startActivity(Intent(this@SplashActivity, MainActivity::class.java))
            finish()
        }
    }

    private companion object {
        const val SPLASH_HOLD_MS = 600L
    }

    private fun applySplashTheme() {
        val resolved = resolveAppearance()
        setTheme(
                when (resolved.theme) {
                    Theme.DARK -> R.style.ShikimoriAppTheme_Launch_Dark
                    Theme.AMOLED -> R.style.ShikimoriAppTheme_Launch_Amoled
                    else -> R.style.ShikimoriAppTheme_Launch
                }
        )
        when {
            resolved.ascent != AscentTheme.AUTO ->
                theme.applyStyle(ascentStyle(resolved.ascent, resolved.theme == Theme.DEFAULT), true)
            resolved.palette is Palette.Dynamic -> applyDynamicPalette(resolved)
        }
    }
}