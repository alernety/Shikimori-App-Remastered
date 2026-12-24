package com.gnoemes.shikimori.ui.userhistory

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.user.presentation.UserHistoryViewModel as HistoryEntry
import com.gnoemes.shikimori.ui.components.NetworkErrorContent
import com.gnoemes.shikimori.ui.components.ShikimoriImage

@Composable
fun UserHistoryScreen(
    viewModel: UserHistoryViewModel,
    onItemClick: (HistoryEntry) -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val listState = rememberLazyListState()

    LaunchedEffect(listState, state) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { last ->
                val rows = (state as? UserHistoryUiState.Content)?.rows
                if (rows != null && rows.isNotEmpty() && last >= rows.size - 1) {
                    viewModel.loadMore()
                }
            }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val current = state) {
            UserHistoryUiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            UserHistoryUiState.Empty -> Icon(
                painter = painterResource(R.drawable.ic_dono),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(64.dp)
                    .align(Alignment.Center),
            )
            is UserHistoryUiState.Failure -> if (current.showNetworkView) {
                NetworkErrorContent(modifier = Modifier.clickable { viewModel.refresh() })
            }
            is UserHistoryUiState.Content -> LazyColumn(state = listState) {
                items(current.rows) { row ->
                    when (row) {
                        is HistoryRow.Header -> Text(
                            text = row.date,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                        is HistoryRow.Entry -> HistoryEntryContent(row.item, onClick = { onItemClick(row.item) })
                    }
                }
                if (current.loadingMore) {
                    item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
                }
            }
        }
    }
}

@Composable
private fun HistoryEntryContent(item: HistoryEntry, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = item.target != null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        item.target?.let { target ->
            ShikimoriImage(
                url = target.imageUrl,
                modifier = Modifier
                    .size(width = 56.dp, height = 80.dp)
                    .clip(RoundedCornerShape(8.dp)),
                placeholder = painterResource(R.drawable.ic_avatar_placeholder),
            )
        }
        Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
            Text(
                text = AnnotatedString.fromHtml(item.action),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            item.targetName?.let { targetName ->
                Text(
                    text = targetName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = item.actionDateString,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}