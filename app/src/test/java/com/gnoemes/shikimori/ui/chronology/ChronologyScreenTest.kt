package com.gnoemes.shikimori.ui.chronology

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.chronology.ChronologyInteractor
import com.gnoemes.shikimori.domain.rates.RatesInteractor
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.anime.domain.Anime
import com.gnoemes.shikimori.entity.anime.domain.AnimeType
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.chronology.ChronologyItem
import com.gnoemes.shikimori.entity.chronology.ChronologyNavigationData
import com.gnoemes.shikimori.entity.chronology.ChronologyType
import com.gnoemes.shikimori.entity.chronology.ChronologyViewModel
import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.common.domain.RelationType
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.common.domain.Status
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.ui.chronology.converter.ChronologyViewModelConverter
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.reactivex.Single
import io.reactivex.android.plugins.RxAndroidPlugins
import io.reactivex.plugins.RxJavaPlugins
import io.reactivex.schedulers.Schedulers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ru.terrakok.cicerone.Router

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ru-w480dp-h960dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ChronologyScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val interactor = mockk<ChronologyInteractor>()
    private val ratesInteractor = mockk<RatesInteractor>(relaxed = true)
    private val userInteractor = mockk<UserInteractor>()
    private val settingsSource = mockk<SettingsSource>(relaxed = true)
    private val analyticInteractor = mockk<AnalyticInteractor>(relaxed = true)
    private val router = mockk<Router>(relaxed = true)

    private val items = listOf(
            chronologyAnime(1, "Cowboy Bebop", rateId = 5, status = RateStatus.WATCHING),
            chronologyAnime(2, "Serial Experiments Lain", rateId = null, status = null)
    )

    private lateinit var holder: ChronologyStateHolder
    private val trampoline = Schedulers.trampoline()

    @Before
    fun setUp() {
        RxAndroidPlugins.setInitMainThreadSchedulerHandler { trampoline }
        RxAndroidPlugins.setMainThreadSchedulerHandler { trampoline }
        RxJavaPlugins.setInitSingleSchedulerHandler { trampoline }
        RxJavaPlugins.setSingleSchedulerHandler { trampoline }
        RxJavaPlugins.setInitIoSchedulerHandler { trampoline }
        RxJavaPlugins.setIoSchedulerHandler { trampoline }
        every { userInteractor.getMyUserId() } returns Single.just(TEST_USER_ID)
        every { settingsSource.chronologyType } returns ChronologyType.LINKED_DIRECTLY
        every { interactor.getAnimes(any(), any(), any()) } returns Single.just(items)
        holder = ChronologyStateHolder(
                interactor, ratesInteractor, userInteractor,
                FakeChronologyConverter(), settingsSource, analyticInteractor
        )
    }

    @After
    fun tearDown() {
        holder.destroy()
        RxAndroidPlugins.reset()
        RxJavaPlugins.reset()
    }

    @Test
    fun rendersChronologyItemsLoadedByTypeFromSettings() {
        holder.init(router, ChronologyNavigationData(1L, Type.ANIME, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.items.size == 2 }
        showScreen()
        composeRule.onNodeWithText("Cowboy Bebop").assertIsDisplayed()
        composeRule.onNodeWithText("Serial Experiments Lain").assertIsDisplayed()
        verify { interactor.getAnimes(1L, null, ChronologyType.LINKED_DIRECTLY) }
    }

    @Test
    fun showsEmptyViewWhenChronologyIsEmpty() {
        every { interactor.getAnimes(any(), any(), any()) } returns Single.just(emptyList())
        holder.init(router, ChronologyNavigationData(1L, Type.ANIME, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.empty }
        showScreen()
        composeRule.onNodeWithText("Ничего не найдено").assertIsDisplayed()
    }

    @Test
    fun itemClickOpensDetails() {
        holder.init(router, ChronologyNavigationData(1L, Type.ANIME, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.items.size == 2 }
        showScreen()
        composeRule.onAllNodesWithTag("chronology_row")[0].performClick()
        composeRule.waitForIdle()
        val screen = slot<KeyScreen>()
        verify(exactly = 1) { router.navigateTo(capture(screen)) }
        assertEquals(Screens.ANIME_DETAILS, screen.captured.screenKey)
        assertEquals(1L, screen.captured.transitionData)
    }

    @Test
    fun statusButtonClickRequestsStatusDialog() {
        holder.init(router, ChronologyNavigationData(1L, Type.ANIME, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.items.size == 2 }
        showScreen()
        composeRule.onAllNodesWithTag("status_button")[0].performClick()
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.statusDialogRequest != null }
        val request = holder.state.value.statusDialogRequest
        assertEquals(5L, request?.id)
        assertEquals(true, request?.isAnime)
        assertEquals(RateStatus.WATCHING, request?.currentStatus)
    }

    @Test
    fun guestDoesNotSeeStatusButton() {
        every { userInteractor.getMyUserId() } returns Single.error(RuntimeException("auth"))
        holder.init(router, ChronologyNavigationData(1L, Type.ANIME, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.items.size == 2 }
        showScreen()
        assertEquals(0, composeRule.onAllNodesWithTag("status_button").fetchSemanticsNodes().size)
    }

    @Test
    fun topBarShowsChronologyTitle() {
        showScreenWithRecording()
        composeRule.onNodeWithText("Хронология").assertIsDisplayed()
    }

    @Test
    fun backButtonExitsScreen() {
        var backClicked = false
        composeRule.setContent {
            ShikimoriAppTheme {
                ChronologyScreen(state = ChronologyUiState(), onEvent = {}, onBack = { backClicked = true })
            }
        }
        composeRule.onNodeWithTag("chronology_back").performClick()
        assertTrue(backClicked)
    }

    @Test
    fun overflowMenuOffersWebAndShare() {
        val events = mutableListOf<ChronologyEvent>()
        composeRule.setContent {
            ShikimoriAppTheme {
                ChronologyScreen(state = ChronologyUiState(), onEvent = { events.add(it) }, onBack = {})
            }
        }
        composeRule.onNodeWithTag("overflow_menu").performClick()
        composeRule.onNodeWithText("Веб-версия").performClick()
        assertEquals(listOf(ChronologyEvent.WebClicked), events)
        composeRule.onNodeWithTag("overflow_menu").performClick()
        composeRule.onNodeWithText("Поделиться").performClick()
        assertEquals(listOf(ChronologyEvent.WebClicked, ChronologyEvent.ShareClicked), events)
    }

    private fun showScreenWithRecording() {
        holder.init(router, ChronologyNavigationData(1L, Type.ANIME, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.items.size == 2 }
        showScreen()
    }

    private fun showScreen() {
        composeRule.setContent {
            ShikimoriAppTheme {
                val state by holder.state.collectAsState()
                ChronologyScreen(state = state, onEvent = { holder.onEvent(it) }, onBack = {})
            }
        }
    }
}

private const val TEST_USER_ID = 7L
private const val TEST_TIMEOUT_MS = 20_000L

private fun chronologyAnime(id: Long, name: String, rateId: Long?, status: RateStatus?) = ChronologyItem(
        id, rateId,
        Anime(id, name, null, Image(null, null, null, null), "", AnimeType.TV, 8.0, Status.ONGOING, 5, 5, null, null),
        RelationType.PREQUEL, status
)

private class FakeChronologyConverter : ChronologyViewModelConverter {
    override fun apply(t: List<ChronologyItem>, isGuest: Boolean): List<ChronologyViewModel> =
            t.mapNotNull { item ->
                when (val content = item.item) {
                    is Anime -> ChronologyViewModel(
                            content.id, item.rateId ?: Constants.NO_ID, content.linkedType,
                            content.name, "", content.image, "Приквел", item.rateStatus, isGuest
                    )
                    else -> null
                }
            }
}