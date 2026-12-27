package com.gnoemes.shikimori.ui.rates

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import com.gnoemes.shikimori.entity.rates.presentation.RateViewModel
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ru-w480dp-h960dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RatesScreenLoadingTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val rates = FakeRateViewModelConverter()
            .apply(listOf(animeRate(1, "Ergo Proxy")), emptyList())
            .filterIsInstance<RateViewModel>()

    @Test
    fun firstLoadShowsSingleCenteredIndicator() {
        showScreen(RatesUiState(refreshing = true, allLoading = true))
        composeRule.onAllNodes(progressIndicator()).assertCountEquals(1)
    }

    @Test
    fun refreshWithRowsShowsSingleIndicator() {
        showScreen(RatesUiState(refreshing = true, allLoading = true, rates = rates))
        composeRule.onAllNodes(progressIndicator()).assertCountEquals(1)
    }

    private fun progressIndicator() =
            SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)

    private fun showScreen(state: RatesUiState) {
        composeRule.setContent {
            ShikimoriAppTheme {
                RatesScreen(
                        state = state,
                        onEvent = {},
                        onSearchClicked = {},
                        onEmptySearchClicked = {},
                        onUpdateRate = {},
                        onDeleteRate = {}
                )
            }
        }
    }
}