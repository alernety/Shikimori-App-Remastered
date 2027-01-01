package com.gnoemes.shikimori.ui.main

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.ui.forum.ForumScreen
import com.gnoemes.shikimori.ui.forum.ForumViewModel
import com.gnoemes.shikimori.ui.topic.list.TopicListScreen
import com.gnoemes.shikimori.ui.topic.list.TopicListViewModel
import com.gnoemes.shikimori.utils.date.DateTimeConverter
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainFeedScreen(
        newsViewModel: TopicListViewModel,
        myClubsViewModel: TopicListViewModel,
        forumViewModel: ForumViewModel,
        dateTimeConverter: DateTimeConverter,
        modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { 3 })

    Column(modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = pagerState.currentPage) {
            FeedTab(pagerState, 0, R.string.topic_news)
            FeedTab(pagerState, 1, R.string.topic_my_feed)
            FeedTab(pagerState, 2, R.string.topic_forum)
        }
        HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 2,
                modifier = Modifier.fillMaxSize()
        ) { page ->
            when (page) {
                0 -> TopicListScreen(newsViewModel, dateTimeConverter)
                1 -> TopicListScreen(myClubsViewModel, dateTimeConverter)
                else -> ForumScreen(forumViewModel)
            }
        }
    }
}

@Composable
private fun FeedTab(pagerState: PagerState, index: Int, titleRes: Int) {
    val scope = rememberCoroutineScope()
    Tab(
            selected = pagerState.currentPage == index,
            onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
            text = { Text(stringResource(titleRes)) }
    )
}