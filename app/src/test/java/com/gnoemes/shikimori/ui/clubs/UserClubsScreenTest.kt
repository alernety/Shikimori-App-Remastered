package com.gnoemes.shikimori.ui.clubs

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.club.domain.Club
import com.gnoemes.shikimori.entity.club.domain.ClubCommentPolicy
import com.gnoemes.shikimori.entity.club.domain.ClubPolicy
import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import io.mockk.every
import io.mockk.mockk
import io.reactivex.Single
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UserClubsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val interactor: UserInteractor = mockk()
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `renders club name and localized policy description including censor prefix`() {
        every { interactor.getClubs(7) } returns Single.just(
            listOf(
                Club(
                    id = 1,
                    name = "Free club",
                    image = Image(original = "https://shikimori.one/x.png", preview = null, x96 = null, x48 = null),
                    isCensored = false,
                    policyJoin = ClubPolicy.FREE,
                    policyComment = ClubCommentPolicy.FREE,
                ),
                Club(
                    id = 2,
                    name = "Censored club",
                    image = Image(original = "https://shikimori.one/y.png", preview = null, x96 = null, x48 = null),
                    isCensored = true,
                    policyJoin = ClubPolicy.ADMIN_INVITE,
                    policyComment = ClubCommentPolicy.MEMBERS,
                ),
            )
        )

        val viewModel = UserClubsViewModel(
            savedStateHandle = SavedStateHandle(mapOf(AppExtras.ARGUMENT_USER_ID to 7L)),
            interactor = interactor,
            context = context,
        )

        composeRule.setContent {
            ShikimoriAppTheme {
                UserClubsScreen(viewModel = viewModel, onClubClick = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Free club").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.club_free)).assertIsDisplayed()
        composeRule.onNodeWithText("Censored club").assertIsDisplayed()
        composeRule.onNodeWithText("18+ • " + context.getString(R.string.club_invite)).assertIsDisplayed()
    }
}