package com.gnoemes.shikimori.ui.main

import android.widget.Toast
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.os.bundleOf
import androidx.fragment.compose.AndroidFragment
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
import com.gnoemes.shikimori.ui.clubs.UserClubsFragment
import com.gnoemes.shikimori.ui.common.ARG_DATA
import com.gnoemes.shikimori.ui.details.DetailsFragment
import com.gnoemes.shikimori.ui.favorites.FavoritesFragment
import com.gnoemes.shikimori.ui.friends.FriendsFragment
import com.gnoemes.shikimori.ui.person.PersonFragment
import com.gnoemes.shikimori.ui.series.SeriesFragment
import com.gnoemes.shikimori.ui.similar.SimilarFragment
import com.gnoemes.shikimori.ui.topic.details.TopicFragment
import com.gnoemes.shikimori.ui.topic.list.TopicListFragment
import com.gnoemes.shikimori.ui.user.UserProfileFragment
import com.gnoemes.shikimori.ui.userhistory.UserHistoryFragment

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
    ) { entry ->
        AndroidFragment(
                UserProfileFragment::class.java,
                arguments = bundleOf(AppExtras.ARGUMENT_USER_ID to (entry.arguments?.getLong("userId") ?: Constants.NO_ID))
        )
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
    ) { entry ->
        AndroidFragment(
                FriendsFragment::class.java,
                arguments = bundleOf(AppExtras.ARGUMENT_USER_ID to (entry.arguments?.getLong("userId") ?: Constants.NO_ID))
        )
    }
    composable(
            "${Screens.USER_CLUBS}/{userId}",
            arguments = listOf(navArgument("userId") { type = NavType.LongType })
    ) { entry ->
        AndroidFragment(
                UserClubsFragment::class.java,
                arguments = bundleOf(AppExtras.ARGUMENT_USER_ID to (entry.arguments?.getLong("userId") ?: Constants.NO_ID))
        )
    }
    composable(
            "${Screens.USER_FAVORITES}/{userId}",
            arguments = listOf(navArgument("userId") { type = NavType.LongType })
    ) { entry ->
        AndroidFragment(
                FavoritesFragment::class.java,
                arguments = bundleOf(AppExtras.ARGUMENT_USER_ID to (entry.arguments?.getLong("userId") ?: Constants.NO_ID))
        )
    }
    composable(
            Screens.USER_HISTORY,
            arguments = listOf(navArgument(ARG_DATA) { type = NavType.ParcelableType(UserHistoryNavigationData::class.java); nullable = true })
    ) { entry ->
        val data = remember(entry) { entry.savedStateHandle.get<UserHistoryNavigationData>(ARG_DATA) }
        AndroidFragment(
                UserHistoryFragment::class.java,
                arguments = bundleOf(
                        AppExtras.ARGUMENT_USER_ID to (data?.id ?: Constants.NO_ID),
                        UserHistoryFragment.USER_NAME to data?.name
                )
        )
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