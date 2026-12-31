package com.gnoemes.shikimori.ui.main

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.gnoemes.shikimori.domain.series.SeriesSyncInteractor
import com.gnoemes.shikimori.entity.main.BottomScreens
import io.reactivex.Completable
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainScreenRootActionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val syncInteractor = mockk<SeriesSyncInteractor> {
        every { startSync() } returns Completable.never()
    }

    private lateinit var stateHolder: MainStateHolder
    private lateinit var collectorScope: CoroutineScope

    @Before
    fun setUp() {
        stateHolder = MainStateHolder(mockk(relaxed = true), syncInteractor)
        collectorScope = CoroutineScope(Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        collectorScope.cancel()
        stateHolder.destroy()
    }

    @Test
    fun `re-tap at the tab root delivers the root action through the flow`() {
        val received = mutableListOf<String>()
        collectorScope.launch {
            stateHolder.rootActions.collect { received.add(it) }
        }

        composeRule.setContent {
            val state by stateHolder.state.collectAsState()
            MainScreen(state = state, onEvent = stateHolder::onEvent, onBackPress = {}, mainStateHolder = stateHolder) { key ->
                Box(Modifier.testTag("tab-content-$key"))
            }
        }

        composeRule.onNodeWithTag("nav-${BottomScreens.RATES}").performClick()

        assertEquals(listOf(BottomScreens.RATES), received)
    }
}