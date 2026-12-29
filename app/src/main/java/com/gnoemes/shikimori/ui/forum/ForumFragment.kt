package com.gnoemes.shikimori.ui.forum

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.topic.TopicInteractor
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.ui.forum.converter.ForumConverter
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class ForumFragment : Fragment() {

    @Inject
    lateinit var interactor: TopicInteractor

    @Inject
    lateinit var converter: ForumConverter

    @Inject
    lateinit var analytics: AnalyticInteractor

    private lateinit var viewModel: ForumViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel = ForumViewModel(interactor, converter, (parentFragment as RouterProvider).localRouter, analytics) { message ->
            message?.let { Toast.makeText(requireContext(), it, Toast.LENGTH_LONG).show() }
        }
    }

    companion object {
        fun newInstance() = ForumFragment()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ShikimoriAppTheme {
                    ForumScreen(viewModel)
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        viewModel.onDestroy()
    }
}