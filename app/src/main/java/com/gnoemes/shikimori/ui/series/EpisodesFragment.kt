package com.gnoemes.shikimori.ui.series

import android.app.Dialog
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.series.presentation.EpisodesNavigationData
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.withArgs
import com.google.android.material.bottomsheet.BottomSheetDialog
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class EpisodesFragment : DialogFragment() {

    private val viewModel: EpisodesViewModel by viewModels()

    companion object {
        fun newInstance(data: EpisodesNavigationData) = EpisodesFragment().withArgs { putParcelable(AppExtras.ARGUMENT_EPISODES_DATA, data) }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        viewModel.init(navigationData())

        lifecycleScope.launch {
            viewModel.events.collect(::handleEvent)
        }

        return BottomSheetDialog(requireContext()).apply {
            setContentView(
                    ComposeView(requireContext()).apply {
                        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                        setContent {
                            ShikimoriAppTheme {
                                EpisodesScreen(viewModel, onClose = { dismiss() })
                            }
                        }
                    }
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun navigationData(): EpisodesNavigationData =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                requireArguments().getParcelable(AppExtras.ARGUMENT_EPISODES_DATA, EpisodesNavigationData::class.java)!!
            } else {
                requireArguments().getParcelable(AppExtras.ARGUMENT_EPISODES_DATA)!!
            }

    private fun handleEvent(event: EpisodesEvent) {
        when (event) {
            is EpisodesEvent.SystemMessage -> event.text?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
            }
            is EpisodesEvent.EpisodeSelected -> {
                (parentFragment as? EpisodesCallback)?.onEpisodeSelected(event.episodeId, event.episode)
                dismiss()
            }
            is EpisodesEvent.RateCreated -> (parentFragment as? EpisodesCallback)?.onRateCreated(event.id)
        }
    }

    interface EpisodesCallback {
        fun onRateCreated(id: Long)
        fun onEpisodeSelected(episodeId: Long, episode: Int)
    }
}