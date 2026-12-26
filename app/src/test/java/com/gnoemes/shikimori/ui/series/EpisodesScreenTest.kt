package com.gnoemes.shikimori.ui.series

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.rates.RatesInteractor
import com.gnoemes.shikimori.domain.series.SeriesInteractor
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.domain.UserRate
import com.gnoemes.shikimori.entity.series.domain.Episode
import com.gnoemes.shikimori.entity.series.domain.EpisodeChanges
import com.gnoemes.shikimori.entity.series.presentation.EpisodeViewModel
import com.gnoemes.shikimori.entity.series.presentation.EpisodesNavigationData
import com.gnoemes.shikimori.entity.user.domain.UserStatus
import com.gnoemes.shikimori.presentation.presenter.common.provider.CommonResourceProvider
import com.gnoemes.shikimori.ui.series.converter.EpisodeViewModelConverter
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.rx.GraphQLFallbackNotifier
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.reactivex.Completable
import io.reactivex.Observable
import io.reactivex.Single
import io.reactivex.android.plugins.RxAndroidPlugins
import io.reactivex.plugins.RxJavaPlugins
import io.reactivex.schedulers.Schedulers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import androidx.compose.ui.test.junit4.createComposeRule

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EpisodesScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val interactor: SeriesInteractor = mockk(relaxed = true)
    private val ratesInteractor: RatesInteractor = mockk(relaxed = true)
    private val userInteractor: UserInteractor = mockk(relaxed = true)
    private val converter: EpisodeViewModelConverter = mockk()
    private val commonResourceProvider: CommonResourceProvider = mockk(relaxed = true)
    private val analyticInteractor: AnalyticInteractor = mockk(relaxed = true)
    private val graphQLFallbackNotifier: GraphQLFallbackNotifier = mockk(relaxed = true)

    private val episodes = listOf(
        Episode(1L, 1, 10L, emptyList(), emptyList(), "", true),
        Episode(2L, 2, 10L, emptyList(), emptyList(), "", false),
        Episode(3L, 3, 10L, emptyList(), emptyList(), "", false)
    )

    @Before
    fun setUp() {
        RxAndroidPlugins.setInitMainThreadSchedulerHandler { Schedulers.trampoline() }
        RxAndroidPlugins.setMainThreadSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setIoSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setNewThreadSchedulerHandler { Schedulers.trampoline() }

        every { interactor.getEpisodes(any(), any()) } returns Single.just(episodes)
        every { interactor.getEpisodeChanges() } returns Observable.never()
        every { interactor.sendEpisodeChanges(any()) } returns Completable.complete()
        every { userInteractor.getUserStatus() } returns UserStatus.AUTHORIZED
        every { graphQLFallbackNotifier.observe() } returns Observable.never()
        every { converter.convert(any(), any(), any()) } answers {
            val userStatus = thirdArg<UserStatus>()
            firstArg<List<Episode>>().map { episode ->
                episodeVm(episode.index, episode.isWatched, episode.index == 2, userStatus == UserStatus.GUEST)
            }
        }
    }

    @After
    fun tearDown() {
        RxAndroidPlugins.reset()
        RxJavaPlugins.reset()
    }

    @Test
    fun `renders episode rows with numbers, opened marker and watched toggles`() {
        showScreen()

        composeRule.onNodeWithText(episodeText(1)).assertIsDisplayed()
        composeRule.onNodeWithText(episodeText(2)).assertIsDisplayed()
        composeRule.onNodeWithText(episodeText(3)).assertIsDisplayed()
        composeRule.onNodeWithText(context().getString(R.string.episode_opened)).assertIsDisplayed()
        composeRule.onAllNodesWithTag("episode_watched", useUnmergedTree = true).assertCountEquals(3)
    }

    @Test
    fun `row tap selects the episode`() {
        val viewModel = viewModel()
        showScreen(viewModel)

        composeRule.onAllNodesWithTag("episode_row", useUnmergedTree = true)[1].performClick()

        val event = nextEvent(viewModel)
        assertTrue(event is EpisodesEvent.EpisodeSelected)
        event as EpisodesEvent.EpisodeSelected
        assertEquals(2L, event.episodeId)
        assertEquals(2, event.episode)
    }

    @Test
    fun `watched toggle sends episode changes with the existing rate`() {
        val viewModel = viewModel(rateId = 7L)
        showScreen(viewModel)

        composeRule.onAllNodesWithTag("episode_watched", useUnmergedTree = true)[1].performClick()

        verify(exactly = 1) { interactor.sendEpisodeChanges(EpisodeChanges.Changes(7L, 10L, 2, true)) }
        verify(exactly = 0) { ratesInteractor.createRateWithResult(any(), any(), any()) }
    }

    @Test
    fun `watched toggle creates a rate when none exists`() {
        every { ratesInteractor.createRateWithResult(any(), any(), any()) } returns Single.just(UserRate(id = 55L))
        val viewModel = viewModel(rateId = null)
        showScreen(viewModel)

        composeRule.onAllNodesWithTag("episode_watched", useUnmergedTree = true)[1].performClick()

        verify(exactly = 1) { ratesInteractor.createRateWithResult(10L, Type.ANIME, RateStatus.WATCHING) }
        verify(exactly = 1) { interactor.sendEpisodeChanges(EpisodeChanges.Changes(55L, 10L, 2, true)) }
    }

    @Test
    fun `search filters episodes and shows empty placeholder`() {
        val viewModel = viewModel()
        showScreen(viewModel)

        composeRule.onNodeWithContentDescription(context().getString(R.string.common_search)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context().getString(R.string.episode_number_hint)).assertIsDisplayed()

        composeRule.onNode(hasSetTextAction()).performTextInput("2")
        composeRule.waitForIdle()
        composeRule.onNodeWithText(episodeText(2)).assertIsDisplayed()
        composeRule.onNodeWithText(episodeText(1)).assertDoesNotExist()

        composeRule.onNode(hasSetTextAction()).performTextClearance()
        composeRule.onNode(hasSetTextAction()).performTextInput("zzz")
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context().getString(R.string.episode_search_empty_title)).assertIsDisplayed()
    }

    @Test
    fun `guest is told to authorize instead of toggling`() {
        every { userInteractor.getUserStatus() } returns UserStatus.GUEST
        every { commonResourceProvider.needAuthRates } returns "need auth"
        val viewModel = viewModel()
        showScreen(viewModel)

        composeRule.onAllNodesWithTag("episode_watched", useUnmergedTree = true).assertCountEquals(0)
        composeRule.onAllNodesWithTag("episode_row", useUnmergedTree = true)[0]
            .performSemanticsAction(SemanticsActions.OnLongClick) { it() }

        val event = nextEvent(viewModel)
        assertTrue(event is EpisodesEvent.SystemMessage)
        assertEquals("need auth", (event as EpisodesEvent.SystemMessage).text)
    }

    @Test
    fun `long press opens options dialog and checks all previous episodes`() {
        val viewModel = viewModel(rateId = 7L)
        showScreen(viewModel)

        composeRule.onAllNodesWithTag("episode_row", useUnmergedTree = true)[2]
            .performSemanticsAction(SemanticsActions.OnLongClick) { it() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("${context().getString(R.string.episode_check_all_previous)} 3").performClick()
        composeRule.waitForIdle()

        verify(exactly = 1) { interactor.sendEpisodeChanges(EpisodeChanges.Changes(7L, 10L, 1, true)) }
        verify(exactly = 1) { interactor.sendEpisodeChanges(EpisodeChanges.Changes(7L, 10L, 2, true)) }
        verify(exactly = 1) { interactor.sendEpisodeChanges(EpisodeChanges.Changes(7L, 10L, 3, true)) }
    }

    @Test
    fun `network error state offers retry`() {
        every { interactor.getEpisodes(any(), any()) } returns Single.error(NetworkException("boom"))
        showScreen()

        composeRule.onNodeWithText(context().getString(R.string.common_error_message)).assertIsDisplayed()
        composeRule.onNodeWithText(context().getString(R.string.common_repeat)).assertIsDisplayed()
    }

    private fun context(): Context = ApplicationProvider.getApplicationContext()

    private fun episodeText(index: Int): String = context().getString(R.string.episode_number, index)

    private fun episodeVm(index: Int, watched: Boolean, opened: Boolean, guest: Boolean = false) = EpisodeViewModel(
        index.toLong(),
        index,
        10L,
        emptyList(),
        if (watched) EpisodeViewModel.State.Checked else EpisodeViewModel.State.NotChecked,
        watched,
        false,
        opened,
        guest
    )

    private fun viewModel(rateId: Long? = 7L) = EpisodesViewModel(
        interactor = interactor,
        ratesInteractor = ratesInteractor,
        userInteractor = userInteractor,
        converter = converter,
        resourceProvider = commonResourceProvider,
        analyticInteractor = analyticInteractor,
        graphQLFallbackNotifier = graphQLFallbackNotifier
    ).apply { init(EpisodesNavigationData(10L, "name", 2, rateId)) }

    private fun showScreen(viewModel: EpisodesViewModel = viewModel()) {
        composeRule.setContent {
            ShikimoriAppTheme {
                EpisodesScreen(viewModel, onClose = {})
            }
        }
        composeRule.waitForIdle()
    }

    private fun nextEvent(viewModel: EpisodesViewModel): EpisodesEvent? =
        runBlocking { withTimeoutOrNull(1_000) { viewModel.events.first() } }
}