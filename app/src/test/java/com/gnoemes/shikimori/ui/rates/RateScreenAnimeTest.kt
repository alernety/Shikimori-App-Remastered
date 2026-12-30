package com.gnoemes.shikimori.ui.rates

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.gnoemes.shikimori.data.local.preference.RateSortSource
import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.app.CancelableTaskInteractor
import com.gnoemes.shikimori.domain.rates.PinnedRateInteractor
import com.gnoemes.shikimori.domain.rates.RateChangesInteractor
import com.gnoemes.shikimori.domain.rates.RatesInteractor
import com.gnoemes.shikimori.domain.series.SeriesInteractor
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.app.domain.exceptions.ContentException
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.common.presentation.RateSort
import com.gnoemes.shikimori.entity.rates.domain.Rate
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.domain.RateSwipeAction
import com.gnoemes.shikimori.entity.rates.presentation.RateCategory
import com.gnoemes.shikimori.entity.rates.presentation.RateNavigationData
import com.gnoemes.shikimori.presentation.presenter.common.provider.CommonResourceProvider
import com.gnoemes.shikimori.presentation.presenter.common.provider.SortResourceProvider
import com.gnoemes.shikimori.ui.rates.converter.RateCountConverter
import com.gnoemes.shikimori.ui.rates.provider.RateResourceProvider
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import io.reactivex.Completable
import io.reactivex.Single
import io.reactivex.android.plugins.RxAndroidPlugins
import io.reactivex.plugins.RxJavaPlugins
import io.reactivex.schedulers.Schedulers
import org.junit.After
import org.junit.Assert.assertEquals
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
class RateScreenAnimeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val userInteractor = mockk<UserInteractor>()
    private val ratesInteractor = mockk<RatesInteractor>()
    private val pinInteractor = mockk<PinnedRateInteractor>()
    private val sortSource = mockk<RateSortSource>(relaxed = true)
    private val rateCountConverter = mockk<RateCountConverter>()
    private val sortResourceProvider = mockk<SortResourceProvider>()
    private val settingsSource = mockk<SettingsSource>(relaxed = true)
    private val seriesInteractor = mockk<SeriesInteractor>(relaxed = true)
    private val changesInteractor = mockk<RateChangesInteractor>(relaxed = true)
    private val taskInteractor = mockk<CancelableTaskInteractor>(relaxed = true)
    private val resourceProvider = mockk<CommonResourceProvider>(relaxed = true)
    private val rateResourceProvider = mockk<RateResourceProvider>(relaxed = true)
    private val analyticInteractor = mockk<AnalyticInteractor>(relaxed = true)
    private val router = mockk<Router>(relaxed = true)

    private val animePage = listOf(
            animeRate(1, "Ergo Proxy"),
            animeRate(2, "Ghost in the Shell"),
            animeRate(3, "Serial Experiments Lain")
    )
    private val animePageIncremented = listOf(
            animeRate(1, "Ergo Proxy", episodes = 6),
            animeRate(2, "Ghost in the Shell"),
            animeRate(3, "Serial Experiments Lain")
    )
    private var serverPage: List<Rate> = animePage
    private val animePageLong = (1L..12L).map { animeRate(it, "Rate $it") }
    private val animePageReordered = listOf(animeRate(2, "Rate 2", episodes = 6)) +
            animePageLong.filter { it.id != 2L }
    private val animePageRotated = listOf(animeRate(5, "Rate 5")) +
            animePageLong.filter { it.id != 5L }
    private val mangaPage = listOf(mangaRate(11, "Cowboy Bebop"), mangaRate(12, "Monogatari"))
    private val animeCategories = listOf(
            RateCategory(RateStatus.WATCHING, "Watching", 3),
            RateCategory(RateStatus.COMPLETED, "Completed", 2)
    )
    private val mangaCategories = listOf(RateCategory(RateStatus.WATCHING, "Watching", 3))
    private val sorts = listOf(RateSort.Name to "Name", RateSort.Score to "Score")

    private lateinit var holder: RatesStateHolder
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
        every { userInteractor.getDetails(TEST_USER_ID) } returns Single.just(mockk(relaxed = true))
        every { rateCountConverter.countAnimeRates(any()) } returns animeCategories
        every { rateCountConverter.countMangaRates(any()) } returns mangaCategories
        every { sortSource.getSort(any()) } returns RateSort.Id
        every { sortSource.getOrder(any()) } returns false
        every { ratesInteractor.getAnimeRates(any(), any(), any(), any(), any()) } answers {
            Single.just(if (invocation.args[1] != 1) emptyList() else serverPage)
        }
        every { ratesInteractor.getMangaRates(any(), any(), any(), any(), any()) } answers {
            Single.just(if (invocation.args[1] == 1) mangaPage else emptyList())
        }
        every { pinInteractor.getPinnedRates(any(), any()) } returns Single.just(emptyList())
        every { sortResourceProvider.getAnimeRateSorts() } returns sorts
        every { sortResourceProvider.getMangaRateSorts() } returns sorts
        holder = RatesStateHolder(
                userInteractor, ratesInteractor, seriesInteractor, sortResourceProvider,
                changesInteractor, taskInteractor, pinInteractor, resourceProvider,
                settingsSource, sortSource, rateCountConverter, rateResourceProvider,
                FakeRateViewModelConverter(), analyticInteractor
        )
    }

    @After
    fun tearDown() {
        holder.destroy()
        RxAndroidPlugins.reset()
        RxJavaPlugins.reset()
    }

    @Test
    fun rendersAnimeRatesForFirstCategoryStatus() {
        holder.init(router, RateNavigationData(TEST_USER_ID, Type.ANIME, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.size == 3 }
        showScreen()
        composeRule.onNodeWithText("Ergo Proxy").assertIsDisplayed()
        composeRule.onNodeWithText("Serial Experiments Lain").assertIsDisplayed()
        verifyOrder {
            ratesInteractor.getAnimeRates(TEST_USER_ID, 1, 50, RateStatus.WATCHING, any())
            ratesInteractor.getAnimeRates(TEST_USER_ID, 2, 50, RateStatus.WATCHING, any())
        }
    }

    @Test
    fun switchesToMangaType() {
        holder.init(router, RateNavigationData(TEST_USER_ID, Type.ANIME, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.size == 3 }
        composeRule.waitForIdle()
        holder.onEvent(RatesEvent.TypeSwitched)
        composeRule.waitUntil(TEST_TIMEOUT_MS) {
            holder.state.value.type == Type.MANGA && holder.state.value.rates.any { it.name == "Cowboy Bebop" }
        }
        showScreen()
        composeRule.onNodeWithText("Cowboy Bebop").assertIsDisplayed()
        composeRule.onNodeWithText("Ergo Proxy").assertDoesNotExist()
        verify { ratesInteractor.getMangaRates(TEST_USER_ID, 1, 50, RateStatus.WATCHING, any()) }
    }

    @Test
    fun savesListsTypeOnTypeSwitch() {
        holder.init(router, RateNavigationData(TEST_USER_ID, Type.ANIME, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.size == 3 }
        composeRule.waitForIdle()
        holder.onEvent(RatesEvent.TypeSwitched)
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.type == Type.MANGA }
        verify { settingsSource.listsType = Type.MANGA }
    }

    @Test
    fun defaultsToPersistedListsTypeWithoutNavigationData() {
        every { settingsSource.listsType } returns Type.MANGA
        holder.init(router, null)
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.any { it.name == "Cowboy Bebop" } }
        verify { ratesInteractor.getMangaRates(TEST_USER_ID, 1, 50, RateStatus.WATCHING, any()) }
    }

    @Test
    fun filtersRatesByQuery() {
        holder.init(router, RateNavigationData(TEST_USER_ID, Type.ANIME, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.size == 3 }
        holder.onEvent(RatesEvent.QueryChanged("lain"))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.size == 1 }
        showScreen()
        composeRule.onNodeWithText("Serial Experiments Lain").assertIsDisplayed()
        composeRule.onNodeWithText("Ergo Proxy").assertDoesNotExist()
    }

    @Test
    fun loadsRatesOfSelectedStatus() {
        holder.init(router, RateNavigationData(TEST_USER_ID, Type.ANIME, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.size == 3 }
        holder.onEvent(RatesEvent.StatusSelected(RateStatus.COMPLETED))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.status == RateStatus.COMPLETED }
        verify { ratesInteractor.getAnimeRates(TEST_USER_ID, 1, 50, RateStatus.COMPLETED, any()) }
    }

    @Test
    fun showsEmptyRatesViewWhenCategoriesAreEmpty() {
        every { rateCountConverter.countAnimeRates(any()) } returns emptyList()
        holder.init(router, RateNavigationData(TEST_USER_ID, Type.ANIME, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.emptyRates }
        showScreen()
        composeRule.onNodeWithText("Список пуст").assertIsDisplayed()
    }

    @Test
    fun showsNeedAuthViewWhenUserIsMissing() {
        every { userInteractor.getMyUserId() } returns Single.error(ContentException("auth"))
        holder.init(router, RateNavigationData(TEST_USER_ID, Type.ANIME, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.needAuth }
        showScreen()
        composeRule.onNodeWithText("Войти").assertIsDisplayed()
        composeRule.onNodeWithText("Регистрация").assertIsDisplayed()
    }

    @Test
    fun showsErrorMessageWhenRatesFail() {
        every { ratesInteractor.getAnimeRates(any(), any(), any(), any(), any()) } returns Single.error(RuntimeException("boom"))
        holder.init(router, RateNavigationData(TEST_USER_ID, Type.ANIME, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.errorMessage != null }
        showScreen()
        composeRule.onNodeWithText("Something went wrong").assertIsDisplayed()
    }

    @Test
    fun swipeRightOnRateRowOpensStatusDialog() {
        every { settingsSource.rateSwipeToRightAction } returns RateSwipeAction.CHANGE
        holder.init(router, RateNavigationData(TEST_USER_ID, Type.ANIME, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.size == 3 }
        showScreen()
        composeRule.onAllNodesWithTag("rate_row")[0].performTouchInput {
            swipe(start = Offset(4f, centerY), end = Offset(width - 4f, centerY), durationMillis = 500)
        }
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.statusDialogRequest != null }
    }

    @Test
    fun swipeLeftOnRateRowIncrementsProgress() {
        every { settingsSource.rateSwipeToLeftAction } returns RateSwipeAction.INCREMENT
        every { ratesInteractor.increment(any<Long>()) } returns Completable.complete()
        holder.init(router, RateNavigationData(TEST_USER_ID, Type.ANIME, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.size == 3 }
        showScreen()
        composeRule.onAllNodesWithTag("rate_row")[0].performTouchInput {
            swipe(start = Offset(width - 4f, centerY), end = Offset(4f, centerY), durationMillis = 500)
        }
        composeRule.waitForIdle()
        verify { ratesInteractor.increment(1L) }
    }

    @Test
    fun swipeLeftOnRateRowReloadsListWithUpdatedProgress() {
        every { settingsSource.rateSwipeToLeftAction } returns RateSwipeAction.INCREMENT
        every { ratesInteractor.increment(any<Long>()) } answers {
            serverPage = animePageIncremented
            Completable.complete()
        }
        holder.init(router, RateNavigationData(TEST_USER_ID, Type.ANIME, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.size == 3 }
        showScreen()
        composeRule.onAllNodesWithTag("rate_row")[0].performTouchInput {
            swipe(start = Offset(width - 4f, centerY), end = Offset(4f, centerY), durationMillis = 500)
        }
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates[0].progress == "6" }
        verify { ratesInteractor.increment(1L) }
    }

    @Test
    fun refreshReorderKeepsScrollPosition() {
        every { sortSource.getSort(any()) } returns RateSort.DateUpdated
        serverPage = animePageLong
        holder.init(router, RateNavigationData(TEST_USER_ID, Type.ANIME, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.size == 12 }
        val listState = LazyListState()
        showScreen(listState)
        composeRule.waitForIdle()
        val before = listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        serverPage = animePageReordered
        holder.onEvent(RatesEvent.Refresh)
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.first().id == 2L }
        composeRule.waitForIdle()
        val after = listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        assertEquals(before, after)
    }

    @Test
    fun swipeAfterReorderIncrementsTheRateNowInThatSlot() {
        val incremented = mutableListOf<Long>()
        every { sortSource.getSort(any()) } returns RateSort.DateUpdated
        every { settingsSource.rateSwipeToLeftAction } returns RateSwipeAction.INCREMENT
        every { ratesInteractor.increment(any<Long>()) } answers {
            incremented += firstArg<Long>()
            serverPage = animePageRotated
            Completable.complete()
        }
        serverPage = animePageLong
        holder.init(router, RateNavigationData(TEST_USER_ID, Type.ANIME, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.size == 12 }
        showScreen()
        composeRule.onAllNodesWithTag("rate_row")[2].performTouchInput {
            swipe(start = Offset(width - 4f, centerY), end = Offset(4f, centerY), durationMillis = 500)
        }
        composeRule.waitUntil(TEST_TIMEOUT_MS) { incremented.isNotEmpty() }
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.map { it.id } == animePageRotated.map { it.id } }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("rate_row")[2].performTouchInput {
            swipe(start = Offset(width - 4f, centerY), end = Offset(4f, centerY), durationMillis = 500)
        }
        composeRule.waitUntil(TEST_TIMEOUT_MS) { incremented.size == 2 }
        assertEquals(listOf(3L, 2L), incremented)
    }

    @Test
    fun swipeLeftDoesNothingWhenDisabled() {
        every { settingsSource.rateSwipeToLeftAction } returns RateSwipeAction.DISABLED
        holder.init(router, RateNavigationData(TEST_USER_ID, Type.ANIME, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.size == 3 }
        showScreen()
        composeRule.onAllNodesWithTag("rate_row")[0].performTouchInput {
            swipe(start = Offset(width - 4f, centerY), end = Offset(4f, centerY), durationMillis = 500)
        }
        composeRule.waitForIdle()
        verify(exactly = 0) { ratesInteractor.increment(any<Long>()) }
        assert(holder.state.value.statusDialogRequest == null)
    }

    private fun showScreen(listState: LazyListState = LazyListState()) {
        composeRule.setContent {
            ShikimoriAppTheme {
                val state by holder.state.collectAsState()
                RatesScreen(
                    state = state,
                    listState = listState,
                    onEvent = { holder.onEvent(it) },
                    onSearchClicked = {},
                    onEmptySearchClicked = {},
                    onUpdateRate = {},
                    onDeleteRate = {}
                )
            }
        }
    }
}