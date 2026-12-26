package com.gnoemes.shikimori.ui.chronology

import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.manga.presentation.MangaNavigationData
import ru.terrakok.cicerone.Router

internal class ChronologyNavigator(
        private val router: Router,
        private val analyticInteractor: AnalyticInteractor
) {

    fun openContent(type: Type, id: Long) {
        when (type) {
            Type.ANIME -> {
                router.navigateTo(KeyScreen(Screens.ANIME_DETAILS, id))
                logEvent(AnalyticEvent.NAVIGATION_DETAILS_ANIME)
            }
            Type.MANGA -> {
                router.navigateTo(KeyScreen(Screens.MANGA_DETAILS, MangaNavigationData(id, Type.MANGA)))
                logEvent(AnalyticEvent.NAVIGATION_DETAILS_MANGA)
            }
            Type.RANOBE -> {
                router.navigateTo(KeyScreen(Screens.MANGA_DETAILS, MangaNavigationData(id, Type.RANOBE)))
                logEvent(AnalyticEvent.NAVIGATION_DETAILS_RANOBE)
            }
            else -> Unit
        }
    }

    fun openWeb(url: String?) {
        router.navigateTo(KeyScreen(Screens.WEB, url))
        logEvent(AnalyticEvent.NAVIGATION_WEB)
    }

    fun logEvent(event: AnalyticEvent) {
        analyticInteractor.logEvent(event)
    }
}