package com.gnoemes.shikimori.ui.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

const val SPLASH_LOGO_TAG = "splash_logo"

@Composable
fun SplashScreen(modifier: Modifier = Modifier, onContentReady: () -> Unit = {}) {
    // No logo: the system splash already showed it, a second display reads as a
    // double logo. The themed background is the bridge until MainActivity draws.
    LaunchedEffect(Unit) { onContentReady() }
    Box(
            modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .testTag(SPLASH_LOGO_TAG)
    )
}