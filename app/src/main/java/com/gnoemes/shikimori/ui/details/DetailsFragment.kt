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
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.databinding.LayoutToolbarBinding
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.common.presentation.DetailsAction
import com.gnoemes.shikimori.entity.manga.presentation.MangaNavigationData
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.domain.UserRate
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.presentation.view.common.fragment.EditRateFragment
import com.gnoemes.shikimori.presentation.view.common.fragment.LinkDialogFragment
import com.gnoemes.shikimori.presentation.view.common.fragment.StatisticDialogFragment
import com.gnoemes.shikimori.presentation.view.rates.status.RateStatusDialog
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.addBackButton
import com.gnoemes.shikimori.utils.inputMethodManager
import com.gnoemes.shikimori.utils.withArgs
import com.google.android.material.floatingactionbutton.FloatingActionButton
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.terrakok.cicerone.Router

@AndroidEntryPoint
class DetailsFragment : Fragment(),
        EditRateFragment.RateDialogCallback,
        RateStatusDialog.RateStatusCallback,
        LinkDialogFragment.LinkCallback {

    private val viewModel: DetailsViewModel by viewModels()

    private val router: Router?
        get() = (parentFragment as? RouterProvider)?.localRouter

    private val navigationData: MangaNavigationData?
        get() = arguments?.getParcelable(AppExtras.ARGUMENT_MANGA_DATA)

    private val isAnime: Boolean
        get() = navigationData == null

    companion object {
        fun newInstance(id: Long) = DetailsFragment().withArgs { putLong(AppExtras.ARGUMENT_ANIME_ID, id) }
        fun newInstance(data: MangaNavigationData) = DetailsFragment().withArgs { putParcelable(AppExtras.ARGUMENT_MANGA_DATA, data) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
            inflater.inflate(R.layout.fragment_details, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val toolbar = LayoutToolbarBinding.bind(view.findViewById(R.id.included_layout_toolbar)).toolbar.apply {
            addBackButton { router?.exit() }
            inflateMenu(if (isAnime) R.menu.menu_anime else R.menu.menu_manga)
            setOnMenuItemClickListener {
                when (it.itemId) {
                    R.id.item_rate -> viewModel.onAction(DetailsAction.RateStatusDialog)
                    R.id.item_web -> openInBrowser(viewModel.onOpenInBrowser())
                    R.id.item_share -> viewModel.onAction(DetailsAction.Share)?.let { screen -> router?.navigateTo(screen) }
                }
                false
            }
        }

        view.findViewById<FloatingActionButton>(R.id.actionBtn).apply {
            if (isAnime) {
                setImageResource(R.drawable.ic_play_arrow_filled)
                setOnClickListener { viewModel.onAction(DetailsAction.WatchOnline())?.let { screen -> router?.navigateTo(screen) } }
            } else visibility = View.GONE
        }

        viewModel.start(navigationData?.id ?: arguments?.getLong(AppExtras.ARGUMENT_ANIME_ID) ?: 0L, navigationData?.type ?: Type.ANIME)

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.state.map { it.head?.name }.collect {
                toolbar.setTitle(it ?: getString(if (isAnime) R.string.common_anime else R.string.common_manga))
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.events.collect(::handleEvent)
        }

        view.findViewById<ComposeView>(R.id.composeView).setContent {
            ShikimoriAppTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                DetailsScreen(
                        state = state,
                        onEditRate = viewModel::onEditRate,
                        onRateStatus = viewModel::onRateStatus,
                        onAction = { action -> viewModel.onAction(action)?.let { screen -> router?.navigateTo(screen) } },
                        onContentClicked = { item -> viewModel.onContentClicked(item)?.let { screen -> router?.navigateTo(screen) } },
                        onStudioClicked = { id -> viewModel.onStudioClicked(id)?.let { screen -> router?.navigateTo(screen) } },
                        onGenreClicked = { genre -> viewModel.onGenreClicked(genre)?.let { screen -> router?.navigateTo(screen) } },
                        onInfoClicked = { type, id -> viewModel.onInfoClicked(type, id)?.let { screen -> router?.navigateTo(screen) } },
                        onLinkClicked = { type, id -> viewModel.onLinkClicked(type, id)?.let { screen -> router?.navigateTo(screen) } },
                        onSearch = viewModel::onSearch
                )
            }
        }
    }

    private fun handleEvent(event: DetailsEvent) {
        when (event) {
            is DetailsEvent.SystemMessage -> Toast.makeText(requireContext(), event.message, Toast.LENGTH_SHORT).show()
            is DetailsEvent.ShowRateDialog -> EditRateFragment.newInstance(event.title, isAnime, event.rate)
                    .show(childFragmentManager, "RateTag")
            is DetailsEvent.ShowStatusDialog -> {
                hideSoftInput()
                RateStatusDialog.newInstance(event.id, event.title, event.currentStatus, isAnime)
                        .show(childFragmentManager, "StatusDialog")
            }
            is DetailsEvent.ShowLinks -> LinkDialogFragment.newInstance(event.links)
                    .show(childFragmentManager, "LinksTag")
            is DetailsEvent.ShowStatistic -> {
                hideSoftInput()
                StatisticDialogFragment.newInstance(event.title, event.scores, event.statuses)
                        .show(childFragmentManager, "StatisticDialog")
            }
        }
    }

    private fun openInBrowser(url: String) {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    private fun hideSoftInput() {
        activity?.inputMethodManager()?.hideSoftInputFromWindow(activity?.currentFocus?.windowToken, 0)
    }

    override fun onUpdateRate(rate: UserRate) = viewModel.onUpdateOrCreateRate(rate)

    override fun onDeleteRate(id: Long) = viewModel.onDeleteRate(id)

    override fun onStatusChanged(id: Long, newStatus: RateStatus) = viewModel.onChangeRateStatus(newStatus)

    override fun onLinkAction(action: DetailsAction.Link) {
        viewModel.onAction(action)?.let { screen -> router?.navigateTo(screen) }
    }
}