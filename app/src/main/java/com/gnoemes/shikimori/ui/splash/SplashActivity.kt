package com.gnoemes.shikimori.ui.splash

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.app.domain.AscentTheme
import com.gnoemes.shikimori.entity.app.domain.Palette
import com.gnoemes.shikimori.entity.app.domain.Theme
import com.gnoemes.shikimori.presentation.view.main.MainActivity
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.applyDynamicPalette
import com.gnoemes.shikimori.utils.ascentStyle
import com.gnoemes.shikimori.utils.resolveAppearance

class SplashActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        applySplashTheme()
        installSplashScreen()
        super.onCreate(savedInstanceState)

        setContent { ShikimoriAppTheme { SplashScreen() } }

        startActivity(Intent(this, MainActivity::class.java))
        finish()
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