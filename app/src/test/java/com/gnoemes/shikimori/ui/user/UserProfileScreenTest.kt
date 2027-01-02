package com.gnoemes.shikimori.ui.user

import android.content.Context
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.user.domain.FavoriteList
import com.gnoemes.shikimori.entity.user.domain.UserDetails
import com.gnoemes.shikimori.entity.user.domain.UserImage
import com.gnoemes.shikimori.entity.user.domain.UserStat
import com.gnoemes.shikimori.entity.user.domain.UserStats
import com.gnoemes.shikimori.entity.user.domain.Status
import com.gnoemes.shikimori.entity.user.domain.UserStatus
import com.gnoemes.shikimori.ui.common.provider.CommonResourceProvider
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import io.mockk.every
import io.mockk.mockk
import io.reactivex.Single
import org.joda.time.DateTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UserProfileScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val interactor: UserInteractor = mockk()
    private val resourceProvider: CommonResourceProvider = mockk()
    private val analyticInteractor: AnalyticInteractor = mockk(relaxed = true)
    private val context: Context = ApplicationProvider.getApplicationContext()

    private val userDetails = UserDetails(
        id = 7,
        nickname = "alernety",
        image = UserImage(null, null, null, null, null, null, null),
        dateLastOnline = DateTime.now(),
        name = null,
        sex = null,
        website = null,
        dateBirth = null,
        locale = null,
        fullYears = null,
        lastOnline = "online",
        location = null,
        isBanned = false,
        about = null,
        commonInfo = "Hello world",
        isShowComments = false,
        isFriend = false,
        isIgnored = false,
        stats = UserStats(
            animeStatuses = null,
            mangaStatuses = null,
            scores = UserStat(emptyList(), null),
            types = UserStat(emptyList(), null),
            ratings = UserStat(emptyList(), null),
            hasAnime = false,
            hasManga = false,
        ),
    )

    @Test
    fun `renders profile nickname with last online status`() {
        every { interactor.getDetails(7) } returns Single.just(userDetails)
        every { interactor.getFavorites(7) } returns Single.just(
            FavoriteList(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        )
        every { interactor.getFriends(7) } returns Single.just(emptyList())
        every { interactor.getClubs(7) } returns Single.just(emptyList())

        val viewModel = UserProfileViewModel(
            savedStateHandle = SavedStateHandle(mapOf(AppExtras.ARGUMENT_USER_ID to 7L)),
            interactor = interactor,
            resourceProvider = resourceProvider,
            analyticInteractor = analyticInteractor,
            context = context,
        )

        composeRule.setContent {
            ShikimoriAppTheme {
                UserProfileScreen(viewModel = viewModel, onBack = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("alernety").assertIsDisplayed()
        composeRule.onNodeWithText("online").assertIsDisplayed()
    }

    @Test
    fun `shows auth prompt for guest in tab mode`() {
        every { interactor.getUserStatus() } returns UserStatus.GUEST

        val viewModel = UserProfileViewModel(
            savedStateHandle = SavedStateHandle(),
            interactor = interactor,
            resourceProvider = resourceProvider,
            analyticInteractor = analyticInteractor,
            context = context,
        )

        composeRule.setContent {
            ShikimoriAppTheme {
                UserProfileScreen(viewModel = viewModel, onBack = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.profile_auth_title)).assertIsDisplayed()
    }

    @Test
    fun `renders rate card when some status counts are zero`() {
        val details = userDetails.copy(
            stats = userDetails.stats.copy(
                animeStatuses = listOf(Status(1, RateStatus.COMPLETED, 3, Type.ANIME)),
            ),
        )
        every { interactor.getDetails(7) } returns Single.just(details)
        every { interactor.getFavorites(7) } returns Single.just(
            FavoriteList(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        )
        every { interactor.getFriends(7) } returns Single.just(emptyList())
        every { interactor.getClubs(7) } returns Single.just(emptyList())

        val viewModel = UserProfileViewModel(
            savedStateHandle = SavedStateHandle(mapOf(AppExtras.ARGUMENT_USER_ID to 7L)),
            interactor = interactor,
            resourceProvider = resourceProvider,
            analyticInteractor = analyticInteractor,
            context = context,
        )

        composeRule.setContent {
            ShikimoriAppTheme {
                UserProfileScreen(viewModel = viewModel, onBack = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("3").assertIsDisplayed()
    }

    @Test
    fun `shows network error content when loading fails`() {
        every { interactor.getDetails(7) } returns Single.error(NetworkException("no connection"))

        val viewModel = UserProfileViewModel(
            savedStateHandle = SavedStateHandle(mapOf(AppExtras.ARGUMENT_USER_ID to 7L)),
            interactor = interactor,
            resourceProvider = resourceProvider,
            analyticInteractor = analyticInteractor,
            context = context,
        )

        composeRule.setContent {
            ShikimoriAppTheme {
                UserProfileScreen(viewModel = viewModel, onBack = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.common_error_message_without_pull)).assertIsDisplayed()
    }

    @Test
    fun `tapping avatar opens profile edit page on website`() {
        every { interactor.getDetails(7) } returns Single.just(userDetails.copy(isMe = true))
        every { interactor.getFavorites(7) } returns Single.just(
            FavoriteList(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        )
        every { interactor.getFriends(7) } returns Single.just(emptyList())
        every { interactor.getClubs(7) } returns Single.just(emptyList())

        val viewModel = UserProfileViewModel(
            savedStateHandle = SavedStateHandle(mapOf(AppExtras.ARGUMENT_USER_ID to 7L)),
            interactor = interactor,
            resourceProvider = resourceProvider,
            analyticInteractor = analyticInteractor,
            context = context,
        )

        val urls = mutableListOf<String>()
        composeRule.setContent {
            LaunchedEffect(Unit) {
                viewModel.openUrls.collect { urls.add(it) }
            }
            ShikimoriAppTheme {
                UserProfileScreen(viewModel = viewModel, onBack = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("profile_avatar").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("https://shikimori.io/users/edit"), urls)
    }
}