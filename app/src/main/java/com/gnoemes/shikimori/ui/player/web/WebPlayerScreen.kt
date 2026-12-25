package com.gnoemes.shikimori.ui.player.web

import android.annotation.SuppressLint
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.gnoemes.shikimori.R
import kotlinx.coroutines.delay
import java.util.regex.Pattern
import kotlin.math.roundToInt

const val WEB_PLAYER_ROTATION_BUTTON_TAG = "web_player_rotation_button"
const val WEB_PLAYER_WEB_VIEW_TAG = "web_player_web_view"

private const val ROTATION_BUTTON_HIDE_DELAY_MS = 3_000L
private const val DEFAULT_USER_AGENT = "Mozilla/5.0 (Linux; Android 4.4; Nexus 5 Build/_BuildID_) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/30.0.0.0 Mobile Safari/537.36"
private val VK_REGEX = Pattern.compile("https?://vk\\.com/")

interface WebPlayerHost {
    fun toggleOrientation()

    fun onRotationPositionChanged(x: Float, y: Float)

    fun onFullscreenModeChanged(fullscreen: Boolean)

    fun onOpenExternalLink(url: String)

    fun onWebViewCreated(webView: WebView, chromeClient: VideoWebChromeClient)
}

class WebPlayerOverlayState(initialOffset: Offset) {

    var rotationVisible by mutableStateOf(true)
        private set
    var rotationOffset by mutableStateOf(initialOffset)
        private set
    var showToken by mutableStateOf(0)
        private set

    fun showRotationButton() {
        rotationVisible = true
        showToken++
    }

    fun hideRotationButton() {
        rotationVisible = false
    }

    fun updateOffset(offset: Offset) {
        rotationOffset = offset
    }

    fun clampTo(maxWidth: Int, maxHeight: Int, buttonWidth: Int, buttonHeight: Int, margin: Int) {
        rotationOffset = Offset(
            rotationOffset.x.coerceIn((-(maxWidth - margin - buttonWidth)).toFloat(), margin.toFloat()),
            rotationOffset.y.coerceIn((-(maxHeight - margin - buttonHeight)).toFloat(), margin.toFloat()),
        )
    }
}

@Composable
fun WebPlayerScreen(video: WebPlayerVideo?, overlay: WebPlayerOverlayState, host: WebPlayerHost) {
    val context = LocalContext.current
    val webView = remember(context) { WebView(context) }
    val container = remember(context) { FrameLayout(context) }

    DisposableEffect(webView) {
        onDispose { webView.destroy() }
    }

    LaunchedEffect(overlay.showToken) {
        delay(ROTATION_BUTTON_HIDE_DELAY_MS)
        overlay.hideRotationButton()
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag(WEB_PLAYER_WEB_VIEW_TAG),
            factory = {
                container.apply {
                    removeAllViews()
                    addView(
                        webView,
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        ),
                    )
                    webView.configure(container, video, host)
                }
            },
        )

        if (overlay.rotationVisible) {
            RotationButton(overlay = overlay, host = host, maxWidth = maxWidth, maxHeight = maxHeight)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun WebView.configure(container: FrameLayout, video: WebPlayerVideo?, host: WebPlayerHost) {
    val chromeClient = VideoWebChromeClient(
        container,
        object : WebPlayerWindowCallback {
            override fun onFullscreenMode() = host.onFullscreenModeChanged(true)
            override fun onNormalMode() = host.onFullscreenModeChanged(false)
        },
    )
    webChromeClient = chromeClient
    webViewClient = externalLinkClient(host)
    settings.apply {
        cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
        javaScriptCanOpenWindowsAutomatically = true
        javaScriptEnabled = true
        domStorageEnabled = true
        allowContentAccess = true
        allowUniversalAccessFromFileURLs = true
        userAgentString = DEFAULT_USER_AGENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        }
        mediaPlaybackRequiresUserGesture = false
    }
    when (video) {
        is WebPlayerVideo.Direct -> {
            video.userAgent?.let { settings.userAgentString = it }
            if (video.headers.isEmpty()) loadUrl(video.url) else loadUrl(video.url, video.headers)
        }
        is WebPlayerVideo.Iframe -> loadData(video.html, "text/html", "utf-8")
        is WebPlayerVideo.Invalid -> Unit
        null -> Unit
    }
    host.onWebViewCreated(this, chromeClient)
}

private fun externalLinkClient(host: WebPlayerHost): WebViewClient = object : WebViewClient() {
    @Suppress("DEPRECATION")
    override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
        return if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.LOLLIPOP) {
            openExternalIfVk(url.orEmpty(), host)
        } else {
            super.shouldOverrideUrlLoading(view, url)
        }
    }

    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            openExternalIfVk(request.url.toString(), host)
        } else {
            false
        }
    }
}

private fun openExternalIfVk(url: String, host: WebPlayerHost): Boolean {
    if (!VK_REGEX.matcher(url).find()) return false
    host.onOpenExternalLink(url)
    return true
}

@Composable
private fun BoxScope.RotationButton(overlay: WebPlayerOverlayState, host: WebPlayerHost, maxWidth: Dp, maxHeight: Dp) {
    val view = LocalView.current
    val density = LocalDensity.current
    val margin = with(density) { 16.dp.toPx().toInt() }
    val maxWidthPx = with(density) { maxWidth.roundToPx() }
    val maxHeightPx = with(density) { maxHeight.roundToPx() }
    var buttonSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(maxWidthPx, maxHeightPx, buttonSize) {
        if (buttonSize != IntSize.Zero) {
            overlay.clampTo(maxWidthPx, maxHeightPx, buttonSize.width, buttonSize.height, margin)
        }
    }

    Box(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .testTag(WEB_PLAYER_ROTATION_BUTTON_TAG)
            .padding(16.dp)
            .offset { IntOffset(overlay.rotationOffset.x.roundToInt(), overlay.rotationOffset.y.roundToInt()) }
            .background(
                Color(ContextCompat.getColor(LocalContext.current, R.color.player_surface)),
                CircleShape,
            )
            .onGloballyPositioned { buttonSize = it.size }
            .pointerInput(maxWidthPx, maxHeightPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    overlay.showRotationButton()
                    var longPressed = false
                    var dragging = false
                    var lastPosition = down.position
                    val downTime = System.currentTimeMillis()
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (event.type == PointerEventType.Move && change.pressed) {
                            if (!longPressed && System.currentTimeMillis() - downTime > ViewConfiguration.getLongPressTimeout()) {
                                longPressed = true
                                dragging = true
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            } else if (dragging) {
                                overlay.updateOffset(overlay.rotationOffset + (change.position - lastPosition))
                                overlay.clampTo(maxWidthPx, maxHeightPx, buttonSize.width, buttonSize.height, margin)
                                change.consume()
                            }
                            lastPosition = change.position
                        }
                    } while (change.pressed)
                    if (dragging) host.onRotationPositionChanged(overlay.rotationOffset.x, overlay.rotationOffset.y)
                    else host.toggleOrientation()
                    overlay.showRotationButton()
                }
            }
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Image(painter = painterResource(R.drawable.ic_screen_rotation), contentDescription = null)
    }
}