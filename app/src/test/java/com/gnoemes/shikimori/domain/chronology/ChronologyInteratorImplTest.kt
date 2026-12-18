package com.gnoemes.shikimori.domain.chronology

import com.gnoemes.shikimori.data.repository.anime.AnimeRepository
import com.gnoemes.shikimori.data.repository.manga.MangaRepository
import com.gnoemes.shikimori.data.repository.ranobe.RanobeRepository
import com.gnoemes.shikimori.data.repository.rates.RatesRepository
import com.gnoemes.shikimori.data.repository.search.SearchRepository
import com.gnoemes.shikimori.data.repository.user.UserRepository
import com.gnoemes.shikimori.domain.search.SearchQueryBuilder
import com.gnoemes.shikimori.entity.anime.domain.Anime
import com.gnoemes.shikimori.entity.anime.domain.AnimeType
import com.gnoemes.shikimori.entity.common.domain.Franchise
import com.gnoemes.shikimori.entity.common.domain.FranchiseNode
import com.gnoemes.shikimori.entity.common.domain.FranchiseRelation
import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.entity.common.domain.RelationType
import com.gnoemes.shikimori.entity.common.domain.Status
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.chronology.ChronologyType
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.domain.UserRate
import com.gnoemes.shikimori.entity.user.domain.UserStatus
import io.mockk.every
import io.mockk.mockk
import io.reactivex.Single
import io.reactivex.android.plugins.RxAndroidPlugins
import io.reactivex.plugins.RxJavaPlugins
import io.reactivex.schedulers.Schedulers
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import io.mockk.Runs
import io.mockk.just
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify

@DisplayName("ChronologyInteratorImpl")
class ChronologyInteratorImplTest {

    private lateinit var interactor: ChronologyInteratorImpl

    private val animeRepository: AnimeRepository = mockk()
    private val mangaRepository: MangaRepository = mockk()
    private val ranobeRepository: RanobeRepository = mockk()
    private val rateRepository: RatesRepository = mockk()
    private val searchRepository: SearchRepository = mockk()
    private val userRepository: UserRepository = mockk()
    private val searchQueryBuilder: SearchQueryBuilder = mockk()

    private val testAnimeImage = Image("original", "preview", "x96", "x48")

    private fun createAnime(id: Long, name: String): Anime = Anime(
        id = id,
        name = name,
        nameRu = "${name}_ru",
        image = testAnimeImage,
        url = "https://shikimori.one/animes/$id-$name",
        type = AnimeType.TV,
        score = 8.0,
        status = Status.RELEASED,
        episodes = 12,
        episodesAired = 12,
        dateAired = null,
        dateReleased = null
    )

    private fun createUserRate(id: Long, targetId: Long, status: RateStatus): UserRate = UserRate(
        id = id,
        userId = 1L,
        targetId = targetId,
        targetType = Type.ANIME,
        score = 8.0,
        status = status
    )

    private fun createFranchiseNode(id: Long, weight: Int = 0): FranchiseNode = FranchiseNode(
        id = id,
        date = org.joda.time.DateTime(2020, 1, 1, 0, 0),
        name = "Item $id",
        imageUrl = null,
        url = "https://shikimori.one/animes/$id",
        year = 2020,
        type = "tv",
        weight = weight
    )

    private fun createSequelFranchise(
        currentId: Long,
        sequelIds: List<Long>
    ): Pair<Franchise, List<Anime>> {
        val relations = mutableListOf<FranchiseRelation>()
        val nodes = mutableListOf<FranchiseNode>()

        relations.add(FranchiseRelation(
            id = 0L,
            sourceId = 0L,
            targetId = currentId,
            sourceNodeIndex = 0,
            targetNodeIndex = 1,
            weight = 1,
            relation = RelationType.PREQUEL
        ))

        var prevId = currentId
        sequelIds.forEachIndexed { index, sequelId ->
            relations.add(FranchiseRelation(
                id = (index + 1).toLong(),
                sourceId = prevId,
                targetId = sequelId,
                sourceNodeIndex = index + 1,
                targetNodeIndex = index + 2,
                weight = (index + 2),
                relation = RelationType.SEQUEL
            ))
            prevId = sequelId
        }

        nodes.add(createFranchiseNode(0L, 0))
        nodes.add(createFranchiseNode(currentId, 1))
        sequelIds.forEachIndexed { index, id ->
            nodes.add(createFranchiseNode(id, index + 2))
        }

        val allAnime = mutableListOf(
            createAnime(0L, "prequel"),
            createAnime(currentId, "current")
        )
        sequelIds.forEachIndexed { index, id ->
            allAnime.add(createAnime(id, "sequel_${index + 1}"))
        }

        return Pair(Franchise(relations, nodes), allAnime)
    }

    @BeforeEach
    fun setup() {
        RxAndroidPlugins.setInitMainThreadSchedulerHandler { Schedulers.trampoline() }
        RxAndroidPlugins.setMainThreadSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setIoSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setNewThreadSchedulerHandler { Schedulers.trampoline() }

        mockkStatic(android.os.Process::class)
        every { android.os.Process.myPid() } returns 0

        interactor = ChronologyInteratorImpl(
            animeRepository = animeRepository,
            mangaRepository = mangaRepository,
            ranobeRepository = ranobeRepository,
            rateRepository = rateRepository,
            searchRepository = searchRepository,
            userRepository = userRepository,
            searchQueryBuilder = searchQueryBuilder
        )
    }

    @AfterEach
    fun teardown() {
        unmockkAll()
        RxAndroidPlugins.reset()
        RxJavaPlugins.reset()
    }

    @Test
    @DisplayName("Multiple watched items — all get their rate status")
    fun multipleWatchedItems_allGetStatus() {
        val currentId = 1L
        val (franchise, allAnime) = createSequelFranchise(currentId, listOf(101L, 102L, 103L))

        val searchQuery = mapOf("ids" to "0,1,101,102,103")

        val userRates = listOf(
            createUserRate(1001L, currentId, RateStatus.COMPLETED),
            createUserRate(1002L, 101L, RateStatus.WATCHING),
            createUserRate(1003L, 103L, RateStatus.PLANNED)
        )

        every { userRepository.getUserStatus() } returns UserStatus.AUTHORIZED
        every { userRepository.getMyUserId() } returns Single.just(1L)
        every { rateRepository.getUserRates(1L, target = Type.ANIME, page = any(), limit = any()) } returns Single.just(userRates)
        every { animeRepository.getFranchise(currentId) } returns Single.just(franchise)
        every { searchQueryBuilder.createQueryFromIds(any(), any(), any(), any()) } returns Single.just(searchQuery)
        every { searchRepository.getList(Type.ANIME, searchQuery) } returns Single.just(allAnime)

        val result = interactor.getAnimes(currentId, null, ChronologyType.MAIN).blockingGet()

        assertEquals(4, result.size, "Should have 4 items: current + 3 sequels")

        val currentResult = result.find { it.id == currentId }
        assertEquals(RateStatus.COMPLETED, currentResult?.rateStatus,
            "Current anime should have COMPLETED status")

        val sequel1Result = result.find { it.id == 101L }
        assertEquals(RateStatus.WATCHING, sequel1Result?.rateStatus,
            "Sequel 1 should have WATCHING status — core regression: all items must have their rate status")

        val sequel2Result = result.find { it.id == 102L }
        assertNull(sequel2Result?.rateStatus,
            "Sequel 2 has no user rate — status should be null")

        val sequel3Result = result.find { it.id == 103L }
        assertEquals(RateStatus.PLANNED, sequel3Result?.rateStatus,
            "Sequel 3 should have PLANNED status")
    }

    @Test
    @DisplayName("Items without a rate get null status")
    fun itemsWithoutRate_getNullStatus() {
        val currentId = 1L
        val (franchise, allAnime) = createSequelFranchise(currentId, listOf(201L, 202L))

        val searchQuery = mapOf("ids" to "0,1,201,202")

        every { userRepository.getUserStatus() } returns UserStatus.AUTHORIZED
        every { userRepository.getMyUserId() } returns Single.just(1L)
        every { rateRepository.getUserRates(1L, target = Type.ANIME, page = any(), limit = any()) } returns Single.just(emptyList())
        every { animeRepository.getFranchise(currentId) } returns Single.just(franchise)
        every { searchQueryBuilder.createQueryFromIds(any(), any(), any(), any()) } returns Single.just(searchQuery)
        every { searchRepository.getList(Type.ANIME, searchQuery) } returns Single.just(allAnime)

        val result = interactor.getAnimes(currentId, null, ChronologyType.MAIN).blockingGet()

        assertEquals(3, result.size, "Prequel + current + sequel")
        result.forEach { item ->
            assertNull(item.rateStatus, "Item ${item.id} should have null status when user has no rates")
        }
    }

    @Test
    @DisplayName("Guest user — returns empty rates and all null statuses")
    fun guestUser_emptyRates_allNullStatuses() {
        val currentId = 1L
        val (franchise, allAnime) = createSequelFranchise(currentId, listOf(301L))

        val searchQuery = mapOf("ids" to "0,1,301")

        every { userRepository.getUserStatus() } returns UserStatus.GUEST
        every { animeRepository.getFranchise(currentId) } returns Single.just(franchise)
        every { searchQueryBuilder.createQueryFromIds(any(), any(), any(), any()) } returns Single.just(searchQuery)
        every { searchRepository.getList(Type.ANIME, searchQuery) } returns Single.just(allAnime)

        val result = interactor.getAnimes(currentId, null, ChronologyType.MAIN).blockingGet()

        assertEquals(2, result.size, "Current + 1 sequel")
        result.forEach { item ->
            assertNull(item.rateStatus, "Guest user items should all have null status")
        }
    }

    @Test
    @DisplayName("ALL mode — all franchise nodes get their rates matched")
    fun allMode_allNodesGetRates() {
        val currentId = 1L
        val (franchise, allAnime) = createSequelFranchise(currentId, listOf(401L, 402L, 403L))

        val searchQuery = mapOf("ids" to "0,1,401,402,403")

        val userRates = listOf(
            createUserRate(1001L, currentId, RateStatus.COMPLETED),
            createUserRate(1002L, 401L, RateStatus.WATCHING),
            createUserRate(1003L, 402L, RateStatus.DROPPED),
            createUserRate(1004L, 403L, RateStatus.REWATCHING)
        )

        every { userRepository.getUserStatus() } returns UserStatus.AUTHORIZED
        every { userRepository.getMyUserId() } returns Single.just(1L)
        every { rateRepository.getUserRates(1L, target = Type.ANIME, page = any(), limit = any()) } returns Single.just(userRates)
        every { animeRepository.getFranchise(currentId) } returns Single.just(franchise)
        every { searchQueryBuilder.createQueryFromIds(any(), any(), any(), any()) } returns Single.just(searchQuery)
        every { searchRepository.getList(Type.ANIME, searchQuery) } returns Single.just(allAnime)

        val result = interactor.getAnimes(currentId, null, ChronologyType.ALL).blockingGet()

        assertEquals(5, result.size, "ALL mode should include all nodes")

        val expectedStatuses = mapOf(
            0L to null,
            currentId to RateStatus.COMPLETED,
            401L to RateStatus.WATCHING,
            402L to RateStatus.DROPPED,
            403L to RateStatus.REWATCHING
        )

        result.forEach { item ->
            assertEquals(
                expectedStatuses[item.id],
                item.rateStatus,
                "Item ${item.id} should have status ${expectedStatuses[item.id]} — " +
                    "ALL mode must match every item's rate"
            )
        }
    }

    @Test
    @DisplayName("FranchiseName is ignored — items come from franchise node ids and still match rates")
    fun franchiseNamePath_matchesRatesCorrectly() {
        val currentId = 1L
        val (franchise, allAnime) = createSequelFranchise(currentId, listOf(501L))

        val searchQuery = mapOf("ids" to "0,1,501")

        val userRates = listOf(
            createUserRate(1001L, currentId, RateStatus.COMPLETED),
            createUserRate(1002L, 501L, RateStatus.WATCHING)
        )

        every { userRepository.getUserStatus() } returns UserStatus.AUTHORIZED
        every { userRepository.getMyUserId() } returns Single.just(1L)
        every { rateRepository.getUserRates(1L, target = Type.ANIME, page = any(), limit = any()) } returns Single.just(userRates)
        every { animeRepository.getFranchise(currentId) } returns Single.just(franchise)
        every { searchQueryBuilder.createQueryFromIds(any(), any(), any(), any()) } returns Single.just(searchQuery)
        every { searchRepository.getList(Type.ANIME, searchQuery) } returns Single.just(allAnime)

        val result = interactor.getAnimes(currentId, "Test Franchise", ChronologyType.MAIN).blockingGet()

        assertEquals(2, result.size, "Current + 1 sequel")
        val currentResult = result.find { it.id == currentId }
        assertEquals(RateStatus.COMPLETED, currentResult?.rateStatus, "Current item should have COMPLETED status")
        val sequelResult = result.find { it.id == 501L }
        assertEquals(RateStatus.WATCHING, sequelResult?.rateStatus, "Sequel should have WATCHING status")
    }

    @Test
    @DisplayName("Empty franchise — resolves empty instead of hanging")
    fun emptyFranchise_resolvesEmpty() {
        every { animeRepository.getFranchise(1L) } returns Single.just(Franchise(emptyList(), emptyList()))

        val result = interactor.getAnimes(1L, null, ChronologyType.MAIN).blockingGet()

        assertEquals(0, result.size, "Empty franchise must resolve to an empty list, not hang on a zip of no queries")
    }

    @Test
    @DisplayName("More than 50 nodes — items are fetched in chunks and all show up")
    fun bigFranchise_fetchedInChunks_allItemsPresent() {
        val currentId = 1L
        val sequelIds = (101..160).map { it.toLong() }
        val (franchise, allAnime) = createSequelFranchise(currentId, sequelIds)

        every { userRepository.getUserStatus() } returns UserStatus.GUEST
        every { animeRepository.getFranchise(currentId) } returns Single.just(franchise)
        every { searchQueryBuilder.createQueryFromIds(any(), any(), any(), any()) } answers {
            val ids = firstArg<MutableCollection<Long>>()
            Single.just(mapOf("ids" to ids.joinToString(",")))
        }
        every { searchRepository.getList(Type.ANIME, any()) } answers {
            val ids = secondArg<Map<String, String>>()["ids"]!!.split(",").map { it.toLong() }
            Single.just(allAnime.filter { it.id in ids })
        }

        val result = interactor.getAnimes(currentId, null, ChronologyType.MAIN).blockingGet()

        verify(exactly = 2) { searchQueryBuilder.createQueryFromIds(any(), any(), any(), any()) }
        assertEquals(61, result.size, "Current + 60 sequels must all appear — a single over-cap query loses items")
        sequelIds.forEach { id ->
            assertNotNull(result.find { it.id == id }, "Sequel $id must be present")
        }
    }

    @Test
    @DisplayName("Partial rates — only items with matching rates get status, rest stay null")
    fun partialRates_onlyMatchingItemsGetStatus() {
        val currentId = 1L
        val (franchise, allAnime) = createSequelFranchise(currentId, listOf(601L, 602L, 603L, 604L))

        val searchQuery = mapOf("ids" to "0,1,601,602,603,604")

        val userRates = listOf(
            createUserRate(2001L, currentId, RateStatus.COMPLETED),
            createUserRate(2002L, 602L, RateStatus.WATCHING)
        )

        every { userRepository.getUserStatus() } returns UserStatus.AUTHORIZED
        every { userRepository.getMyUserId() } returns Single.just(1L)
        every { rateRepository.getUserRates(1L, target = Type.ANIME, page = any(), limit = any()) } returns Single.just(userRates)
        every { animeRepository.getFranchise(currentId) } returns Single.just(franchise)
        every { searchQueryBuilder.createQueryFromIds(any(), any(), any(), any()) } returns Single.just(searchQuery)
        every { searchRepository.getList(Type.ANIME, searchQuery) } returns Single.just(allAnime)

        val result = interactor.getAnimes(currentId, null, ChronologyType.MAIN).blockingGet()

        assertEquals(5, result.size, "Should return all 5 items (current + 4 sequels)")

        val currentResult = result.find { it.id == currentId }
        assertEquals(RateStatus.COMPLETED, currentResult?.rateStatus, "Current should be COMPLETED")

        val item602 = result.find { it.id == 602L }
        assertEquals(RateStatus.WATCHING, item602?.rateStatus, "Item 602 should be WATCHING")

        val itemsWithoutRates = result.filter {
            it.id != currentId && it.id != 602L
        }
        itemsWithoutRates.forEach { item ->
            assertNull(item.rateStatus, "Item ${item.id} should have null status")
        }
    }

    @Test
    @DisplayName("Rate truncation — interactor must paginate getUserRates to fetch all rates beyond GraphQL 50-row cap")
    fun rateTruncation_interactorMustPaginate() {
        val currentId = 1L
        val missingRateTargetId = 99L

        val (franchise, allAnime) = createSequelFranchise(currentId, listOf(missingRateTargetId))

        val searchQuery = mapOf("ids" to "0,1,99")

        val firstPageRates = (1L..50L).map { createUserRate(1000L + it, it, RateStatus.COMPLETED) }

        val secondPageRates = listOf(
            createUserRate(1002L, missingRateTargetId, RateStatus.WATCHING)
        )

        every { userRepository.getUserStatus() } returns UserStatus.AUTHORIZED
        every { userRepository.getMyUserId() } returns Single.just(1L)

        every {
            rateRepository.getUserRates(1L, target = Type.ANIME, page = 1, limit = any())
        } returns Single.just(firstPageRates)
        every {
            rateRepository.getUserRates(1L, target = Type.ANIME, page = 2, limit = any())
        } returns Single.just(secondPageRates)

        every { animeRepository.getFranchise(currentId) } returns Single.just(franchise)
        every { searchQueryBuilder.createQueryFromIds(any(), any(), any(), any()) } returns Single.just(searchQuery)
        every { searchRepository.getList(Type.ANIME, searchQuery) } returns Single.just(allAnime)

        val result = interactor.getAnimes(currentId, null, ChronologyType.MAIN).blockingGet()

        val missingItem = result.find { it.id == missingRateTargetId }
        assertNotNull(missingItem, "Item $missingRateTargetId should be in results")
        assertEquals(
            RateStatus.WATCHING, missingItem?.rateStatus,
            "Item $missingRateTargetId should have WATCHING status from page 2 — " +
                "interactor must paginate getUserRates to fetch all user rates beyond the GraphQL 50-row cap"
        )

        verify { rateRepository.getUserRates(1L, target = Type.ANIME, page = 2, limit = any()) }
    }
}
