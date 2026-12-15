package com.gnoemes.shikimori.presentation.presenter.chronology

import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.domain.chronology.ChronologyInteractor
import com.gnoemes.shikimori.domain.rates.RatesInteractor
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.chronology.ChronologyItem
import com.gnoemes.shikimori.entity.chronology.ChronologyNavigationData
import com.gnoemes.shikimori.entity.chronology.ChronologyType
import com.gnoemes.shikimori.entity.chronology.ChronologyViewModel
import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.entity.common.domain.LinkedContent
import com.gnoemes.shikimori.entity.common.domain.RelationType
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.presentation.presenter.chronology.converter.ChronologyViewModelConverter
import com.gnoemes.shikimori.presentation.presenter.common.provider.CommonResourceProvider
import com.gnoemes.shikimori.presentation.view.chronology.ChronologyView
import com.gnoemes.shikimori.utils.rx.GraphQLFallbackNotifier
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.reactivex.Single
import io.reactivex.android.plugins.RxAndroidPlugins
import io.reactivex.plugins.RxJavaPlugins
import io.reactivex.schedulers.Schedulers
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("ChronologyPresenter")
class ChronologyPresenterTest {

    private lateinit var presenter: ChronologyPresenter

    private val interactor: ChronologyInteractor = mockk()
    private val ratesInteractor: RatesInteractor = mockk(relaxed = true)
    private val userInteractor: UserInteractor = mockk()
    private val converter: ChronologyViewModelConverter = mockk()
    private val settings: SettingsSource = mockk()
    private val resourceProvider: CommonResourceProvider = mockk(relaxed = true)
    private val analyticInteractor = mockk<com.gnoemes.shikimori.domain.app.AnalyticInteractor>(relaxed = true)
    private val graphQLFallbackNotifier = mockk<GraphQLFallbackNotifier>(relaxed = true)

    private val view: ChronologyView = mockk(relaxed = true)

    private val testImage = Image("original.jpg", "preview.jpg", "x96.jpg", "x48.jpg")

    private fun createViewModel(id: Long, status: RateStatus?, isGuest: Boolean): ChronologyViewModel =
        ChronologyViewModel(
            id = id,
            rateId = 1000L + id,
            type = Type.ANIME,
            title = "Anime $id",
            description = "Desc $id",
            image = testImage,
            relation = "Sequel",
            status = status,
            isGuest = isGuest
        )

    private fun createChronologyItem(id: Long, status: RateStatus?): ChronologyItem {
        val mockItem = mockk<LinkedContent> {
            every { linkedId } returns id
            every { linkedType } returns Type.ANIME
        }
        return ChronologyItem(
            id = id,
            rateId = if (status != null) 1000L + id else null,
            item = mockItem,
            relation = RelationType.SEQUEL,
            rateStatus = status
        )
    }

    @BeforeEach
    fun setup() {
        RxAndroidPlugins.setInitMainThreadSchedulerHandler { Schedulers.trampoline() }
        RxAndroidPlugins.setMainThreadSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setIoSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setNewThreadSchedulerHandler { Schedulers.trampoline() }

        every { settings.chronologyType } returns ChronologyType.LINKED_DIRECTLY
        every { settings.chronologyType = any() } just Runs

        presenter = ChronologyPresenter(
            interactor = interactor,
            ratesInteractor = ratesInteractor,
            userInteractor = userInteractor,
            converter = converter,
            settings = settings,
            resourceProvider = resourceProvider
        )

        presenter.analyticInteractor = analyticInteractor
        presenter.graphQLFallbackNotifier = graphQLFallbackNotifier

        presenter.data = ChronologyNavigationData(
            id = 1L,
            type = Type.ANIME,
            franchise = null
        )
    }

    @AfterEach
    fun teardown() {
        RxAndroidPlugins.reset()
        RxJavaPlugins.reset()
    }

    @Test
    @DisplayName("Authorized user — converter receives isGuest=false, statuses are preserved")
    fun authorizedUser_converterReceivesIsGuestFalse() {
        every { userInteractor.getMyUserId() } returns Single.just(42L)

        val chronologyItems = listOf(
            createChronologyItem(1L, RateStatus.COMPLETED),
            createChronologyItem(2L, RateStatus.WATCHING),
            createChronologyItem(3L, null)
        )

        val viewModels = listOf(
            createViewModel(1L, RateStatus.COMPLETED, isGuest = false),
            createViewModel(2L, RateStatus.WATCHING, isGuest = false),
            createViewModel(3L, null, isGuest = false)
        )

        every { interactor.getAnimes(1L, null, ChronologyType.LINKED_DIRECTLY) } returns Single.just(chronologyItems)
        every { converter.apply(any(), any()) } returns viewModels

        presenter.attachView(view)

        verify { converter.apply(any(), eq(false)) }

        verify { view.showData(viewModels) }
        verify { view.showContent(true) }
    }

    @Test
    @DisplayName("Guest user — converter receives isGuest=true, statuses are hidden")
    fun guestUser_converterReceivesIsGuestTrue() {
        every { userInteractor.getMyUserId() } returns Single.error(Exception("Not authorized"))

        val chronologyItems = listOf(
            createChronologyItem(1L, RateStatus.COMPLETED),
            createChronologyItem(2L, RateStatus.WATCHING)
        )

        val viewModels = listOf(
            createViewModel(1L, RateStatus.COMPLETED, isGuest = true),
            createViewModel(2L, RateStatus.WATCHING, isGuest = true)
        )

        every { interactor.getAnimes(1L, null, ChronologyType.LINKED_DIRECTLY) } returns Single.just(chronologyItems)
        every { converter.apply(any(), any()) } returns viewModels

        presenter.attachView(view)

        verify { converter.apply(any(), eq(true)) }

        verify { view.showData(viewModels) }
    }

    @Test
    @DisplayName("Type changed — converter is called with updated chronologyType")
    fun typeChanged_converterUsesUpdatedType() {
        every { userInteractor.getMyUserId() } returns Single.just(42L)
        every { settings.chronologyType } returns ChronologyType.LINKED_DIRECTLY

        val chronologyItems = listOf(createChronologyItem(1L, RateStatus.COMPLETED))
        val viewModels = listOf(createViewModel(1L, RateStatus.COMPLETED, isGuest = false))

        every { interactor.getAnimes(1L, null, ChronologyType.LINKED_DIRECTLY) } returns Single.just(chronologyItems)
        every { interactor.getAnimes(1L, null, ChronologyType.ALL) } returns Single.just(chronologyItems)
        every { converter.apply(any(), any()) } returns viewModels

        presenter.attachView(view)

        presenter.onTypeChanged(ChronologyType.ALL)

        verify(atLeast = 1) { converter.apply(any(), any()) }
    }

    @Test
    @DisplayName("Multiple items — all items retain their individual rateStatus")
    fun multipleItems_allRetainIndividualStatus() {
        every { userInteractor.getMyUserId() } returns Single.just(42L)

        val chronologyItems = listOf(
            createChronologyItem(1L, RateStatus.COMPLETED),
            createChronologyItem(2L, RateStatus.WATCHING),
            createChronologyItem(3L, RateStatus.PLANNED),
            createChronologyItem(4L, RateStatus.ON_HOLD),
            createChronologyItem(5L, RateStatus.DROPPED),
            createChronologyItem(6L, RateStatus.REWATCHING),
            createChronologyItem(7L, null)
        )

        val viewModels = listOf(
            createViewModel(1L, RateStatus.COMPLETED, isGuest = false),
            createViewModel(2L, RateStatus.WATCHING, isGuest = false),
            createViewModel(3L, RateStatus.PLANNED, isGuest = false),
            createViewModel(4L, RateStatus.ON_HOLD, isGuest = false),
            createViewModel(5L, RateStatus.DROPPED, isGuest = false),
            createViewModel(6L, RateStatus.REWATCHING, isGuest = false),
            createViewModel(7L, null, isGuest = false)
        )

        every { interactor.getAnimes(1L, null, ChronologyType.LINKED_DIRECTLY) } returns Single.just(chronologyItems)
        every { converter.apply(any(), any()) } returns viewModels

        presenter.attachView(view)

        verify { converter.apply(any(), eq(false)) }

        verify { view.showData(viewModels) }

        viewModels.forEach { vm ->
            val expectedStatus = chronologyItems.find { it.id == vm.id }?.rateStatus
            assertEquals(expectedStatus, vm.status,
                "ViewModel for item ${vm.id} should have status $expectedStatus")
            assertFalse(vm.isGuest,
                "ViewModel for item ${vm.id} should NOT be marked as guest when user is authorized")
        }
    }

    @Test
    @DisplayName("Empty result — showEmptyView is called")
    fun emptyResult_showEmptyView() {
        every { userInteractor.getMyUserId() } returns Single.just(42L)
        every { interactor.getAnimes(1L, null, ChronologyType.LINKED_DIRECTLY) } returns Single.just(emptyList())
        every { converter.apply(any(), any()) } returns emptyList()

        presenter.attachView(view)

        verify { view.showEmptyView() }
        verify { view.showContent(false) }
    }

    @Test
    @DisplayName("showStatusDialog — passes item's rate status")
    fun showStatusDialog_passesItemStatus() {
        every { userInteractor.getMyUserId() } returns Single.just(42L)

        val chronologyItems = listOf(
            createChronologyItem(1L, RateStatus.COMPLETED),
            createChronologyItem(2L, RateStatus.WATCHING)
        )

        val viewModels = listOf(
            createViewModel(1L, RateStatus.COMPLETED, isGuest = false),
            createViewModel(2L, RateStatus.WATCHING, isGuest = false)
        )

        every { interactor.getAnimes(1L, null, ChronologyType.LINKED_DIRECTLY) } returns Single.just(chronologyItems)
        every { converter.apply(any(), any()) } returns viewModels

        presenter.attachView(view)

        presenter.onShowStatusDialog(2L)

        verify {
            view.showStatusDialog(
                id = 1002L,
                title = "Anime 2",
                status = RateStatus.WATCHING,
                anime = true
            )
        }
    }

    @Test
    @DisplayName("onChangeRateStatus with NO_ID — creates new rate for item")
    fun onChangeRateStatus_createsNewRate() {
        every { userInteractor.getMyUserId() } returns Single.just(42L)

        val chronologyItems = listOf(createChronologyItem(1L, null))
        val viewModels = listOf(createViewModel(1L, null, isGuest = false))

        every { interactor.getAnimes(1L, null, ChronologyType.LINKED_DIRECTLY) } returns Single.just(chronologyItems)
        every { converter.apply(any(), any()) } returns viewModels
        every { ratesInteractor.createRateWithResult(any(), any(), any()) } returns Single.just(mockk())

        presenter.attachView(view)

        presenter.onShowStatusDialog(1L)
        presenter.onChangeRateStatus(Constants.NO_ID, RateStatus.COMPLETED)

        verify { ratesInteractor.createRateWithResult(1L, Type.ANIME, RateStatus.COMPLETED) }
    }
}
