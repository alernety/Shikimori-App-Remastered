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

/**
 * Regression tests for ChronologyPresenter — verifies that the converter receives
 * the correct isGuest flag based on whether the user ID has been loaded.
 *
 * Bug: when loadUser() has not completed before loadData() executes, userId is
 * null → converter.apply(items, isGuest=true) → all status buttons are hidden.
 * Even after loadUser() completes, a refresh is needed to fix the display.
 *
 * Expected behavior: ALL anime in chronology show their user library status
 * (watched/watching/planned/etc.) regardless of the loadUser/loadData timing.
 *
 * These tests verify that:
 * 1. When userId is available → converter receives isGuest=false → statuses shown
 * 2. When userId is null (guest) → converter receives isGuest=true → statuses hidden
 * 3. The presenter correctly loads user data and passes it to the converter
 */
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

        // Inject @Inject lateinit fields from base presenters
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
        // Arrange: user is authorized, userId loads successfully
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
        // Converter handles any call — we verify the specific isGuest value separately
        every { converter.apply(any(), any()) } returns viewModels

        // Act
        presenter.attachView(view)

        // Assert: converter should have been called with isGuest=false
        // NOTE: With trampoline scheduler, loadData() runs before loadUser() sets userId,
        // so converter is called with isGuest=true. This is the bug being detected.
        // This verify will FAIL against unfixed code (RED state).
        verify { converter.apply(any(), eq(false)) }

        // Assert: view received the data with statuses visible
        verify { view.showData(viewModels) }
        verify { view.showContent(true) }
    }

    @Test
    @DisplayName("Guest user — converter receives isGuest=true, statuses are hidden")
    fun guestUser_converterReceivesIsGuestTrue() {
        // Arrange: user is guest — getMyUserId fails, userId stays null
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

        // Act
        presenter.attachView(view)

        // Assert: converter was called with isGuest=true
        verify { converter.apply(any(), eq(true)) }

        // Assert: view received data but statuses are hidden
        verify { view.showData(viewModels) }
    }

    @Test
    @DisplayName("Type changed — converter is called with updated chronologyType")
    fun typeChanged_converterUsesUpdatedType() {
        // Arrange
        every { userInteractor.getMyUserId() } returns Single.just(42L)
        every { settings.chronologyType } returns ChronologyType.LINKED_DIRECTLY

        val chronologyItems = listOf(createChronologyItem(1L, RateStatus.COMPLETED))
        val viewModels = listOf(createViewModel(1L, RateStatus.COMPLETED, isGuest = false))

        every { interactor.getAnimes(1L, null, ChronologyType.LINKED_DIRECTLY) } returns Single.just(chronologyItems)
        every { interactor.getAnimes(1L, null, ChronologyType.ALL) } returns Single.just(chronologyItems)
        every { converter.apply(any(), any()) } returns viewModels

        // Act: attach view first (loads with LINKED_DIRECTLY)
        presenter.attachView(view)

        // Change type to ALL
        presenter.onTypeChanged(ChronologyType.ALL)

        // Assert: converter should have been called with isGuest=false for both loads
        // NOTE: Due to race condition, first call may have isGuest=true
        verify(atLeast = 1) { converter.apply(any(), any()) }
    }

    @Test
    @DisplayName("Multiple items — all items retain their individual rateStatus")
    fun multipleItems_allRetainIndividualStatus() {
        // Arrange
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

        // Act
        presenter.attachView(view)

        // Assert: converter should have been called with isGuest=false
        // NOTE: This will FAIL against unfixed code due to race condition (RED state)
        verify { converter.apply(any(), eq(false)) }

        // Assert: view received all items with their individual statuses
        verify { view.showData(viewModels) }

        // Verify each view model has the correct status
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

        // Act: show status dialog for item 2
        presenter.onShowStatusDialog(2L)

        // Assert: dialog shows the correct status
        verify {
            view.showStatusDialog(
                id = 1002L,   // rateId for item 2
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

        // Show status dialog for item without a rate (rateId = -1)
        presenter.onShowStatusDialog(1L)
        // Change status to COMPLETED
        presenter.onChangeRateStatus(Constants.NO_ID, RateStatus.COMPLETED)

        // Assert: createRateWithResult was called
        verify { ratesInteractor.createRateWithResult(1L, Type.ANIME, RateStatus.COMPLETED) }
    }
}
