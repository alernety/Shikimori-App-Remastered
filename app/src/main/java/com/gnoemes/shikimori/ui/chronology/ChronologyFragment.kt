package com.gnoemes.shikimori.ui.chronology

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.os.BundleCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.gnoemes.shikimori.entity.chronology.ChronologyNavigationData
import com.gnoemes.shikimori.ui.common.navigateNavigationEvent
import com.gnoemes.shikimori.ui.main.MainActivity
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.receiveAsFlow
import javax.inject.Inject

@AndroidEntryPoint
class ChronologyFragment : Fragment() {

    @Inject
    lateinit var stateHolder: ChronologyStateHolder

    private var initialized = false

    companion object {
        internal const val DATA_KEY = "DATA_KEY"

        fun newInstance(data: ChronologyNavigationData) = ChronologyFragment().withArgs {
            putParcelable(DATA_KEY, data)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
            ComposeView(requireContext()).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setContent {
                    ShikimoriAppTheme {
                        val state by stateHolder.state.collectAsStateWithLifecycle()
                        ChronologyScreen(
                                state = state,
                                onEvent = { stateHolder.onEvent(it) },
                                onBack = { (requireActivity() as MainActivity).navController?.popBackStack() }
                        )
                    }
                }
            }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (!initialized) {
            initialized = true
            val data = arguments?.let { BundleCompat.getParcelable(it, DATA_KEY, ChronologyNavigationData::class.java) }!!
            stateHolder.init(data)
        }
        viewLifecycleOwner.lifecycleScope.launch {
            stateHolder.events.receiveAsFlow().collect { navigateNavigationEvent(it) }
        }
    }

    override fun onDestroyView() {
        stateHolder.destroy()
        super.onDestroyView()
    }
}