package com.gnoemes.shikimori.ui.main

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
import com.gnoemes.shikimori.entity.forum.domain.ForumType
import com.gnoemes.shikimori.presentation.view.base.fragment.RouterProvider
import com.gnoemes.shikimori.ui.forum.ForumViewModel
import com.gnoemes.shikimori.ui.forum.converter.ForumConverter
import com.gnoemes.shikimori.ui.theme.ShikimoriAppTheme
import com.gnoemes.shikimori.ui.topic.converter.TopicViewModelConverter
import com.gnoemes.shikimori.ui.topic.list.TopicListViewModel
import com.gnoemes.shikimori.ui.topic.provider.TopicResourceProvider
import com.gnoemes.shikimori.utils.date.DateTimeConverter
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
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ShikimoriAppTheme {
                    MainFeedScreen(newsViewModel, myClubsViewModel, forumViewModel, dateTimeConverter)
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        newsViewModel.onDestroy()
        myClubsViewModel.onDestroy()
        forumViewModel.onDestroy()
    }
}