package com.gnoemes.shikimori.ui.search

import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.manga.presentation.MangaNavigationData
import ru.terrakok.cicerone.Router

internal class SearchNavigator(
        private val router: Router,
        private val analyticInteractor: AnalyticInteractor
) {

    fun openContent(type: Type, id: Long) {
        when (type) {
            Type.ANIME -> openAnime(id)
            Type.MANGA -> openManga(id)
            Type.RANOBE -> openRanobe(id)
            Type.CHARACTER -> openCharacter(id)
            Type.PERSON -> openPerson(id)
            else -> Unit
        }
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

    private fun openPerson(id: Long) {
        router.navigateTo(KeyScreen(Screens.PERSON_DETAILS, id))
        logEvent(AnalyticEvent.NAVIGATION_DETAILS_PERSON)
    }

    private fun logEvent(event: AnalyticEvent) {
        analyticInteractor.logEvent(event)
    }
}