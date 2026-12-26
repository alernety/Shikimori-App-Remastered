package com.gnoemes.shikimori.ui.series

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.series.domain.TranslationMenu
import com.gnoemes.shikimori.entity.series.domain.TranslationType
import com.gnoemes.shikimori.entity.series.presentation.TranslationVideo
import com.gnoemes.shikimori.entity.series.presentation.TranslationViewModel
import com.gnoemes.shikimori.ui.components.ShikimoriImage

@Composable
fun <T : Any> collectScreenState(flow: kotlinx.coroutines.flow.StateFlow<T>): T {
    val value = remember { mutableStateOf(flow.value) }
    LaunchedEffect(flow) { flow.collect { value.value = it } }
    return value.value
}

@Composable
fun SeriesScreen(
        viewModel: SeriesViewModel,
        onBack: () -> Unit,
        onCopyLink: (TranslationVideo) -> Unit
) {
    val state = collectScreenState(viewModel.state)
    val listState = rememberLazyListState()

    LaunchedEffect(state.scrollToTop) { listState.scrollToItem(0) }

    Box(Modifier.fillMaxSize()) {
        state.background?.let { background ->
            ShikimoriImage(
                    background.original,
                    modifier = Modifier.fillMaxWidth().height(420.dp).align(Alignment.TopCenter),
                    blurred = true
            )
        }
        Scaffold(
                containerColor = Color.Transparent,
                topBar = { SeriesTopBar(state, viewModel) },
                floatingActionButton = {
                    if (state.fabVisible) {
                        FloatingActionButton(onClick = viewModel::onDiscussionClicked) {
                            Icon(
                                    painterResource(R.drawable.ic_comment),
                                    contentDescription = stringResource(R.string.common_discussion)
                            )
                        }
                    }
                },
                content = { padding ->
                    Surface(
                            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())
                    ) {
                        when {
                            state.loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                                CircularProgressIndicator(Modifier.semantics { contentDescription = "Loading" })
                            }
                            state.networkError -> SeriesNetworkError(Modifier.fillMaxSize(), viewModel::onRefresh)
                            state.emptyAuthors != null -> SeriesEmptyState(
                                    Modifier.fillMaxSize(),
                                    if (state.emptyAuthors == SeriesEmptyAuthors.AUTHORS) R.string.series_empty_authors_title else R.string.series_empty_episode_title,
                                    if (state.emptyAuthors == SeriesEmptyAuthors.AUTHORS) R.string.series_empty_authors_description else R.string.series_empty_episode_description
                            )
                            state.searchEmpty -> SeriesEmptyState(
                                    Modifier.fillMaxSize(),
                                    R.string.translation_search_empty_title,
                                    R.string.translation_search_empty_desc
                            )
                            else -> LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                                items(state.items) { item ->
                                    TranslationRow(item, onMenuClicked = viewModel::onMenuClicked, onHostingClicked = viewModel::onHostingClicked, onCopyLink = onCopyLink)
                                }
                            }
                        }
                    }
                }
        )
    }
}

@Composable
private fun SeriesTopBar(state: SeriesUiState, viewModel: SeriesViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    var typesExpanded by rememberSaveable { mutableStateOf(false) }
    Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = viewModel::onBack) { Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = null) }
        if (state.searchVisible) {
            TextField(
                    value = query,
                    onValueChange = {
                        query = it
                        viewModel.onQueryChanged(it)
                    },
                    placeholder = { Text(stringResource(R.string.translation_author_hint)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                query = ""
                viewModel.onSearchClose()
            }) { Icon(painterResource(R.drawable.ic_close), contentDescription = null) }
        } else {
            Text(
                    text = state.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    modifier = Modifier.weight(1f).padding(start = 8.dp)
            )
            if (typesExpanded) {
                TranslationType.values().forEach { type ->
                    val iconRes = when (type) {
                        TranslationType.VOICE_RU -> R.drawable.ic_voice
                        TranslationType.SUB_RU -> R.drawable.ic_subs
                        TranslationType.RAW -> R.drawable.ic_original
                        else -> null
                    }
                    if (iconRes != null) {
                        IconButton(onClick = {
                            viewModel.onTypeChanged(type)
                            typesExpanded = false
                        }) {
                            Icon(painterResource(iconRes), contentDescription = type.localizedType)
                        }
                    }
                }
            } else {
                val iconRes = when (state.translationType) {
                    TranslationType.VOICE_RU -> R.drawable.ic_voice
                    TranslationType.SUB_RU -> R.drawable.ic_subs
                    TranslationType.RAW -> R.drawable.ic_original
                    else -> null
                }
                if (iconRes != null) {
                    IconButton(onClick = { typesExpanded = true }) {
                        Icon(painterResource(iconRes), contentDescription = state.translationType?.localizedType)
                    }
                }
            }
            if (state.episodeChipVisible && !state.episodeLoading) {
                Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                                .clip(MaterialTheme.shapes.small)
                                .clickable { viewModel.showEpisodes() }
                ) {
                    Text(
                            text = "# ${state.episode}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            if (state.nextEpisodeVisible && !state.episodeLoading) {
                IconButton(onClick = viewModel::onNextEpisode) {
                    Icon(
                            painterResource(R.drawable.ic_chevron_right),
                            contentDescription = stringResource(R.string.common_next),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            IconButton(onClick = viewModel::onSearchClicked) {
                Icon(painterResource(R.drawable.ic_search), contentDescription = stringResource(R.string.common_search))
            }
        }
    }
}

@Composable
internal fun SeriesNetworkError(modifier: Modifier, onRefresh: () -> Unit) {
    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.common_error_message), textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onRefresh) { Text(stringResource(R.string.common_repeat)) }
    }
}

@Composable
internal fun SeriesEmptyState(modifier: Modifier, titleRes: Int, descriptionRes: Int) {
    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(titleRes), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(
                stringResource(descriptionRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp)
        )
    }
}

@Composable
private fun TranslationRow(
        item: TranslationViewModel,
        onMenuClicked: (TranslationMenu) -> Unit,
        onHostingClicked: (TranslationVideo) -> Unit,
        onCopyLink: (TranslationVideo) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                    text = item.authors,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f).clickable { onMenuClicked(TranslationMenu.Author(item.authors)) }
            )
            if (item.isSameAuthor) {
                Icon(
                        painterResource(R.drawable.ic_translation_watched),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                )
            }
            if (item.canBeDownloaded) {
                IconButton(onClick = { onMenuClicked(TranslationMenu.Download(item.videos)) }) {
                    Icon(painterResource(R.drawable.ic_download), contentDescription = null)
                }
            }
        }
        if (!item.description.isNullOrBlank()) {
            Text(
                    text = item.description.toString(),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
        ) {
            item.videos.forEach { video ->
                Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                                .clip(MaterialTheme.shapes.small)
                                .combinedClickable(
                                        onClick = { onHostingClicked(video) },
                                        onLongClick = { onCopyLink(video) },
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                )
                ) {
                    Text(
                            text = video.videoHosting.synonymType,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}