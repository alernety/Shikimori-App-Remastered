package com.gnoemes.shikimori.ui.rates

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.gnoemes.shikimori.data.local.preference.RateSortSource
import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.app.CancelableTaskInteractor
import com.gnoemes.shikimori.domain.rates.PinnedRateInteractor
import com.gnoemes.shikimori.domain.rates.RateChangesInteractor
import com.gnoemes.shikimori.domain.rates.RatesInteractor
import com.gnoemes.shikimori.domain.series.SeriesInteractor
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.common.presentation.RateSort
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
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
import io.reactivex.Single
import io.reactivex.android.plugins.RxAndroidPlugins
import io.reactivex.plugins.RxJavaPlugins
import io.reactivex.schedulers.Schedulers
import org.junit.After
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
class RateScreenMangaTest {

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

    private val animePage = listOf(animeRate(1, "Ergo Proxy"), animeRate(2, "Ghost in the Shell"))
    private val mangaPage = listOf(mangaRate(11, "Cowboy Bebop"), mangaRate(12, "Monogatari"))
    private val animeCategories = listOf(RateCategory(RateStatus.WATCHING, "Watching", 2))
    private val mangaCategories = listOf(
            RateCategory(RateStatus.WATCHING, "Watching", 2),
            RateCategory(RateStatus.ON_HOLD, "On hold", 1)
    )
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
            Single.just(if (invocation.args[1] == 1) animePage else emptyList())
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
    fun rendersMangaRatesForFirstCategoryStatus() {
        holder.init(router, RateNavigationData(TEST_USER_ID, Type.MANGA, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.size == 2 }
        showScreen()
        composeRule.onNodeWithText("Cowboy Bebop").assertIsDisplayed()
        composeRule.onNodeWithText("Monogatari").assertIsDisplayed()
        verify { ratesInteractor.getMangaRates(TEST_USER_ID, 1, 50, RateStatus.WATCHING, any()) }
    }

    @Test
    fun switchesToAnimeType() {
        holder.init(router, RateNavigationData(TEST_USER_ID, Type.MANGA, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.size == 2 }
        holder.onEvent(RatesEvent.TypeSwitched)
        composeRule.waitUntil(TEST_TIMEOUT_MS) {
            holder.state.value.type == Type.ANIME && holder.state.value.rates.any { it.name == "Ergo Proxy" }
        }
        composeRule.waitForIdle()
        showScreen()
        composeRule.onNodeWithText("Ergo Proxy").assertIsDisplayed()
        composeRule.onNodeWithText("Cowboy Bebop").assertDoesNotExist()
        verify { ratesInteractor.getAnimeRates(TEST_USER_ID, 1, 50, RateStatus.WATCHING, any()) }
    }

    @Test
    fun filtersRatesByQuery() {
        holder.init(router, RateNavigationData(TEST_USER_ID, Type.MANGA, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.size == 2 }
        holder.onEvent(RatesEvent.QueryChanged("Mon"))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.size == 1 }
        showScreen()
        composeRule.onNodeWithText("Monogatari").assertIsDisplayed()
        composeRule.onNodeWithText("Cowboy Bebop").assertDoesNotExist()
    }

    @Test
    fun loadsRatesOfSelectedStatus() {
        holder.init(router, RateNavigationData(TEST_USER_ID, Type.MANGA, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.size == 2 }
        holder.onEvent(RatesEvent.StatusSelected(RateStatus.ON_HOLD))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.status == RateStatus.ON_HOLD }
        verify { ratesInteractor.getMangaRates(TEST_USER_ID, 1, 50, RateStatus.ON_HOLD, any()) }
    }

    @Test
    fun showsEmptySearchPlaceholderWhenQueryMatchesNothing() {
        holder.init(router, RateNavigationData(TEST_USER_ID, Type.MANGA, null))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.rates.size == 2 }
        holder.onEvent(RatesEvent.QueryChanged("zzz"))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.emptySearch }
        showScreen()
        composeRule.onNodeWithText("В этом списке ничего не найдено").assertIsDisplayed()
    }

    private fun showScreen() {
        composeRule.setContent {
            ShikimoriAppTheme {
                val state by holder.state.collectAsState()
                RatesScreen(
                    state = state,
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