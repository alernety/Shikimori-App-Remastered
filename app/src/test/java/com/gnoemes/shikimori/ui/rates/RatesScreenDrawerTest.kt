package com.gnoemes.shikimori.ui.rates

import android.content.Context
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.presentation.RateCategory
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ru-w360dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RatesScreenDrawerTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun drawerTakesThreeQuartersOfScreenWidth() {
        composeRule.setContent {
            ShikimoriAppTheme {
                RatesScreen(
                        state = RatesUiState(
                                categories = listOf(RateCategory(RateStatus.WATCHING, "Watching", 5))
                        ),
                        onEvent = {},
                        onSearchClicked = {},
                        onEmptySearchClicked = {},
                        onUpdateRate = {},
                        onDeleteRate = {}
                )
            }
        }
        composeRule.onNodeWithContentDescription(
                ApplicationProvider.getApplicationContext<Context>().getString(R.string.rates_categories)
        ).performClick()
        composeRule.onNodeWithTag("rates_status_drawer").assertWidthIsEqualTo(270.dp)
    }
}