package com.gnoemes.shikimori.ui.similar

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.rates.RatesInteractor
import com.gnoemes.shikimori.domain.similar.SimilarInteractor
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.common.domain.CommonNavigationData
import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.manga.presentation.MangaNavigationData
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.similar.presentation.SimilarViewModel as SimilarItem
import com.gnoemes.shikimori.presentation.presenter.common.provider.CommonResourceProvider
import com.gnoemes.shikimori.presentation.presenter.similar.converter.SimilarViewModelConverter
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.rx.GraphQLFallbackNotifier
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import ru.terrakok.cicerone.Router

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SimilarScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val interactor: SimilarInteractor = mockk(relaxed = true)
    private val ratesInteractor: RatesInteractor = mockk(relaxed = true)
    private val userInteractor: UserInteractor = mockk(relaxed = true)
    private val converter: SimilarViewModelConverter = mockk()
    private val resourceProvider: CommonResourceProvider = mockk(relaxed = true)
    private val analyticInteractor: AnalyticInteractor = mockk(relaxed = true)
    private val graphQLFallbackNotifier: GraphQLFallbackNotifier = mockk(relaxed = true)

    private fun row(
            rateId: Long = 5L,
            type: Type = Type.ANIME,
            status: RateStatus? = RateStatus.WATCHING,
            isGuest: Boolean = false
    ) = SimilarItem(
            id = 1L,
            rateId = rateId,
            type = type,
            title = "Title",
            description = "Desc",
            image = Image("o.jpg", "p.jpg", "x96.jpg", "x48.jpg"),
            score = 8.5,
            status = status,
            isGuest = isGuest
    )

    private fun viewModel() = SimilarViewModel(
            interactor,
            ratesInteractor,
            userInteractor,
            converter,
            resourceProvider,
            analyticInteractor,
            graphQLFallbackNotifier
    )

    @Before
    fun setUp() {
        RxAndroidPlugins.setInitMainThreadSchedulerHandler { Schedulers.trampoline() }
        RxAndroidPlugins.setMainThreadSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setIoSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setNewThreadSchedulerHandler { Schedulers.trampoline() }

        every { interactor.getAnimes(any()) } returns Single.just(emptyList())
        every { interactor.getMangas(any()) } returns Single.just(emptyList())
        every { interactor.getRanobes(any()) } returns Single.just(emptyList())
        every { converter.apply(any(), any()) } returns listOf(row())
        every { userInteractor.getMyUserId() } returns Single.just(7L)
        every { graphQLFallbackNotifier.observe() } returns Observable.never()
    }

    private fun nextEvent(viewModel: SimilarViewModel): SimilarEvent? =
            runBlocking { withTimeoutOrNull(1_000) { viewModel.events.first() } }

    @After
    fun tearDown() {
        RxAndroidPlugins.reset()
        RxJavaPlugins.reset()
    }

    @Test
    fun `renders rows with title, description and score`() {
        val viewModel = viewModel()
        viewModel.start(CommonNavigationData(10L, Type.ANIME))

        composeRule.setContent {
            ShikimoriAppTheme {
                SimilarScreen(viewModel, onBack = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Title").assertIsDisplayed()
        composeRule.onNodeWithText("Desc").assertIsDisplayed()
        composeRule.onNodeWithText("8.5").assertIsDisplayed()
        verify(exactly = 1) { interactor.getAnimes(10L) }
    }

    @Test
    fun `shows the status button with the rate status label`() {
        val viewModel = viewModel()
        viewModel.start(CommonNavigationData(10L, Type.ANIME))

        composeRule.setContent {
            ShikimoriAppTheme {
                SimilarScreen(viewModel, onBack = {})
            }
        }
        composeRule.waitForIdle()

        val context = ApplicationProvider.getApplicationContext<Context>()
        composeRule.onNodeWithContentDescription(context.getString(R.string.rate_watching)).assertIsDisplayed()
    }

    @Test
    fun `hides the status button for guests`() {
        every { converter.apply(any(), any()) } returns listOf(row(status = RateStatus.WATCHING, isGuest = true))
        val viewModel = viewModel()
        viewModel.start(CommonNavigationData(10L, Type.ANIME))

        composeRule.setContent {
            ShikimoriAppTheme {
                SimilarScreen(viewModel, onBack = {})
            }
        }
        composeRule.waitForIdle()

        val context = ApplicationProvider.getApplicationContext<Context>()
        composeRule.onNodeWithText("Title").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(context.getString(R.string.rate_watching)).assertDoesNotExist()
    }

    @Test
    fun `shows the empty placeholder when nothing is found`() {
        every { converter.apply(any(), any()) } returns emptyList()
        val viewModel = viewModel()
        viewModel.start(CommonNavigationData(10L, Type.ANIME))

        composeRule.setContent {
            ShikimoriAppTheme {
                SimilarScreen(viewModel, onBack = {})
            }
        }
        composeRule.waitForIdle()

        val context = ApplicationProvider.getApplicationContext<Context>()
        composeRule.onNodeWithText(context.getString(R.string.similar_empty_description)).assertIsDisplayed()
    }

    @Test
    fun `renders loading state while the list is in flight`() {
        every { interactor.getAnimes(any()) } returns Single.never()
        val viewModel = viewModel()
        viewModel.start(CommonNavigationData(10L, Type.ANIME))

        composeRule.setContent {
            ShikimoriAppTheme {
                SimilarScreen(viewModel, onBack = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Loading").assertIsDisplayed()
        composeRule.onNodeWithText("Title").assertDoesNotExist()
    }

    @Test
    fun `network error shows retry and reloads`() {
        every { interactor.getAnimes(any()) } returns Single.error(NetworkException("boom"))
        val viewModel = viewModel()
        viewModel.start(CommonNavigationData(10L, Type.ANIME))

        composeRule.setContent {
            ShikimoriAppTheme {
                SimilarScreen(viewModel, onBack = {})
            }
        }
        composeRule.waitForIdle()

        val context = ApplicationProvider.getApplicationContext<Context>()
        composeRule.onNodeWithText(context.getString(R.string.common_error_message)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.common_repeat)).assertIsDisplayed()

        composeRule.onNodeWithText(context.getString(R.string.common_repeat)).performClick()
        composeRule.waitForIdle()
        verify(exactly = 2) { interactor.getAnimes(10L) }
    }

    @Test
    fun `row click navigates to anime details`() {
        val router: Router = mockk(relaxed = true)
        val viewModel = viewModel()
        viewModel.localRouter = router
        viewModel.start(CommonNavigationData(10L, Type.ANIME))

        composeRule.setContent {
            ShikimoriAppTheme {
                SimilarScreen(viewModel, onBack = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Title").performClick()
        composeRule.waitForIdle()

        val screen = slot<KeyScreen>()
        verify(exactly = 1) { router.navigateTo(capture(screen)) }
        assertEquals(Screens.ANIME_DETAILS, screen.captured.screenKey)
        assertEquals(1L, screen.captured.transitionData)
        verify(exactly = 1) { analyticInteractor.logEvent(AnalyticEvent.NAVIGATION_DETAILS_ANIME) }
    }

    @Test
    fun `status click opens the status dialog`() {
        val viewModel = viewModel()
        viewModel.start(CommonNavigationData(10L, Type.ANIME))

        composeRule.setContent {
            ShikimoriAppTheme {
                SimilarScreen(viewModel, onBack = {})
            }
        }
        composeRule.waitForIdle()

        val context = ApplicationProvider.getApplicationContext<Context>()
        composeRule.onNodeWithContentDescription(context.getString(R.string.rate_watching)).performClick()
        composeRule.waitForIdle()

        val request = viewModel.state.value.statusDialogRequest
        assertNotNull(request)
        request as SimilarUiState.StatusDialogRequest
        assertEquals(5L, request.id)
        assertEquals("Title", request.title)
        assertEquals(RateStatus.WATCHING, request.currentStatus)
        assertTrue(request.isAnime)
    }

    @Test
    fun `creating a rate as a guest reports that auth is needed`() {
        every { userInteractor.getMyUserId() } returns Single.just(Constants.NO_ID)
        every { resourceProvider.needAuth } returns "need auth"
        val viewModel = viewModel()
        viewModel.start(CommonNavigationData(10L, Type.ANIME))

        viewModel.onShowStatusDialog(1L)
        viewModel.onChangeRateStatus(Constants.NO_ID, RateStatus.WATCHING)

        val event = nextEvent(viewModel)
        assertTrue(event is SimilarEvent.SystemMessage)
        assertEquals("need auth", (event as SimilarEvent.SystemMessage).text)
    }

    @Test
    fun `changing rate status reloads the list`() {
        every { ratesInteractor.changeRateStatus(any(), any()) } returns Completable.complete()
        val viewModel = viewModel()
        viewModel.start(CommonNavigationData(10L, Type.ANIME))

        viewModel.onShowStatusDialog(1L)
        viewModel.onChangeRateStatus(5L, RateStatus.COMPLETED)

        verify(exactly = 1) { ratesInteractor.changeRateStatus(5L, RateStatus.COMPLETED) }
        verify(exactly = 2) { interactor.getAnimes(10L) }
        verify(exactly = 1) { analyticInteractor.logEvent(AnalyticEvent.RATE_DROP_MENU) }
    }

    @Test
    fun `manga and ranobe navigation load the matching lists`() {
        val mangaViewModel = viewModel()
        mangaViewModel.start(CommonNavigationData(9L, Type.MANGA))
        verify(exactly = 1) { interactor.getMangas(9L) }
        verify(exactly = 0) { interactor.getAnimes(any()) }

        val ranobeViewModel = viewModel()
        ranobeViewModel.start(CommonNavigationData(8L, Type.RANOBE))
        verify(exactly = 1) { interactor.getRanobes(8L) }
        verify(exactly = 1) { interactor.getMangas(any()) }
    }
}