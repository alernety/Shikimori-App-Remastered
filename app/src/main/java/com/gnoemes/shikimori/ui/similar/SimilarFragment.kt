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
import com.gnoemes.shikimori.ui.common.navigateNavigationEvent
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.receiveAsFlow

@AndroidEntryPoint
class SimilarFragment : Fragment() {

    private val viewModel: SimilarViewModel by viewModels()

    companion object {
        fun newInstance(data: CommonNavigationData) = SimilarFragment().withArgs { putParcelable(DATA_KEY, data) }
        internal const val DATA_KEY = "DATA_KEY"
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

        viewModel.start(navigationData())

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.events.collect(::handleEvent)
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.navigationEvents.receiveAsFlow().collect { navigateNavigationEvent(it) }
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
        }
    }
}