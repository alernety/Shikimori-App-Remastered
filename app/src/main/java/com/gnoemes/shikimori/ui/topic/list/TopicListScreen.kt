package com.gnoemes.shikimori.ui.topic.list

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.anime.domain.Anime
import com.gnoemes.shikimori.entity.common.domain.Status
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.forum.domain.ForumType
import com.gnoemes.shikimori.entity.topic.domain.TopicType
import com.gnoemes.shikimori.entity.topic.presentation.TopicUserViewModel
import com.gnoemes.shikimori.entity.topic.presentation.TopicViewModel
import com.gnoemes.shikimori.presentation.view.common.widget.shikimori.ShikimoriContentView
import com.gnoemes.shikimori.ui.common.ShikimoriImage
import com.gnoemes.shikimori.utils.date.DateTimeConverter
import com.gnoemes.shikimori.utils.unknownIfZero

private val ClubTopicTypes = setOf(TopicType.CLUB, TopicType.CLUB_PAGE, TopicType.CLUB_USER)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicListScreen(
        viewModel: TopicListViewModel,
        dateTimeConverter: DateTimeConverter,
        modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    val listState = rememberLazyListState()
    val topics = state.topics

    LaunchedEffect(Unit) { viewModel.loadData() }

    LaunchedEffect(listState, topics.size, state.allData, state.loading, state.refreshing) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
                .collect { index ->
                    if (topics.isNotEmpty() && index >= topics.size - 1
                            && !state.allData && !state.loading && !state.refreshing) {
                        viewModel.loadNextPage()
                    }
                }
    }

    PullToRefreshBox(
            isRefreshing = state.loading || state.refreshing,
            onRefresh = viewModel::loadData,
            modifier = modifier.fillMaxSize()
    ) {
        when {
            state.networkError -> TopicErrorContent()
            topics.isEmpty() -> TopicEmptyContent(viewModel.type == ForumType.MY_CLUBS)
            else -> LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                itemsIndexed(topics, key = { _, topic -> topic.id }) { index, topic ->
                    TopicItem(
                            topic = topic,
                            dateTimeConverter = dateTimeConverter,
                            onTopicClicked = { viewModel.onContentClicked(Type.TOPIC, topic.id) },
                            onContentClicked = viewModel::onContentClicked
                    )
                    if (index != topics.lastIndex) HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun TopicItem(
        topic: TopicViewModel,
        dateTimeConverter: DateTimeConverter,
        onTopicClicked: () -> Unit,
        onContentClicked: (Type, Long) -> Unit
) {
    Column(
            modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onTopicClicked)
                    .background(MaterialTheme.colorScheme.surface)
    ) {
        TopicUserRow(topic.userData, onContentClicked)
        when {
            topic.type == TopicType.NEWS_LINK_ONLY -> NewsLinkedRow(topic, dateTimeConverter, onContentClicked)
            topic.type in ClubTopicTypes -> LinkedRow(topic, onContentClicked, circle = true)
            else -> LinkedRow(topic, onContentClicked, circle = false)
        }
        CommentsRow(topic.commentsCount)
    }
}

@Composable
private fun TopicUserRow(userData: TopicUserViewModel, onContentClicked: (Type, Long) -> Unit) {
    Row(
            modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onContentClicked(Type.USER, userData.user.id) }
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
    ) {
        ShikimoriImage(
                url = userData.user.avatar,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                shape = CircleShape
        )
        Spacer(Modifier.width(8.dp))
        Text(
                text = userData.user.nickname,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
        )
        Spacer(Modifier.width(8.dp))
        Text(
                text = userData.createdDate,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!userData.tag.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                    text = userData.tag,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                            .background(Color(userData.tagColor!!.toLong()), RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun LinkedRow(topic: TopicViewModel, onContentClicked: (Type, Long) -> Unit, circle: Boolean) {
    Row(
            modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp)
    ) {
        topic.linked?.let { linked ->
            ShikimoriImage(
                    url = linked.imageUrl,
                    contentDescription = stringResource(R.string.description_linked_image),
                    modifier = Modifier
                            .size(width = if (circle) 100.dp else 70.dp, height = if (circle) 100.dp else 100.dp)
                            .clip(if (circle) CircleShape else RoundedCornerShape(4.dp))
                            .clickable { onContentClicked(linked.linkedType, linked.linkedId) },
                    shape = if (circle) CircleShape else RoundedCornerShape(4.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                    text = topic.contentData.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
            )
            TopicBody(topic.contentData.content, onContentClicked)
        }
    }
}

@Composable
private fun NewsLinkedRow(
        topic: TopicViewModel,
        dateTimeConverter: DateTimeConverter,
        onContentClicked: (Type, Long) -> Unit
) {
    val linked = topic.linked as? Anime
    Row(
            modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp)
    ) {
        if (linked != null) {
            ShikimoriImage(
                    url = linked.imageUrl,
                    contentDescription = stringResource(R.string.description_anime_cover),
                    modifier = Modifier
                            .size(width = 105.dp, height = 140.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onContentClicked(linked.linkedType, linked.linkedId) },
                    shape = RoundedCornerShape(4.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                    text = linked?.nameRu.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
            )
            if (linked != null) AnimeInfoLines(linked, dateTimeConverter)
        }
    }
}

@Composable
private fun AnimeInfoLines(anime: Anime, dateTimeConverter: DateTimeConverter) {
    val context = LocalContext.current
    Column {
        Text(
                buildBoldLine(
                        context.getString(R.string.details_type),
                        String.format(
                                context.getString(R.string.type_pattern_without_duration),
                                anime.type.type.uppercase(),
                                anime.episodes.unknownIfZero()
                        )
                )
        )
        Text(buildBoldLine(context.getString(R.string.details_season), dateTimeConverter.convertAnimeSeasonToString(anime.dateAired)))
        Text(
                buildBoldLine(
                        context.getString(R.string.details_status),
                        when (anime.status) {
                            Status.ANONS -> context.getString(R.string.status_anons)
                            Status.ONGOING -> context.getString(R.string.status_ongoing)
                            Status.RELEASED -> context.getString(R.string.status_released)
                            else -> context.getString(R.string.error_no_data)
                        }
                )
        )
    }
}

private fun buildBoldLine(label: String, value: String): AnnotatedString = buildAnnotatedString {
    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
    append(label)
    pop()
    append(" ")
    append(value)
}

@Composable
private fun TopicBody(content: String?, onContentClicked: (Type, Long) -> Unit) {
    if (content.isNullOrBlank()) return
    AndroidView(
            factory = { context ->
                ShikimoriContentView(context).apply {
                    expandable = false
                    linkCallback = onContentClicked
                }
            },
            update = { view ->
                view.linkCallback = onContentClicked
                view.setContent(content)
            },
            modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun CommentsRow(commentsCount: Long) {
    Row(
            modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 16.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
                painter = painterResource(id = R.drawable.ic_message),
                contentDescription = stringResource(R.string.description_comments_icon),
                modifier = Modifier.size(18.dp),
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary)
        )
        Spacer(Modifier.width(4.dp))
        Text(
                text = commentsCount.toString(),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun TopicEmptyContent(isMyClubs: Boolean) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
                text = stringResource(if (isMyClubs) R.string.forum_my_clubs_empty else R.string.search_nothing),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun TopicErrorContent() {
    Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
    ) {
        Image(
                painter = painterResource(id = R.drawable.ic_cry_face),
                contentDescription = stringResource(R.string.description_network_error)
        )
        Text(
                text = stringResource(R.string.common_error_message),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        )
    }
}