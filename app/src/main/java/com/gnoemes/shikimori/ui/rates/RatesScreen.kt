package com.gnoemes.shikimori.ui.rates

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.rates.domain.UserRate
import com.gnoemes.shikimori.ui.details.RateEditDialog
import com.gnoemes.shikimori.ui.details.rateStatusIcon
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RatesScreen(
    state: RatesUiState,
    onEvent: (RatesEvent) -> Unit,
    onSearchClicked: () -> Unit,
    onEmptySearchClicked: () -> Unit,
    onUpdateRate: (UserRate) -> Unit,
    onDeleteRate: (Long) -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val drawerWidth = (LocalConfiguration.current.screenWidthDp * 0.75f).dp

    val content: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = state.query.orEmpty(),
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    singleLine = true,
                    label = { Text(stringResource(R.string.common_search)) },
                    leadingIcon = {
                        IconButton(onClick = {
                            keyboard?.hide()
                            scope.launch { drawerState.open() }
                        }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_menu),
                                contentDescription = stringResource(R.string.rates_categories),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    trailingIcon = {
                        IconButton(onClick = { onEvent(RatesEvent.TypeSwitched) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_switch_list),
                                contentDescription = stringResource(R.string.rate_switch_list),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
                // The read-only field consumes taps for focus, so the tap catcher must
                // sit in front of it; the horizontal padding keeps the icon zones tappable.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(horizontal = 64.dp)
                        .pointerInput(Unit) { detectTapGestures { onSearchClicked() } }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = state.categories.firstOrNull { it.status == state.status }?.localizedCategory.orEmpty(),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onEvent(RatesEvent.OpenRandom) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_random),
                        contentDescription = stringResource(R.string.sort_random),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { onEvent(RatesEvent.OrderToggled) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sort),
                        contentDescription = stringResource(R.string.rates_order_toggle),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.graphicsLayer { scaleY = if (state.descending) 1f else -1f }
                    )
                }
                TextButton(onClick = { onEvent(RatesEvent.SortDialogToggled) }) {
                    val sortTitle = state.sorts.firstOrNull { it.first == state.sort }?.second ?: ""
                    Text(sortTitle, style = MaterialTheme.typography.labelMedium)
                }
            }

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

            var anchorRates by remember { mutableStateOf(state.rates) }
            var anchorTick by remember { mutableStateOf(state.scrollToTopTick) }
            var anchorId by remember { mutableStateOf(state.rates.getOrNull(listState.firstVisibleItemIndex)?.id) }
            var anchorOffset by remember { mutableIntStateOf(listState.firstVisibleItemScrollOffset) }
            LaunchedEffect(state.rates) {
                if (state.scrollToTopTick == anchorTick && state.rates.isNotEmpty()) {
                    val id = anchorId
                    if (id != null) {
                        val index = state.rates.indexOfFirst { it.id == id }
                        if (index >= 0) listState.requestScrollToItem(index, anchorOffset)
                    }
                }
                anchorRates = state.rates
                anchorTick = state.scrollToTopTick
            }
            LaunchedEffect(Unit) {
                snapshotFlow {
                    Triple(state.rates, listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
                }.collect { (rates, index, offset) ->
                    if (rates == anchorRates) {
                        anchorId = rates.getOrNull(index)?.id
                        anchorOffset = offset
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    state.needAuth -> NeedAuthContent(onEvent)
                    state.emptySearch -> SearchEmptyContent()
                    state.emptyRates -> EmptyRatesContent(
                        isAnime = state.type == Type.ANIME,
                        onEmptyClicked = onEmptySearchClicked,
                        onRetry = { onEvent(RatesEvent.Retry) },
                        networkError = state.networkError
                    )
                    else -> PullToRefreshBox(
                        // One spinner per load: the top indicator only when rows are on
                        // screen, the centered overlay takes the first load (below).
                        isRefreshing = state.refreshing && state.rates.isNotEmpty(),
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
                                    leftSwipeAction = state.leftSwipeAction,
                                    rightSwipeAction = state.rightSwipeAction,
                                    onSwiped = { toLeft -> onEvent(RatesEvent.Swiped(rate, toLeft)) }
                                )
                            }
                            if (state.pageLoading && !state.allLoading) {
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
                if (state.allLoading && state.rates.isEmpty()) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(8.dp)
                    )
                }
            }

            if (state.sortDialogOpen) {
                SortDialog(
                    sorts = state.sorts,
                    selected = state.sort,
                    descending = state.descending,
                    onSortSelected = { onEvent(RatesEvent.SortSelected(it)) },
                    onDismiss = { onEvent(RatesEvent.SortDialogToggled) }
                )
            }

            state.statusDialogRequest?.let { request ->
                RateStatusDialogRequestDialog(
                    title = request.title,
                    currentStatus = request.currentStatus,
                    isAnime = request.isAnime,
                    onResult = { newStatus -> onEvent(RatesEvent.StatusDialogResult(request.id, newStatus)) },
                    onDismiss = { onEvent(RatesEvent.StatusDialogClosed) }
                )
            }

            state.editRateRequest?.let { request ->
                RateEditDialog(
                    title = request.title,
                    isAnime = request.isAnime,
                    rate = request.rate,
                    onDismiss = { onEvent(RatesEvent.EditDialogClosed) },
                    onUpdateRate = onUpdateRate,
                    onDeleteRate = onDeleteRate
                )
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            Surface(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = drawerWidth)
                    .testTag("rates_status_drawer")
            ) {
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
                            icon = {
                                Icon(
                                    painter = painterResource(rateStatusIcon(category.status)),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
        content()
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
