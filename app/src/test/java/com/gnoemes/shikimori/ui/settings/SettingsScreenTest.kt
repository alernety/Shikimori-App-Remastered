package com.gnoemes.shikimori.ui.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rootScreenRendersSectionsAndOpensTheme() {
        val holder = mockk<SettingsStateHolder>(relaxed = true)
        every { holder.uiState } returns MutableStateFlow(SettingsUiState())

        composeRule.setContent {
            ShikimoriAppTheme {
                SettingsScreen(holder, onBack = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Приложение").assertIsDisplayed()
        composeRule.onNodeWithText("Аниме").assertIsDisplayed()
        composeRule.onNodeWithText("Оформление").assertIsDisplayed()
        composeRule.onNodeWithText("Оформление").performClick()

        verify { holder.openTheme() }
    }

    @Test
    fun donationCardRendersHtmlWithoutLiteralTags() {
        val holder = mockk<SettingsStateHolder>(relaxed = true)
        every { holder.uiState } returns MutableStateFlow(SettingsUiState())

        composeRule.setContent {
            ShikimoriAppTheme {
                SettingsScreen(holder, onBack = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("<b>", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Поддержать разработчика", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("неофициальным", substring = true).assertIsDisplayed()
    }
}