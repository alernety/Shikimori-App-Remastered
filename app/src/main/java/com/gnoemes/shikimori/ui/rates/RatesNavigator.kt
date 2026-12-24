package com.gnoemes.shikimori.ui.rates

import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.auth.AuthType
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.manga.presentation.MangaNavigationData
import com.gnoemes.shikimori.entity.main.BottomScreens
import com.gnoemes.shikimori.entity.search.presentation.SearchNavigationData
import com.gnoemes.shikimori.entity.series.presentation.SeriesNavigationData
import ru.terrakok.cicerone.Router

internal class RatesNavigator(
        private val router: Router,
        private val analyticInteractor: AnalyticInteractor
) {

    fun openContent(type: Type, id: Long) {
        when (type) {
            Type.ANIME -> openAnime(id)
            Type.MANGA -> openManga(id)
            Type.RANOBE -> openRanobe(id)
            Type.CHARACTER -> openCharacter(id)
            Type.USER -> openUser(id)
            Type.PERSON -> openPerson(id)
            Type.TOPIC -> openTopic(id)
            Type.CLUB -> openClub(id)
            else -> Unit
        }
    }

    fun openSearch(anime: Boolean) {
        router.navigateTo(KeyScreen(BottomScreens.SEARCH, SearchNavigationData(null, if (anime) Type.ANIME else Type.MANGA)))
    }

    fun openSeries(data: SeriesNavigationData) {
        router.navigateTo(KeyScreen(Screens.SERIES, data))
        logEvent(AnalyticEvent.NAVIGATION_ANIME_TRANSLATIONS_FROM_RATES)
    }

    fun openSignIn() = openAuth(AuthType.SIGN_IN)

    fun openSignUp() = openAuth(AuthType.SIGN_UP)

    fun logEvent(event: AnalyticEvent) {
        analyticInteractor.logEvent(event)
    }

    private fun openAnime(id: Long) {
        router.navigateTo(KeyScreen(Screens.ANIME_DETAILS, id))
        logEvent(AnalyticEvent.NAVIGATION_DETAILS_ANIME)
    }

    private fun openManga(id: Long) {
        router.navigateTo(KeyScreen(Screens.MANGA_DETAILS, MangaNavigationData(id, Type.MANGA)))
        logEvent(AnalyticEvent.NAVIGATION_DETAILS_MANGA)
    }

    private fun openRanobe(id: Long) {
        router.navigateTo(KeyScreen(Screens.MANGA_DETAILS, MangaNavigationData(id, Type.RANOBE)))
        logEvent(AnalyticEvent.NAVIGATION_DETAILS_RANOBE)
    }

    private fun openCharacter(id: Long) {
        router.navigateTo(KeyScreen(Screens.CHARACTER_DETAILS, id))
        logEvent(AnalyticEvent.NAVIGATION_DETAILS_CHARACTER)
    }

    private fun openUser(id: Long) {
        router.navigateTo(KeyScreen(Screens.USER_DETAILS, id))
        logEvent(AnalyticEvent.NAVIGATION_DETAILS_USER)
    }

    private fun openPerson(id: Long) {
        router.navigateTo(KeyScreen(Screens.PERSON_DETAILS, id))
        logEvent(AnalyticEvent.NAVIGATION_DETAILS_PERSON)
    }

    private fun openTopic(id: Long) {
        router.navigateTo(KeyScreen(Screens.TOPIC_DETAILS, id))
        logEvent(AnalyticEvent.NAVIGATION_DETAILS_TOPIC)
    }

    private fun openClub(id: Long) {
        router.navigateTo(KeyScreen(Screens.CLUB_DETAILS, id))
        logEvent(AnalyticEvent.NAVIGATION_DETAILS_CLUB)
    }

    private fun openAuth(authType: AuthType) {
        router.navigateTo(KeyScreen(Screens.AUTHORIZATION, authType))
        logEvent(AnalyticEvent.NAVIGATION_AUTHORIZATION)
    }
}