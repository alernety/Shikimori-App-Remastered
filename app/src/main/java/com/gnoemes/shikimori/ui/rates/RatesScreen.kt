package com.gnoemes.shikimori.ui.rates

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.common.presentation.RateSort
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.presentation.RateViewModel
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RatesScreen(state: RatesUiState, onEvent: (RatesEvent) -> Unit) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current

    val content: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = {
                    keyboard?.hide()
                    scope.launch { drawerState.open() }
                }) {
                    Text(stringResource(R.string.rates_categories))
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = { onEvent(RatesEvent.TypeSwitched) }) {
                    Text(stringResource(R.string.rate_switch_list))
                }
                TextButton(onClick = { onEvent(RatesEvent.OpenRandom) }) {
                    Text(stringResource(R.string.sort_random))
                }
                TextButton(onClick = { onEvent(RatesEvent.SortDialogToggled) }) {
                    val sortTitle = state.sorts.firstOrNull { it.first == state.sort }?.second ?: ""
                    Text(stringResource(R.string.sort) + " " + sortTitle)
                }
            }

            var query by remember(state.query) { mutableStateOf(state.query ?: "") }
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    onEvent(RatesEvent.QueryChanged(it))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                singleLine = true,
                label = { Text(stringResource(R.string.common_search)) }
            )

            if (state.errorMessage != null) {
                RateMessageBanner(
                    message = state.errorMessage,
                    actionLabel = if (state.taskId != null) stringResource(R.string.common_cancel_variant) else null,
                    onAction = {
                        val taskId = state.taskId
                        val rateId = state.rateId
                        if (taskId != null && rateId != null) onEvent(RatesEvent.MessageCancelled(taskId, rateId))
                        else onEvent(RatesEvent.MessageDismissed)
                    },
                    onClose = { onEvent(RatesEvent.MessageDismissed) }
                )
            }

            if (state.pinLimitMessage) {
                RateMessageBanner(
                    message = stringResource(R.string.rate_pin_max_message),
                    actionLabel = null,
                    onAction = null,
                    onClose = { onEvent(RatesEvent.MessageDismissed) }
                )
            }

            if (state.sortDialogOpen) {
                SortDialog(
                    sorts = state.sorts,
                    selected = state.sort,
                    descending = state.descending,
                    onSortSelected = { onEvent(RatesEvent.SortSelected(it)) },
                    onOrderToggled = { onEvent(RatesEvent.OrderToggled) },
                    onDismiss = { onEvent(RatesEvent.SortDialogToggled) }
                )
            }

            state.statusDialogRequest?.let { request ->
                RateStatusDialogRequestDialog(
                    request = request,
                    onResult = { newStatus -> onEvent(RatesEvent.StatusDialogResult(request.id, newStatus)) },
                    onDismiss = { onEvent(RatesEvent.StatusDialogClosed) }
                )
            }

            val listState = rememberLazyListState()
            val shouldLoadMore by remember {
                derivedStateOf {
                    val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                    lastVisible >= listState.layoutInfo.totalItemsCount - 5
                }
            }
            LaunchedEffect(shouldLoadMore) {
                if (shouldLoadMore && state.hasMore && !state.pageLoading && !state.allLoading) {
                    onEvent(RatesEvent.LoadMore)
                }
            }
            LaunchedEffect(state.scrollToTopTick) {
                listState.scrollToItem(0)
            }

            PullToRefreshBox(
                isRefreshing = state.refreshing,
                onRefresh = { onEvent(RatesEvent.Refresh) },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    items(state.rates, key = { it.id }) { rate ->
                        RateRow(
                            rate = rate,
                            onRateClick = { onEvent(RatesEvent.ContentClicked(rate)) },
                            onWatchOnline = { onEvent(RatesEvent.WatchOnline(rate)) },
                            onEdit = { onEvent(RatesEvent.EditRate(rate)) },
                            onPin = { onEvent(RatesEvent.PinRate(rate)) },
                            onSwiped = { toLeft -> onEvent(RatesEvent.Swiped(rate, toLeft)) }
                        )
                    }
                    if (state.pageLoading) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                }
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            Surface(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 32.dp)
                ) {
                    state.categories.forEach { category ->
                        NavigationDrawerItem(
                            selected = category.status == state.status,
                            onClick = {
                                onEvent(RatesEvent.StatusSelected(category.status))
                                scope.launch { drawerState.close() }
                                keyboard?.hide()
                            },
                            label = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(category.localizedCategory)
                                    Text(category.count.toString())
                                }
                            }
                        )
                    }
                }
            }
        }
    ) {
        when {
            state.needAuth -> NeedAuthContent(onEvent)
            state.emptySearch -> SearchEmptyContent()
            state.emptyRates -> EmptyRatesContent(
                isAnime = state.type == Type.ANIME,
                onEmptyClicked = { onEvent(RatesEvent.EmptyClicked) },
                onRetry = { onEvent(RatesEvent.Retry) },
                networkError = state.networkError
            )
            else -> Box(modifier = Modifier.fillMaxSize()) {
                content()
                if (state.allLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RateRow(
    rate: RateViewModel,
    onRateClick: () -> Unit,
    onWatchOnline: () -> Unit,
    onEdit: () -> Unit,
    onPin: () -> Unit,
    onSwiped: (toLeft: Boolean) -> Unit
) {
    Card(
        onClick = onRateClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rate_row")
            .pointerInput(Unit) {
                var total = 0f
                var fired = false
                detectHorizontalDragGestures(
                    onDragStart = {
                        total = 0f
                        fired = false
                    },
                    onDragEnd = {
                        total = 0f
                        fired = false
                    },
                    onDragCancel = {
                        total = 0f
                        fired = false
                    }
                ) { _, dragAmount ->
                    if (!fired) {
                        total += dragAmount
                        if (abs(total) >= size.width / 2f) {
                            fired = true
                            onSwiped(total < 0)
                        }
                    }
                }
            }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = rate.image.original ?: rate.image.preview,
                contentDescription = rate.name,
                modifier = Modifier
                    .width(56.dp)
                    .height(80.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = rate.name, fontWeight = FontWeight.Medium)
                Text(text = rate.progress, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onWatchOnline) {
                Text(stringResource(R.string.details_watch_online))
            }
            TextButton(onClick = onEdit) {
                Text(stringResource(R.string.rates_edit))
            }
            TextButton(onClick = onPin) {
                Text(stringResource(if (rate.isPinned) R.string.rates_unpin else R.string.rates_pin))
            }
        }
    }
}

@Composable
private fun RateMessageBanner(
    message: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    onClose: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = message, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
            if (actionLabel != null && onAction != null) {
                TextButton(onClick = onAction) {
                    Text(actionLabel)
                }
            }
            TextButton(onClick = onClose) {
                Text(stringResource(R.string.common_close))
            }
        }
    }
}

@Composable
private fun SortDialog(
    sorts: List<Pair<RateSort, String>>,
    selected: RateSort,
    descending: Boolean,
    onSortSelected: (RateSort) -> Unit,
    onOrderToggled: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sort)) },
        text = {
            Column {
                sorts.forEach { (sort, title) ->
                    val order = if (sort == selected) if (descending) " ↓" else " ↑" else ""
                    TextButton(
                        onClick = {
                            onSortSelected(sort)
                            onDismiss()
                        }
                    ) {
                        Text(title + order)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            Row {
                TextButton(onClick = onOrderToggled) {
                    Text(stringResource(R.string.rates_order_toggle))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        }
    )
}

@Composable
private fun RateStatusDialogRequestDialog(
    request: StatusDialogRequest,
    onResult: (RateStatus) -> Unit,
    onDismiss: () -> Unit
) {
    val statuses = stringArrayResource(
        if (request.isAnime) R.array.anime_rate_stasuses else R.array.manga_rate_stasuses
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(request.title) },
        text = {
            Column {
                RateStatus.values().forEachIndexed { index, status ->
                    TextButton(
                        onClick = {
                            onResult(status)
                            onDismiss()
                        }
                    ) {
                        Text(statuses.getOrNull(index) ?: status.status)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    )
}

@Composable
private fun NeedAuthContent(onEvent: (RatesEvent) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TextButton(onClick = { onEvent(RatesEvent.SignIn) }) {
            Text(stringResource(R.string.common_sign_in))
        }
        TextButton(onClick = { onEvent(RatesEvent.SignUp) }) {
            Text(stringResource(R.string.common_sign_up))
        }
    }
}

@Composable
private fun SearchEmptyContent() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = stringResource(R.string.rate_search_empty_title))
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = stringResource(R.string.rate_search_empty_message), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun EmptyRatesContent(
    isAnime: Boolean,
    onEmptyClicked: () -> Unit,
    onRetry: () -> Unit,
    networkError: Boolean
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (networkError) {
            Text(text = stringResource(R.string.common_error_message_without_pull))
        } else {
            Text(text = stringResource(R.string.rate_empty_list))
        }
        Spacer(modifier = Modifier.height(12.dp))
        Button(onClick = onEmptyClicked) {
            Text(stringResource(if (isAnime) R.string.rate_empty_anime else R.string.rate_empty_manga))
        }
        TextButton(onClick = onRetry) {
            Text(stringResource(R.string.common_repeat))
        }
    }
}