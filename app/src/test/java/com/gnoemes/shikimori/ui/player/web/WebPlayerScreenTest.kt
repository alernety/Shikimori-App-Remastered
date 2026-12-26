package com.gnoemes.shikimori.ui.player.web

import android.webkit.WebView
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WebPlayerScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val host = FakeWebPlayerHost()

    @Before
    fun setUp() {
        composeRule.mainClock.autoAdvance = false
    }

    @Test
    fun rotationButtonStartsVisibleAndHidesAfterThreeSeconds() {
        setContent()

        composeRule.onNodeWithTag(WEB_PLAYER_ROTATION_BUTTON_TAG).assertIsDisplayed()

        composeRule.mainClock.advanceTimeBy(3_000)
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithTag(WEB_PLAYER_ROTATION_BUTTON_TAG).assertIsNotDisplayed()
    }

    @Test
    fun tapOnRotationButtonTogglesOrientation() {
        setContent()

        composeRule.onNodeWithTag(WEB_PLAYER_ROTATION_BUTTON_TAG).performTouchInput { click() }

        assertEquals(1, host.toggleOrientationCalls)
    }

    @Test
    fun longPressDragPersistsOffsetWithoutToggling() {
        val overlay = WebPlayerOverlayState(Offset.Zero)
        setContent(overlay = overlay)

        composeRule.onNodeWithTag(WEB_PLAYER_ROTATION_BUTTON_TAG).performTouchInput { down(center) }
        composeRule.waitForIdle()
        assertEquals(1, overlay.showToken)

        Thread.sleep(600)

        composeRule.onNodeWithTag(WEB_PLAYER_ROTATION_BUTTON_TAG).performTouchInput {
            moveTo(center + Offset(10f, 10f))
            moveTo(center + Offset(12f, 8f))
            up()
        }
        composeRule.waitForIdle()

        assertEquals(0, host.toggleOrientationCalls)
        assertEquals(2f, host.lastOffsetX!!)
        assertEquals(-2f, host.lastOffsetY!!)
    }

    @Test
    fun directVideoLoadsIntoWebView() {
        setContent(WebPlayerVideo.Direct(url = "https://cdn.example/v.mp4"))

        composeRule.onNodeWithTag(WEB_PLAYER_WEB_VIEW_TAG).assertIsDisplayed()
        assertEquals("https://cdn.example/v.mp4", shadowOf(host.webView!!).lastLoadedUrl)
    }

    private fun setContent(
        video: WebPlayerVideo? = WebPlayerVideo.Direct(url = "https://cdn.example/v.mp4"),
        overlay: WebPlayerOverlayState = WebPlayerOverlayState(Offset.Zero),
    ) {
        composeRule.setContent {
            ShikimoriAppTheme {
                WebPlayerScreen(video = video, overlay = overlay, host = host)
            }
        }
        composeRule.waitForIdle()
    }

    private class FakeWebPlayerHost : WebPlayerHost {
        var toggleOrientationCalls = 0
        var lastOffsetX: Float? = null
        var lastOffsetY: Float? = null
        var webView: WebView? = null

        override fun toggleOrientation() {
            toggleOrientationCalls++
        }

        override fun onRotationPositionChanged(x: Float, y: Float) {
            lastOffsetX = x
            lastOffsetY = y
        }

        override fun onFullscreenModeChanged(fullscreen: Boolean) = Unit

        override fun onOpenExternalLink(url: String) = Unit

        override fun onWebViewCreated(webView: WebView, chromeClient: VideoWebChromeClient) {
            this.webView = webView
        }
    }
}