package com.gnoemes.shikimori.ui.details

import android.content.Context
import androidx.test.core.app.ApplicationProvider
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
import com.gnoemes.shikimori.entity.common.domain.AgeRating
import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.entity.common.domain.Link
import com.gnoemes.shikimori.entity.common.domain.Roles
import com.gnoemes.shikimori.entity.common.domain.Status
import com.gnoemes.shikimori.entity.common.presentation.DetailsAction
import com.gnoemes.shikimori.entity.common.presentation.DetailsContentType
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.domain.UserRate
import com.gnoemes.shikimori.entity.roles.domain.Character
import com.gnoemes.shikimori.presentation.presenter.anime.converter.AnimeDetailsViewModelConverterImpl
import com.gnoemes.shikimori.presentation.presenter.common.converter.DetailsContentViewModelConverterImpl
import com.gnoemes.shikimori.presentation.presenter.common.converter.KefirBBCodesTextProcessorImpl
import com.gnoemes.shikimori.presentation.presenter.common.provider.CommonResourceProvider
import com.gnoemes.shikimori.presentation.presenter.manga.converter.MangaDetailsViewModelConverterImpl
import com.gnoemes.shikimori.utils.date.DateTimeConverter
import io.mockk.every
import io.mockk.mockk
import io.reactivex.Single
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h1600dp")
class DetailsViewModelTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private fun settings() = mockk<SettingsSource> { every { isRussianNaming } returns true }

    private fun animeDetails(userRate: UserRate? = null) = AnimeDetails(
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
            userRate = userRate,
            videos = null,
            studios = emptyList(),
            rateScoresStats = emptyList(),
            rateStatusesStats = emptyList()
    )

    private fun character(id: Long, name: String, nameRu: String) = Character(
            id = id,
            name = name,
            nameRu = nameRu,
            image = Image(null, null, null, null),
            url = "character/$id"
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

    private fun animeInteractor(characters: List<Character>) = mockk<AnimeInteractor> {
        every { getDetails(1L) } returns Single.just(animeDetails())
        every { getRoles(1L) } returns Single.just(Roles(characters, emptyList()))
        every { getScreenshots(1L) } returns Single.just(emptyList())
    }

    private fun charactersSection(vm: DetailsViewModel) =
            vm.state.value.sections.first { it.type == DetailsContentType.CHARACTERS }.items

    @Test
    fun `searching narrows characters section and clearing restores it`() {
        val first = character(1L, "First Character", "Первый Персонаж")
        val second = character(2L, "Second Character", "Второй Персонаж")
        val vm = viewModel(
                animeInteractor(listOf(first, second)),
                mockk<RelatedInteractor> { every { getAnime(1L) } returns Single.just(emptyList()) },
                loggedUser()
        )
        vm.start(1L, Type.ANIME)
        assertEquals(listOf("Первый Персонаж", "Второй Персонаж"), charactersSection(vm).map { it.name })

        vm.onSearch("Второй")
        assertEquals(listOf("Второй Персонаж"), charactersSection(vm).map { it.name })

        vm.onSearch(null)
        assertEquals(listOf("Первый Персонаж", "Второй Персонаж"), charactersSection(vm).map { it.name })
    }

    @Test
    fun `edit rate emits dialog event with title and current rate`() {
        val rate = UserRate(id = 10L, status = RateStatus.WATCHING)
        val vm = viewModel(
                mockk<AnimeInteractor> {
                    every { getDetails(1L) } returns Single.just(animeDetails(rate))
                    every { getRoles(1L) } returns Single.just(Roles(emptyList(), emptyList()))
                    every { getScreenshots(1L) } returns Single.just(emptyList())
                },
                mockk<RelatedInteractor> { every { getAnime(1L) } returns Single.just(emptyList()) },
                loggedUser()
        )
        vm.start(1L, Type.ANIME)

        vm.onEditRate()

        assertEquals(DetailsEvent.ShowRateDialog("Название Аниме", rate), runBlocking { vm.events.first() })
    }

    @Test
    fun `rate status emits dialog event with id title and current status`() {
        val rate = UserRate(id = 10L, status = RateStatus.WATCHING)
        val vm = viewModel(
                mockk<AnimeInteractor> {
                    every { getDetails(1L) } returns Single.just(animeDetails(rate))
                    every { getRoles(1L) } returns Single.just(Roles(emptyList(), emptyList()))
                    every { getScreenshots(1L) } returns Single.just(emptyList())
                },
                mockk<RelatedInteractor> { every { getAnime(1L) } returns Single.just(emptyList()) },
                loggedUser()
        )
        vm.start(1L, Type.ANIME)

        vm.onRateStatus()

        assertEquals(DetailsEvent.ShowStatusDialog(1L, "Название Аниме", RateStatus.WATCHING), runBlocking { vm.events.first() })
    }

    @Test
    fun `links action emits dialog event with formatted link names`() {
        val vm = viewModel(
                mockk<AnimeInteractor> {
                    every { getDetails(1L) } returns Single.just(animeDetails())
                    every { getRoles(1L) } returns Single.just(Roles(emptyList(), emptyList()))
                    every { getScreenshots(1L) } returns Single.just(emptyList())
                    every { getLinks(1L) } returns Single.just(listOf(Link(id = 3L, name = "official_site", url = "https://example.com")))
                },
                mockk<RelatedInteractor> { every { getAnime(1L) } returns Single.just(emptyList()) },
                loggedUser()
        )
        vm.start(1L, Type.ANIME)

        vm.onAction(DetailsAction.Links)

        assertEquals(
                DetailsEvent.ShowLinks(listOf(Link(id = 3L, name = "Official site", url = "https://example.com"))),
                runBlocking { vm.events.first() }
        )
    }

    @Test
    fun `roles related and screenshots load concurrently after head`() {
        var rolesRequested = false
        var relatedRequested = false
        var screenshotsRequested = false
        val vm = viewModel(
                mockk<AnimeInteractor> {
                    every { getDetails(1L) } returns Single.just(animeDetails())
                    every { getRoles(1L) } answers {
                        rolesRequested = true
                        Single.never()
                    }
                    every { getScreenshots(1L) } answers {
                        screenshotsRequested = true
                        Single.never()
                    }
                },
                mockk<RelatedInteractor> {
                    every { getAnime(1L) } answers {
                        relatedRequested = true
                        Single.never()
                    }
                },
                loggedUser()
        )
        vm.start(1L, Type.ANIME)
        assertTrue(rolesRequested)
        assertTrue(relatedRequested)
        assertTrue(screenshotsRequested)
    }
}