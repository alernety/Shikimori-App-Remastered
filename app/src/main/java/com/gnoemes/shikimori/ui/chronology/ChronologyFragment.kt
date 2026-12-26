package com.gnoemes.shikimori.ui.chronology

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.databinding.LayoutToolbarBinding
import com.gnoemes.shikimori.entity.chronology.ChronologyNavigationData
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.presentation.view.base.fragment.BaseFragmentView
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.presentation.view.rates.status.RateStatusDialog
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.addBackButton
import com.gnoemes.shikimori.utils.onMenuClick
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ChronologyFragment : Fragment(), BaseFragmentView, RateStatusDialog.RateStatusCallback {

    @Inject
    lateinit var stateHolder: ChronologyStateHolder

    private var initialized = false

    private var _toolbarBinding: LayoutToolbarBinding? = null
    private val toolbarBinding: LayoutToolbarBinding? get() = _toolbarBinding

    companion object {
        private const val DATA_KEY = "DATA_KEY"

        fun newInstance(data: ChronologyNavigationData) = ChronologyFragment().withArgs {
            putParcelable(DATA_KEY, data)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val root = inflater.inflate(R.layout.fragment_base, container, false)
        val composeView = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ShikimoriAppTheme {
                    val state by stateHolder.state.collectAsState()
                    ChronologyScreen(state = state, onEvent = { stateHolder.onEvent(it) })
                }
            }
        }
        root.findViewById<FrameLayout>(R.id.fragment_content).addView(
            composeView,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT),
        )
        return root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _toolbarBinding = LayoutToolbarBinding.bind(view.findViewById(R.id.included_layout_toolbar))

        toolbarBinding?.toolbar?.apply {
            addBackButton { onBackPressed() }
            setTitle(R.string.common_chronology)
            inflateMenu(R.menu.menu_chronology)
            onMenuClick {
                when (it?.itemId) {
                    R.id.item_web -> stateHolder.onEvent(ChronologyEvent.WebClicked)
                    R.id.item_share -> stateHolder.onEvent(ChronologyEvent.ShareClicked)
                }
                true
            }
        }

        if (!initialized) {
            initialized = true
            val data = arguments?.getParcelable<ChronologyNavigationData>(DATA_KEY)!!
            stateHolder.init(localRouter(), data)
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
        _toolbarBinding = null
        super.onDestroyView()
    }

    override fun onStatusChanged(id: Long, newStatus: RateStatus) {
        stateHolder.onEvent(ChronologyEvent.StatusChanged(id, newStatus))
    }

    override fun onBackPressed() {
        localRouter().exit()
    }

    private fun localRouter() = (parentFragment as RouterProvider).localRouter

    override fun hideSoftInput() = Unit

    override fun setTitle(title: String) {
        toolbarBinding?.toolbar?.title = title
    }

    override fun setTitle(stringRes: Int) {
        toolbarBinding?.toolbar?.setTitle(stringRes)
    }
}