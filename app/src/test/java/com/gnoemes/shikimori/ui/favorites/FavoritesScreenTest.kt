package com.gnoemes.shikimori.ui.favorites

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.domain.user.UserInteractor
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.user.domain.Favorite
import com.gnoemes.shikimori.entity.user.domain.FavoriteList
import com.gnoemes.shikimori.entity.user.domain.FavoriteType
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import io.mockk.every
import io.mockk.mockk
import io.reactivex.Single
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FavoritesScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val interactor: UserInteractor = mockk()
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `renders only non-empty favorite categories with their titles`() {
        every { interactor.getFavorites(7) } returns Single.just(
            FavoriteList(
                animes = listOf(Favorite(id = 1, name = "Anime fav", nameRu = null, image = "https://shikimori.one/a.png", url = null, type = FavoriteType.ANIME)),
                mangas = emptyList(),
                ranobe = emptyList(),
                characters = emptyList(),
                people = emptyList(),
                mangakas = emptyList(),
                seyu = emptyList(),
                producers = emptyList(),
                all = listOf(Favorite(id = 1, name = "Anime fav", nameRu = null, image = "https://shikimori.one/a.png", url = null, type = FavoriteType.ANIME)),
            )
        )

        val viewModel = FavoritesViewModel(
            savedStateHandle = SavedStateHandle(mapOf(AppExtras.ARGUMENT_USER_ID to 7L)),
            interactor = interactor,
            context = context,
        )

        composeRule.setContent {
            ShikimoriAppTheme {
                FavoritesScreen(viewModel = viewModel, onContentClick = { _, _ -> })
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.common_anime)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.common_manga)).assertDoesNotExist()
    }
}