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
import androidx.core.os.BundleCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.manga.presentation.MangaNavigationData
import com.gnoemes.shikimori.ui.common.navigateNavigationEvent
import com.gnoemes.shikimori.ui.main.MainActivity
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.inputMethodManager
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

@AndroidEntryPoint
class DetailsFragment : Fragment() {

    private val viewModel: DetailsViewModel by viewModels()

    private val navigationData: MangaNavigationData?
        get() = arguments?.let { BundleCompat.getParcelable(it, AppExtras.ARGUMENT_MANGA_DATA, MangaNavigationData::class.java) }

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
                                onBack = { (requireActivity() as MainActivity).navController?.popBackStack() },
                                onEditRate = viewModel::onEditRate,
                                onRateStatus = viewModel::onRateStatus,
                                onOpenInBrowser = { openInBrowser(viewModel.onOpenInBrowser()) },
                                onAction = viewModel::onAction,
                                onContentClicked = viewModel::onContentClicked,
                                onStudioClicked = viewModel::onStudioClicked,
                                onGenreClicked = viewModel::onGenreClicked,
                                onInfoClicked = viewModel::onInfoClicked,
                                onLinkClicked = viewModel::onLinkClicked,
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
            viewModel.navigationEvents.receiveAsFlow().collect { navigateNavigationEvent(it) }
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