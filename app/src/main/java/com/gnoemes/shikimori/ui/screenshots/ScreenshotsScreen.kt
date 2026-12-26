package com.gnoemes.shikimori.ui.screenshots

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.anime.domain.ScreenshotsNavigationData
import com.gnoemes.shikimori.ui.components.ShikimoriImage
import kotlin.math.abs

private const val DISMISS_DELTA_LIMIT_PX = 100f
private const val TOOLBAR_ANIMATION_MS = 110
private const val TOOLBAR_HEIGHT_DP = 56

@Composable
fun ScreenshotsScreen(
    data: ScreenshotsNavigationData,
    onShare: (String?) -> Unit,
    onDownload: (String?) -> Unit,
    onClose: () -> Unit,
    onUiVisibilityChanged: (Boolean) -> Unit,
) {
    var uiVisible by rememberSaveable { mutableStateOf(true) }
    val pageCount = data.items.size
    val pagerState = rememberPagerState(
        initialPage = data.selected.coerceIn(0, maxOf(pageCount - 1, 0)),
        pageCount = { pageCount },
    )
    val title = String.format(
        stringResource(R.string.common_count_format),
        pagerState.currentPage + 1,
        pageCount,
    )
    val currentUrl = data.items.getOrNull(pagerState.currentPage)?.original

    fun setUiVisible(visible: Boolean) {
        uiVisible = visible
        onUiVisibilityChanged(visible)
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 5,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            ScreenshotPage(
                url = data.items[page].original,
                onToggleUi = { setUiVisible(!uiVisible) },
                onSwipe = { setUiVisible(false) },
                onDismiss = onClose,
            )
        }
        AnimatedVisibility(
            visible = uiVisible,
            enter = fadeIn(tween(TOOLBAR_ANIMATION_MS)),
            exit = fadeOut(tween(TOOLBAR_ANIMATION_MS)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding(),
        ) {
            ScreenshotsToolbar(
                title = title,
                onClose = onClose,
                onShare = { onShare(currentUrl) },
                onDownload = { onDownload(currentUrl) },
            )
        }
    }
}

@Composable
private fun ScreenshotsToolbar(
    title: String,
    onClose: () -> Unit,
    onShare: () -> Unit,
    onDownload: () -> Unit,
) {
    val surface = Color(ContextCompat.getColor(LocalContext.current, R.color.player_surface))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(TOOLBAR_HEIGHT_DP.dp)
            .background(surface),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClose) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = null,
                tint = Color.White,
            )
        }
        Text(
            text = title,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onShare) {
            Icon(
                painter = painterResource(R.drawable.ic_sharing),
                contentDescription = stringResource(R.string.common_share),
                tint = Color.White,
            )
        }
        IconButton(onClick = onDownload) {
            Icon(
                painter = painterResource(R.drawable.ic_download),
                contentDescription = stringResource(R.string.common_download),
                tint = Color.White,
            )
        }
    }
}

@Composable
private fun ScreenshotPage(
    url: String?,
    onToggleUi: () -> Unit,
    onSwipe: () -> Unit,
    onDismiss: () -> Unit,
) {
    var offsetY by remember { mutableFloatStateOf(0f) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { translationY = offsetY }
            .pointerInput(Unit) { detectTapGestures(onTap = { onToggleUi() }) }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        offsetY += dragAmount
                        if (abs(offsetY) > DISMISS_DELTA_LIMIT_PX) onSwipe()
                    },
                    onDragEnd = {
                        if (abs(offsetY) > size.height / 4f) onDismiss() else offsetY = 0f
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        ShikimoriImage(
            url = url,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
            cornerRadius = 0.dp,
        )
    }
}