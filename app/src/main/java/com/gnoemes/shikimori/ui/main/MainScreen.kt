package com.gnoemes.shikimori.ui.main

import android.os.Bundle
import android.os.Parcelable
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.os.bundleOf
import androidx.fragment.compose.AndroidFragment
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.main.BottomScreens
import com.gnoemes.shikimori.entity.rates.presentation.RateNavigationData
import com.gnoemes.shikimori.entity.search.presentation.SearchNavigationData
import com.gnoemes.shikimori.ui.calendar.CalendarFragment
import com.gnoemes.shikimori.ui.common.ARG_RATE_DATA
import com.gnoemes.shikimori.ui.common.ARG_SEARCH_DATA
import com.gnoemes.shikimori.ui.common.navigateTab
import com.gnoemes.shikimori.ui.rates.RateFragment
import com.gnoemes.shikimori.ui.search.SearchFragment
import com.gnoemes.shikimori.ui.user.UserProfileDestination

private val tabs = listOf(
        Tab(BottomScreens.RATES, R.drawable.ic_bookmark_filled, R.drawable.ic_bookmark, R.string.common_rates),
        Tab(BottomScreens.CALENDAR, R.drawable.ic_calendar_filled, R.drawable.ic_calendar, R.string.common_calendar),
        Tab(BottomScreens.SEARCH, R.drawable.ic_search, R.drawable.ic_search, R.string.common_search),
        Tab(BottomScreens.MAIN, R.drawable.ic_group_filled, R.drawable.ic_group, R.string.common_main),
        Tab(BottomScreens.MORE, R.drawable.ic_profile_selected, R.drawable.ic_profile, R.string.common_profile)
)

private data class Tab(val screenKey: String, val selectedIconRes: Int, val iconRes: Int, val labelRes: Int)

private class TabHostAdapter(
        private val screenKey: String,
        private val navController: NavController,
        private val mainStateHolder: MainStateHolder
) : TabHost {

    override val hasInnerBackStack: Boolean
        get() {
            val entries: List<NavBackStackEntry> = navController.currentBackStack.value
            val index = entries.indexOfFirst { it.destination.route == screenKey }
            return index != -1 && index < entries.size - 1
        }

    override fun popInnerBackStack() {
        navController.popBackStack()
    }

    override fun invokeTabRootActionOrClearBackStack() {
        val hasRootAction = screenKey == BottomScreens.RATES || screenKey == BottomScreens.SEARCH
        if (hasInnerBackStack || !hasRootAction) navController.popBackStack(screenKey, false, false)
        else mainStateHolder.emitTabRootAction(screenKey)
    }
}

private fun NavBackStackEntry.tabPayload(screenKey: String): Parcelable? = when (screenKey) {
    BottomScreens.RATES -> savedStateHandle.get<RateNavigationData>(ARG_RATE_DATA)?.also { savedStateHandle.remove<RateNavigationData>(ARG_RATE_DATA) }
    BottomScreens.SEARCH -> savedStateHandle.get<SearchNavigationData>(ARG_SEARCH_DATA)?.also { savedStateHandle.remove<SearchNavigationData>(ARG_SEARCH_DATA) }
    else -> null
}

@Composable
private fun TabDestination(screenKey: String, entry: NavBackStackEntry, controller: NavHostController) {
    if (screenKey == BottomScreens.MORE) {
        UserProfileDestination(controller)
        return
    }
    val payload = remember(entry) { entry.tabPayload(screenKey) }
    val arguments = when (screenKey) {
        BottomScreens.RATES -> bundleOf(AppExtras.ARGUMENT_RATE_DATA to payload)
        BottomScreens.SEARCH -> bundleOf(AppExtras.ARGUMENT_SEARCH_DATA to payload)
        else -> Bundle.EMPTY
    }
    val fragmentClass = when (screenKey) {
        BottomScreens.RATES -> RateFragment::class.java
        BottomScreens.CALENDAR -> CalendarFragment::class.java
        BottomScreens.SEARCH -> SearchFragment::class.java
        BottomScreens.MAIN -> MainFeedFragment::class.java
        else -> error("Unknown tab: $screenKey")
    }
    AndroidFragment(fragmentClass, arguments = arguments)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
        state: MainState,
        onEvent: (MainEvent) -> Unit,
        onBackPress: () -> Unit,
        navController: NavHostController? = null,
        mainStateHolder: MainStateHolder? = null,
        content: (@Composable (String) -> Unit)? = null
) {
    val controller = navController ?: rememberNavController()
    val holder = mainStateHolder

    if (holder != null) {
        val tabHosts = remember(controller) {
            tabs.associate { it.screenKey to TabHostAdapter(it.screenKey, controller, holder) }
        }
        DisposableEffect(controller, holder) {
            tabHosts.forEach { (key, host) -> holder.registerTabHost(key, host) }
            onDispose { tabHosts.keys.forEach { holder.unregisterTabHost(it) } }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).statusBarsPadding()) {
            NavHost(
                    navController = controller,
                    startDestination = BottomScreens.RATES,
                    enterTransition = { fadeIn() },
                    exitTransition = { fadeOut() }
            ) {
                tabs.forEach { tab ->
                    composable(tab.screenKey) { entry ->
                        content?.invoke(tab.screenKey) ?: TabDestination(tab.screenKey, entry, controller)
                    }
                }
                navigationDestinations(controller)
            }
            LaunchedEffect(state.selectedTab, state.pendingSearchData, state.pendingRateData) {
                controller.navigateTab(state.selectedTab, state.pendingSearchData, state.pendingRateData)
            }
        }
        BackHandler(enabled = true) { onBackPress() }
        NavigationBar {
            val rowScope = this
            tabs.forEach { tab ->
                val selected = state.selectedTab == tab.screenKey
                // TooltipBox's anchor fills max width, so unweighted slots in the
                // NavigationBar row would starve the later tabs; weight each slot.
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    TooltipBox(
                            state = rememberTooltipState(),
                            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                            tooltip = { PlainTooltip { Text(stringResource(tab.labelRes)) } }
                    ) {
                        rowScope.NavigationBarItem(
                                selected = selected,
                                alwaysShowLabel = selected,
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
    }
}