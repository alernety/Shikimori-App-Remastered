package com.gnoemes.shikimori.ui.rates

import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.auth.AuthType
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.main.BottomScreens
import com.gnoemes.shikimori.entity.search.presentation.SearchNavigationData
import com.gnoemes.shikimori.entity.series.presentation.SeriesNavigationData
import com.gnoemes.shikimori.ui.common.contentNavigation
import ru.terrakok.cicerone.Router

internal class RatesNavigator(
        private val router: Router,
        private val analyticInteractor: AnalyticInteractor
) {

    fun openContent(type: Type, id: Long) {
        val (event, screen) = contentNavigation(type, id) ?: return
        router.navigateTo(screen)
        logEvent(event)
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

    private fun openAuth(authType: AuthType) {
        router.navigateTo(KeyScreen(Screens.AUTHORIZATION, authType))
        logEvent(AnalyticEvent.NAVIGATION_AUTHORIZATION)
    }
}