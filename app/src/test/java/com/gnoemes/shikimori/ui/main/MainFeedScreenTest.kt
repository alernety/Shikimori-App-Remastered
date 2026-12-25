package com.gnoemes.shikimori.ui.main

import android.content.Context
import android.view.ContextThemeWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.test.core.app.ApplicationProvider
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.domain.topic.TopicInteractor
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.forum.domain.Forum
import com.gnoemes.shikimori.entity.forum.domain.ForumType
import com.gnoemes.shikimori.entity.topic.domain.Topic
import com.gnoemes.shikimori.entity.topic.domain.TopicEvent
import com.gnoemes.shikimori.entity.topic.domain.TopicType
import com.gnoemes.shikimori.entity.user.domain.UserBrief
import com.gnoemes.shikimori.entity.user.domain.UserImage
import com.gnoemes.shikimori.presentation.presenter.common.converter.BBCodesTextProcessor
import com.gnoemes.shikimori.ui.forum.ForumViewModel
import com.gnoemes.shikimori.ui.forum.converter.ForumConverterImpl
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.ui.topic.converter.TopicViewModelConverter
import com.gnoemes.shikimori.ui.topic.converter.TopicViewModelConverterImpl
import com.gnoemes.shikimori.ui.topic.list.TopicListViewModel
import com.gnoemes.shikimori.ui.topic.provider.TopicResourceProvider
import com.gnoemes.shikimori.ui.topic.provider.TopicResourceProviderImpl
import com.gnoemes.shikimori.utils.date.DateTimeConverter
import io.mockk.every
import io.mockk.mockk
import io.reactivex.Single
import io.reactivex.android.plugins.RxAndroidPlugins
import io.reactivex.plugins.RxJavaPlugins
import io.reactivex.schedulers.Schedulers
import org.joda.time.DateTime
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainFeedScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        RxAndroidPlugins.setMainThreadSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setComputationSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setIoSchedulerHandler { Schedulers.trampoline() }
    }

    @Test
    fun `renders feed tabs with news topics, my clubs empty state and forum list`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val interactor = mockk<TopicInteractor>()
        every { interactor.getList(ForumType.NEWS, 1, any()) } returns Single.just(listOf(topic(1)))
        every { interactor.getList(ForumType.NEWS, 2, any()) } returns Single.just(emptyList())
        every { interactor.getList(ForumType.MY_CLUBS, 1, any()) } returns Single.just(emptyList())
        every { interactor.getForums() } returns Single.just(listOf(Forum(5, "Игры", ForumType.GAMES, "")))
        val (newsViewModel, myClubsViewModel, forumViewModel) = viewModels(context, interactor)

        composeRule.setContent { themedContent(context, newsViewModel, myClubsViewModel, forumViewModel) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.topic_news)).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.topic_my_feed)).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.topic_forum)).assertExists()
        composeRule.onNodeWithText("Nickname 1").assertExists()
        composeRule.onNodeWithText("Topic title 1").assertExists()
        composeRule.onNodeWithText(context.getString(R.string.forum_my_clubs_empty)).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.forum_all)).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.forum_games)).assertExists()
    }

    @Test
    fun `shows error content when news topics fail to load`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val interactor = mockk<TopicInteractor>()
        every { interactor.getList(ForumType.NEWS, 1, any()) } returns Single.error(NetworkException("boom"))
        every { interactor.getList(ForumType.MY_CLUBS, 1, any()) } returns Single.just(emptyList())
        every { interactor.getForums() } returns Single.just(emptyList())
        val (newsViewModel, myClubsViewModel, forumViewModel) = viewModels(context, interactor)

        composeRule.setContent { themedContent(context, newsViewModel, myClubsViewModel, forumViewModel) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.common_error_message)).assertExists()
    }

    @Test
    fun `pull to refresh reloads news topics`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val interactor = mockk<TopicInteractor>()
        every { interactor.getList(ForumType.NEWS, 1, any()) } returnsMany listOf(
                Single.just(listOf(topic(1))),
                Single.just(listOf(topic(2)))
        )
        every { interactor.getList(ForumType.NEWS, 2, any()) } returns Single.just(emptyList())
        every { interactor.getList(ForumType.MY_CLUBS, 1, any()) } returns Single.just(emptyList())
        every { interactor.getForums() } returns Single.just(emptyList())
        val (newsViewModel, myClubsViewModel, forumViewModel) = viewModels(context, interactor)

        composeRule.setContent { themedContent(context, newsViewModel, myClubsViewModel, forumViewModel) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Topic title 1").assertExists()

        val pageHeight = composeRule.onRoot().fetchSemanticsNode().boundsInRoot.height
        composeRule.onRoot().performTouchInput { swipeDown(startY = pageHeight / 5f, endY = pageHeight * 0.95f) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Topic title 2").assertExists()
        composeRule.onNodeWithText("Topic title 1").assertDoesNotExist()
    }

    @Composable
    private fun themedContent(context: Context, newsViewModel: TopicListViewModel, myClubsViewModel: TopicListViewModel, forumViewModel: ForumViewModel) {
        CompositionLocalProvider(
                LocalContext provides ContextThemeWrapper(LocalContext.current, R.style.ShikimoriAppTheme_Default)
        ) {
            ShikimoriAppTheme {
                MainFeedScreen(newsViewModel, myClubsViewModel, forumViewModel, mockk(relaxed = true))
            }
        }
    }

    private fun viewModels(context: Context, interactor: TopicInteractor) = Triple(
            TopicListViewModel(interactor, converter(context), provider(context), ForumType.NEWS, mockk(relaxed = true), mockk(relaxed = true)),
            TopicListViewModel(interactor, converter(context), provider(context), ForumType.MY_CLUBS, mockk(relaxed = true), mockk(relaxed = true)),
            ForumViewModel(interactor, ForumConverterImpl(context), mockk(relaxed = true), mockk(relaxed = true))
    )

    private fun dateTimeConverter(): DateTimeConverter {
        val dateTimeConverter = mockk<DateTimeConverter>()
        every { dateTimeConverter.convertDateAgoToString(any()) } returns "5 minutes ago"
        return dateTimeConverter
    }

    private fun converter(context: Context): TopicViewModelConverter {
        val textProcessor = mockk<BBCodesTextProcessor>()
        every { textProcessor.process(any<String>()) } answers { firstArg() }
        return TopicViewModelConverterImpl(context, dateTimeConverter(), textProcessor, provider(context))
    }

    private fun provider(context: Context): TopicResourceProvider = TopicResourceProviderImpl(context)

    private fun topic(id: Long) = Topic(
            id = id,
            title = "Topic title $id",
            description = "Topic body $id",
            descriptionHtml = null,
            footer = null,
            dateCreated = DateTime.now(),
            commentsCount = 42,
            forum = Forum(1, "News", ForumType.NEWS, ""),
            user = UserBrief(
                    id = id,
                    nickname = "Nickname $id",
                    avatar = null,
                    image = UserImage(null, null, null, null, null, null, null),
                    dateLastOnline = DateTime.now(),
                    name = null,
                    sex = null,
                    website = null,
                    dateBirth = null,
                    locale = null
            ),
            type = TopicType.NEWS,
            linkedType = Type.TOPIC,
            linked = null,
            isViewed = false,
            event = TopicEvent.NONE,
            episode = null
    )
}