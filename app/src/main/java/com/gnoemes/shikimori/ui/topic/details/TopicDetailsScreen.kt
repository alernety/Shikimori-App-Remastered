package com.gnoemes.shikimori.ui.topic.details

import android.content.Context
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.gnoemes.shikimori.entity.common.domain.LinkedContent
import com.gnoemes.shikimori.entity.common.domain.Status
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.comment.presentation.CommentViewModel
import com.gnoemes.shikimori.entity.manga.domain.Manga
import com.gnoemes.shikimori.entity.manga.domain.MangaType
import com.gnoemes.shikimori.entity.topic.presentation.TopicUserViewModel
import com.gnoemes.shikimori.presentation.view.common.widget.shikimori.ShikimoriContentView
import com.gnoemes.shikimori.ui.components.ShikimoriImage
import com.gnoemes.shikimori.utils.date.DateTimeConverter
import com.gnoemes.shikimori.utils.unknownIfZero

@Composable
fun TopicDetailsScreen(
        viewModel: TopicDetailsViewModel,
        dateTimeConverter: DateTimeConverter,
        modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) { viewModel.loadData() }

    when {
        state.networkError -> TopicErrorContent(onRetry = viewModel::loadData)
        state.loading -> Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        else -> Column(
                modifier = modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
        ) {
            val topic = state.topic
            if (topic != null) {
                TopicHeader(topic.userData, viewModel::onContentClicked)
                Text(
                        text = topic.contentData.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
                )
                TopicBody(topic.contentData.content, viewModel::onContentClicked)
                HorizontalDivider()
                topic.linked?.let { LinkedSection(it, dateTimeConverter, viewModel::onContentClicked) }
                CommentsSection(state, viewModel)
            }
        }
    }
}

@Composable
private fun TopicHeader(userData: TopicUserViewModel, onContentClicked: (Type, Long) -> Unit) {
    Row(
            modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onContentClicked(Type.USER, userData.user.id) }
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
    ) {
        ShikimoriImage(
                url = userData.user.avatar,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                circle = true
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f, fill = false)) {
            Text(
                    text = userData.user.nickname,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
            )
            Text(
                    text = userData.createdDate,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
private fun LinkedSection(
        linked: LinkedContent,
        dateTimeConverter: DateTimeConverter,
        onContentClicked: (Type, Long) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
                modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onContentClicked(linked.linkedType, linked.linkedId) }
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
            ShikimoriImage(
                    url = linked.imageUrl,
                    contentDescription = stringResource(R.string.description_linked_image),
                    modifier = Modifier
                            .size(width = 105.dp, height = 140.dp)
                            .clip(RoundedCornerShape(4.dp))
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                        text = linked.linkedName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                )
                LinkedInfoLines(linked, dateTimeConverter)
            }
        }
        HorizontalDivider()
    }
}

@Composable
private fun LinkedInfoLines(linked: LinkedContent, dateTimeConverter: DateTimeConverter) {
    val context = LocalContext.current
    val anime = linked as? Anime
    val manga = linked as? Manga
    val typeText = when {
        anime != null -> String.format(
                context.getString(R.string.type_pattern_without_duration),
                anime.type.type.uppercase(),
                anime.episodes.unknownIfZero()
        )
        manga != null -> String.format(
                context.getString(R.string.type_pattern_manga),
                getLocalizedMangaType(context, manga.type),
                manga.volumes.unknownIfZero(),
                manga.chapters.unknownIfZero()
        )
        else -> return
    }
    val dateAired = when {
        anime != null -> anime.dateAired
        else -> manga?.dateAired
    }
    val status = when {
        anime != null -> anime.status
        else -> manga?.status
    }
    Column {
        Text(buildBoldLine(context.getString(R.string.details_type), typeText))
        Text(buildBoldLine(context.getString(R.string.details_season), dateTimeConverter.convertAnimeSeasonToString(dateAired)))
        if (status != null) {
            Text(buildBoldLine(context.getString(R.string.details_status), statusText(context, status)))
        }
    }
}

private fun getLocalizedMangaType(context: Context, type: MangaType): String = when (type) {
    MangaType.MANGA -> context.getString(R.string.type_manga_translatable)
    MangaType.DOUJIN -> context.getString(R.string.type_doujin_translatable)
    MangaType.MANHUA -> context.getString(R.string.type_manhua_translatable)
    MangaType.MANHWA -> context.getString(R.string.type_manhwa_translatable)
    MangaType.NOVEL, MangaType.LIGHT_NOVEL -> context.getString(R.string.type_novel_translatable)
    MangaType.ONE_SHOT -> context.getString(R.string.type_one_shot_translatable)
    MangaType.UNKNOWN -> ""
}

private fun statusText(context: Context, status: Status): String = when (status) {
    Status.ANONS -> context.getString(R.string.status_anons)
    Status.ONGOING -> context.getString(R.string.status_ongoing)
    Status.RELEASED -> context.getString(R.string.status_released)
    else -> context.getString(R.string.error_no_data)
}

@Composable
private fun CommentsSection(state: TopicDetailsUiState, viewModel: TopicDetailsViewModel) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth()) {
        Row(
                modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                    text = context.getString(R.string.common_comments) + " (${state.topic?.commentsCount}):",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
            )
            TextButton(onClick = viewModel::onOrderClicked) {
                Text(
                        text = stringResource(
                                if (state.desc == 1) R.string.comment_order_new else R.string.comment_order_old
                        )
                )
            }
        }
        when {
            state.commentsLoading -> Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            state.commentsEmpty -> Text(
                    text = stringResource(R.string.comment_empty),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
            )
            else -> {
                state.comments.forEachIndexed { index, comment ->
                    if (index != 0) HorizontalDivider()
                    CommentItem(comment, viewModel::onContentClicked)
                }
            }
        }
        if (state.showCommentsMore && state.commentsText != null) {
            TextButton(onClick = viewModel::onMoreClicked) {
                Text(state.commentsText)
            }
        }
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun CommentItem(comment: CommentViewModel, onContentClicked: (Type, Long) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        TopicHeader(comment.userData, onContentClicked)
        TopicBody(
                content = comment.content,
                onContentClicked = onContentClicked,
                modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun TopicBody(
        content: String?,
        onContentClicked: (Type, Long) -> Unit,
        modifier: Modifier = Modifier.fillMaxWidth()
) {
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
            modifier = modifier
    )
}

private fun buildBoldLine(label: String, value: String): AnnotatedString = buildAnnotatedString {
    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
    append(label)
    pop()
    append(" ")
    append(value)
}

@Composable
private fun TopicErrorContent(onRetry: () -> Unit) {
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
                text = stringResource(R.string.common_error_message_without_pull),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        )
        Button(onClick = onRetry) {
            Text(stringResource(R.string.common_repeat))
        }
    }
}