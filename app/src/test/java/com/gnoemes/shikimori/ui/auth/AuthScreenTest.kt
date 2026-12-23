package com.gnoemes.shikimori.ui.auth

import android.content.Context
import android.webkit.WebView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.gnoemes.shikimori.domain.auth.AuthInteractor
import com.gnoemes.shikimori.entity.auth.AuthType
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.rx.GraphQLFallbackNotifier
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.reactivex.Completable
import io.reactivex.android.plugins.RxAndroidPlugins
import io.reactivex.plugins.RxJavaPlugins
import io.reactivex.schedulers.Schedulers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AuthScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val interactor = mockk<AuthInteractor>()
    private lateinit var viewModel: AuthViewModel
    private var finished = false
    private var webView: WebView? = null

    @Before
    fun setUp() {
        RxAndroidPlugins.setInitMainThreadSchedulerHandler { Schedulers.trampoline() }
        RxAndroidPlugins.setMainThreadSchedulerHandler { Schedulers.trampoline() }
        every { interactor.signIn(any()) } returns Completable.complete()
        viewModel = AuthViewModel(
            interactor = interactor,
            graphQLFallbackNotifier = GraphQLFallbackNotifier(),
            context = ApplicationProvider.getApplicationContext<Context>(),
        ).apply { authType = AuthType.SIGN_IN }
    }

    @After
    fun tearDown() {
        RxAndroidPlugins.reset()
        RxJavaPlugins.reset()
    }

    @Test
    fun signInScreenLoadsSignInPageAndHandsInterceptedCodeToInteractor() {
        composeRule.setContent {
            ShikimoriAppTheme {
                AuthScreen(
                    viewModel = viewModel,
                    onFinished = { finished = true },
                    onWebViewCreated = { webView = it },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(AUTH_WEB_VIEW_TAG).assertExists()
        assertEquals("https://shikimori.io/users/sign_in", shadowOf(webView!!).lastLoadedUrl)

        viewModel.onNavigationRequested("https://shikimori.io/oauth/authorize/abc123")
        composeRule.waitForIdle()

        verify { interactor.signIn("abc123") }
        assertTrue(finished)
    }
}