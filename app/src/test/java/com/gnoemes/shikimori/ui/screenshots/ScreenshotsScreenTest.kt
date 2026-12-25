package com.gnoemes.shikimori.ui.screenshots

import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import com.gnoemes.shikimori.entity.anime.domain.ScreenshotsNavigationData
import com.gnoemes.shikimori.entity.anime.domain.Screenshot
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru")
class ScreenshotsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val items = listOf(
        Screenshot("https://localhost/1.jpg", null),
        Screenshot("https://localhost/2.jpg", null),
        Screenshot("https://localhost/3.jpg", null),
    )

    @Test
    fun `screenshots screen shows the counter and pages on swipe`() {
        composeRule.setContent {
            ScreenshotsScreen(
                data = ScreenshotsNavigationData(selected = 0, items = items),
                onShare = {},
                onDownload = {},
                onClose = {},
                onUiVisibilityChanged = {},
            )
        }

        composeRule.waitForIdle()

        composeRule.onNodeWithText("1 из 3").assertExists()

        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("2 из 3").assertExists()
    }

    @Test
    fun `tapping the image toggles the toolbar`() {
        var visibilityChanges = 0
        var lastVisible = true
        composeRule.setContent {
            ScreenshotsScreen(
                data = ScreenshotsNavigationData(selected = 0, items = items),
                onShare = {},
                onDownload = {},
                onClose = {},
                onUiVisibilityChanged = { visible ->
                    visibilityChanges++
                    lastVisible = visible
                },
            )
        }

        composeRule.onRoot().performTouchInput { click() }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("1 из 3").assertDoesNotExist()
        assertEquals(1, visibilityChanges)
        assertEquals(false, lastVisible)
    }

    @Test
    fun `dragging down past a quarter of the screen dismisses`() {
        var dismissCount = 0
        composeRule.setContent {
            ScreenshotsScreen(
                data = ScreenshotsNavigationData(selected = 0, items = items),
                onShare = {},
                onDownload = {},
                onClose = { dismissCount++ },
                onUiVisibilityChanged = {},
            )
        }

        val pageHeight = composeRule.onRoot().fetchSemanticsNode().boundsInRoot.height
        composeRule.onRoot().performTouchInput {
            swipeDown(center.y, center.y + pageHeight / 3f)
        }

        assertEquals(1, dismissCount)
    }
}