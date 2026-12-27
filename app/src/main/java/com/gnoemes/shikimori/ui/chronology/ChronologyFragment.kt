package com.gnoemes.shikimori.ui.chronology

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.gnoemes.shikimori.entity.chronology.ChronologyNavigationData
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.presentation.view.rates.status.RateStatusDialog
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ChronologyFragment : Fragment(), RateStatusDialog.RateStatusCallback {

    @Inject
    lateinit var stateHolder: ChronologyStateHolder

    private var initialized = false

    private val router
        get() = (parentFragment as? RouterProvider)?.localRouter

    companion object {
        private const val DATA_KEY = "DATA_KEY"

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
                                onBack = { router?.exit() }
                        )
                    }
                }
            }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (!initialized) {
            initialized = true
            val data = arguments?.getParcelable<ChronologyNavigationData>(DATA_KEY)!!
            stateHolder.init(router!!, data)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                stateHolder.state.collect { state ->
                    state.statusDialogRequest?.let { request ->
                        RateStatusDialog.newInstance(request.id, request.title, request.currentStatus, request.isAnime)
                                .show(childFragmentManager, "StatusDialog")
                        stateHolder.onEvent(ChronologyEvent.StatusDialogClosed)
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        stateHolder.destroy()
        super.onDestroyView()
    }

    override fun onStatusChanged(id: Long, newStatus: RateStatus) {
        stateHolder.onEvent(ChronologyEvent.StatusChanged(id, newStatus))
    }
}