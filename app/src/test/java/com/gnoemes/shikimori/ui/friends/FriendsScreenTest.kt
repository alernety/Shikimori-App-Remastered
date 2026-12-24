package com.gnoemes.shikimori.ui.friends

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.user.domain.UserBrief
import com.gnoemes.shikimori.entity.user.domain.UserImage
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.date.DateTimeConverter
import io.mockk.every
import io.mockk.mockk
import io.reactivex.Single
import org.joda.time.DateTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FriendsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val interactor: UserInteractor = mockk()
    private val dateConverter: DateTimeConverter = mockk()
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `renders friend nickname with localized online status`() {
        every { interactor.getFriends(7) } returns Single.just(
            listOf(
                UserBrief(
                    id = 1,
                    nickname = "friend_one",
                    avatar = null,
                    image = UserImage(null, null, null, null, null, null, null),
                    dateLastOnline = DateTime.now(),
                    name = null,
                    sex = null,
                    website = null,
                    dateBirth = null,
                    locale = null,
                )
            )
        )
        every { dateConverter.convertDateAgoToString(any()) } returns "5 minutes ago"

        val viewModel = FriendsViewModel(
            savedStateHandle = SavedStateHandle(mapOf(AppExtras.ARGUMENT_USER_ID to 7L)),
            interactor = interactor,
            dateConverter = dateConverter,
            context = context,
        )

        composeRule.setContent {
            ShikimoriAppTheme {
                FriendsScreen(viewModel = viewModel, onFriendClick = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("friend_one").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.common_online) + " 5 minutes ago").assertIsDisplayed()
    }
}