package com.gnoemes.shikimori.ui.clubs

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.club.domain.Club
import com.gnoemes.shikimori.entity.club.domain.ClubCommentPolicy
import com.gnoemes.shikimori.entity.club.domain.ClubPolicy
import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.ui.common.ListUiState
import io.mockk.every
import io.mockk.mockk
import io.reactivex.Single
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UserClubsViewModelTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private fun club(
            id: Long,
            isCensored: Boolean,
            policyJoin: ClubPolicy,
            policyComment: ClubCommentPolicy
    ) = Club(
            id = id,
            name = "club $id",
            image = Image("original/$id", null, null, null),
            isCensored = isCensored,
            policyJoin = policyJoin,
            policyComment = policyComment
    )

    private fun viewModel(
            interactor: UserInteractor,
            userId: Long? = 7L
    ) = UserClubsViewModel(
            savedStateHandle = SavedStateHandle(
                    if (userId == null) emptyMap() else mapOf(AppExtras.ARGUMENT_USER_ID to userId)
            ),
            interactor = interactor,
            context = context
    )

    private fun descriptions(state: ListUiState<ClubItem>) =
            (state as ListUiState.Content).items.map { it.description }

    @Test
    fun `clubs load into items with the original image name and censor flag`() {
        val interactor = mockk<UserInteractor> {
            every { getClubs(7L) } returns Single.just(listOf(club(1, false, ClubPolicy.FREE, ClubCommentPolicy.FREE)))
        }

        val state = viewModel(interactor).state.value

        assertEquals(
                ListUiState.Content(
                        listOf(ClubItem(1, "original/1", "club 1", context.getString(R.string.club_free), false))
                ),
                state
        )
    }

    @Test
    fun `censored clubs are prefixed with 18+ and a separator`() {
        val interactor = mockk<UserInteractor> {
            every { getClubs(7L) } returns Single.just(listOf(club(1, true, ClubPolicy.ADMIN_INVITE, ClubCommentPolicy.MEMBERS)))
        }

        val state = viewModel(interactor).state.value

        assertEquals(
                listOf("18+ • " + context.getString(R.string.club_invite)),
                descriptions(state)
        )
    }

    @Test
    fun `the policy description follows the join and comment policies`() {
        val interactor = mockk<UserInteractor> {
            every { getClubs(7L) } returns Single.just(
                    listOf(
                            club(1, false, ClubPolicy.FREE, ClubCommentPolicy.FREE),
                            club(2, false, ClubPolicy.FREE, ClubCommentPolicy.MEMBERS),
                            club(3, false, ClubPolicy.ADMIN_INVITE, ClubCommentPolicy.FREE),
                            club(4, false, ClubPolicy.OWNER_INVITE, ClubCommentPolicy.MEMBERS)
                    )
            )
        }

        val state = viewModel(interactor).state.value

        assertEquals(
                listOf(
                        context.getString(R.string.club_free),
                        context.getString(R.string.club_free_join),
                        context.getString(R.string.club_free_discussion),
                        context.getString(R.string.club_invite)
                ),
                descriptions(state)
        )
    }

    @Test
    fun `a network failure shows the network view`() {
        val interactor = mockk<UserInteractor> {
            every { getClubs(7L) } returns Single.error(NetworkException("boom"))
        }

        val state = viewModel(interactor).state.value

        assertEquals(ListUiState.Failure("boom", showNetworkView = true), state)
    }

    @Test
    fun `without a saved user id clubs load for user zero`() {
        val interactor = mockk<UserInteractor> {
            every { getClubs(0L) } returns Single.just(emptyList())
        }

        val state = viewModel(interactor, userId = null).state.value

        assertEquals(ListUiState.Content<ClubItem>(emptyList()), state)
    }
}