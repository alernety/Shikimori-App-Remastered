package com.gnoemes.shikimori.ui.character

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.ui.common.navigateNavigationEvent
import com.gnoemes.shikimori.ui.main.MainActivity
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.receiveAsFlow

@AndroidEntryPoint
class CharacterFragment : Fragment() {

    private val viewModel: CharacterViewModel by viewModels()

    companion object {
        fun newInstance(id: Long) = CharacterFragment().withArgs { putLong(AppExtras.ARGUMENT_CHARACTER_ID, id) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
            ComposeView(requireContext()).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setContent {
                    ShikimoriAppTheme {
                        val state by viewModel.state.collectAsStateWithLifecycle()
                        CharacterScreen(
                                state = state,
                                onBack = { (requireActivity() as MainActivity).navController?.popBackStack() },
                                onContentClicked = viewModel::onContentClicked,
                                onLinkClicked = viewModel::onContentClicked,
                                onOpenInBrowser = viewModel::onOpenInBrowser,
                                onOpenSource = viewModel::onOpenSource
                        )
                    }
                }
            }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        arguments?.getLong(AppExtras.ARGUMENT_CHARACTER_ID)?.let { viewModel.start(it) }
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.events.receiveAsFlow().collect { navigateNavigationEvent(it) }
        }
    }
}