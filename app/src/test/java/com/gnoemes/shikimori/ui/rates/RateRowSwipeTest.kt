package com.gnoemes.shikimori.ui.rates

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import com.gnoemes.shikimori.entity.rates.domain.RateSwipeAction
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
class RateRowSwipeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val rates = FakeRateViewModelConverter()
            .apply(listOf(animeRate(1, "Ergo Proxy")), emptyList())
            .filterIsInstance<RateViewModel>()

    private val swipes = mutableListOf<Boolean>()

    @Test
    fun dragPastThresholdShowsHintAndFiresOnce() {
        showRow()
        composeRule.onNodeWithTag("rate_row").performTouchInput {
            down(center)
            moveBy(Offset(-width * 0.7f, 0f))
        }
        composeRule.onNodeWithTag("swipe_hint").assertIsDisplayed()
        composeRule.onNodeWithTag("swipe_hint_icon").assertIsDisplayed()
        composeRule.onNodeWithTag("rate_row").performTouchInput { up() }
        composeRule.mainClock.advanceTimeBy(1_000)
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(listOf(true), swipes)
        composeRule.onNodeWithTag("swipe_hint").assertDoesNotExist()
    }

    @Test
    fun dragBelowThresholdShowsHintButFiresNothing() {
        showRow()
        composeRule.onNodeWithTag("rate_row").performTouchInput {
            down(center)
            moveBy(Offset(-width * 0.2f, 0f))
            up()
        }
        composeRule.mainClock.advanceTimeBy(1_000)
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(swipes.isEmpty())
        composeRule.onNodeWithTag("swipe_hint").assertDoesNotExist()
    }

    @Test
    fun rightSwipePastThresholdFiresToRight() {
        showRow()
        composeRule.onNodeWithTag("rate_row").performTouchInput {
            down(center)
            moveBy(Offset(width * 0.7f, 0f))
            up()
        }
        composeRule.mainClock.advanceTimeBy(1_000)
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(listOf(false), swipes)
    }

    @Test
    fun disabledDirectionNeverFiresOrShowsHint() {
        showRow(leftSwipeAction = RateSwipeAction.DISABLED)
        composeRule.onNodeWithTag("rate_row").performTouchInput {
            down(center)
            moveBy(Offset(-width * 0.7f, 0f))
            up()
        }
        composeRule.mainClock.advanceTimeBy(1_000)
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(swipes.isEmpty())
        composeRule.onNodeWithTag("swipe_hint").assertDoesNotExist()
    }

    private fun showRow(leftSwipeAction: RateSwipeAction = RateSwipeAction.INCREMENT) {
        composeRule.setContent {
            ShikimoriAppTheme {
                RateRow(
                        rate = rates.first(),
                        onRateClick = {},
                        onWatchOnline = {},
                        onEdit = {},
                        onPin = {},
                        leftSwipeAction = leftSwipeAction,
                        rightSwipeAction = RateSwipeAction.CHANGE,
                        onSwiped = { toLeft -> swipes.add(toLeft) }
                )
            }
        }
    }
}