package com.gnoemes.shikimori.ui.forum

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.domain.topic.TopicInteractor
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.forum.domain.Forum
import com.gnoemes.shikimori.entity.forum.domain.ForumType
import com.gnoemes.shikimori.ui.forum.converter.ForumConverterImpl
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import io.mockk.every
import io.mockk.mockk
import io.reactivex.Single
import io.reactivex.android.plugins.RxAndroidPlugins
import io.reactivex.plugins.RxJavaPlugins
import io.reactivex.schedulers.Schedulers
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ForumScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        RxAndroidPlugins.setMainThreadSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setComputationSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setIoSchedulerHandler { Schedulers.trampoline() }
    }

    @Test
    fun `renders localized forum names and hides unlistable forums`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val interactor = mockk<TopicInteractor>()
        every { interactor.getForums() } returns Single.just(
            listOf(
                Forum(2, "Скрытое", ForumType.HIDDEN, ""),
                Forum(1, "Новости", ForumType.NEWS, ""),
                Forum(3, "Тирлисты", ForumType.TIERLISTS, ""),
                Forum(4, "Обзоры", ForumType.REVIEWS, ""),
                Forum(5, "Игры", ForumType.GAMES, "")
            )
        )
        val viewModel = ForumViewModel(interactor, ForumConverterImpl(context), mockk(relaxed = true), mockk(relaxed = true))

        composeRule.setContent { ShikimoriAppTheme { ForumScreen(viewModel) } }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.forum_all)).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.forum_news)).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.forum_games)).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.forum_hidden)).assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.forum_tierlists)).assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.forum_reviews)).assertDoesNotExist()
    }

    @Test
    fun `shows error message when forums fail to load`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val interactor = mockk<TopicInteractor>()
        every { interactor.getForums() } returns Single.error(NetworkException("boom"))
        val viewModel = ForumViewModel(interactor, mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true))

        composeRule.setContent { ShikimoriAppTheme { ForumScreen(viewModel) } }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.common_error_message)).assertExists()
    }
}