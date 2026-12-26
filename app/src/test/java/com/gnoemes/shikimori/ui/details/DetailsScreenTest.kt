package com.gnoemes.shikimori.ui.details

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.domain.anime.AnimeInteractor
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.manga.MangaInteractor
import com.gnoemes.shikimori.domain.ranobe.RanobeInteractor
import com.gnoemes.shikimori.domain.rates.RatesInteractor
import com.gnoemes.shikimori.domain.related.RelatedInteractor
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.anime.domain.AnimeDetails
import com.gnoemes.shikimori.entity.anime.domain.AnimeType
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.common.domain.AgeRating
import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.entity.common.domain.Roles
import com.gnoemes.shikimori.entity.common.domain.Status
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.roles.domain.Character
import com.gnoemes.shikimori.presentation.presenter.anime.converter.AnimeDetailsViewModelConverterImpl
import com.gnoemes.shikimori.presentation.presenter.common.converter.DetailsContentViewModelConverterImpl
import com.gnoemes.shikimori.presentation.presenter.common.converter.KefirBBCodesTextProcessorImpl
import com.gnoemes.shikimori.presentation.presenter.common.provider.CommonResourceProvider
import com.gnoemes.shikimori.presentation.presenter.manga.converter.MangaDetailsViewModelConverterImpl
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.date.DateTimeConverter
import io.mockk.every
import io.mockk.mockk
import io.reactivex.Single
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h1600dp")
class DetailsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private fun settings() = mockk<SettingsSource> { every { isRussianNaming } returns true }

    private fun animeDetails() = AnimeDetails(
            id = 1L,
            name = "Anime Name",
            nameRu = "Название Аниме",
            image = Image(null, null, null, null),
            url = "https://shikimori.one/animes/1",
            type = AnimeType.TV,
            status = Status.RELEASED,
            episodes = 12,
            episodesAired = 12,
            dateAired = null,
            dateReleased = null,
            nextEpisodeDate = null,
            namesEnglish = null,
            namesJapanese = null,
            ageRating = AgeRating.NONE,
            score = 8.5,
            duration = 0,
            description = "Anime description",
            descriptionHtml = "",
            franchise = null,
            favoured = false,
            topicId = null,
            genres = emptyList(),
            userRate = null,
            videos = null,
            studios = emptyList(),
            rateScoresStats = emptyList(),
            rateStatusesStats = emptyList()
    )

    private fun character() = Character(
            id = 5L,
            name = "Character Name",
            nameRu = "Имя Персонажа",
            image = Image(null, null, null, null),
            url = "character"
    )

    private fun viewModel(
            animeInteractor: AnimeInteractor,
            relatedInteractor: RelatedInteractor,
            userInteractor: UserInteractor
    ) = DetailsViewModel(
            animeInteractor = animeInteractor,
            mangaInteractor = mockk<MangaInteractor>(relaxed = true),
            ranobeInteractor = mockk<RanobeInteractor>(relaxed = true),
            relatedInteractor = relatedInteractor,
            ratesInteractor = mockk<RatesInteractor>(relaxed = true),
            userInteractor = userInteractor,
            resourceProvider = mockk<CommonResourceProvider>(relaxed = true),
            contentConverter = DetailsContentViewModelConverterImpl(context, settings()),
            animeConverter = AnimeDetailsViewModelConverterImpl(context, settings(), mockk<DateTimeConverter>(), KefirBBCodesTextProcessorImpl(context)),
            mangaConverter = MangaDetailsViewModelConverterImpl(context, settings(), mockk<DateTimeConverter>(), KefirBBCodesTextProcessorImpl(context)),
            analyticInteractor = mockk<AnalyticInteractor>(relaxed = true)
    )

    private fun loggedUser() = mockk<UserInteractor> { every { getMyUserId() } returns Single.just(7L) }

    @Test
    fun `details screen renders head info actions description and characters`() {
        val animeInteractor = mockk<AnimeInteractor> {
            every { getDetails(1L) } returns Single.just(animeDetails())
            every { getRoles(1L) } returns Single.just(Roles(listOf(character()), emptyList()))
            every { getScreenshots(1L) } returns Single.just(emptyList())
        }
        val relatedInteractor = mockk<RelatedInteractor> { every { getAnime(1L) } returns Single.just(emptyList()) }
        val viewModel = viewModel(animeInteractor, relatedInteractor, loggedUser())
        viewModel.start(1L, Type.ANIME)

        composeRule.setContent {
            ShikimoriAppTheme {
                DetailsScreen(
                        state = viewModel.state.value,
                        onBack = {},
                        onEditRate = {},
                        onRateStatus = {},
                        onAction = {},
                        onContentClicked = {},
                        onStudioClicked = {},
                        onGenreClicked = {},
                        onInfoClicked = { _, _ -> },
                        onLinkClicked = { _, _ -> },
                        onSearch = {},
                        onOpenInBrowser = {},
                        onDismissDialog = {},
                        onUpdateRate = {},
                        onDeleteRate = {},
                        onStatusChanged = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Название Аниме")[0].assertIsDisplayed()
        composeRule.onNodeWithText("8.5").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.common_episodes)).assertIsDisplayed()
        composeRule.onNodeWithText("12").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.common_chronology)).assertIsDisplayed()
        composeRule.onNodeWithText("Anime description").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.common_characters)).assertIsDisplayed()
        composeRule.onNodeWithText("Имя Персонажа").assertIsDisplayed()
    }

    @Test
    fun `details screen keeps guest head without rate buttons`() {
        val animeInteractor = mockk<AnimeInteractor> {
            every { getDetails(1L) } returns Single.just(animeDetails())
            every { getRoles(1L) } returns Single.just(Roles(emptyList(), emptyList()))
            every { getScreenshots(1L) } returns Single.just(emptyList())
        }
        val relatedInteractor = mockk<RelatedInteractor> { every { getAnime(1L) } returns Single.just(emptyList()) }
        val userInteractor = mockk<UserInteractor> { every { getMyUserId() } returns Single.just(Constants.NO_ID) }
        val viewModel = viewModel(animeInteractor, relatedInteractor, userInteractor)
        viewModel.start(1L, Type.ANIME)

        composeRule.setContent {
            ShikimoriAppTheme {
                DetailsScreen(
                        state = viewModel.state.value,
                        onBack = {},
                        onEditRate = {},
                        onRateStatus = {},
                        onAction = {},
                        onContentClicked = {},
                        onStudioClicked = {},
                        onGenreClicked = {},
                        onInfoClicked = { _, _ -> },
                        onLinkClicked = { _, _ -> },
                        onSearch = {},
                        onOpenInBrowser = {},
                        onDismissDialog = {},
                        onUpdateRate = {},
                        onDeleteRate = {},
                        onStatusChanged = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Название Аниме")[0].assertIsDisplayed()
        composeRule.onNodeWithContentDescription(context.getString(R.string.rate_add)).assertDoesNotExist()
    }

    @Test
    fun `details screen renders network error`() {
        val animeInteractor = mockk<AnimeInteractor> {
            every { getDetails(1L) } returns Single.error(com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException(null))
        }
        val relatedInteractor = mockk<RelatedInteractor>(relaxed = true)
        val viewModel = viewModel(animeInteractor, relatedInteractor, loggedUser())
        viewModel.start(1L, Type.ANIME)

        composeRule.setContent {
            ShikimoriAppTheme {
                DetailsScreen(
                        state = viewModel.state.value,
                        onBack = {},
                        onEditRate = {},
                        onRateStatus = {},
                        onAction = {},
                        onContentClicked = {},
                        onStudioClicked = {},
                        onGenreClicked = {},
                        onInfoClicked = { _, _ -> },
                        onLinkClicked = { _, _ -> },
                        onSearch = {},
                        onOpenInBrowser = {},
                        onDismissDialog = {},
                        onUpdateRate = {},
                        onDeleteRate = {},
                        onStatusChanged = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.common_error_message_without_pull)).assertIsDisplayed()
    }

    @Test
    fun `details screen hosts watch fab and status dialog`() {
        val animeInteractor = mockk<AnimeInteractor> {
            every { getDetails(1L) } returns Single.just(animeDetails())
            every { getRoles(1L) } returns Single.just(Roles(listOf(character()), emptyList()))
            every { getScreenshots(1L) } returns Single.just(emptyList())
        }
        val relatedInteractor = mockk<RelatedInteractor> { every { getAnime(1L) } returns Single.just(emptyList()) }
        val viewModel = viewModel(animeInteractor, relatedInteractor, loggedUser())
        viewModel.start(1L, Type.ANIME)
        var statusChanged: RateStatus? = null

        composeRule.setContent {
            ShikimoriAppTheme {
                DetailsScreen(
                        state = viewModel.state.value.copy(dialog = DetailsDialog.Status("Anime Name", true, RateStatus.PLANNED)),
                        onBack = {},
                        onEditRate = {},
                        onRateStatus = {},
                        onOpenInBrowser = {},
                        onAction = {},
                        onContentClicked = {},
                        onStudioClicked = {},
                        onGenreClicked = {},
                        onInfoClicked = { _, _ -> },
                        onLinkClicked = { _, _ -> },
                        onSearch = {},
                        onDismissDialog = {},
                        onUpdateRate = {},
                        onDeleteRate = {},
                        onStatusChanged = { statusChanged = it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(context.getString(R.string.details_watch_online)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.rate_watching)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.rate_dropped)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.rate_watching)).performClick()
        composeRule.waitForIdle()

        assertEquals(RateStatus.WATCHING, statusChanged)
    }
}