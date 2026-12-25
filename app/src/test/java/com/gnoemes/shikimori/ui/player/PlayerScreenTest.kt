package com.gnoemes.shikimori.ui.player

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.gnoemes.shikimori.data.local.preference.SettingsSource
import com.gnoemes.shikimori.domain.series.SeriesInteractor
import com.gnoemes.shikimori.domain.series.SeriesSyncInteractor
import com.gnoemes.shikimori.entity.series.domain.Track
import com.gnoemes.shikimori.entity.series.domain.TranslationType
import com.gnoemes.shikimori.entity.series.domain.Video
import com.gnoemes.shikimori.entity.series.domain.VideoHosting
import com.gnoemes.shikimori.entity.series.presentation.EmbeddedPlayerNavigationData
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo
import io.mockk.every
import io.mockk.mockk
import io.reactivex.Single
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru")
class PlayerScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val video = Video(
        animeId = 1L,
        episodeId = 17L,
        player = "s",
        hosting = VideoHosting.VK(),
        tracks = listOf(Track("720", "https://localhost/v.mp4")),
        subAss = null,
        subVtt = null,
    )

    @Test
    fun `tap shows title episode and controls, second tap hides them`() {
        val interactor = mockk<SeriesInteractor> {
            every { getVideo(any()) } returns Single.just(video)
        }
        val settingsSource = mockk<SettingsSource>(relaxed = true)
        val syncInteractor = mockk<SeriesSyncInteractor>(relaxed = true)
        val context = RuntimeEnvironment.getApplication()
        var playedUrl: String? = null
        val viewModel = PlayerViewModel(interactor, settingsSource, syncInteractor, context)
        viewModel.onPlayVideo = { track, _, _, _ -> playedUrl = track.url }
        viewModel.navigationData = EmbeddedPlayerNavigationData(
            animeName = "Steins;Gate 0",
            rateId = null,
            episodesSize = 24,
            payload = TranslationVideo(
                videoId = 1L,
                animeId = 1L,
                episodeIndex = 17,
                language = "ru",
                author = "",
                authorSimple = "",
                type = TranslationType.ALL,
                videoHosting = VideoHosting.VK(),
                webPlayerUrl = null,
            ),
            nameEng = "Steins;Gate 0",
        )
        viewModel.start()
        assertEquals("https://localhost/v.mp4", playedUrl)

        val scheduler = FakeControlsScheduler()
        val controlsState = PlayerControlsState(scheduler)
        var controls by mutableStateOf(controlsState.snapshot())
        val gestures = mockk<PlayerGestureEvents>(relaxed = true) {
            every { onSingleTap() } answers {
                controlsState.onRawTap()
                controls = controlsState.snapshot()
            }
        }

        composeRule.setContent {
            PlayerScreen(
                uiState = viewModel.state.collectAsState().value,
                controlsState = controls,
                commands = mockk<PlayerCommands>(relaxed = true),
                gestures = gestures,
                onBack = {},
            )
        }
        composeRule.waitForIdle()

        // With onDoubleTap wired, Compose defers a single tap's onTap until the
        // double-tap window expires (parity with GestureDetector onSingleTapConfirmed),
        // so the test clock must advance past that window before asserting.
        composeRule.onRoot().performTouchInput { click() }
        composeRule.mainClock.advanceTimeBy(400)
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Steins;Gate 0").assertExists()
        composeRule.onNodeWithText("17 эпизод").assertExists()
        composeRule.onNodeWithContentDescription("Воспроизвести").assertExists()

        scheduler.advance(600)
        composeRule.onRoot().performTouchInput { click() }
        composeRule.mainClock.advanceTimeBy(400)
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Steins;Gate 0").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Воспроизвести").assertDoesNotExist()
    }
}