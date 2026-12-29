package com.gnoemes.shikimori.ui.rates

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import com.gnoemes.shikimori.entity.rates.domain.Rate
import com.gnoemes.shikimori.entity.rates.presentation.RateViewModel
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ru-w480dp-h960dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RatesScreenScrollAnchorTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val names = listOf(
            "Alpha", "Bravo", "Charlie", "Delta", "Echo",
            "Foxtrot", "Golf", "Hotel", "India", "Juliet"
    )

    @Test
    fun reorderedListKeepsScrollPosition() {
        val listState = LazyListState(firstVisibleItemIndex = 2, firstVisibleItemScrollOffset = 37)
        val cards = names.mapIndexed { index, name -> animeRate((index + 1).toLong(), name) }
        var state by mutableStateOf(RatesUiState(rates = cards.asViewModels()))
        composeRule.setContent {
            ShikimoriAppTheme {
                RatesScreen(
                        state = state,
                        listState = listState,
                        onEvent = {},
                        onSearchClicked = {},
                        onEmptySearchClicked = {},
                        onUpdateRate = {},
                        onDeleteRate = {}
                )
            }
        }
        composeRule.waitForIdle()
        val anchorId = state.rates[listState.firstVisibleItemIndex].id
        val beforeOffset = listState.firstVisibleItemScrollOffset
        val moved = state.rates[3]
        val reordered = listOf(moved) + state.rates.filter { it.id != moved.id }
        composeRule.runOnIdle { state = state.copy(rates = reordered) }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()
        val expectedIndex = reordered.indexOfFirst { it.id == anchorId }
        assertEquals(expectedIndex, listState.firstVisibleItemIndex)
        assertEquals(beforeOffset, listState.firstVisibleItemScrollOffset)
    }

    private fun List<Rate>.asViewModels() =
            FakeRateViewModelConverter().apply(this, emptyList()).filterIsInstance<RateViewModel>()
}