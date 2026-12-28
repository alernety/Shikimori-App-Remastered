package com.gnoemes.shikimori.ui.topic.details

import android.content.Context
import android.view.ContextThemeWrapper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.domain.comment.CommentInteractor
import com.gnoemes.shikimori.domain.topic.TopicInteractor
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.comment.domain.Comment
import com.gnoemes.shikimori.entity.comment.domain.CommentableType
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.forum.domain.Forum
import com.gnoemes.shikimori.entity.forum.domain.ForumType
import com.gnoemes.shikimori.entity.topic.domain.Topic
import com.gnoemes.shikimori.entity.topic.domain.TopicEvent
import com.gnoemes.shikimori.entity.topic.domain.TopicType
import com.gnoemes.shikimori.entity.user.domain.UserBrief
import com.gnoemes.shikimori.entity.user.domain.UserImage
import com.gnoemes.shikimori.presentation.presenter.common.converter.BBCodesTextProcessor
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.ui.topic.converter.TopicViewModelConverterImpl
import com.gnoemes.shikimori.ui.topic.details.converter.CommentViewModelConverterImpl
import com.gnoemes.shikimori.ui.topic.provider.TopicResourceProvider
import com.gnoemes.shikimori.ui.topic.provider.TopicResourceProviderImpl
import com.gnoemes.shikimori.utils.date.DateTimeConverter
import io.mockk.every
import io.mockk.mockk
import io.reactivex.Single
import io.reactivex.android.plugins.RxAndroidPlugins
import io.reactivex.plugins.RxJavaPlugins
import io.reactivex.schedulers.Schedulers
import io.reactivex.subjects.SingleSubject
import org.joda.time.DateTime
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TopicDetailsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        RxAndroidPlugins.setMainThreadSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setComputationSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setIoSchedulerHandler { Schedulers.trampoline() }
    }

    @Test
    fun `renders topic author title and comments`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val interactor = mockk<TopicInteractor>()
        every { interactor.getDetails(1) } returns Single.just(topic(1))
        val commentInteractor = mockk<CommentInteractor>()
        every { commentInteractor.getList(1, CommentableType.TOPIC, 1, any(), any()) } returns
                Single.just(listOf(comment(1), comment(2)))
        val viewModel = TopicDetailsViewModel(
                interactor, commentInteractor, converter(context), provider(context),
                commentConverter(context), 1
        )

        composeRule.setContent {
            CompositionLocalProvider(
                    LocalContext provides ContextThemeWrapper(LocalContext.current, R.style.ShikimoriAppTheme_Default)
            ) {
                ShikimoriAppTheme { TopicDetailsScreen(viewModel, dateTimeConverter(context)) }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Nickname 1").assertExists()
        composeRule.onNodeWithText("Topic title 1").assertExists()
        composeRule.onNodeWithText("Commenter 1").assertExists()
        composeRule.onNodeWithText("Commenter 2").assertExists()
        composeRule.onNodeWithText(context.getString(R.string.common_comments) + " (2):").assertExists()
    }

    @Test
    fun `shows comments empty placeholder when comments are empty`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val interactor = mockk<TopicInteractor>()
        every { interactor.getDetails(1) } returns Single.just(topic(1))
        val commentInteractor = mockk<CommentInteractor>()
        every { commentInteractor.getList(1, CommentableType.TOPIC, 1, any(), any()) } returns
                Single.just(emptyList())
        val viewModel = TopicDetailsViewModel(
                interactor, commentInteractor, converter(context), provider(context),
                commentConverter(context), 1
        )

        composeRule.setContent {
            CompositionLocalProvider(
                    LocalContext provides ContextThemeWrapper(LocalContext.current, R.style.ShikimoriAppTheme_Default)
            ) {
                ShikimoriAppTheme { TopicDetailsScreen(viewModel, dateTimeConverter(context)) }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.comment_empty)).assertExists()
    }

    @Test
    fun `toggles comment order between newest and oldest`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val interactor = mockk<TopicInteractor>()
        every { interactor.getDetails(1) } returns Single.just(topic(1))
        val commentInteractor = mockk<CommentInteractor>()
        every { commentInteractor.getList(1, CommentableType.TOPIC, 1, any(), 1) } returns
                Single.just(listOf(comment(1)))
        every { commentInteractor.getList(1, CommentableType.TOPIC, 1, any(), 0) } returns
                Single.just(listOf(comment(2)))
        val viewModel = TopicDetailsViewModel(
                interactor, commentInteractor, converter(context), provider(context),
                commentConverter(context), 1
        )

        composeRule.setContent {
            CompositionLocalProvider(
                    LocalContext provides ContextThemeWrapper(LocalContext.current, R.style.ShikimoriAppTheme_Default)
            ) {
                ShikimoriAppTheme { TopicDetailsScreen(viewModel, dateTimeConverter(context)) }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.comment_order_new)).assertExists()
        composeRule.onNodeWithText("Commenter 1").assertExists()

        composeRule.onNodeWithText(context.getString(R.string.comment_order_new)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.comment_order_old)).assertExists()
        composeRule.onNodeWithText("Commenter 2").assertExists()
    }

    @Test
    fun `recalculates more button when topic arrives after comments`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val topicSubject = SingleSubject.create<Topic>()
        val interactor = mockk<TopicInteractor>()
        every { interactor.getDetails(1) } returns topicSubject
        val commentInteractor = mockk<CommentInteractor>()
        every { commentInteractor.getList(1, CommentableType.TOPIC, 1, any(), any()) } returns
                Single.just(listOf(comment(1)))
        val viewModel = TopicDetailsViewModel(
                interactor, commentInteractor, converter(context), provider(context),
                commentConverter(context), 1
        )

        viewModel.loadData()
        topicSubject.onSuccess(topic(1, commentsCount = 20))

        assertTrue(viewModel.state.value.showCommentsMore)
    }

    @Test
    fun `shows error message when topic fails to load`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val interactor = mockk<TopicInteractor>()
        every { interactor.getDetails(1) } returns Single.error(NetworkException("boom"))
        val commentInteractor = mockk<CommentInteractor>()
        every { commentInteractor.getList(1, CommentableType.TOPIC, 1, any(), any()) } returns
                Single.just(emptyList())
        val viewModel = TopicDetailsViewModel(
                interactor, commentInteractor, converter(context), provider(context),
                commentConverter(context), 1
        )

        composeRule.setContent { ShikimoriAppTheme { TopicDetailsScreen(viewModel, dateTimeConverter(context)) } }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.common_error_message_without_pull)).assertExists()
    }

    private fun converter(context: Context) = TopicViewModelConverterImpl(
            context,
            mockk<DateTimeConverter> { every { convertDateAgoToString(any()) } returns "5 minutes ago" },
            mockk<BBCodesTextProcessor> { every { process(any<String>()) } answers { firstArg() } },
            provider(context)
    )

    private fun commentConverter(context: Context) = CommentViewModelConverterImpl(
            context,
            mockk<DateTimeConverter> { every { convertDateAgoToString(any()) } returns "5 minutes ago" },
            mockk<BBCodesTextProcessor> { every { process(any<String>()) } answers { firstArg() } }
    )

    private fun provider(context: Context): TopicResourceProvider = TopicResourceProviderImpl(context)

    private fun dateTimeConverter(context: Context) = mockk<DateTimeConverter>(relaxed = true)

    private fun topic(id: Long, commentsCount: Long = 2) = Topic(
            id = id,
            title = "Topic title $id",
            description = "Topic body $id",
            descriptionHtml = null,
            footer = null,
            dateCreated = DateTime.now(),
            commentsCount = commentsCount,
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

    private fun comment(id: Long) = Comment(
            id = id,
            userId = id,
            commentableId = 1,
            commentableType = CommentableType.TOPIC,
            body = "Comment body $id",
            bodyHtml = null,
            dateCreated = DateTime.now(),
            dateUpdated = DateTime.now(),
            isOfftopic = false,
            isSummary = false,
            isEditable = false,
            user = UserBrief(
                    id = id,
                    nickname = "Commenter $id",
                    avatar = null,
                    image = UserImage(null, null, null, null, null, null, null),
                    dateLastOnline = DateTime.now(),
                    name = null,
                    sex = null,
                    website = null,
                    dateBirth = null,
                    locale = null
            )
    )
}