package com.gnoemes.shikimori.ui.details

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.manga.presentation.MangaNavigationData
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.inputMethodManager
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.terrakok.cicerone.Router

@AndroidEntryPoint
class DetailsFragment : Fragment() {

    private val viewModel: DetailsViewModel by viewModels()

    private val router: Router?
        get() = (parentFragment as? RouterProvider)?.localRouter

    private val navigationData: MangaNavigationData?
        get() = arguments?.getParcelable(AppExtras.ARGUMENT_MANGA_DATA)

    companion object {
        fun newInstance(id: Long) = DetailsFragment().withArgs { putLong(AppExtras.ARGUMENT_ANIME_ID, id) }
        fun newInstance(data: MangaNavigationData) = DetailsFragment().withArgs { putParcelable(AppExtras.ARGUMENT_MANGA_DATA, data) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
            ComposeView(requireContext()).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setContent {
                    ShikimoriAppTheme {
                        val state by viewModel.state.collectAsStateWithLifecycle()
                        DetailsScreen(
                                state = state,
                                onBack = { router?.exit() },
                                onEditRate = viewModel::onEditRate,
                                onRateStatus = viewModel::onRateStatus,
                                onOpenInBrowser = { openInBrowser(viewModel.onOpenInBrowser()) },
                                onAction = { action -> viewModel.onAction(action)?.let { screen -> router?.navigateTo(screen) } },
                                onContentClicked = { item -> viewModel.onContentClicked(item)?.let { screen -> router?.navigateTo(screen) } },
                                onStudioClicked = { id -> viewModel.onStudioClicked(id)?.let { screen -> router?.navigateTo(screen) } },
                                onGenreClicked = { genre -> viewModel.onGenreClicked(genre)?.let { screen -> router?.navigateTo(screen) } },
                                onInfoClicked = { type, id -> viewModel.onInfoClicked(type, id)?.let { screen -> router?.navigateTo(screen) } },
                                onLinkClicked = { type, id -> viewModel.onLinkClicked(type, id)?.let { screen -> router?.navigateTo(screen) } },
                                onSearch = viewModel::onSearch,
                                onDismissDialog = viewModel::onDismissDialog,
                                onUpdateRate = viewModel::onUpdateOrCreateRate,
                                onDeleteRate = viewModel::onDeleteRate,
                                onStatusChanged = viewModel::onChangeRateStatus
                        )
                    }
                }
            }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.start(navigationData?.id ?: arguments?.getLong(AppExtras.ARGUMENT_ANIME_ID) ?: 0L, navigationData?.type ?: Type.ANIME)

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.events.collect { event ->
                when (event) {
                    is DetailsEvent.SystemMessage -> Toast.makeText(requireContext(), event.message, Toast.LENGTH_SHORT).show()
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.state.map { it.dialog }.distinctUntilChanged().collect { dialog ->
                when (dialog) {
                    is DetailsDialog.Status, is DetailsDialog.Statistic -> hideSoftInput()
                    else -> Unit
                }
            }
        }
    }

    private fun openInBrowser(url: String) {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    private fun hideSoftInput() {
        activity?.inputMethodManager()?.hideSoftInputFromWindow(activity?.currentFocus?.windowToken, 0)
    }
}