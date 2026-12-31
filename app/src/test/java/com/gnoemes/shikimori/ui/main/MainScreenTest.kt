package com.gnoemes.shikimori.ui.main

import android.os.Looper
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.series.SeriesSyncInteractor
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.main.BottomScreens
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.presentation.RateNavigationData
import com.gnoemes.shikimori.entity.search.presentation.SearchNavigationData
import com.gnoemes.shikimori.entity.search.presentation.SearchPayload
import io.reactivex.Completable
import io.mockk.every
import io.mockk.mockk
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val syncInteractor = mockk<SeriesSyncInteractor> {
        every { startSync() } returns Completable.never()
    }

    private lateinit var stateHolder: MainStateHolder

    @Before
    fun setUp() {
        stateHolder = MainStateHolder(mockk(relaxed = true), syncInteractor)
    }

    @After
    fun tearDown() {
        stateHolder.destroy()
    }

    @Test
    fun `selecting a tab switches the destination and reselect fires the root action`() {
        val rates = FakeTabHost()
        val calendar = FakeTabHost()
        stateHolder.registerTabHost(BottomScreens.RATES, rates)
        stateHolder.registerTabHost(BottomScreens.CALENDAR, calendar)

        composeRule.setContent {
            val state by stateHolder.state.collectAsState()
            MainScreen(state = state, onEvent = stateHolder::onEvent, onBackPress = {}) { key ->
                Box(Modifier.testTag(tabContentTag(key)))
            }
        }

        composeRule.onNodeWithTag(tabContentTag(BottomScreens.RATES)).assertExists()

        composeRule.onNodeWithTag(navTag(BottomScreens.CALENDAR)).performClick()

        composeRule.onNodeWithTag(tabContentTag(BottomScreens.CALENDAR)).assertExists()
        composeRule.onNodeWithTag(tabContentTag(BottomScreens.RATES)).assertDoesNotExist()

        composeRule.onNodeWithTag(navTag(BottomScreens.CALENDAR)).performClick()

        assertEquals(1, calendar.rootActionCount)
        assertEquals(0, rates.rootActionCount)
    }

    @Test
    fun `pending rate data reaches the rates tab once and is cleared by the next selection`() {
        val data = RateNavigationData(7, Type.ANIME, RateStatus.WATCHING)

        stateHolder.onEvent(MainEvent.SelectTab(BottomScreens.RATES, rateData = data))

        assertEquals(data, stateHolder.consumePendingRateData())
        assertNull(stateHolder.consumePendingRateData())

        stateHolder.onEvent(MainEvent.SelectTab(BottomScreens.CALENDAR))

        assertNull(stateHolder.consumePendingRateData())
    }

    @Test
    fun `back press pops the inner stack before the exit confirmation`() {
        val host = FakeTabHost(hasInnerBackStack = true)
        stateHolder.registerTabHost(BottomScreens.RATES, host)

        stateHolder.onBackPressed()

        assertEquals(1, host.popInnerCount)
        assertFalse(stateHolder.state.value.showExitHint)
        assertFalse(stateHolder.state.value.exitRequested)

        host.hasInnerBackStack = false

        stateHolder.onBackPressed()

        assertTrue(stateHolder.state.value.showExitHint)
        assertFalse(stateHolder.state.value.exitRequested)

        stateHolder.onBackPressed()

        assertTrue(stateHolder.state.value.exitRequested)
    }

    @Test
    fun `back dispatch reaches the screen before the nav host consumes it`() {
        var backCount = 0
        lateinit var backDispatcher: OnBackPressedDispatcher

        composeRule.setContent {
            backDispatcher = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            val state by stateHolder.state.collectAsState()
            MainScreen(state = state, onEvent = stateHolder::onEvent, onBackPress = { backCount++ }) { key ->
                Box(Modifier.testTag(tabContentTag(key)))
            }
        }

        backDispatcher.onBackPressed()

        assertEquals(1, backCount)
    }

    @Test
    fun `switching tabs leaves the previous tab's inner stack intact`() {
        val rates = FakeTabHost()
        val calendar = FakeTabHost()
        rates.stackDepth = 2
        rates.hasInnerBackStack = true
        stateHolder.registerTabHost(BottomScreens.RATES, rates)
        stateHolder.registerTabHost(BottomScreens.CALENDAR, calendar)

        stateHolder.onEvent(MainEvent.SelectTab(BottomScreens.CALENDAR))

        assertEquals(BottomScreens.CALENDAR, stateHolder.state.value.selectedTab)
        assertEquals(2, rates.stackDepth)
        assertTrue(rates.hasInnerBackStack)
        assertEquals(0, rates.popInnerCount)
        assertEquals(0, rates.rootActionCount)

        stateHolder.onEvent(MainEvent.SelectTab(BottomScreens.RATES))

        assertEquals(BottomScreens.RATES, stateHolder.state.value.selectedTab)
        assertEquals(0, calendar.popInnerCount)
        assertEquals(0, calendar.rootActionCount)
    }

    @Test
    fun `pending search data is one-shot and re-selection does not replay it`() {
        val data = SearchNavigationData(SearchPayload(studioId = 1), Type.ANIME)

        stateHolder.onEvent(MainEvent.SelectTab(BottomScreens.SEARCH, searchData = data))

        assertEquals(data, stateHolder.consumePendingSearchData())
        assertNull(stateHolder.consumePendingSearchData())
        assertNull(stateHolder.consumePendingRateData())

        stateHolder.onEvent(MainEvent.SelectTab(BottomScreens.SEARCH))

        assertNull(stateHolder.consumePendingSearchData())
    }

    @Test
    fun `root action reaches only the tapped tab and clears its stack`() {
        val rates = FakeTabHost()
        val calendar = FakeTabHost()
        rates.stackDepth = 3
        stateHolder.registerTabHost(BottomScreens.RATES, rates)
        stateHolder.registerTabHost(BottomScreens.CALENDAR, calendar)

        stateHolder.onEvent(MainEvent.TabRootAction(BottomScreens.RATES))
        stateHolder.onEvent(MainEvent.TabRootAction(BottomScreens.MORE))

        assertEquals(1, rates.rootActionCount)
        assertEquals(0, rates.stackDepth)
        assertEquals(0, calendar.rootActionCount)
        assertEquals(BottomScreens.RATES, stateHolder.state.value.selectedTab)
    }

    @Test
    fun `exit hint resets after the timeout so the next press asks again`() {
        stateHolder.onBackPressed()

        assertTrue(stateHolder.state.value.showExitHint)

        shadowOf(Looper.getMainLooper()).idleFor(Constants.EXIT_TIMEOUT, TimeUnit.MILLISECONDS)

        assertFalse(stateHolder.state.value.showExitHint)

        stateHolder.onBackPressed()

        assertTrue(stateHolder.state.value.showExitHint)
    }

    private class FakeTabHost(override var hasInnerBackStack: Boolean = false) : TabHost {
        var popInnerCount = 0
        var rootActionCount = 0
        var stackDepth = 0

        override fun popInnerBackStack() {
            popInnerCount++
            stackDepth = (stackDepth - 1).coerceAtLeast(0)
        }

        override fun invokeTabRootActionOrClearBackStack() {
            rootActionCount++
            stackDepth = 0
        }
    }

    companion object {
        private fun navTag(key: String) = "nav-$key"
        private fun tabContentTag(key: String) = "tab-content-$key"
    }
}