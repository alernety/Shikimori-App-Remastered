package com.gnoemes.shikimori.ui.friends

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.user.domain.UserBrief
import com.gnoemes.shikimori.entity.user.domain.UserImage
import com.gnoemes.shikimori.ui.common.ListUiState
import com.gnoemes.shikimori.utils.date.DateTimeConverter
import io.mockk.every
import io.mockk.mockk
import io.reactivex.Single
import org.joda.time.DateTime
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FriendsViewModelTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private fun brief(id: Long, nickname: String) = UserBrief(
            id = id,
            nickname = nickname,
            avatar = null,
            image = UserImage("x160/$id", null, null, null, null, null, null),
            dateLastOnline = DateTime.now(),
            name = null,
            sex = null,
            website = null,
            dateBirth = null,
            locale = null
    )

    private fun viewModel(
            interactor: UserInteractor,
            dateConverter: DateTimeConverter = mockk(relaxed = true),
            userId: Long? = 7L
    ) = FriendsViewModel(
            savedStateHandle = SavedStateHandle(
                    if (userId == null) emptyMap() else mapOf(AppExtras.ARGUMENT_USER_ID to userId)
            ),
            interactor = interactor,
            dateConverter = dateConverter,
            context = context
    )

    @Test
    fun `friends load into items with the x160 image and localized online status`() {
        val dateConverter = mockk<DateTimeConverter> {
            every { convertDateAgoToString(any()) } returns "5 minutes ago"
        }
        val interactor = mockk<UserInteractor> {
            every { getFriends(7L) } returns Single.just(listOf(brief(1, "friend_one")))
        }

        val state = viewModel(interactor, dateConverter).state.value

        assertEquals(
                ListUiState.Content(
                        listOf(FriendItem(1, "x160/1", "friend_one", context.getString(R.string.common_online) + " 5 minutes ago"))
                ),
                state
        )
    }

    @Test
    fun `the now marker is stripped from the online status`() {
        val dateConverter = mockk<DateTimeConverter> {
            every { convertDateAgoToString(any()) } returns context.getString(R.string.history_its_now)
        }
        val interactor = mockk<UserInteractor> {
            every { getFriends(7L) } returns Single.just(listOf(brief(1, "friend_one")))
        }

        val state = viewModel(interactor, dateConverter).state.value

        val item = (state as ListUiState.Content).items.single()
        assertEquals(context.getString(R.string.common_online), item.lastOnline.trim())
    }

    @Test
    fun `a network failure shows the network view`() {
        val interactor = mockk<UserInteractor> {
            every { getFriends(7L) } returns Single.error(NetworkException("boom"))
        }

        val state = viewModel(interactor).state.value

        assertEquals(ListUiState.Failure("boom", showNetworkView = true), state)
    }

    @Test
    fun `an unknown failure shows a generic message without the network view`() {
        val interactor = mockk<UserInteractor> {
            every { getFriends(7L) } returns Single.error(IllegalStateException("boom"))
        }

        val state = viewModel(interactor).state.value

        assertEquals(ListUiState.Failure("Something went wrong", showNetworkView = false), state)
    }

    @Test
    fun `without a saved user id friends load for user zero`() {
        val interactor = mockk<UserInteractor> {
            every { getFriends(0L) } returns Single.just(emptyList())
        }

        val state = viewModel(interactor, userId = null).state.value

        assertEquals(ListUiState.Content<FriendItem>(emptyList()), state)
    }
}