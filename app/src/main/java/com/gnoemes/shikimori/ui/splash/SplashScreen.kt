package com.gnoemes.shikimori.ui.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.gnoemes.shikimori.R

const val SPLASH_LOGO_TAG = "splash_logo"

@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    Box(
            modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .testTag(SPLASH_LOGO_TAG),
            contentAlignment = Alignment.Center
    ) {
        Image(
                painter = painterResource(R.drawable.ic_launch_screen_logo),
                contentDescription = null
        )
    }
}