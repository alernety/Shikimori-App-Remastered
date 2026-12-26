package com.gnoemes.shikimori.ui.forum

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.topic.TopicInteractor
import com.gnoemes.shikimori.entity.app.domain.AnalyticEvent
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.forum.domain.Forum
import com.gnoemes.shikimori.entity.forum.domain.ForumType
import com.gnoemes.shikimori.ui.forum.converter.ForumConverterImpl
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.reactivex.Single
import io.reactivex.SingleEmitter
import io.reactivex.android.plugins.RxAndroidPlugins
import io.reactivex.schedulers.Schedulers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import ru.terrakok.cicerone.Router
import ru.terrakok.cicerone.Screen

@RunWith(RobolectricTestRunner::class)
class ForumViewModelTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        RxAndroidPlugins.setMainThreadSchedulerHandler { Schedulers.trampoline() }
    }

    @Test
    fun `loadData publishes localized forums with the all entry first`() {
        val interactor = mockk<TopicInteractor> {
            every { getForums() } returns Single.just(
                    listOf(
                            Forum(2, "Скрытое", ForumType.HIDDEN, ""),
                            Forum(1, "Новости", ForumType.NEWS, "")
                    )
            )
        }
        val vm = ForumViewModel(interactor, ForumConverterImpl(context), mockk(relaxed = true), mockk(relaxed = true))

        vm.loadData()

        assertEquals(
                listOf(
                        Forum(0, context.getString(R.string.forum_all), ForumType.ALL, ""),
                        Forum(1, context.getString(R.string.forum_news), ForumType.NEWS, "")
                ),
                vm.state.value.forums
        )
        assertFalse(vm.state.value.loading)
        assertFalse(vm.state.value.networkError)
    }

    @Test
    fun `loadData failure shows the network view and reports the message`() {
        val interactor = mockk<TopicInteractor> {
            every { getForums() } returns Single.error(NetworkException("boom"))
        }
        val messages = mutableListOf<String?>()
        val vm = ForumViewModel(
                interactor,
                ForumConverterImpl(context),
                mockk(relaxed = true),
                mockk(relaxed = true),
                showMessage = { messages.add(it) }
        )

        vm.loadData()

        assertTrue(vm.state.value.networkError)
        assertFalse(vm.state.value.loading)
        assertEquals(listOf("boom"), messages)
    }

    @Test
    fun `onForumClicked navigates to topics and logs the navigation event`() {
        val router = mockk<Router>(relaxed = true)
        val analytics = mockk<AnalyticInteractor>(relaxed = true)
        val vm = ForumViewModel(mockk(relaxed = true), ForumConverterImpl(context), router, analytics)
        val screen = slot<Screen>()

        vm.onForumClicked(ForumType.NEWS)

        verify { router.navigateTo(capture(screen)) }
        assertEquals(Screens.TOPICS, screen.captured.screenKey)
        assertEquals(ForumType.NEWS, (screen.captured as KeyScreen).transitionData)
        verify { analytics.logEvent(AnalyticEvent.NAVIGATION_TOPIC_LIST) }
    }

    @Test
    fun `onDestroy stops a pending load from updating the state`() {
        lateinit var emitter: SingleEmitter<List<Forum>>
        val interactor = mockk<TopicInteractor> {
            every { getForums() } returns Single.create { emitter = it }
        }
        val vm = ForumViewModel(interactor, ForumConverterImpl(context), mockk(relaxed = true), mockk(relaxed = true))

        vm.loadData()
        vm.onDestroy()
        emitter.onSuccess(listOf(Forum(1, "Новости", ForumType.NEWS, "")))

        assertTrue(vm.state.value.forums.isEmpty())
    }
}