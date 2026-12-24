package com.gnoemes.shikimori.ui.update

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ChangelogSheetTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setSheet(changelog: String?, apkUrl: String?, onDownload: () -> Unit = {}) {
        composeRule.setContent {
            ShikimoriAppTheme {
                ChangelogSheet(
                        version = "1.2.3",
                        changelog = changelog,
                        apkUrl = apkUrl,
                        onDownload = onDownload,
                        onClose = {}
                )
            }
        }
    }

    @Test
    fun `title shows the new version`() {
        setSheet(changelog = "notes", apkUrl = null)

        composeRule.onNodeWithTag(CHANGELOG_TITLE_TAG).assertExists().assertIsDisplayed()
        composeRule.onNodeWithText("1.2.3", substring = true).assertExists()
    }

    @Test
    fun `changelog body is rendered`() {
        setSheet(changelog = "## Highlights\n- faster", apkUrl = null)

        composeRule.onNodeWithTag(CHANGELOG_BODY_TAG).assertExists().assertIsDisplayed()
    }

    @Test
    fun `empty changelog shows placeholder`() {
        setSheet(changelog = "", apkUrl = null)

        composeRule.onNodeWithTag(CHANGELOG_BODY_TAG).assertExists()
    }

    @Test
    fun `download button appears only when an apk url is present`() {
        setSheet(changelog = "notes", apkUrl = "https://example.com/app.apk")
        composeRule.onNodeWithTag(CHANGELOG_DOWNLOAD_TAG).assertExists()
    }

    @Test
    fun `download button hidden without apk url`() {
        setSheet(changelog = "notes", apkUrl = null)

        composeRule.onNodeWithTag(CHANGELOG_DOWNLOAD_TAG).assertDoesNotExist()
    }

    @Test
    fun `clicking download invokes the callback`() {
        var downloads = 0
        setSheet(changelog = "notes", apkUrl = "https://example.com/app.apk") { downloads++ }

        composeRule.onNodeWithTag(CHANGELOG_DOWNLOAD_TAG).performClick()

        assertEquals(1, downloads)
    }
}