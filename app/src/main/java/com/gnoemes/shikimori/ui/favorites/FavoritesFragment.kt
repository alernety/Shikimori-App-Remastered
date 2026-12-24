package com.gnoemes.shikimori.ui.favorites

import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.databinding.LayoutToolbarBinding
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.common.domain.Screens
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.manga.presentation.MangaNavigationData
import com.gnoemes.shikimori.presentation.view.base.fragment.BaseFragmentView
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.addBackButton
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class FavoritesFragment : Fragment(), BaseFragmentView {

    private val viewModel: FavoritesViewModel by viewModels()

    private var _toolbarBinding: LayoutToolbarBinding? = null
    private val toolbarBinding: LayoutToolbarBinding? get() = _toolbarBinding

    companion object {
        fun newInstance(id: Long) = FavoritesFragment().withArgs { putLong(AppExtras.ARGUMENT_USER_ID, id) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setHasOptionsMenu(true)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val root = inflater.inflate(R.layout.fragment_base, container, false)
        val composeView = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ShikimoriAppTheme {
                    FavoritesScreen(viewModel = viewModel, onContentClick = ::onContentClicked)
                }
            }
        }
        root.findViewById<FrameLayout>(R.id.fragment_content).addView(
            composeView,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT),
        )
        return root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _toolbarBinding = LayoutToolbarBinding.bind(view.findViewById(R.id.included_layout_toolbar))

        toolbarBinding?.toolbar?.apply {
            addBackButton { onBackPressed() }
            setTitle(R.string.common_favorite)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.favoritesCount.collect { count ->
                count?.let { showFavoritesCount(it) }
            }
        }
    }

    private fun showFavoritesCount(count: Int) {
        toolbarBinding?.toolbar?.menu?.let { menu ->
            if (menu.size() == 0) menu.add("$count") else menu.getItem(0).title = "$count"
            menu.getItem(0).apply {
                isEnabled = false
                setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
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

    override fun onDestroyView() {
        _toolbarBinding = null
        super.onDestroyView()
    }

    override fun onBackPressed() {
        localRouter().exit()
    }

    private fun localRouter() = (parentFragment as RouterProvider).localRouter

    override fun hideSoftInput() = Unit

    override fun setTitle(title: String) {
        toolbarBinding?.toolbar?.title = title
    }

    override fun setTitle(stringRes: Int) {
        toolbarBinding?.toolbar?.setTitle(stringRes)
    }
}