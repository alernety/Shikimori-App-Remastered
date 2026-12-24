package com.gnoemes.shikimori.ui.userhistory

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.databinding.LayoutToolbarBinding
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.user.presentation.UserHistoryNavigationData
import com.gnoemes.shikimori.presentation.view.base.fragment.BaseFragmentView
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.addBackButton
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class UserHistoryFragment : Fragment(), BaseFragmentView {

    private val viewModel: UserHistoryViewModel by viewModels()

    private var _toolbarBinding: LayoutToolbarBinding? = null
    private val toolbarBinding: LayoutToolbarBinding? get() = _toolbarBinding

    companion object {
        private const val USER_NAME = "USER_NAME"

        fun newInstance(data: UserHistoryNavigationData) = UserHistoryFragment().withArgs {
            putLong(AppExtras.ARGUMENT_USER_ID, data.id)
            putString(USER_NAME, data.name)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val root = inflater.inflate(R.layout.fragment_base, container, false)
        val composeView = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ShikimoriAppTheme {
                    UserHistoryScreen(viewModel = viewModel) { item ->
                        item.target?.let { target ->
                            viewModel.onContentClicked(target.linkedType, target.linkedId)
                        }
                    }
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

        val title = arguments?.getString(USER_NAME)?.takeIf { it.isNotBlank() }
            ?.let { String.format(getString(R.string.profile_history_format), it) }
            ?: getString(R.string.common_user_history)

        toolbarBinding?.toolbar?.apply {
            addBackButton { onBackPressed() }
            setTitle(title)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.events.collect { event -> localRouter().navigateTo(event) }
        }
    }

    override fun onDestroyView() {
        _toolbarBinding = null
        super.onDestroyView()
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