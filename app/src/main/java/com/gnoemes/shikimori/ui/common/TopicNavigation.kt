package com.gnoemes.shikimori.ui.common

import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.manga.presentation.MangaNavigationData
import ru.terrakok.cicerone.Router

fun Router.navigateToContent(type: Type, id: Long, analytics: AnalyticInteractor?) {
    when (type) {
        Type.ANIME -> {
            navigateTo(KeyScreen(Screens.ANIME_DETAILS, id))
            analytics?.logEvent(AnalyticEvent.NAVIGATION_DETAILS_ANIME)
        }

        Type.MANGA -> {
            navigateTo(KeyScreen(Screens.MANGA_DETAILS, MangaNavigationData(id, Type.MANGA)))
            analytics?.logEvent(AnalyticEvent.NAVIGATION_DETAILS_MANGA)
        }

        Type.RANOBE -> {
            navigateTo(KeyScreen(Screens.MANGA_DETAILS, MangaNavigationData(id, Type.RANOBE)))
            analytics?.logEvent(AnalyticEvent.NAVIGATION_DETAILS_RANOBE)
        }

        Type.CHARACTER -> {
            navigateTo(KeyScreen(Screens.CHARACTER_DETAILS, id))
            analytics?.logEvent(AnalyticEvent.NAVIGATION_DETAILS_CHARACTER)
        }

        Type.USER -> {
            navigateTo(KeyScreen(Screens.USER_DETAILS, id))
            analytics?.logEvent(AnalyticEvent.NAVIGATION_DETAILS_USER)
        }

        Type.PERSON -> {
            navigateTo(KeyScreen(Screens.PERSON_DETAILS, id))
            analytics?.logEvent(AnalyticEvent.NAVIGATION_DETAILS_PERSON)
        }

        Type.TOPIC -> {
            navigateTo(KeyScreen(Screens.TOPIC_DETAILS, id))
            analytics?.logEvent(AnalyticEvent.NAVIGATION_DETAILS_TOPIC)
        }

        Type.CLUB -> {
            navigateTo(KeyScreen(Screens.CLUB_DETAILS, id))
            analytics?.logEvent(AnalyticEvent.NAVIGATION_DETAILS_CLUB)
        }

        else -> Unit
    }
}