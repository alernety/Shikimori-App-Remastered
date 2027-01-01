package com.gnoemes.shikimori.ui.main

import androidx.lifecycle.ViewModelStore
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.main.BottomScreens
import com.gnoemes.shikimori.entity.search.presentation.SearchNavigationData
import com.gnoemes.shikimori.entity.series.presentation.SeriesNavigationData
import com.gnoemes.shikimori.entity.user.presentation.UserHistoryNavigationData
import com.gnoemes.shikimori.ui.common.ARG_DATA
import com.gnoemes.shikimori.ui.common.ARG_SEARCH_DATA
import com.gnoemes.shikimori.ui.common.NavigationEvent
import com.gnoemes.shikimori.ui.common.navigateEvent
import com.gnoemes.shikimori.ui.common.navigateTab
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class NavigationDestinationsTest {

    private fun controller(): NavHostController {
        val context = RuntimeEnvironment.getApplication()
        val controller = NavHostController(context)
        controller.setViewModelStore(ViewModelStore())
        controller.navigatorProvider.addNavigator(ComposeNavigator())
        controller.graph = controller.navigatorProvider.navigation(BottomScreens.RATES) {
            composable(BottomScreens.RATES) { }
            composable(BottomScreens.SEARCH) { }
            navigationDestinations(controller)
        }
        return controller
    }

    @Suppress("DEPRECATION")
    @Test
    fun `series payload survives a save and restore cycle`() {
        val context = RuntimeEnvironment.getApplication()
        val data = SeriesNavigationData(1, Image(null, null, null, null), "name", "nameEng", null, 0, null)
        val controller = controller()

        controller.navigateEvent(
                event = NavigationEvent.Series(data),
                context = context,
                onSelectTab = { _, _, _ -> },
                onBack = { }
        )

        val entry = controller.currentBackStackEntry!!
        assertEquals(Screens.SERIES, entry.destination.route)
        assertEquals(data, entry.savedStateHandle.get<SeriesNavigationData>(ARG_DATA))

        val saved = controller.saveState()
        controller.restoreState(saved)

        assertEquals(data, controller.currentBackStackEntry!!.savedStateHandle.get<SeriesNavigationData>(ARG_DATA))
    }

    @Suppress("DEPRECATION")
    @Test
    fun `user-section routes carry their arguments`() {
        val context = RuntimeEnvironment.getApplication()
        val controller = controller()

        controller.navigateEvent(NavigationEvent.UserClubs(5), context, onSelectTab = { _, _, _ -> }, onBack = { })
        var entry = controller.currentBackStackEntry!!
        assertEquals("${Screens.USER_CLUBS}/{userId}", entry.destination.route)
        assertEquals(5L, entry.arguments?.getLong("userId"))

        controller.navigateEvent(NavigationEvent.UserFriends(6), context, onSelectTab = { _, _, _ -> }, onBack = { })
        entry = controller.currentBackStackEntry!!
        assertEquals("${Screens.USER_FRIENDS}/{userId}", entry.destination.route)
        assertEquals(6L, entry.arguments?.getLong("userId"))

        controller.navigateEvent(NavigationEvent.UserFavorites(7), context, onSelectTab = { _, _, _ -> }, onBack = { })
        entry = controller.currentBackStackEntry!!
        assertEquals("${Screens.USER_FAVORITES}/{userId}", entry.destination.route)
        assertEquals(7L, entry.arguments?.getLong("userId"))

        controller.navigateEvent(NavigationEvent.UserDetails(8), context, onSelectTab = { _, _, _ -> }, onBack = { })
        entry = controller.currentBackStackEntry!!
        assertEquals("${Screens.USER_DETAILS}/{userId}", entry.destination.route)
        assertEquals(8L, entry.arguments?.getLong("userId"))

        val historyData = UserHistoryNavigationData(9, "name")
        controller.navigateEvent(NavigationEvent.UserHistory(historyData), context, onSelectTab = { _, _, _ -> }, onBack = { })
        entry = controller.currentBackStackEntry!!
        assertEquals(Screens.USER_HISTORY, entry.destination.route)
        assertEquals(historyData, entry.savedStateHandle.get<UserHistoryNavigationData>(ARG_DATA))
    }

    @Suppress("DEPRECATION")
    @Test
    fun `search tab payload survives a save and restore cycle`() {
        val context = RuntimeEnvironment.getApplication()
        val data = SearchNavigationData(null, Type.ANIME)
        val controller = controller()

        controller.navigateTab(BottomScreens.SEARCH, searchData = data)

        val entry = controller.currentBackStackEntry!!
        assertEquals(BottomScreens.SEARCH, entry.destination.route)
        assertEquals(data, entry.savedStateHandle.get<SearchNavigationData>(ARG_SEARCH_DATA))

        val saved = controller.saveState()
        controller.restoreState(saved)

        assertEquals(data, controller.currentBackStackEntry!!.savedStateHandle.get<SearchNavigationData>(ARG_SEARCH_DATA))
    }
}
