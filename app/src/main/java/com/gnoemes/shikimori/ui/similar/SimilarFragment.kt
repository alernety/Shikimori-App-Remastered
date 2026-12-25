package com.gnoemes.shikimori.ui.similar

import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.gnoemes.shikimori.entity.common.domain.CommonNavigationData
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.presentation.view.rates.status.RateStatusDialog
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.inputMethodManager
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class SimilarFragment : Fragment(), RateStatusDialog.RateStatusCallback {

    private val viewModel: SimilarViewModel by viewModels()

    companion object {
        fun newInstance(data: CommonNavigationData) = SimilarFragment().withArgs { putParcelable(DATA_KEY, data) }
        private const val DATA_KEY = "DATA_KEY"
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val root = FrameLayout(requireContext())
        val composeView = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ShikimoriAppTheme {
                    SimilarScreen(viewModel = viewModel, onBack = viewModel::onBack)
                }
            }
        }
        root.addView(
                composeView,
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )
        return root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.localRouter = (parentFragment as RouterProvider).localRouter
        viewModel.start(navigationData())

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.events.collect(::handleEvent)
        }
    }

    private fun navigationData(): CommonNavigationData {
        @Suppress("DEPRECATION")
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arguments?.getParcelable(DATA_KEY, CommonNavigationData::class.java)!!
        } else {
            arguments?.getParcelable(DATA_KEY)!!
        }
    }

    private fun handleEvent(event: SimilarEvent) {
        when (event) {
            is SimilarEvent.SystemMessage -> event.text?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
            }
            is SimilarEvent.ShowStatusDialog -> {
                hideSoftInput()
                RateStatusDialog.newInstance(event.rateId, event.title, event.status, event.anime)
                        .show(childFragmentManager, "StatusDialog")
            }
        }
    }

    override fun onStatusChanged(id: Long, newStatus: RateStatus) = viewModel.onChangeRateStatus(id, newStatus)

    private fun hideSoftInput() {
        activity?.inputMethodManager()?.hideSoftInputFromWindow(activity?.currentFocus?.windowToken, 0)
    }
}