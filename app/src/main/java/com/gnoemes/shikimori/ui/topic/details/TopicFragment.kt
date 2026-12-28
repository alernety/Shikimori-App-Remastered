package com.gnoemes.shikimori.ui.topic.details

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.appcompat.widget.Toolbar
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.domain.app.AnalyticInteractor
import com.gnoemes.shikimori.domain.comment.CommentInteractor
import com.gnoemes.shikimori.domain.topic.TopicInteractor
import com.gnoemes.shikimori.entity.app.domain.AppExtras
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.ui.topic.converter.TopicViewModelConverter
import com.gnoemes.shikimori.ui.topic.details.converter.CommentViewModelConverter
import com.gnoemes.shikimori.ui.topic.provider.TopicResourceProvider
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.utils.addBackButton
import com.gnoemes.shikimori.utils.date.DateTimeConverter
import com.gnoemes.shikimori.utils.withArgs
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.terrakok.cicerone.Router
import javax.inject.Inject

@AndroidEntryPoint
class TopicFragment : Fragment() {

    @Inject
    lateinit var interactor: TopicInteractor

    @Inject
    lateinit var commentInteractor: CommentInteractor

    @Inject
    lateinit var converter: TopicViewModelConverter

    @Inject
    lateinit var resourceProvider: TopicResourceProvider

    @Inject
    lateinit var commentConverter: CommentViewModelConverter

    @Inject
    lateinit var dateTimeConverter: DateTimeConverter

    @Inject
    lateinit var analytics: AnalyticInteractor

    private lateinit var viewModel: TopicDetailsViewModel

    private val router: Router
        get() = (parentFragment as RouterProvider).localRouter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = arguments?.getLong(AppExtras.ARGUMENT_TOPIC_ID) ?: Constants.NO_ID
        viewModel = TopicDetailsViewModel(interactor, commentInteractor, converter, resourceProvider, commentConverter, id, router, analytics) { message ->
            message?.let { Toast.makeText(requireContext(), it, Toast.LENGTH_LONG).show() }
        }
    }

    companion object {
        fun newInstance(id: Long) = TopicFragment().withArgs { putLong(AppExtras.ARGUMENT_TOPIC_ID, id) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val root = inflater.inflate(R.layout.fragment_base, container, false)
        val toolbar = root.findViewById<Toolbar>(R.id.toolbar)
        toolbar.addBackButton { router.exit() }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state
                        .map { it.topic?.contentData?.title }
                        .collect { toolbar.title = it }
            }
        }
        root.findViewById<FrameLayout>(R.id.fragment_content).addView(
                ComposeView(requireContext()).apply {
                    layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                    )
                    setContent {
                        ShikimoriAppTheme {
                            TopicDetailsScreen(viewModel, dateTimeConverter)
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