package com.gnoemes.shikimori.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.search.presentation.SearchItem
import com.gnoemes.shikimori.ui.components.ShikimoriImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(state: SearchUiState, onEvent: (SearchEvent) -> Unit) {
    val context = LocalContext.current
    val gridState = rememberLazyGridState()
    val currentState by rememberUpdatedState(state)
    val spanCount = remember {
        (context.resources.displayMetrics.widthPixels /
                context.resources.getDimensionPixelSize(R.dimen.image_search_width)).coerceAtLeast(1)
    }
    LaunchedEffect(gridState) {
        var previousIndex = -1
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
                .collect { index ->
                    val current = currentState
                    if (previousIndex >= 0 && index > previousIndex && index >= current.items.size - 4
                            && current.hasMore && !current.allLoading && !current.pageLoading) {
                        onEvent(SearchEvent.LoadMore)
                    }
                    previousIndex = index
                }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            SearchToolbar(state = state, onEvent = onEvent)
            SearchContent(state = state, gridState = gridState, spanCount = spanCount, onEvent = onEvent)
        }
        if (state.filterButtonVisible) {
            FloatingActionButton(
                    onClick = { onEvent(SearchEvent.FilterClicked) },
                    modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
            ) {
                Icon(
                        painter = painterResource(if (state.hasAppliedFilters) R.drawable.ic_filter_edit else R.drawable.ic_filter),
                        contentDescription = stringResource(R.string.filters)
                )
            }
        }
        if (state.filterDialogOpen) {
            SearchFilterDialog(state = state, onEvent = onEvent)
            if (state.sortDialogOpen) {
                SortDialog(state = state, onEvent = onEvent)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchToolbar(state: SearchUiState, onEvent: (SearchEvent) -> Unit) {
    val types = stringArrayResource(R.array.search_types)
    Row(
            modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
    ) {
        if (state.backVisible) {
            IconButton(onClick = { onEvent(SearchEvent.BackClicked) }) {
                Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.common_close)
                )
            }
        }
        var query by remember { mutableStateOf("") }
        OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.common_search)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onEvent(SearchEvent.QuerySubmitted(query)) }),
                trailingIcon = {
                    IconButton(onClick = { onEvent(SearchEvent.QuerySubmitted(query)) }) {
                        Icon(
                                painter = painterResource(R.drawable.ic_search),
                                contentDescription = stringResource(R.string.common_search)
                        )
                    }
                }
        )
        TypeSelector(type = state.type, types = types, onEvent = onEvent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypeSelector(type: Type, types: Array<String>, onEvent: (SearchEvent) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val label = types.getOrElse(typePosition(type)) { types.firstOrNull().orEmpty() }
    Box {
        TextButton(onClick = { expanded = true }) {
            Text(label)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            types.forEachIndexed { index, title ->
                DropdownMenuItem(text = { Text(title) }, onClick = {
                    expanded = false
                    onEvent(SearchEvent.TypeChanged(index))
                })
            }
        }
    }
}

private fun typePosition(type: Type): Int = when (type) {
    Type.ANIME -> 0
    Type.MANGA -> 1
    Type.RANOBE -> 2
    Type.CHARACTER -> 3
    Type.PERSON -> 4
    else -> 0
}

@Composable
private fun SearchContent(
        state: SearchUiState,
        gridState: LazyGridState,
        spanCount: Int,
        onEvent: (SearchEvent) -> Unit
) {
    when {
        state.errorMessage != null -> MessageContent(state.errorMessage.orEmpty())
        state.simpleEmpty -> MessageContent(stringResource(R.string.search_need_query))
        state.emptyVisible -> MessageContent(stringResource(R.string.search_nothing))
        else -> Box(modifier = Modifier.fillMaxSize()) {
            PullToRefreshBox(
                    // One spinner per load: the top indicator only when rows are on
                    // screen, the centered overlay takes the first load (below).
                    isRefreshing = state.refreshing && state.items.isNotEmpty(),
                    onRefresh = { onEvent(SearchEvent.Refresh) },
                    modifier = Modifier.fillMaxSize()
            ) {
                LazyVerticalGrid(
                        columns = GridCells.Fixed(spanCount),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.items, key = { "${it.type}_${it.id}" }) { item ->
                        SearchItemCard(item = item, onClick = { onEvent(SearchEvent.ContentClicked(item)) })
                    }
                }
            }
            if (state.allLoading) {
                CircularProgressIndicator(
                        modifier = Modifier
                                .testTag("search_loading")
                                .align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
private fun MessageContent(message: String) {
    Box(
            modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
            contentAlignment = Alignment.Center
    ) {
        Text(message, textAlign = TextAlign.Center)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchItemCard(item: SearchItem, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.aspectRatio(0.7f)) {
            ShikimoriImage(
                    url = item.image.preview ?: item.image.original,
                    contentDescription = null,
                    cornerRadius = 0.dp,
                    modifier = Modifier.fillMaxSize()
            )
            Box(
                    modifier = Modifier
                            .fillMaxSize()
                            .background(
                                    Brush.verticalGradient(
                                            0f to Color.Transparent,
                                            0.45f to Color.Transparent,
                                            0.75f to Color.Black.copy(alpha = 0.45f),
                                            1f to Color.Black.copy(alpha = 0.85f)
                                    )
                            )
            )
            Column(
                    modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(10.dp)
            ) {
                Text(
                        text = item.name,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    item.typeText?.let { text ->
                        Text(
                                text = text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.75f),
                                modifier = Modifier.weight(1f)
                        )
                    }
                    item.infoText?.let { text ->
                        Text(
                                text = text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.75f),
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}