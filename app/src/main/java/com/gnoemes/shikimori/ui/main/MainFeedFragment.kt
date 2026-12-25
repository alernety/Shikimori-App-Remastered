package com.gnoemes.shikimori.ui.main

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
import com.gnoemes.shikimori.entity.forum.domain.ForumType
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.ui.forum.ForumViewModel
import com.gnoemes.shikimori.ui.forum.converter.ForumConverter
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.ui.topic.converter.TopicViewModelConverter
import com.gnoemes.shikimori.ui.topic.list.TopicListViewModel
import com.gnoemes.shikimori.ui.topic.provider.TopicResourceProvider
import com.gnoemes.shikimori.utils.date.DateTimeConverter
import com.gnoemes.shikimori.utils.gone
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainFeedFragment : Fragment() {

    @Inject
    lateinit var interactor: TopicInteractor

    @Inject
    lateinit var topicConverter: TopicViewModelConverter

    @Inject
    lateinit var forumConverter: ForumConverter

    @Inject
    lateinit var resourceProvider: TopicResourceProvider

    @Inject
    lateinit var dateTimeConverter: DateTimeConverter

    @Inject
    lateinit var analytics: AnalyticInteractor

    private lateinit var newsViewModel: TopicListViewModel
    private lateinit var myClubsViewModel: TopicListViewModel
    private lateinit var forumViewModel: ForumViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val router = (parentFragment as RouterProvider).localRouter
        val showMessage: (String?) -> Unit = { message ->
            message?.let { Toast.makeText(requireContext(), it, Toast.LENGTH_LONG).show() }
        }
        newsViewModel = TopicListViewModel(interactor, topicConverter, resourceProvider, ForumType.NEWS, router, analytics, showMessage)
        myClubsViewModel = TopicListViewModel(interactor, topicConverter, resourceProvider, ForumType.MY_CLUBS, router, analytics, showMessage)
        forumViewModel = ForumViewModel(interactor, forumConverter, router, analytics, showMessage)
    }

    companion object {
        fun newInstance() = MainFeedFragment()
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
                            MainFeedScreen(newsViewModel, myClubsViewModel, forumViewModel, dateTimeConverter)
                        }
                    }
                }
        )
        return root
    }

    override fun onDestroy() {
        super.onDestroy()
        newsViewModel.onDestroy()
        myClubsViewModel.onDestroy()
        forumViewModel.onDestroy()
    }
}