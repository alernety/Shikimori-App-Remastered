package com.gnoemes.shikimori.ui.search

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.search.SearchInteractor
import com.gnoemes.shikimori.domain.search.filter.FilterInteractor
import com.gnoemes.shikimori.entity.anime.domain.Anime
import com.gnoemes.shikimori.entity.anime.domain.AnimeType
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.common.domain.FilterItem
import com.gnoemes.shikimori.entity.common.domain.Status
import com.gnoemes.shikimori.entity.common.domain.Genre
import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.entity.common.domain.SearchConstants
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.manga.domain.Manga
import com.gnoemes.shikimori.entity.manga.domain.MangaType
import com.gnoemes.shikimori.entity.roles.domain.Character
import com.gnoemes.shikimori.entity.search.domain.FilterType
import com.gnoemes.shikimori.entity.search.presentation.FilterCategory
import com.gnoemes.shikimori.entity.search.presentation.SearchItem
import com.gnoemes.shikimori.entity.search.presentation.SearchNavigationData
import com.gnoemes.shikimori.entity.search.presentation.SearchPayload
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
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ru-w480dp-h960dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SearchScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val searchInteractor = mockk<SearchInteractor>()
    private val filterInteractor = mockk<FilterInteractor>()
    private val analyticInteractor = mockk<AnalyticInteractor>(relaxed = true)
    private val settingsSource = mockk<SettingsSource>(relaxed = true)
    private val router = mockk<Router>(relaxed = true)

    private val emptyImage = Image(null, null, null, null)
    private val animePage = listOf(anime(1, "Ergo Proxy"), anime(2, "Ghost in the Shell"))
    private val mangaPage = listOf(manga(11, "Cowboy Bebop"), manga(12, "Monogatari"))
    private val characterPage = listOf(Character(21, "L Lawliet", null, emptyImage, "l"))
    private val kindCategory = FilterCategory(
            FilterType.KIND, "Вид",
            mutableListOf(FilterItem(SearchConstants.TYPE, "tv", "Сериал"))
    )
    private val genreCategory = FilterCategory(
            FilterType.GENRE, "Жанры",
            mutableListOf(FilterItem(SearchConstants.GENRE, Genre.SHOUNEN.animeId, Genre.SHOUNEN.russianName))
    )
    private val seasonCategory = FilterCategory(
            FilterType.SEASON, "Сезоны",
            mutableListOf(FilterItem(SearchConstants.SEASON, "winter", "Зима"))
    )
    private val sorts = listOf(
            FilterItem(SearchConstants.ORDER, "popular", "Популярное"),
            FilterItem(SearchConstants.ORDER, "dated", "Более старые")
    )
    private val animeCalls = AtomicInteger()
    private val mangaCalls = AtomicInteger()

    private lateinit var holder: SearchStateHolder
    private val trampoline = Schedulers.trampoline()

    @Before
    fun setUp() {
        RxAndroidPlugins.setInitMainThreadSchedulerHandler { trampoline }
        RxAndroidPlugins.setMainThreadSchedulerHandler { trampoline }
        RxJavaPlugins.setInitSingleSchedulerHandler { trampoline }
        RxJavaPlugins.setSingleSchedulerHandler { trampoline }
        RxJavaPlugins.setInitIoSchedulerHandler { trampoline }
        RxJavaPlugins.setIoSchedulerHandler { trampoline }
        every { searchInteractor.loadAnimeListWithFilters(any(), any()) } answers {
            animeCalls.incrementAndGet()
            Single.just(animePage)
        }
        every { searchInteractor.loadMangaListWithFilters(any(), any()) } answers {
            mangaCalls.incrementAndGet()
            Single.just(mangaPage)
        }
        every { searchInteractor.loadRanobeListWithFilters(any(), any()) } returns Single.just(emptyList())
        every { searchInteractor.loadCharacterListWithFilters(any()) } returns Single.just(characterPage)
        every { searchInteractor.loadPersonListWithFilters(any()) } returns Single.just(emptyList())
        every { filterInteractor.getAnimeFilters() } returns Single.just(listOf(kindCategory, genreCategory, seasonCategory))
        every { filterInteractor.getMangaFilters() } returns Single.just(listOf(kindCategory, genreCategory, seasonCategory))
        every { filterInteractor.getRanobeFilters() } returns Single.just(listOf(kindCategory, genreCategory, seasonCategory))
        every { filterInteractor.getAnimeSortFilters() } returns Single.just(sorts)
        every { filterInteractor.getMangaSortFilters() } returns Single.just(sorts)
        every { settingsSource.listsType } returns Type.ANIME
        holder = SearchStateHolder(searchInteractor, filterInteractor, FakeSearchViewModelConverter(), analyticInteractor, settingsSource)
    }

    @After
    fun tearDown() {
        holder.destroy()
        RxAndroidPlugins.reset()
        RxJavaPlugins.reset()
    }

    @Test
    fun rendersAnimeSearchResults() {
        holder.init(router, SearchNavigationData(null, Type.ANIME))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.items.size == 2 }
        showScreen()
        composeRule.onNodeWithText("Ergo Proxy").assertIsDisplayed()
        composeRule.onNodeWithText("Ghost in the Shell").assertIsDisplayed()
        verify { searchInteractor.loadAnimeListWithFilters(any(), 1) }
    }

    @Test
    fun showsLoadingIndicatorWhileInitialLoadRuns() {
        every { searchInteractor.loadAnimeListWithFilters(any(), any()) } returns Single.never()
        holder.init(router, SearchNavigationData(null, Type.ANIME))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.allLoading }
        showScreen()
        composeRule.onNodeWithTag("search_loading").assertIsDisplayed()
    }

    @Test
    fun showsSingleIndicatorWhileInitialLoadRuns() {
        every { searchInteractor.loadAnimeListWithFilters(any(), any()) } returns Single.never()
        holder.init(router, SearchNavigationData(null, Type.ANIME))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.allLoading }
        holder.setState { copy(refreshing = true) }
        showScreen()
        composeRule.onAllNodes(progressIndicator()).assertCountEquals(1)
    }

    @Test
    fun showsEmptyTextWhenNoResults() {
        every { searchInteractor.loadAnimeListWithFilters(any(), any()) } returns Single.just(emptyList())
        holder.init(router, SearchNavigationData(null, Type.ANIME))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.emptyVisible }
        showScreen()
        composeRule.onNodeWithText("Ничего не найдено", substring = true).assertIsDisplayed()
    }

    @Test
    fun showsNeedQueryTextForCharacterWithoutFilters() {
        holder.init(router, SearchNavigationData(null, Type.CHARACTER))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.emptyVisible }
        showScreen()
        composeRule.onNodeWithText("Введите имя для поиска").assertIsDisplayed()
        verify(exactly = 0) { searchInteractor.loadCharacterListWithFilters(any()) }
    }

    @Test
    fun defaultsToMangaWhenListsModeIsManga() {
        every { settingsSource.listsType } returns Type.MANGA
        holder.init(router, null)
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.type == Type.MANGA }
        verify { searchInteractor.loadMangaListWithFilters(any(), 1) }
        verify(exactly = 0) { searchInteractor.loadAnimeListWithFilters(any(), any()) }
    }

    @Test
    fun defaultsToAnimeWithoutNavigationData() {
        holder.init(router, null)
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.type == Type.ANIME }
        verify { searchInteractor.loadAnimeListWithFilters(any(), 1) }
    }

    @Test
    fun switchesToMangaType() {
        holder.init(router, SearchNavigationData(null, Type.ANIME))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.items.size == 2 }
        composeRule.waitForIdle()
        holder.onEvent(SearchEvent.TypeChanged(1))
        composeRule.waitUntil(TEST_TIMEOUT_MS) {
            holder.state.value.type == Type.MANGA && holder.state.value.items.any { it.name == "Cowboy Bebop" }
        }
        showScreen()
        composeRule.onNodeWithText("Cowboy Bebop").assertIsDisplayed()
        composeRule.onNodeWithText("Ergo Proxy").assertDoesNotExist()
        verify { searchInteractor.loadMangaListWithFilters(any(), 1) }
    }

    @Test
    fun searchesByQuerySubmit() {
        holder.init(router, SearchNavigationData(null, Type.ANIME))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.items.size == 2 }
        composeRule.waitForIdle()
        holder.onEvent(SearchEvent.InputToggled)
        holder.onEvent(SearchEvent.QuerySubmitted("lain"))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { animeCalls.get() == 2 }
        verify {
            searchInteractor.loadAnimeListWithFilters(
                    match { it[SearchConstants.SEARCH]?.single()?.value == "lain" }, 1
            )
        }
        composeRule.waitUntil(TEST_TIMEOUT_MS) { !holder.state.value.inputOpen }
    }

    @Test
    fun expandsSearchInputAndLogsOpened() {
        holder.init(router, SearchNavigationData(null, Type.ANIME))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.items.size == 2 }
        composeRule.waitForIdle()
        holder.onEvent(SearchEvent.InputToggled)
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.inputOpen }
        showScreen()
        composeRule.onNode(hasSetTextAction()).assertIsDisplayed()
        verify { analyticInteractor.logEvent(AnalyticEvent.SEARCH_SEARCH_OPENED) }
    }

    @Test
    fun showsErrorMessageOnFailure() {
        every { searchInteractor.loadAnimeListWithFilters(any(), any()) } returns Single.error(RuntimeException("boom"))
        holder.init(router, SearchNavigationData(null, Type.ANIME))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.errorMessage != null }
        showScreen()
        composeRule.onNodeWithText("Something went wrong").assertIsDisplayed()
    }

    @Test
    fun appliesGenrePayloadFromNavigation() {
        holder.init(router, SearchNavigationData(SearchPayload(genre = Genre.SHOUNEN), Type.ANIME))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.items.size == 2 }
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.backVisible }
        verify {
            searchInteractor.loadAnimeListWithFilters(
                    match { it[SearchConstants.GENRE]?.single()?.value == Genre.SHOUNEN.animeId }, 1
            )
        }
    }

    @Test
    fun loadsSimpleResultsForCharacterWithFilters() {
        holder.init(router, SearchNavigationData(null, Type.CHARACTER))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.emptyVisible }
        composeRule.waitForIdle()
        holder.onEvent(SearchEvent.InputToggled)
        holder.onEvent(SearchEvent.QuerySubmitted("l"))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.items.size == 1 }
        showScreen()
        composeRule.onNodeWithText("L Lawliet").assertIsDisplayed()
        verify {
            searchInteractor.loadCharacterListWithFilters(
                    match { it[SearchConstants.SEARCH]?.single()?.value == "l" }
            )
        }
    }

    @Test
    fun opensFilterDialogAndLogsAnalytics() {
        holder.init(router, SearchNavigationData(null, Type.ANIME))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.items.size == 2 }
        composeRule.waitForIdle()
        holder.onEvent(SearchEvent.FilterClicked)
        composeRule.waitUntil(TEST_TIMEOUT_MS) {
            holder.state.value.filterDialogOpen &&
                    holder.state.value.dialogCategories.size == 3 &&
                    holder.state.value.dialogSorts.size == 2
        }
        verify { analyticInteractor.logEvent(AnalyticEvent.SEARCH_FILTER_OPENED) }
        showScreen()
        composeRule.onNodeWithText("Вид").assertIsDisplayed()
        composeRule.onNodeWithText("Сериал").assertIsDisplayed()
    }

    @Test
    fun togglesFilterChipAndAppliesFilters() {
        holder.init(router, SearchNavigationData(null, Type.ANIME))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.items.size == 2 }
        composeRule.waitForIdle()
        holder.onEvent(SearchEvent.FilterClicked)
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.filterDialogOpen && holder.state.value.dialogCategories.isNotEmpty() }
        composeRule.waitForIdle()
        holder.onEvent(SearchEvent.FilterChipClicked(SearchConstants.TYPE, kindCategory.filters[0]))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.dialogFilters[SearchConstants.TYPE]?.size == 1 }
        holder.onEvent(SearchEvent.FilterApplied)
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.hasAppliedFilters }
        composeRule.waitUntil(TEST_TIMEOUT_MS) { animeCalls.get() == 2 }
        verify {
            searchInteractor.loadAnimeListWithFilters(
                    match { it[SearchConstants.TYPE]?.single()?.value == "tv" }, 1
            )
        }
        composeRule.waitUntil(TEST_TIMEOUT_MS) { !holder.state.value.filterDialogOpen }
    }

    @Test
    fun opensGenresNestedDialog() {
        holder.init(router, SearchNavigationData(null, Type.ANIME))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.items.size == 2 }
        composeRule.waitForIdle()
        holder.onEvent(SearchEvent.FilterClicked)
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.filterDialogOpen && holder.state.value.dialogCategories.isNotEmpty() }
        composeRule.waitForIdle()
        holder.onEvent(SearchEvent.NestedOpened(NestedFilter.GENRES))
        composeRule.waitUntil(TEST_TIMEOUT_MS) { holder.state.value.nestedOpen == NestedFilter.GENRES }
        verify { analyticInteractor.logEvent(AnalyticEvent.FILTER_GENRES_OPENED) }
        showScreen()
        composeRule.onNodeWithText("Сёнен").assertIsDisplayed()
    }

    private fun anime(id: Long, name: String) = Anime(
            id = id, name = name, nameRu = null, image = emptyImage, url = "url",
            type = AnimeType.TV, score = null, status = Status.RELEASED,
            episodes = 0, episodesAired = 0, dateAired = null, dateReleased = null
    )

    private fun manga(id: Long, name: String) = Manga(
            id = id, name = name, nameRu = null, image = emptyImage, url = "url",
            type = MangaType.MANGA, score = null, status = Status.RELEASED,
            volumes = 0, chapters = 0, dateAired = null, dateReleased = null
    )

    private fun progressIndicator() =
            SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)

    private fun showScreen() {
        composeRule.setContent {
            ShikimoriAppTheme {
                val state by holder.state.collectAsState()
                SearchScreen(state = state, onEvent = { holder.onEvent(it) })
            }
        }
    }

    private class FakeSearchViewModelConverter : SearchViewModelConverter {
        override fun apply(t: List<Any>): List<SearchItem> = t.mapNotNull { item ->
            when (item) {
                is Anime -> SearchItem(item.id, Type.ANIME, item.name, item.image, item.type.type)
                is Manga -> SearchItem(
                        item.id, if (item.isRanobe) Type.RANOBE else Type.MANGA,
                        item.name, item.image, item.type.type
                )

                is Character -> SearchItem(item.id, Type.CHARACTER, item.name, item.image, null)
                else -> null
            }
        }
    }

    companion object {
        private const val TEST_TIMEOUT_MS = 20_000L
    }
}