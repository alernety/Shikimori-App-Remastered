package com.gnoemes.shikimori.ui.rates

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.rates.domain.UserRate
import com.gnoemes.shikimori.entity.rates.presentation.RateNavigationData
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.presentation.view.base.fragment.TabRootFragment
import com.gnoemes.shikimori.presentation.view.common.fragment.EditRateFragment
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class RateFragment : Fragment(), EditRateFragment.RateDialogCallback, TabRootFragment {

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
                    RatesScreen(state = state, onEvent = { stateHolder.onEvent(it) })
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
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                stateHolder.state.collect { state ->
                    state.editRateRequest?.let { request ->
                        EditRateFragment.newInstance(title = request.title, isAnime = request.isAnime, rate = request.rate)
                                .show(childFragmentManager, "EditRateTag")
                        stateHolder.onEvent(RatesEvent.EditDialogClosed)
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        stateHolder.destroy()
        super.onDestroyView()
    }

    override fun onTabRootAction() {
        stateHolder.onEvent(RatesEvent.OpenRandom)
    }

    override fun onUpdateRate(rate: UserRate) {
        stateHolder.onUpdateRate(rate)
    }

    override fun onDeleteRate(id: Long) {
        stateHolder.onDeleteRate(id)
    }
}