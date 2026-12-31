package com.gnoemes.shikimori.ui.search

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.main.BottomScreens
import com.gnoemes.shikimori.entity.search.presentation.SearchNavigationData
import com.gnoemes.shikimori.presentation.view.base.fragment.TabRootFragment
import com.gnoemes.shikimori.ui.common.navigateNavigationEvent
import com.gnoemes.shikimori.ui.main.MainActivity
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class SearchFragment : Fragment(), TabRootFragment {

    @Inject
    lateinit var stateHolder: SearchStateHolder

    private var initialized = false

    companion object {
        fun newInstance(data: SearchNavigationData?) = SearchFragment().withArgs {
            putParcelable(AppExtras.ARGUMENT_SEARCH_DATA, data)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ShikimoriAppTheme {
                    val state by stateHolder.state.collectAsState()
                    SearchScreen(state = state, onEvent = { stateHolder.onEvent(it) })
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (!initialized) {
            initialized = true
            val data = arguments?.getParcelable<SearchNavigationData>(AppExtras.ARGUMENT_SEARCH_DATA)
            stateHolder.init(data)
        }
        viewLifecycleOwner.lifecycleScope.launch {
            stateHolder.events.receiveAsFlow().collect { navigateNavigationEvent(it) }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            (requireActivity() as MainActivity).mainStateHolder.rootActions
                    .filter { it == BottomScreens.SEARCH }
                    .collect { stateHolder.onEvent(SearchEvent.InputExpanded) }
        }
    }

    override fun onDestroyView() {
        stateHolder.destroy()
        super.onDestroyView()
    }

    override fun onTabRootAction() {
        stateHolder.onEvent(SearchEvent.InputExpanded)
    }
}