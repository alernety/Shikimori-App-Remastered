package com.gnoemes.shikimori.ui.friends

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.presentation.view.base.fragment.BaseFragmentView
import com.gnoemes.shikimori.ui.common.ListUiState
import com.gnoemes.shikimori.ui.common.navigateNavigationEvent
import com.gnoemes.shikimori.ui.components.ShikimoriTopBar
import com.gnoemes.shikimori.ui.main.MainActivity
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.receiveAsFlow

@AndroidEntryPoint
class FriendsFragment : Fragment(), BaseFragmentView {

    private val viewModel: FriendsViewModel by viewModels()

    companion object {
        fun newInstance(id: Long) = FriendsFragment().withArgs { putLong(AppExtras.ARGUMENT_USER_ID, id) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ShikimoriAppTheme {
                    val state by viewModel.state.collectAsStateWithLifecycle()
                    Column(Modifier.fillMaxSize()) {
                        ShikimoriTopBar(
                            title = stringResource(R.string.common_friends),
                            onBack = { onBackPressed() },
                            action = {
                                val count = (state as? ListUiState.Content)?.items?.size
                                if (count != null) {
                                    Text(
                                        text = pluralStringResource(R.plurals.friends_count, count, count),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                }
                            },
                        )
                        Box(Modifier.fillMaxWidth().weight(1f)) {
                            FriendsScreen(viewModel = viewModel, onFriendClick = viewModel::onUserClicked)
                        }
                    }
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.navigationEvents.receiveAsFlow().collect { navigateNavigationEvent(it) }
        }
    }

    override fun onBackPressed() {
        (requireActivity() as MainActivity).navController?.popBackStack()
    }

    override fun hideSoftInput() = Unit

    override fun setTitle(title: String) = Unit

    override fun setTitle(stringRes: Int) = Unit
}