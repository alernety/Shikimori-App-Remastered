package com.gnoemes.shikimori.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.os.bundleOf
import androidx.fragment.compose.AndroidFragment
import androidx.fragment.compose.FragmentState
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.main.BottomScreens

private val tabs = listOf(
        Tab(BottomScreens.RATES, R.drawable.ic_bookmark_filled, R.drawable.ic_bookmark, R.string.common_rates),
        Tab(BottomScreens.CALENDAR, R.drawable.ic_calendar_filled, R.drawable.ic_calendar, R.string.common_calendar),
        Tab(BottomScreens.SEARCH, R.drawable.ic_search, R.drawable.ic_search, R.string.common_search),
        Tab(BottomScreens.MAIN, R.drawable.ic_group_filled, R.drawable.ic_group, R.string.common_main),
        Tab(BottomScreens.MORE, R.drawable.ic_profile_selected, R.drawable.ic_profile, R.string.common_profile)
)

private data class Tab(val screenKey: String, val selectedIconRes: Int, val iconRes: Int, val labelRes: Int)

@Composable
fun MainScreen(
        state: MainState,
        onEvent: (MainEvent) -> Unit,
        onBackPress: () -> Unit,
        content: (@Composable (String) -> Unit)? = null
) {
    val navController = rememberNavController()
    val tabFragmentStates = remember { tabs.associateBy { it.screenKey }.mapValues { FragmentState() } }
    val tabContent: @Composable (String) -> Unit = content ?: { key ->
        AndroidFragment<TabHostFragment>(
                fragmentState = tabFragmentStates.getValue(key),
                arguments = bundleOf(TabHostFragment.ARG_SCREEN to key)
        )
    }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).statusBarsPadding()) {
            NavHost(
                    navController = navController,
                    startDestination = BottomScreens.RATES,
                    enterTransition = { fadeIn() },
                    exitTransition = { fadeOut() }
            ) {
                tabs.forEach { tab ->
                    composable(tab.screenKey) {
                        tabContent(tab.screenKey)
                    }
                }
            }
            LaunchedEffect(state.selectedTab) {
                navController.navigate(state.selectedTab) {
                    launchSingleTop = true
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    restoreState = true
                }
            }
        }
        BackHandler(enabled = true) { onBackPress() }
        NavigationBar {
            tabs.forEach { tab ->
                val selected = state.selectedTab == tab.screenKey
                NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (selected) onEvent(MainEvent.TabRootAction(tab.screenKey))
                            else onEvent(MainEvent.SelectTab(tab.screenKey))
                        },
                        icon = {
                            Icon(
                                    painter = painterResource(if (selected) tab.selectedIconRes else tab.iconRes),
                                    contentDescription = stringResource(tab.labelRes)
                            )
                        },
                        label = { Text(stringResource(tab.labelRes)) },
                        modifier = Modifier.testTag("nav-${tab.screenKey}")
                )
            }
        }
    }
}