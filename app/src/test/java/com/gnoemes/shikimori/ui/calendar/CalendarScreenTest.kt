package com.gnoemes.shikimori.ui.calendar

import android.graphics.Color
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.gnoemes.shikimori.domain.calendar.CalendarInteractor
import com.gnoemes.shikimori.entity.anime.domain.Anime
import com.gnoemes.shikimori.entity.anime.domain.AnimeType
import com.gnoemes.shikimori.entity.calendar.domain.CalendarItem
import com.gnoemes.shikimori.entity.calendar.presentation.CalendarAnimeItem
import com.gnoemes.shikimori.entity.calendar.presentation.CalendarViewModel
import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.common.domain.Status
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.reactivex.Single
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import ru.terrakok.cicerone.Router
import ru.terrakok.cicerone.Screen

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CalendarScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `calendar renders converted groups and navigates on card click`() {
        val interactor = mockk<CalendarInteractor>()
        val converter = mockk<CalendarViewModelConverter>()
        val router = mockk<Router>(relaxed = true)

        val anime = Anime(
                1L, "Karakuri Circus", null, Image("https://shikimori.one/i/1.jpg", null, null, null),
                "https://shikimori.one/animes/1", AnimeType.TV, null, Status.ONGOING, 12, 3, null, null
        )
        val calendarItem = CalendarItem(anime, 4, null, null, RateStatus.WATCHING)
        val animeItem = CalendarAnimeItem(1L, "Karakuri Circus", anime.image, false, "4 EP", RateStatus.WATCHING)
        val group = CalendarViewModel("Today", listOf(animeItem))

        every { interactor.getCalendarData() } returns Single.just(listOf(calendarItem))
        every { converter.apply(any()) } returns listOf(group)

        val holder = CalendarStateHolder(interactor, converter, router)
        holder.start()

        composeRule.setContent {
            ShikimoriAppTheme { CalendarScreen(holder) }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Today").assertIsDisplayed()
        composeRule.onNodeWithText("Karakuri Circus").assertIsDisplayed()
        composeRule.onNodeWithText("4 EP").assertIsDisplayed()

        composeRule.onNodeWithText("Karakuri Circus").performClick()
        composeRule.waitForIdle()

        val screen = slot<Screen>()
        verify { router.navigateTo(capture(screen)) }
        assertEquals(Screens.ANIME_DETAILS, screen.captured.screenKey)
        assertEquals(1L, (screen.captured as KeyScreen).transitionData)
    }

    @Test
    fun `spanned description renders its text not builder identity`() {
        val interactor = mockk<CalendarInteractor>()
        val converter = mockk<CalendarViewModelConverter>()
        val router = mockk<Router>(relaxed = true)

        val anime = Anime(
                2L, "Fullmetal Alchemist", null, Image("https://shikimori.one/i/2.jpg", null, null, null),
                "https://shikimori.one/animes/2", AnimeType.TV, null, Status.ONGOING, 64, 2, null, null
        )
        val description = SpannableStringBuilder("Tomorrow 03:00 MSK").apply {
            setSpan(ForegroundColorSpan(Color.GRAY), 0, 8, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        val animeItem = CalendarAnimeItem(2L, "Fullmetal Alchemist", anime.image, false, description, RateStatus.WATCHING)
        val group = CalendarViewModel("Tomorrow", listOf(animeItem))

        every { interactor.getCalendarData() } returns Single.just(emptyList<CalendarItem>())
        every { converter.apply(any()) } returns listOf(group)

        val holder = CalendarStateHolder(interactor, converter, router)
        holder.start()

        composeRule.setContent {
            ShikimoriAppTheme { CalendarScreen(holder) }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Tomorrow 03:00 MSK").assertIsDisplayed()
        composeRule.onNodeWithText("AnnotatedString", substring = true).assertDoesNotExist()
    }
}