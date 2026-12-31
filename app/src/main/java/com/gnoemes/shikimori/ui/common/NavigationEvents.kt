package com.gnoemes.shikimori.ui.common

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Parcelable
import androidx.fragment.app.Fragment
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.anime.domain.ScreenshotsNavigationData
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.auth.AuthType
import com.gnoemes.shikimori.entity.chronology.ChronologyNavigationData
import com.gnoemes.shikimori.entity.common.domain.CommonNavigationData
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.forum.domain.ForumType
import com.gnoemes.shikimori.entity.main.BottomScreens
import com.gnoemes.shikimori.entity.manga.presentation.MangaNavigationData
import com.gnoemes.shikimori.entity.rates.presentation.RateNavigationData
import com.gnoemes.shikimori.entity.search.presentation.SearchNavigationData
import com.gnoemes.shikimori.entity.series.presentation.EmbeddedPlayerNavigationData
import com.gnoemes.shikimori.entity.series.presentation.SeriesNavigationData
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo
import com.gnoemes.shikimori.entity.user.presentation.UserHistoryNavigationData
import com.gnoemes.shikimori.ui.auth.AuthActivity
import com.gnoemes.shikimori.ui.main.MainActivity
import com.gnoemes.shikimori.ui.player.PlayerActivity
import com.gnoemes.shikimori.ui.player.web.WebPlayerActivity
import com.gnoemes.shikimori.ui.screenshots.ScreenshotsActivity
import com.gnoemes.shikimori.ui.settings.SettingsActivity
import com.gnoemes.shikimori.utils.toUri

const val ARG_DATA = "data"
const val ARG_SEARCH_DATA = "searchData"
const val ARG_RATE_DATA = "rateData"

sealed interface NavigationEvent {
    data class AnimeDetails(val id: Long) : NavigationEvent
    data class MangaDetails(val data: MangaNavigationData) : NavigationEvent
    data class CharacterDetails(val id: Long) : NavigationEvent
    data class PersonDetails(val id: Long) : NavigationEvent
    data class UserDetails(val id: Long) : NavigationEvent
    data class TopicDetails(val id: Long) : NavigationEvent
    data class ClubDetails(val id: Long) : NavigationEvent
    data class UserFriends(val userId: Long) : NavigationEvent
    data class UserClubs(val userId: Long) : NavigationEvent
    data class UserFavorites(val userId: Long) : NavigationEvent
    data class UserHistory(val data: UserHistoryNavigationData) : NavigationEvent
    data class Series(val data: SeriesNavigationData) : NavigationEvent
    data class Similar(val data: CommonNavigationData) : NavigationEvent
    data class Chronology(val data: ChronologyNavigationData) : NavigationEvent
    data class Topics(val type: ForumType) : NavigationEvent
    data class SelectTab(
            val screenKey: String,
            val searchData: SearchNavigationData? = null,
            val rateData: RateNavigationData? = null
    ) : NavigationEvent
    data class OpenActivity(val request: ActivityRequest) : NavigationEvent
    object PopBack : NavigationEvent
}

sealed interface ActivityRequest {
    data class Authorization(val type: AuthType) : ActivityRequest
    data class Web(val url: String) : ActivityRequest
    object Settings : ActivityRequest
    data class WebPlayer(val video: TranslationVideo) : ActivityRequest
    data class WebUrl(val url: String) : ActivityRequest
    data class EmbeddedPlayer(val data: EmbeddedPlayerNavigationData) : ActivityRequest
    data class ExternalPlayer(val url: String) : ActivityRequest
    data class Share(val text: String?) : ActivityRequest
    data class Screenshots(val data: ScreenshotsNavigationData) : ActivityRequest
}

fun contentEvent(type: Type?, id: Long?): Pair<AnalyticEvent, NavigationEvent>? = when (type) {
    Type.ANIME -> id?.let {
        AnalyticEvent.NAVIGATION_DETAILS_ANIME to NavigationEvent.AnimeDetails(it)
    }
    Type.MANGA -> id?.let {
        AnalyticEvent.NAVIGATION_DETAILS_MANGA to NavigationEvent.MangaDetails(MangaNavigationData(it, Type.MANGA))
    }
    Type.RANOBE -> id?.let {
        AnalyticEvent.NAVIGATION_DETAILS_RANOBE to NavigationEvent.MangaDetails(MangaNavigationData(it, Type.RANOBE))
    }
    Type.CHARACTER -> id?.let {
        AnalyticEvent.NAVIGATION_DETAILS_CHARACTER to NavigationEvent.CharacterDetails(it)
    }
    Type.USER -> id?.let {
        AnalyticEvent.NAVIGATION_DETAILS_USER to NavigationEvent.UserDetails(it)
    }
    Type.PERSON -> id?.let {
        AnalyticEvent.NAVIGATION_DETAILS_PERSON to NavigationEvent.PersonDetails(it)
    }
    Type.TOPIC -> id?.let {
        AnalyticEvent.NAVIGATION_DETAILS_TOPIC to NavigationEvent.TopicDetails(it)
    }
    Type.CLUB -> id?.let {
        AnalyticEvent.NAVIGATION_DETAILS_CLUB to NavigationEvent.ClubDetails(it)
    }
    else -> null
}

fun activityIntent(context: Context?, request: ActivityRequest): Intent? = when (request) {
    is ActivityRequest.Authorization -> AuthActivity.shikimoriAuth(context, request.type)
    is ActivityRequest.Web -> Intent(Intent.ACTION_VIEW, Uri.parse(request.url))
    ActivityRequest.Settings -> Intent(context, SettingsActivity::class.java)
    is ActivityRequest.WebPlayer -> Intent(context, WebPlayerActivity::class.java).apply {
        putExtra(AppExtras.ARGUMENT_URL, request.video.webPlayerUrl)
        putExtra(AppExtras.ARGUMENT_ANIME_ID, request.video.animeId)
        putExtra(AppExtras.ARGUMENT_EPISODE_ID, request.video.episodeIndex.toLong())
    }
    is ActivityRequest.WebUrl -> Intent(context, WebPlayerActivity::class.java).apply {
        putExtra(AppExtras.ARGUMENT_URL, request.url)
    }
    is ActivityRequest.EmbeddedPlayer -> Intent(context, PlayerActivity::class.java).apply {
        putExtra(AppExtras.ARGUMENT_PLAYER_DATA, request.data)
    }
    is ActivityRequest.ExternalPlayer -> Intent(Intent.ACTION_VIEW, request.url.toUri()).apply {
        setDataAndType(request.url.toUri(), "video/mp4")
        putExtra("headers", arrayOf("User-Agent", "sap"))
    }
    is ActivityRequest.Share -> Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, request.text)
    }, context!!.getString(R.string.common_share))
    is ActivityRequest.Screenshots -> ScreenshotsActivity.newIntent(context, request.data)
}

fun NavController.navigateEvent(
        event: NavigationEvent,
        context: Context,
        onSelectTab: (screenKey: String, searchData: SearchNavigationData?, rateData: RateNavigationData?) -> Unit,
        onBack: () -> Unit
) {
    when (event) {
        is NavigationEvent.AnimeDetails -> navigate("${Screens.ANIME_DETAILS}/${event.id}")
        is NavigationEvent.MangaDetails -> withArgument(Screens.MANGA_DETAILS, event.data)
        is NavigationEvent.CharacterDetails -> navigate("${Screens.CHARACTER_DETAILS}/${event.id}")
        is NavigationEvent.PersonDetails -> navigate("${Screens.PERSON_DETAILS}/${event.id}")
        is NavigationEvent.UserDetails -> navigate("${Screens.USER_DETAILS}/${event.id}")
        is NavigationEvent.TopicDetails -> navigate("${Screens.TOPIC_DETAILS}/${event.id}")
        is NavigationEvent.ClubDetails -> navigate("${Screens.CLUB_DETAILS}/${event.id}")
        is NavigationEvent.UserFriends -> navigate("${Screens.USER_FRIENDS}/${event.userId}")
        is NavigationEvent.UserClubs -> navigate("${Screens.USER_CLUBS}/${event.userId}")
        is NavigationEvent.UserFavorites -> navigate("${Screens.USER_FAVORITES}/${event.userId}")
        is NavigationEvent.UserHistory -> withArgument(Screens.USER_HISTORY, event.data)
        is NavigationEvent.Series -> withArgument(Screens.SERIES, event.data)
        is NavigationEvent.Similar -> withArgument(Screens.SIMILAR, event.data)
        is NavigationEvent.Chronology -> withArgument(Screens.CHRONOLOGY, event.data)
        is NavigationEvent.Topics -> navigate("${Screens.TOPICS}?type=${event.type.name}")
        is NavigationEvent.SelectTab -> onSelectTab(event.screenKey, event.searchData, event.rateData)
        is NavigationEvent.OpenActivity -> activityIntent(context, event.request)?.let { intent ->
            if (intent.resolveActivity(context.packageManager) != null) context.startActivity(intent)
        }
        NavigationEvent.PopBack -> onBack()
    }
}

private fun NavController.withArgument(route: String, data: Parcelable) {
    navigate(route)
    currentBackStackEntry?.savedStateHandle?.set(ARG_DATA, data)
}

fun NavController.navigateTab(
        screenKey: String,
        searchData: SearchNavigationData? = null,
        rateData: RateNavigationData? = null
) {
    val hasPayload = searchData != null || rateData != null
    navigate(screenKey) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        if (!hasPayload) restoreState = true
    }
    currentBackStackEntry?.savedStateHandle?.apply {
        searchData?.let { set(ARG_SEARCH_DATA, it) }
        rateData?.let { set(ARG_RATE_DATA, it) }
    }
}

fun Fragment.navigateNavigationEvent(event: NavigationEvent) {
    val activity = requireActivity() as? MainActivity ?: return
    val controller = activity.navController ?: return
    controller.navigateEvent(
            event = event,
            context = requireContext(),
            onSelectTab = { screenKey, searchData, rateData ->
                activity.mainStateHolder.selectTab(screenKey, searchData, rateData)
            },
            onBack = { activity.mainStateHolder.onBackPressed() }
    )
}
