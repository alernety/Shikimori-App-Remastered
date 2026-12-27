package com.gnoemes.shikimori.ui.splash

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.app.domain.AscentTheme
import com.gnoemes.shikimori.entity.app.domain.Palette
import com.gnoemes.shikimori.entity.app.domain.Theme
import com.gnoemes.shikimori.ui.main.MainActivity
import com.gnoemes.shikimori.utils.applyDynamicPalette
import com.gnoemes.shikimori.utils.ascentStyle
import com.gnoemes.shikimori.utils.resolveAppearance
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : ComponentActivity() {

    private var contentReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        applySplashTheme()
        // The themed window is a plain opaque surface, so its first frame is immediate and
        // the system splash never reveals the empty task between the two beats (#139).
        installSplashScreen().setKeepOnScreenCondition { !contentReady }
        super.onCreate(savedInstanceState)

        lifecycleScope.launch {
            delay(SPLASH_HOLD_MS)
            startActivity(Intent(this@SplashActivity, MainActivity::class.java))
            finish()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) contentReady = true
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