package com.gnoemes.shikimori.ui.forum

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.topic.TopicInteractor
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.ui.forum.converter.ForumConverter
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.gone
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
        val root = inflater.inflate(R.layout.fragment_base, container, false)
        root.findViewById<View>(R.id.toolbar).gone()
        root.findViewById<FrameLayout>(R.id.fragment_content).addView(
                ComposeView(requireContext()).apply {
                    layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                    )
                    setContent {
                        ShikimoriAppTheme {
                            ForumScreen(viewModel)
                        }
                    }
                }
        )
        return root
    }

    override fun onDestroy() {
        super.onDestroy()
        viewModel.onDestroy()
    }
}