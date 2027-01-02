package com.gnoemes.shikimori.ui.main

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.core.os.bundleOf
import androidx.fragment.compose.AndroidFragment
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.chronology.ChronologyNavigationData
import com.gnoemes.shikimori.entity.common.domain.CommonNavigationData
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.forum.domain.ForumType
import com.gnoemes.shikimori.entity.manga.presentation.MangaNavigationData
import com.gnoemes.shikimori.entity.series.presentation.SeriesNavigationData
import com.gnoemes.shikimori.entity.user.presentation.UserHistoryNavigationData
import com.gnoemes.shikimori.ui.character.CharacterFragment
import com.gnoemes.shikimori.ui.chronology.ChronologyFragment
import com.gnoemes.shikimori.ui.clubs.UserClubsScreen
import com.gnoemes.shikimori.ui.clubs.UserClubsViewModel
import com.gnoemes.shikimori.ui.common.ARG_DATA
import com.gnoemes.shikimori.ui.common.ListUiState
import com.gnoemes.shikimori.ui.common.navigateEvent
import com.gnoemes.shikimori.ui.components.ShikimoriTopBar
import com.gnoemes.shikimori.ui.details.DetailsFragment
import com.gnoemes.shikimori.ui.favorites.FavoritesScreen
import com.gnoemes.shikimori.ui.favorites.FavoritesViewModel
import com.gnoemes.shikimori.ui.friends.FriendsScreen
import com.gnoemes.shikimori.ui.friends.FriendsViewModel
import com.gnoemes.shikimori.ui.main.MainActivity
import com.gnoemes.shikimori.ui.person.PersonFragment
import com.gnoemes.shikimori.ui.series.SeriesFragment
import com.gnoemes.shikimori.ui.similar.SimilarFragment
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.ui.topic.details.TopicFragment
import com.gnoemes.shikimori.ui.topic.list.TopicListFragment
import com.gnoemes.shikimori.ui.user.UserProfileDestination
import com.gnoemes.shikimori.ui.userhistory.UserHistoryScreen
import com.gnoemes.shikimori.ui.userhistory.UserHistoryViewModel
import kotlinx.coroutines.flow.receiveAsFlow

@Suppress("DEPRECATION")
private fun NavBackStackEntry.takeForumType(): ForumType? = arguments?.getSerializable("type") as? ForumType

internal fun NavGraphBuilder.navigationDestinations(controller: NavHostController) {
    composable(
            "${Screens.ANIME_DETAILS}/{animeId}",
            arguments = listOf(navArgument("animeId") { type = NavType.LongType })
    ) { entry ->
        AndroidFragment(
                DetailsFragment::class.java,
                arguments = bundleOf(AppExtras.ARGUMENT_ANIME_ID to (entry.arguments?.getLong("animeId") ?: 0L))
        )
    }
    composable(
            Screens.MANGA_DETAILS,
            arguments = listOf(navArgument(ARG_DATA) { type = NavType.ParcelableType(MangaNavigationData::class.java); nullable = true })
    ) { entry ->
        val data = remember(entry) { entry.savedStateHandle.get<MangaNavigationData>(ARG_DATA) }
        AndroidFragment(DetailsFragment::class.java, arguments = bundleOf(AppExtras.ARGUMENT_MANGA_DATA to data))
    }
    composable(
            "${Screens.CHARACTER_DETAILS}/{characterId}",
            arguments = listOf(navArgument("characterId") { type = NavType.LongType })
    ) { entry ->
        AndroidFragment(
                CharacterFragment::class.java,
                arguments = bundleOf(AppExtras.ARGUMENT_CHARACTER_ID to (entry.arguments?.getLong("characterId") ?: 0L))
        )
    }
    composable(
            "${Screens.PERSON_DETAILS}/{personId}",
            arguments = listOf(navArgument("personId") { type = NavType.LongType })
    ) { entry ->
        AndroidFragment(
                PersonFragment::class.java,
                arguments = bundleOf(AppExtras.ARGUMENT_PERSON_ID to (entry.arguments?.getLong("personId") ?: 0L))
        )
    }
    composable(
            "${Screens.USER_DETAILS}/{userId}",
            arguments = listOf(navArgument("userId") { type = NavType.LongType })
    ) {
        UserProfileDestination(controller)
    }
    composable(
            "${Screens.TOPIC_DETAILS}/{topicId}",
            arguments = listOf(navArgument("topicId") { type = NavType.LongType })
    ) { entry ->
        AndroidFragment(
                TopicFragment::class.java,
                arguments = bundleOf(AppExtras.ARGUMENT_TOPIC_ID to (entry.arguments?.getLong("topicId") ?: Constants.NO_ID))
        )
    }
    composable(
            "${Screens.CLUB_DETAILS}/{clubId}",
            arguments = listOf(navArgument("clubId") { type = NavType.LongType })
    ) {
        val context = LocalContext.current
        LaunchedEffect(Unit) {
            Toast.makeText(context, context.getString(R.string.error_not_realized), Toast.LENGTH_LONG).show()
            controller.popBackStack()
        }
    }
    composable(
            "${Screens.USER_FRIENDS}/{userId}",
            arguments = listOf(navArgument("userId") { type = NavType.LongType })
    ) {
        val viewModel: FriendsViewModel = hiltViewModel()
        val context = LocalContext.current
        val activity = context as? MainActivity
        if (activity != null) {
            LaunchedEffect(activity) {
                viewModel.navigationEvents.receiveAsFlow().collect { event ->
                    controller.navigateEvent(
                            event = event,
                            context = context,
                            onSelectTab = { screenKey, searchData, rateData -> activity.mainStateHolder.selectTab(screenKey, searchData, rateData) },
                            onBack = { activity.mainStateHolder.onBackPressed() }
                    )
                }
            }
        }
        val state by viewModel.state.collectAsStateWithLifecycle()
        ShikimoriAppTheme {
            Column(Modifier.fillMaxSize()) {
                ShikimoriTopBar(
                        title = stringResource(R.string.common_friends),
                        onBack = { controller.popBackStack() },
                        action = {
                            val count = (state as? ListUiState.Content)?.items?.size
                            if (count != null) {
                                Text(
                                        text = pluralStringResource(R.plurals.friends_count, count, count),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        },
                )
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    FriendsScreen(viewModel = viewModel, onFriendClick = viewModel::onUserClicked)
                }
            }
        }
    }
    composable(
            "${Screens.USER_CLUBS}/{userId}",
            arguments = listOf(navArgument("userId") { type = NavType.LongType })
    ) {
        val viewModel: UserClubsViewModel = hiltViewModel()
        val context = LocalContext.current
        val activity = context as? MainActivity
        if (activity != null) {
            LaunchedEffect(activity) {
                viewModel.navigationEvents.receiveAsFlow().collect { event ->
                    controller.navigateEvent(
                            event = event,
                            context = context,
                            onSelectTab = { screenKey, searchData, rateData -> activity.mainStateHolder.selectTab(screenKey, searchData, rateData) },
                            onBack = { activity.mainStateHolder.onBackPressed() }
                    )
                }
            }
        }
        val state by viewModel.state.collectAsStateWithLifecycle()
        ShikimoriAppTheme {
            Column(Modifier.fillMaxSize()) {
                ShikimoriTopBar(
                        title = stringResource(R.string.common_clubs),
                        onBack = { controller.popBackStack() },
                        action = {
                            val count = (state as? ListUiState.Content)?.items?.size
                            if (count != null) {
                                Text(
                                        text = pluralStringResource(R.plurals.clubs_count, count, count),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        },
                )
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    UserClubsScreen(viewModel = viewModel, onClubClick = viewModel::onClubClicked)
                }
            }
        }
    }
    composable(
            "${Screens.USER_FAVORITES}/{userId}",
            arguments = listOf(navArgument("userId") { type = NavType.LongType })
    ) {
        val viewModel: FavoritesViewModel = hiltViewModel()
        val context = LocalContext.current
        val activity = context as? MainActivity
        if (activity != null) {
            LaunchedEffect(activity) {
                viewModel.navigationEvents.receiveAsFlow().collect { event ->
                    controller.navigateEvent(
                            event = event,
                            context = context,
                            onSelectTab = { screenKey, searchData, rateData -> activity.mainStateHolder.selectTab(screenKey, searchData, rateData) },
                            onBack = { activity.mainStateHolder.onBackPressed() }
                    )
                }
            }
        }
        val count by viewModel.favoritesCount.collectAsStateWithLifecycle()
        ShikimoriAppTheme {
            Column(Modifier.fillMaxSize()) {
                ShikimoriTopBar(
                        title = stringResource(R.string.common_favorite),
                        onBack = { controller.popBackStack() },
                        action = {
                            count?.let {
                                Text(
                                        text = "$it",
                                        color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        },
                )
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    FavoritesScreen(viewModel = viewModel, onContentClick = viewModel::onContentClicked)
                }
            }
        }
    }
    composable(
            Screens.USER_HISTORY,
            arguments = listOf(navArgument(ARG_DATA) { type = NavType.ParcelableType(UserHistoryNavigationData::class.java); nullable = true })
    ) { entry ->
        val viewModel: UserHistoryViewModel = hiltViewModel()
        val context = LocalContext.current
        val activity = context as? MainActivity
        if (activity != null) {
            LaunchedEffect(activity) {
                viewModel.events.collect { event ->
                    controller.navigateEvent(
                            event = event,
                            context = context,
                            onSelectTab = { screenKey, searchData, rateData -> activity.mainStateHolder.selectTab(screenKey, searchData, rateData) },
                            onBack = { activity.mainStateHolder.onBackPressed() }
                    )
                }
            }
        }
        val data = remember(entry) { entry.savedStateHandle.get<UserHistoryNavigationData>(ARG_DATA) }
        val title = data?.name?.takeIf { it.isNotBlank() }
                ?.let { stringResource(R.string.profile_history_format, it) }
                ?: stringResource(R.string.common_user_history)
        ShikimoriAppTheme {
            Column(Modifier.fillMaxSize()) {
                ShikimoriTopBar(title = title, onBack = { controller.popBackStack() })
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    UserHistoryScreen(viewModel = viewModel) { item ->
                        item.target?.let { target -> viewModel.onContentClicked(target.linkedType, target.linkedId) }
                    }
                }
            }
        }
    }
    composable(
            Screens.SERIES,
            arguments = listOf(navArgument(ARG_DATA) { type = NavType.ParcelableType(SeriesNavigationData::class.java); nullable = true })
    ) { entry ->
        val data = remember(entry) { entry.savedStateHandle.get<SeriesNavigationData>(ARG_DATA) }
        AndroidFragment(SeriesFragment::class.java, arguments = bundleOf(SeriesFragment.SERIES_NAVIGATION_DATA to data))
    }
    composable(
            Screens.SIMILAR,
            arguments = listOf(navArgument(ARG_DATA) { type = NavType.ParcelableType(CommonNavigationData::class.java); nullable = true })
    ) { entry ->
        val data = remember(entry) { entry.savedStateHandle.get<CommonNavigationData>(ARG_DATA) }
        AndroidFragment(SimilarFragment::class.java, arguments = bundleOf(SimilarFragment.DATA_KEY to data))
    }
    composable(
            Screens.CHRONOLOGY,
            arguments = listOf(navArgument(ARG_DATA) { type = NavType.ParcelableType(ChronologyNavigationData::class.java); nullable = true })
    ) { entry ->
        val data = remember(entry) { entry.savedStateHandle.get<ChronologyNavigationData>(ARG_DATA) }
        AndroidFragment(ChronologyFragment::class.java, arguments = bundleOf(ChronologyFragment.DATA_KEY to data))
    }
    composable(
            Screens.TOPICS,
            arguments = listOf(navArgument("type") { type = NavType.EnumType(ForumType::class.java); defaultValue = ForumType.ALL })
    ) { entry ->
        val type = remember(entry) { entry.takeForumType() }
        AndroidFragment(TopicListFragment::class.java, arguments = bundleOf(AppExtras.ARGUMENT_FORUM_TYPE to type))
    }
}