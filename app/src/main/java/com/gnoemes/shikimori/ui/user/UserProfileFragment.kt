package com.gnoemes.shikimori.ui.user

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.common.domain.KeyScreen
import com.gnoemes.shikimori.entity.main.BottomScreens
import com.gnoemes.shikimori.entity.rates.presentation.RateNavigationData
import com.gnoemes.shikimori.presentation.view.base.fragment.BaseFragmentView
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.ui.main.MainActivity
import com.gnoemes.shikimori.ui.main.MainEvent
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class UserProfileFragment : Fragment(), BaseFragmentView {

    private val viewModel: UserProfileViewModel by viewModels()

    companion object {
        fun newInstance() = UserProfileFragment()

        fun newInstance(id: Long) = UserProfileFragment().withArgs {
            putLong(AppExtras.ARGUMENT_USER_ID, id)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val composeView = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ShikimoriAppTheme {
                    UserProfileScreen(viewModel = viewModel, onBack = { localRouter().exit() })
                }
            }
        }
        return composeView
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.events.collect(::navigateToScreen)
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.messages.collect {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.openUrls.collect { url ->
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onViewReattached()
    }

    override fun onBackPressed() {
        localRouter().exit()
    }

    private fun localRouter() = (parentFragment as RouterProvider).localRouter

    private fun navigateToScreen(screen: KeyScreen) {
        val rateData = screen.transitionData as? RateNavigationData
        if (screen.screenKey == BottomScreens.RATES && rateData != null) {
            (requireActivity() as MainActivity).mainStateHolder.onEvent(
                    MainEvent.SelectTab(BottomScreens.RATES, rateData = rateData)
            )
        } else {
            localRouter().navigateTo(screen)
        }
    }

    override fun hideSoftInput() = Unit

    override fun setTitle(title: String) = Unit

    override fun setTitle(stringRes: Int) = Unit
}