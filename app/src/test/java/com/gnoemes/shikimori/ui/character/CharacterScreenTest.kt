package com.gnoemes.shikimori.ui.character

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
import com.gnoemes.shikimori.domain.roles.CharacterInteractor
import com.gnoemes.shikimori.entity.anime.domain.Anime
import com.gnoemes.shikimori.entity.anime.domain.AnimeType
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.entity.common.domain.Status
import com.gnoemes.shikimori.entity.roles.domain.CharacterDetails
import com.gnoemes.shikimori.entity.roles.domain.Person
import com.gnoemes.shikimori.presentation.presenter.common.converter.DetailsContentViewModelConverterImpl
import com.gnoemes.shikimori.presentation.presenter.common.converter.KefirBBCodesTextProcessorImpl
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import io.mockk.every
import io.mockk.mockk
import io.reactivex.Single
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
class CharacterScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private fun characterDetails() = CharacterDetails(
            id = 1L,
            name = "Character Name",
            nameRu = "Имя",
            image = Image(null, null, null, null),
            url = "https://shikimori.one/characters/1",
            nameAlt = "Other Name",
            nameJp = "Name JP",
            description = "Character description",
            descriptionSource = null,
            seyu = listOf(Person(id = 2L, name = "Seyu Name", nameRu = "Имя Сэйю", image = Image(null, null, null, null), url = "seyu")),
            animes = listOf(
                    Anime(
                            id = 3L,
                            name = "Anime Name",
                            nameRu = "Аниме Тайтл",
                            image = Image(null, null, null, null),
                            url = "anime",
                            type = AnimeType.TV,
                            score = null,
                            status = Status.RELEASED,
                            episodes = 12,
                            episodesAired = 12,
                            dateAired = null,
                            dateReleased = null
                    )
            ),
            mangas = emptyList()
    )

    private fun viewModel(interactor: CharacterInteractor) = CharacterViewModel(
            interactor = interactor,
            contentConverter = DetailsContentViewModelConverterImpl(context, settings()),
            textProcessor = KefirBBCodesTextProcessorImpl(context),
            analyticInteractor = mockk<AnalyticInteractor>(relaxed = true)
    )

    private fun settings() = mockk<SettingsSource> { every { isRussianNaming } returns true }

    @Test
    fun `character screen renders head values sections and description`() {
        val interactor = mockk<CharacterInteractor> { every { getDetails(1L) } returns Single.just(characterDetails()) }
        val viewModel = viewModel(interactor)
        viewModel.start(1L)

        composeRule.setContent {
            ShikimoriAppTheme {
                CharacterScreen(
                        state = viewModel.state.value,
                        onBack = {},
                        onContentClicked = viewModel::onContentClicked,
                        onLinkClicked = viewModel::onContentClicked,
                        onOpenInBrowser = { null },
                        onOpenSource = { null }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.on_ru)).assertIsDisplayed()
        composeRule.onNodeWithText("Имя").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.others)).assertIsDisplayed()
        composeRule.onNodeWithText("Other Name").assertIsDisplayed()
        composeRule.onNodeWithText("Character description").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.common_seyu)).assertIsDisplayed()
        composeRule.onNodeWithText("Имя Сэйю").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.common_anime)).assertIsDisplayed()
        composeRule.onNodeWithText("Аниме Тайтл").assertIsDisplayed()
    }

    @Test
    fun `character screen renders network error`() {
        val interactor = mockk<CharacterInteractor> { every { getDetails(1L) } returns Single.error(NetworkException(null)) }
        val viewModel = viewModel(interactor)
        viewModel.start(1L)

        composeRule.setContent {
            ShikimoriAppTheme {
                CharacterScreen(
                        state = viewModel.state.value,
                        onBack = {},
                        onContentClicked = viewModel::onContentClicked,
                        onLinkClicked = viewModel::onContentClicked,
                        onOpenInBrowser = { null },
                        onOpenSource = { null }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.common_error_message_without_pull)).assertIsDisplayed()
    }

    @Test
    fun `character screen toolbar offers browser and source actions`() {
        val interactor = mockk<CharacterInteractor> { every { getDetails(1L) } returns Single.just(characterDetails()) }
        val viewModel = viewModel(interactor)
        viewModel.start(1L)
        var sourceOpened = false

        composeRule.setContent {
            ShikimoriAppTheme {
                CharacterScreen(
                        state = viewModel.state.value,
                        onBack = {},
                        onContentClicked = viewModel::onContentClicked,
                        onLinkClicked = viewModel::onContentClicked,
                        onOpenInBrowser = { null },
                        onOpenSource = {
                            sourceOpened = true
                            null
                        }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.common_character)).assertIsDisplayed()
        composeRule.onNodeWithTag("overflow_menu").performClick()
        composeRule.onNodeWithText(context.getString(R.string.common_open_in_browser)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.common_source)).performClick()

        assertTrue(sourceOpened)
    }
}