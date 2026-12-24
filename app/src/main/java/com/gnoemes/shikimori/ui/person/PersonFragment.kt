package com.gnoemes.shikimori.ui.person

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.databinding.LayoutToolbarBinding
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.addBackButton
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint
import ru.terrakok.cicerone.Router

@AndroidEntryPoint
class PersonFragment : Fragment() {

    private val viewModel: PersonViewModel by viewModels()

    private val router: Router?
        get() = (parentFragment as? RouterProvider)?.localRouter

    companion object {
        fun newInstance(id: Long) = PersonFragment().withArgs { putLong(AppExtras.ARGUMENT_PERSON_ID, id) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
            inflater.inflate(R.layout.fragment_person, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        LayoutToolbarBinding.bind(view.findViewById(R.id.included_layout_toolbar)).toolbar.apply {
            addBackButton { router?.exit() }
            setTitle(R.string.common_person)
            inflateMenu(R.menu.menu_browser)
            setOnMenuItemClickListener {
                when (it.itemId) {
                    R.id.item_open_in_browser -> viewModel.onOpenInBrowser()?.let { screen -> router?.navigateTo(screen) }
                }
                false
            }
        }

        arguments?.getLong(AppExtras.ARGUMENT_PERSON_ID)?.let { viewModel.start(it) }

        view.findViewById<ComposeView>(R.id.composeView).setContent {
            ShikimoriAppTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                PersonScreen(
                        state = state,
                        onContentClicked = { item -> viewModel.onContentClicked(item)?.also { router?.navigateTo(it) } },
                        onLinkClicked = { type, id -> viewModel.onContentClicked(type, id)?.also { router?.navigateTo(it) } }
                )
            }
        }
    }
}