package com.gnoemes.shikimori.ui.person

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.roles.PersonInteractor
import com.gnoemes.shikimori.entity.anime.domain.Anime
import com.gnoemes.shikimori.entity.anime.domain.AnimeType
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.entity.common.domain.Status
import com.gnoemes.shikimori.entity.roles.domain.Character
import com.gnoemes.shikimori.entity.roles.domain.PersonDetails
import com.gnoemes.shikimori.entity.roles.domain.PersonType
import com.gnoemes.shikimori.entity.roles.domain.Work
import com.gnoemes.shikimori.presentation.presenter.common.converter.DetailsContentViewModelConverterImpl
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.date.DateTimeConverter
import io.mockk.every
import io.mockk.mockk
import io.reactivex.Single
import org.joda.time.DateTime
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h1600dp")
class PersonScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private fun personDetails() = PersonDetails(
            id = 1L,
            name = "Person Name",
            nameRu = null,
            nameJp = "Person JP",
            image = Image(null, null, null, null),
            url = "https://shikimori.one/people/1",
            jobTitle = "Voice Actor",
            birthDay = DateTime.now().minusYears(20),
            works = listOf(
                    Work(
                            anime = Anime(
                                    id = 4L,
                                    name = "Work Name",
                                    nameRu = "Работа",
                                    image = Image(null, null, null, null),
                                    url = "work",
                                    type = AnimeType.TV,
                                    score = null,
                                    status = Status.RELEASED,
                                    episodes = 1,
                                    episodesAired = 1,
                                    dateAired = null,
                                    dateReleased = null
                            ),
                            manga = null,
                            role = "Main"
                    )
            ),
            characters = listOf(Character(id = 5L, name = "Char Name", nameRu = "Персонаж", image = Image(null, null, null, null), url = "char")),
            roles = listOf(listOf("Role A", "Role B")),
            topicId = 0L,
            type = PersonType.PERSON,
            favoriteType = PersonType.NONE
    )

    private fun viewModel(interactor: PersonInteractor) = PersonViewModel(
            interactor = interactor,
            contentConverter = DetailsContentViewModelConverterImpl(context, settings()),
            dateTimeConverter = mockk<DateTimeConverter> { every { convertToFullHumanDateString(any()) } returns "Birthday" },
            analyticInteractor = mockk<AnalyticInteractor>(relaxed = true)
    )

    private fun settings() = mockk<SettingsSource> { every { isRussianNaming } returns true }

    @Test
    fun `person screen renders head values sections and roles`() {
        val interactor = mockk<PersonInteractor> { every { getDetails(1L) } returns Single.just(personDetails()) }
        val viewModel = viewModel(interactor)
        viewModel.start(1L)

        composeRule.setContent {
            ShikimoriAppTheme {
                PersonScreen(
                        state = viewModel.state.value,
                        onBack = {},
                        onContentClicked = viewModel::onContentClicked,
                        onLinkClicked = viewModel::onContentClicked,
                        onOpenInBrowser = { null }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.on_eng)).assertIsDisplayed()
        composeRule.onNodeWithText("Person Name").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.on_jp)).assertIsDisplayed()
        composeRule.onNodeWithText("Person JP").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.person_birthday)).assertIsDisplayed()
        composeRule.onNodeWithText("Birthday (20)").assertIsDisplayed()
        composeRule.onNodeWithText("Voice Actor").assertIsDisplayed()
        composeRule.onNodeWithText("Role A:", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.common_characters)).assertIsDisplayed()
        composeRule.onNodeWithText("Персонаж").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.person_best_works)).assertIsDisplayed()
        composeRule.onNodeWithText("Работа").assertIsDisplayed()
    }

    @Test
    fun `person screen renders network error`() {
        val interactor = mockk<PersonInteractor> { every { getDetails(1L) } returns Single.error(NetworkException(null)) }
        val viewModel = viewModel(interactor)
        viewModel.start(1L)

        composeRule.setContent {
            ShikimoriAppTheme {
                PersonScreen(
                        state = viewModel.state.value,
                        onBack = {},
                        onContentClicked = viewModel::onContentClicked,
                        onLinkClicked = viewModel::onContentClicked,
                        onOpenInBrowser = { null }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.common_error_message_without_pull)).assertIsDisplayed()
    }

    @Test
    fun `person screen toolbar offers browser action`() {
        val interactor = mockk<PersonInteractor> { every { getDetails(1L) } returns Single.just(personDetails()) }
        val viewModel = viewModel(interactor)
        viewModel.start(1L)
        var browserOpened = false

        composeRule.setContent {
            ShikimoriAppTheme {
                PersonScreen(
                        state = viewModel.state.value,
                        onBack = {},
                        onContentClicked = viewModel::onContentClicked,
                        onLinkClicked = viewModel::onContentClicked,
                        onOpenInBrowser = {
                            browserOpened = true
                            null
                        }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.common_person)).assertIsDisplayed()
        composeRule.onNodeWithTag("overflow_menu").performClick()
        composeRule.onNodeWithText(context.getString(R.string.common_open_in_browser)).performClick()

        assertTrue(browserOpened)
    }
}