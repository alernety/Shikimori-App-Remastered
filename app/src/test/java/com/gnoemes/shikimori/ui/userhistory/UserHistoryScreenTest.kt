package com.gnoemes.shikimori.ui.userhistory

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.anime.domain.Anime
import com.gnoemes.shikimori.entity.anime.domain.AnimeType
import com.gnoemes.shikimori.entity.user.presentation.UserHistoryNavigationData
import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.entity.common.domain.Status
import com.gnoemes.shikimori.entity.user.domain.UserHistory
import com.gnoemes.shikimori.ui.common.ARG_DATA
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.date.DateTimeConverter
import com.gnoemes.shikimori.utils.date.DateTimeUtils
import io.mockk.every
import io.mockk.mockk
import io.reactivex.Single
import org.joda.time.DateTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UserHistoryScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val interactor: UserInteractor = mockk()
    private val settings: SettingsSource = mockk()
    private val dateTimeUtils: DateTimeUtils = mockk()
    private val dateConverter: DateTimeConverter = mockk()
    private val analyticInteractor: AnalyticInteractor = mockk(relaxed = true)
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `renders history entry with localized target name and date header`() {
        val now = DateTime.now()
        every { settings.isRussianNaming } returns true
        every { dateTimeUtils.nowDateTime } returns now
        every { dateConverter.convertHistoryDateToString(any()) } returns "January 2026"
        every { dateConverter.convertDateAgoToString(any()) } returns "2 years ago"
        every { interactor.getHistory(7, 1) } returns Single.just(
            listOf(
                UserHistory(
                    id = 1,
                    dateCreated = now,
                    description = "watched anime",
                    target = Anime(
                        id = 11,
                        name = "Attack on Titan",
                        nameRu = "Атака титанов",
                        image = Image(original = null, preview = null, x96 = null, x48 = null),
                        url = "",
                        type = AnimeType.TV,
                        score = null,
                        status = Status.ONGOING,
                        episodes = 0,
                        episodesAired = 0,
                        dateAired = null,
                        dateReleased = null,
                    ),
                )
            )
        )

        val viewModel = UserHistoryViewModel(
            savedStateHandle = SavedStateHandle(mapOf(ARG_DATA to UserHistoryNavigationData(7L, "name"))),
            interactor = interactor,
            settings = settings,
            dateTimeUtils = dateTimeUtils,
            dateConverter = dateConverter,
            analyticInteractor = analyticInteractor,
        )

        composeRule.setContent {
            ShikimoriAppTheme {
                UserHistoryScreen(viewModel = viewModel, onItemClick = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Атака титанов").assertIsDisplayed()
        composeRule.onNodeWithText("watched anime").assertIsDisplayed()
        composeRule.onNodeWithText("2 years ago").assertIsDisplayed()
        composeRule.onNodeWithText("January 2026").assertIsDisplayed()
    }
}