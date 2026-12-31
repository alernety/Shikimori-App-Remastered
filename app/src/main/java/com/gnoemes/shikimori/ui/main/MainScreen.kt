package com.gnoemes.shikimori.ui.main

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
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.os.bundleOf
import androidx.fragment.compose.AndroidFragment
import androidx.fragment.compose.FragmentState
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.chronology.ChronologyNavigationData
import com.gnoemes.shikimori.entity.common.domain.CommonNavigationData
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.forum.domain.ForumType
import com.gnoemes.shikimori.entity.main.BottomScreens
import com.gnoemes.shikimori.entity.manga.presentation.MangaNavigationData
import com.gnoemes.shikimori.entity.series.presentation.SeriesNavigationData
import com.gnoemes.shikimori.entity.user.presentation.UserHistoryNavigationData

private val tabs = listOf(
        Tab(BottomScreens.RATES, R.drawable.ic_bookmark_filled, R.drawable.ic_bookmark, R.string.common_rates),
        Tab(BottomScreens.CALENDAR, R.drawable.ic_calendar_filled, R.drawable.ic_calendar, R.string.common_calendar),
        Tab(BottomScreens.SEARCH, R.drawable.ic_search, R.drawable.ic_search, R.string.common_search),
        Tab(BottomScreens.MAIN, R.drawable.ic_group_filled, R.drawable.ic_group, R.string.common_main),
        Tab(BottomScreens.MORE, R.drawable.ic_profile_selected, R.drawable.ic_profile, R.string.common_profile)
)

private data class Tab(val screenKey: String, val selectedIconRes: Int, val iconRes: Int, val labelRes: Int)

private fun NavGraphBuilder.idDestination(screenKey: String, argName: String) {
    composable(
            "$screenKey/{$argName}",
            arguments = listOf(navArgument(argName) { type = NavType.LongType })
    ) { }
}

private fun NavGraphBuilder.innerScreens() {
    idDestination(Screens.ANIME_DETAILS, "animeId")
    idDestination(Screens.CHARACTER_DETAILS, "characterId")
    idDestination(Screens.PERSON_DETAILS, "personId")
    idDestination(Screens.TOPIC_DETAILS, "topicId")
    idDestination(Screens.USER_DETAILS, "userId")
    idDestination(Screens.CLUB_DETAILS, "clubId")
    idDestination(Screens.USER_FRIENDS, "userId")
    idDestination(Screens.USER_CLUBS, "userId")
    idDestination(Screens.USER_FAVORITES, "userId")
    composable(
            Screens.MANGA_DETAILS,
            arguments = listOf(navArgument("data") { type = NavType.ParcelableType(MangaNavigationData::class.java); nullable = true })
    ) { }
    composable(
            Screens.SERIES,
            arguments = listOf(navArgument("data") { type = NavType.ParcelableType(SeriesNavigationData::class.java); nullable = true })
    ) { }
    composable(
            Screens.USER_HISTORY,
            arguments = listOf(navArgument("data") { type = NavType.ParcelableType(UserHistoryNavigationData::class.java); nullable = true })
    ) { }
    composable(
            Screens.SIMILAR,
            arguments = listOf(navArgument("data") { type = NavType.ParcelableType(CommonNavigationData::class.java); nullable = true })
    ) { }
    composable(
            Screens.CHRONOLOGY,
            arguments = listOf(navArgument("data") { type = NavType.ParcelableType(ChronologyNavigationData::class.java); nullable = true })
    ) { }
    composable(
            Screens.TOPICS,
            arguments = listOf(navArgument("type") { type = NavType.EnumType(ForumType::class.java); defaultValue = ForumType.ALL })
    ) { }
}

@OptIn(ExperimentalMaterial3Api::class)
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
                innerScreens()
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
            val rowScope = this
            tabs.forEach { tab ->
                val selected = state.selectedTab == tab.screenKey
                // TooltipBox's anchor fills max width, so unweighted slots in the
                // NavigationBar row would starve the later tabs; weight each slot.
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    TooltipBox(
                            state = rememberTooltipState(),
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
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