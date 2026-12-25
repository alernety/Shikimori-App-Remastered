package com.gnoemes.shikimori.ui.series

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextClearance
import androidx.test.core.app.ApplicationProvider
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.app.domain.exceptions.NetworkException
import com.gnoemes.shikimori.entity.common.domain.Image
import com.gnoemes.shikimori.entity.series.domain.Episode
import com.gnoemes.shikimori.entity.series.domain.TranslationType
import com.gnoemes.shikimori.entity.series.presentation.SeriesNavigationData
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import io.mockk.every
import io.mockk.verify
import io.reactivex.Single
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SeriesScreenTest : SeriesScreenTestBase() {

    @Test
    fun `renders translation rows with author, description and hosting chips`() {
        val viewModel = viewModel()
        viewModel.start(
            SeriesNavigationData(10L, Image("o.jpg", "p.jpg", "x96.jpg", "x48.jpg"), "name", "nameEng", null, 12, 1)
        )

        composeRule.setContent {
            ShikimoriAppTheme {
                SeriesScreen(viewModel, onBack = {}, onCopyLink = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Kodik Author").assertIsDisplayed()
        composeRule.onNodeWithText("desc").assertIsDisplayed()
        composeRule.onNodeWithText("kodikplayer.com").assertIsDisplayed()
        composeRule.onNodeWithText("sibnet.ru").assertIsDisplayed()
    }

    @Test
    fun `renders episode chip and next episode button`() {
        val viewModel = viewModel()
        viewModel.start(
            SeriesNavigationData(10L, Image("o.jpg", "p.jpg", "x96.jpg", "x48.jpg"), "name", "nameEng", null, 12, 1)
        )

        composeRule.setContent {
            ShikimoriAppTheme {
                SeriesScreen(viewModel, onBack = {}, onCopyLink = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("# 1").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(
            ApplicationProvider.getApplicationContext<Context>().getString(R.string.common_next)
        ).assertIsDisplayed()
    }

    @Test
    fun `renders loading state while translations are in flight`() {
        every { interactor.getTranslations(any(), any(), any(), any()) } returns Single.never()
        val viewModel = viewModel()
        viewModel.start(
            SeriesNavigationData(10L, Image("o.jpg", "p.jpg", "x96.jpg", "x48.jpg"), "name", "nameEng", null, 12, 1)
        )

        composeRule.setContent {
            ShikimoriAppTheme {
                SeriesScreen(viewModel, onBack = {}, onCopyLink = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Loading").assertIsDisplayed()
        composeRule.onNodeWithText("Kodik Author").assertDoesNotExist()
    }

    @Test
    fun `renders authors empty state when no translations exist`() {
        every { interactor.getTranslations(any(), any(), any(), any()) } returns Single.just(emptyList())
        every { converter.convertTranslations(any(), any()) } returns emptyList()
        val viewModel = viewModel()
        viewModel.start(
            SeriesNavigationData(10L, Image("o.jpg", "p.jpg", "x96.jpg", "x48.jpg"), "name", "nameEng", null, 12, 1)
        )

        composeRule.setContent {
            ShikimoriAppTheme {
                SeriesScreen(viewModel, onBack = {}, onCopyLink = {})
            }
        }
        composeRule.waitForIdle()

        val context = ApplicationProvider.getApplicationContext<Context>()
        composeRule.onNodeWithText(context.getString(R.string.series_empty_authors_title)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.series_empty_authors_description)).assertIsDisplayed()
    }

    @Test
    fun `renders network error state with retry`() {
        every { interactor.getTranslations(any(), any(), any(), any()) } returns Single.error(
            NetworkException("boom")
        )
        val viewModel = viewModel()
        viewModel.start(
            SeriesNavigationData(10L, Image("o.jpg", "p.jpg", "x96.jpg", "x48.jpg"), "name", "nameEng", null, 12, 1)
        )

        composeRule.setContent {
            ShikimoriAppTheme {
                SeriesScreen(viewModel, onBack = {}, onCopyLink = {})
            }
        }
        composeRule.waitForIdle()

        val context = ApplicationProvider.getApplicationContext<Context>()
        composeRule.onNodeWithText(context.getString(R.string.common_error_message)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.common_repeat)).assertIsDisplayed()
    }

    @Test
    fun `search filters translations and shows empty placeholder`() {
        val viewModel = viewModel()
        viewModel.start(
            SeriesNavigationData(10L, Image("o.jpg", "p.jpg", "x96.jpg", "x48.jpg"), "name", "nameEng", null, 12, 1)
        )

        composeRule.setContent {
            ShikimoriAppTheme {
                SeriesScreen(viewModel, onBack = {}, onCopyLink = {})
            }
        }
        composeRule.waitForIdle()

        val context = ApplicationProvider.getApplicationContext<Context>()
        composeRule.onNodeWithContentDescription(context.getString(R.string.common_search)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.translation_author_hint)).assertIsDisplayed()

        composeRule.onNodeWithText(context.getString(R.string.translation_author_hint)).performTextInput("zzz")
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.translation_search_empty_title)).assertIsDisplayed()

        composeRule.onNode(hasSetTextAction()).performTextClearance()
        composeRule.onNode(hasSetTextAction()).performTextInput("Kodik")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Kodik Author").assertIsDisplayed()
    }

    @Test
    fun `renders episode empty state when no episodes exist`() {
        every { interactor.getEpisodes(any(), any()) } returns Single.just(emptyList())
        val viewModel = viewModel()
        viewModel.start(
            SeriesNavigationData(10L, Image("o.jpg", "p.jpg", "x96.jpg", "x48.jpg"), "name", "nameEng", null, 0, null)
        )

        composeRule.setContent {
            ShikimoriAppTheme {
                SeriesScreen(viewModel, onBack = {}, onCopyLink = {})
            }
        }
        composeRule.waitForIdle()

        val context = ApplicationProvider.getApplicationContext<Context>()
        composeRule.onNodeWithText(context.getString(R.string.series_empty_episode_title)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.series_empty_episode_description)).assertIsDisplayed()
    }

    @Test
    fun `resolves first unwatched episode when none provided`() {
        every { interactor.getEpisodes(any(), any()) } returns Single.just(
            listOf(
                Episode(1L, 1, 10L, emptyList(), emptyList(), "", true),
                Episode(2L, 2, 10L, emptyList(), emptyList(), "", true),
                Episode(3L, 3, 10L, emptyList(), emptyList(), "", false),
                Episode(4L, 4, 10L, emptyList(), emptyList(), "", false)
            )
        )
        val viewModel = viewModel()
        viewModel.start(
            SeriesNavigationData(10L, Image("o.jpg", "p.jpg", "x96.jpg", "x48.jpg"), "name", "nameEng", null, 12, null)
        )

        composeRule.setContent {
            ShikimoriAppTheme {
                SeriesScreen(viewModel, onBack = {}, onCopyLink = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("# 3").assertIsDisplayed()
    }

    @Test
    fun `discussion fab opens the topic for the current episode`() {
        every { interactor.getTopic(10L, 1) } returns Single.just(55L)
        val viewModel = viewModel()
        viewModel.start(
            SeriesNavigationData(10L, Image("o.jpg", "p.jpg", "x96.jpg", "x48.jpg"), "name", "nameEng", null, 12, 1)
        )

        composeRule.setContent {
            ShikimoriAppTheme {
                SeriesScreen(viewModel, onBack = {}, onCopyLink = {})
            }
        }
        composeRule.waitForIdle()

        val context = ApplicationProvider.getApplicationContext<Context>()
        composeRule.onNodeWithContentDescription(context.getString(R.string.common_discussion)).performClick()
        composeRule.waitForIdle()

        verify(exactly = 1) { interactor.getTopic(10L, 1) }
    }

    @Test
    fun `discussion fab is hidden when no episodes exist`() {
        every { interactor.getEpisodes(any(), any()) } returns Single.just(emptyList())
        val viewModel = viewModel()
        viewModel.start(
            SeriesNavigationData(10L, Image("o.jpg", "p.jpg", "x96.jpg", "x48.jpg"), "name", "nameEng", null, 0, null)
        )

        composeRule.setContent {
            ShikimoriAppTheme {
                SeriesScreen(viewModel, onBack = {}, onCopyLink = {})
            }
        }
        composeRule.waitForIdle()

        val context = ApplicationProvider.getApplicationContext<Context>()
        composeRule.onNodeWithContentDescription(context.getString(R.string.common_discussion)).assertDoesNotExist()
    }

    @Test
    fun `missing topic hides the fab and reports it`() {
        every { interactor.getTopic(any(), any()) } returns Single.error(RuntimeException("nope"))
        every { commonResourceProvider.topicNotFound } returns "topic not found"
        val viewModel = viewModel()
        viewModel.start(
            SeriesNavigationData(10L, Image("o.jpg", "p.jpg", "x96.jpg", "x48.jpg"), "name", "nameEng", null, 12, 1)
        )

        composeRule.setContent {
            ShikimoriAppTheme {
                SeriesScreen(viewModel, onBack = {}, onCopyLink = {})
            }
        }
        composeRule.waitForIdle()

        val context = ApplicationProvider.getApplicationContext<Context>()
        composeRule.onNodeWithContentDescription(context.getString(R.string.common_discussion)).performClick()
        composeRule.waitForIdle()

        val event = nextEvent(viewModel)
        assertTrue(event is SeriesEvent.SystemMessage)
        assertEquals("topic not found", (event as SeriesEvent.SystemMessage).text)
        composeRule.onNodeWithContentDescription(context.getString(R.string.common_discussion)).assertDoesNotExist()
    }

    @Test
    fun `translation type button switches the shown type`() {
        val viewModel = viewModel()
        viewModel.start(
            SeriesNavigationData(10L, Image("o.jpg", "p.jpg", "x96.jpg", "x48.jpg"), "name", "nameEng", null, 12, 1)
        )

        composeRule.setContent {
            ShikimoriAppTheme {
                SeriesScreen(viewModel, onBack = {}, onCopyLink = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(TranslationType.SUB_RU.localizedType).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(TranslationType.SUB_RU.localizedType).performClick()
        composeRule.onNodeWithContentDescription(TranslationType.VOICE_RU.localizedType).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(TranslationType.VOICE_RU.localizedType).assertIsDisplayed()
    }
}