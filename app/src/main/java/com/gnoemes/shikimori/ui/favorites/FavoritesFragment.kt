package com.gnoemes.shikimori.ui.favorites

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.manga.presentation.MangaNavigationData
import com.gnoemes.shikimori.presentation.view.base.fragment.BaseFragmentView
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.ui.components.ShikimoriTopBar
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class FavoritesFragment : Fragment(), BaseFragmentView {

    private val viewModel: FavoritesViewModel by viewModels()

    companion object {
        fun newInstance(id: Long) = FavoritesFragment().withArgs { putLong(AppExtras.ARGUMENT_USER_ID, id) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ShikimoriAppTheme {
                    val count by viewModel.favoritesCount.collectAsStateWithLifecycle()
                    Column(Modifier.fillMaxSize()) {
                        ShikimoriTopBar(
                            title = stringResource(R.string.common_favorite),
                            onBack = { onBackPressed() },
                            action = {
                                count?.let {
                                    Text(
                                        text = "$it",
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                }
                            },
                        )
                        Box(Modifier.fillMaxWidth().weight(1f)) {
                            FavoritesScreen(viewModel = viewModel, onContentClick = ::onContentClicked)
                        }
                    }
                }
            }
        }
    }

    private fun onContentClicked(type: Type, id: Long) {
        val screen = when (type) {
            Type.ANIME -> KeyScreen(Screens.ANIME_DETAILS, id)
            Type.MANGA -> KeyScreen(Screens.MANGA_DETAILS, MangaNavigationData(id, Type.MANGA))
            Type.CHARACTER -> KeyScreen(Screens.CHARACTER_DETAILS, id)
            Type.PERSON -> KeyScreen(Screens.PERSON_DETAILS, id)
            else -> return
        }
        localRouter().navigateTo(screen)
    }

    override fun onBackPressed() {
        localRouter().exit()
    }

    private fun localRouter() = (parentFragment as RouterProvider).localRouter

    override fun hideSoftInput() = Unit

    override fun setTitle(title: String) = Unit

    override fun setTitle(stringRes: Int) = Unit
}