package com.gnoemes.shikimori.ui.series

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.series.presentation.EpisodeViewModel

@Composable
fun EpisodesScreen(viewModel: EpisodesViewModel, onClose: () -> Unit) {
    val state = collectScreenState(viewModel.state)
    val listState = rememberLazyListState()

    LaunchedEffect(state.scrollTrigger) {
        if (state.scrollToIndex >= 0) listState.scrollToItem(state.scrollToIndex)
    }

    Column(Modifier.fillMaxSize()) {
        EpisodesTopBar(state, viewModel, onClose)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        when {
            state.networkError -> SeriesNetworkError(Modifier.fillMaxSize(), viewModel::onRefresh)
            state.searchEmpty -> SeriesEmptyState(
                    Modifier.fillMaxSize(),
                    R.string.episode_search_empty_title,
                    R.string.episode_search_empty_desc
            )
            state.empty -> SeriesEmptyState(
                    Modifier.fillMaxSize(),
                    R.string.episodes_empty_title,
                    R.string.episodes_empty_description
            )
            else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(state.items) { item ->
                    EpisodeRow(
                            item = item,
                            onClick = { viewModel.onEpisodeClicked(item) },
                            onLongClick = { viewModel.onEpisodeLongClick(item) },
                            onToggle = { viewModel.onEpisodeStatusChanged(item, !item.isWatched) }
                    )
                }
            }
        }
    }

    val optionsIndex = state.optionsIndex
    if (optionsIndex != null) {
        AlertDialog(
                onDismissRequest = viewModel::onOptionsClosed,
                confirmButton = {},
                text = {
                    Column {
                        TextButton(onClick = {
                            viewModel.onOptionsClosed()
                            viewModel.onCheckAllPrevious(optionsIndex)
                        }) {
                            Text("${stringResource(R.string.episode_check_all_previous)} $optionsIndex")
                        }
                    }
                }
        )
    }
}

@Composable
private fun EpisodesTopBar(state: EpisodesUiState, viewModel: EpisodesViewModel, onClose: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onClose) { Icon(painterResource(R.drawable.ic_close), contentDescription = null) }
        if (state.searchVisible) {
            TextField(
                    value = query,
                    onValueChange = {
                        query = it
                        viewModel.onQueryChanged(it)
                    },
                    placeholder = { Text(stringResource(R.string.episode_number_hint)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                query = ""
                viewModel.onQueryChanged("")
                viewModel.onSearchClose()
            }) { Icon(painterResource(R.drawable.ic_close), contentDescription = null) }
        } else {
            Text(
                    text = stringResource(R.string.common_episodes),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    modifier = Modifier.weight(1f).padding(start = 8.dp)
            )
            IconButton(onClick = viewModel::onSearchClicked) {
                Icon(painterResource(R.drawable.ic_search), contentDescription = stringResource(R.string.common_search))
            }
        }
    }
}

@Composable
private fun EpisodeRow(
        item: EpisodeViewModel,
        onClick: () -> Unit,
        onLongClick: () -> Unit,
        onToggle: () -> Unit
) {
    Card(
            shape = RoundedCornerShape(4.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .combinedClickable(
                            onClick = onClick,
                            onLongClick = onLongClick,
                            interactionSource = remember { MutableInteractionSource() }
                    )
                    .testTag("episode_row")
    ) {
        Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                    text = stringResource(R.string.episode_number, item.index),
                    fontSize = 16.sp,
                    modifier = Modifier.weight(1f)
            )
            if (item.isOpened) {
                Text(
                        text = stringResource(R.string.episode_opened),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            when {
                item.state == EpisodeViewModel.State.Loading -> CircularProgressIndicator(Modifier.size(32.dp))
                !item.isGuest -> IconButton(
                        onClick = onToggle,
                        modifier = Modifier.testTag("episode_watched")
                ) {
                    Icon(
                            painterResource(if (item.isWatched) R.drawable.ic_circle_accept else R.drawable.ic_circle_plus),
                            contentDescription = null
                    )
                }
            }
        }
    }
}