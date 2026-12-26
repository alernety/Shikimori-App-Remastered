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
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.main.BottomScreens
import com.gnoemes.shikimori.entity.rates.presentation.RateNavigationData
import com.gnoemes.shikimori.entity.search.presentation.SearchNavigationData
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.presentation.view.base.fragment.TabRootFragment
import com.gnoemes.shikimori.ui.main.MainActivity
import com.gnoemes.shikimori.ui.main.MainEvent
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint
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
                    RatesScreen(
                        state = state,
                        onEvent = { stateHolder.onEvent(it) },
                        onSearchClicked = {
                            (requireActivity() as MainActivity).mainStateHolder
                                .onEvent(MainEvent.SelectTab(BottomScreens.SEARCH))
                        },
                        onEmptySearchClicked = {
                            val type = if (stateHolder.state.value.type == Type.ANIME) Type.ANIME else Type.MANGA
                            (requireActivity() as MainActivity).mainStateHolder.onEvent(
                                MainEvent.SelectTab(BottomScreens.SEARCH, SearchNavigationData(null, type))
                            )
                        },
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
            stateHolder.init((parentFragment as RouterProvider).localRouter, data)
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