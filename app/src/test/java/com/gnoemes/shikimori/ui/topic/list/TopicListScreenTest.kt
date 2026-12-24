package com.gnoemes.shikimori.ui.topic.list

import android.content.Context
import android.view.ContextThemeWrapper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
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
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.ui.topic.converter.TopicViewModelConverter
import com.gnoemes.shikimori.ui.topic.converter.TopicViewModelConverterImpl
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
class TopicListScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        RxAndroidPlugins.setMainThreadSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setComputationSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setIoSchedulerHandler { Schedulers.trampoline() }
    }

    @Test
    fun `renders topics with author date and comments count`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val interactor = mockk<TopicInteractor>()
        every { interactor.getList(ForumType.NEWS, 1, any()) } returns Single.just(listOf(topic(1)))
        every { interactor.getList(ForumType.NEWS, 2, any()) } returns Single.just(emptyList())
        val viewModel = TopicListViewModel(interactor, converter(context), provider(context), ForumType.NEWS)

        composeRule.setContent {
            CompositionLocalProvider(
                    LocalContext provides ContextThemeWrapper(LocalContext.current, R.style.ShikimoriAppTheme_Default)
            ) {
                ShikimoriAppTheme { TopicListScreen(viewModel, dateTimeConverter(context)) }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Nickname 1").assertExists()
        composeRule.onNodeWithText("Topic title 1").assertExists()
        composeRule.onNodeWithText("42").assertExists()
        composeRule.onNodeWithText("5 minutes ago").assertExists()
    }

    @Test
    fun `shows empty state when topics are empty`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val interactor = mockk<TopicInteractor>()
        every { interactor.getList(any(), any(), any()) } returns Single.just(emptyList())
        val viewModel = TopicListViewModel(interactor, converter(context), provider(context), ForumType.NEWS)

        composeRule.setContent { ShikimoriAppTheme { TopicListScreen(viewModel, dateTimeConverter(context)) } }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.search_nothing)).assertExists()
    }

    @Test
    fun `shows club empty text for my clubs type`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val interactor = mockk<TopicInteractor>()
        every { interactor.getList(any(), any(), any()) } returns Single.just(emptyList())
        val viewModel = TopicListViewModel(interactor, converter(context), provider(context), ForumType.MY_CLUBS)

        composeRule.setContent { ShikimoriAppTheme { TopicListScreen(viewModel, dateTimeConverter(context)) } }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.forum_my_clubs_empty)).assertExists()
    }

    @Test
    fun `shows error message when topics fail to load`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val interactor = mockk<TopicInteractor>()
        every { interactor.getList(any(), any(), any()) } returns Single.error(NetworkException("boom"))
        val viewModel = TopicListViewModel(interactor, converter(context), provider(context), ForumType.NEWS)

        composeRule.setContent { ShikimoriAppTheme { TopicListScreen(viewModel, dateTimeConverter(context)) } }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.common_error_message)).assertExists()
    }

    private fun dateTimeConverter(context: Context) = mockk<DateTimeConverter>(relaxed = true)

    private fun converter(context: Context): TopicViewModelConverter {
        val dateTimeConverter = mockk<DateTimeConverter>()
        every { dateTimeConverter.convertDateAgoToString(any()) } returns "5 minutes ago"
        val textProcessor = mockk<BBCodesTextProcessor>()
        every { textProcessor.process(any<String>()) } answers { firstArg() }
        return TopicViewModelConverterImpl(context, dateTimeConverter, textProcessor, provider(context))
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