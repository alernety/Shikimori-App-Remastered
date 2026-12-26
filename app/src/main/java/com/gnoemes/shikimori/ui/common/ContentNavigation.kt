package com.gnoemes.shikimori.ui.common

import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.common.presentation.ContentItem
import com.gnoemes.shikimori.entity.manga.presentation.MangaNavigationData
import ru.terrakok.cicerone.Router

fun contentNavigation(item: ContentItem): Pair<AnalyticEvent, KeyScreen>? =
        contentNavigation(item.entityType, item.entityId)

fun contentNavigation(type: Type?, id: Long?): Pair<AnalyticEvent, KeyScreen>? = when (type) {
    Type.ANIME -> id?.let {
        AnalyticEvent.NAVIGATION_DETAILS_ANIME to KeyScreen(Screens.ANIME_DETAILS, it)
    }
    Type.MANGA -> id?.let {
        AnalyticEvent.NAVIGATION_DETAILS_MANGA to KeyScreen(Screens.MANGA_DETAILS, MangaNavigationData(it, Type.MANGA))
    }
    Type.RANOBE -> id?.let {
        AnalyticEvent.NAVIGATION_DETAILS_RANOBE to KeyScreen(Screens.MANGA_DETAILS, MangaNavigationData(it, Type.RANOBE))
    }
    Type.CHARACTER -> id?.let {
        AnalyticEvent.NAVIGATION_DETAILS_CHARACTER to KeyScreen(Screens.CHARACTER_DETAILS, it)
    }
    Type.USER -> id?.let {
        AnalyticEvent.NAVIGATION_DETAILS_USER to KeyScreen(Screens.USER_DETAILS, it)
    }
    Type.PERSON -> id?.let {
        AnalyticEvent.NAVIGATION_DETAILS_PERSON to KeyScreen(Screens.PERSON_DETAILS, it)
    }
    Type.TOPIC -> id?.let {
        AnalyticEvent.NAVIGATION_DETAILS_TOPIC to KeyScreen(Screens.TOPIC_DETAILS, it)
    }
    Type.CLUB -> id?.let {
        AnalyticEvent.NAVIGATION_DETAILS_CLUB to KeyScreen(Screens.CLUB_DETAILS, it)
    }
    else -> null
}

fun webNavigation(url: String): Pair<AnalyticEvent, KeyScreen> =
        AnalyticEvent.NAVIGATION_WEB to KeyScreen(Screens.WEB, url)

fun Router.navigateToContent(type: Type, id: Long, analytics: AnalyticInteractor?) {
    val (event, screen) = contentNavigation(type, id) ?: return
    navigateTo(screen)
    analytics?.logEvent(event)
}