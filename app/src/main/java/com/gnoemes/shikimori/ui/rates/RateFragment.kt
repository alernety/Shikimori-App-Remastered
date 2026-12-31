package com.gnoemes.shikimori.ui.rates

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.main.BottomScreens
import com.gnoemes.shikimori.entity.rates.presentation.RateNavigationData
import com.gnoemes.shikimori.entity.search.presentation.SearchNavigationData
import com.gnoemes.shikimori.presentation.view.base.fragment.TabRootFragment
import com.gnoemes.shikimori.ui.common.navigateNavigationEvent
import com.gnoemes.shikimori.ui.main.MainActivity
import com.gnoemes.shikimori.ui.main.MainEvent
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class RateFragment : Fragment(), TabRootFragment {

    @Inject
    lateinit var stateHolder: RatesStateHolder

    private var initialized = false

    companion object {
        fun newInstance(data: RateNavigationData?) = RateFragment().withArgs {
            putParcelable(AppExtras.ARGUMENT_RATE_DATA, data)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ShikimoriAppTheme {
                    val state by stateHolder.state.collectAsState()
                    val openSearchInCurrentListsMode = {
                        (requireActivity() as MainActivity).mainStateHolder.onEvent(
                            MainEvent.SelectTab(
                                BottomScreens.SEARCH,
                                SearchNavigationData(null, stateHolder.state.value.type)
                            )
                        )
                    }
                    RatesScreen(
                        state = state,
                        onEvent = { stateHolder.onEvent(it) },
                        onSearchClicked = openSearchInCurrentListsMode,
                        onEmptySearchClicked = openSearchInCurrentListsMode,
                        onUpdateRate = stateHolder::onUpdateRate,
                        onDeleteRate = stateHolder::onDeleteRate
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (!initialized) {
            initialized = true
            val data = arguments?.getParcelable<RateNavigationData>(AppExtras.ARGUMENT_RATE_DATA)
            stateHolder.init(data)
        }
        viewLifecycleOwner.lifecycleScope.launch {
            stateHolder.events.receiveAsFlow().collect { navigateNavigationEvent(it) }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            (requireActivity() as MainActivity).mainStateHolder.rootActions
                    .filter { it == BottomScreens.RATES }
                    .collect { stateHolder.onEvent(RatesEvent.OpenRandom) }
        }
    }

    override fun onDestroyView() {
        stateHolder.destroy()
        super.onDestroyView()
    }

    override fun onTabRootAction() {
        stateHolder.onEvent(RatesEvent.OpenRandom)
    }
}