package com.gnoemes.shikimori.ui.chronology

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.chronology.ChronologyViewModel
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.ui.components.ShikimoriImage
import com.gnoemes.shikimori.ui.rates.RateStatusDialogRequestDialog

private data class StatusVisual(val icon: Int, val background: Int, val tint: Int, val label: Int?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChronologyScreen(state: ChronologyUiState, onEvent: (ChronologyEvent) -> Unit, onBack: () -> Unit) {
    var overflowExpanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
                title = {
                    Text(
                            text = stringResource(R.string.common_chronology),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chronology_back")) {
                        Icon(
                                painter = painterResource(R.drawable.ic_arrow_back),
                                contentDescription = null
                        )
                    }
                },
                actions = {
                    IconButton(
                            onClick = { overflowExpanded = true },
                            modifier = Modifier.testTag("overflow_menu")
                    ) {
                        Icon(
                                painter = painterResource(R.drawable.ic_three_dots),
                                contentDescription = null
                        )
                    }
                    DropdownMenu(
                            expanded = overflowExpanded,
                            onDismissRequest = { overflowExpanded = false }
                    ) {
                        DropdownMenuItem(
                                text = { Text(stringResource(R.string.common_web_version)) },
                                onClick = {
                                    overflowExpanded = false
                                    onEvent(ChronologyEvent.WebClicked)
                                }
                        )
                        DropdownMenuItem(
                                text = { Text(stringResource(R.string.common_share)) },
                                onClick = {
                                    overflowExpanded = false
                                    onEvent(ChronologyEvent.ShareClicked)
                                }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                        actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
        )
        Box(
                modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
        ) {
            PullToRefreshBox(
                    isRefreshing = state.refreshing,
                    onRefresh = { onEvent(ChronologyEvent.Refresh) },
                    modifier = Modifier.fillMaxSize()
            ) {
                when {
                    state.networkError -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(painterResource(R.drawable.ic_cry_face), contentDescription = null)
                            Text(
                                    stringResource(R.string.common_error_message),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                    state.empty -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                        Text(stringResource(R.string.similar_empty_description), textAlign = TextAlign.Center)
                    }
                    else -> {
                        val listState = rememberLazyListState()
                        LaunchedEffect(state.scrollToPos) {
                            state.scrollToPos?.let { listState.scrollToItem(it) }
                        }
                        LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.items, key = { it.id }) { item ->
                                ChronologyRow(
                                        item = item,
                                        onClick = { onEvent(ChronologyEvent.ContentClicked(item)) },
                                        onStatusClicked = { onEvent(ChronologyEvent.StatusRequested(item.id)) }
                                )
                            }
                        }
                    }
                }
            }
        }
        state.statusDialogRequest?.let { request ->
            RateStatusDialogRequestDialog(
                    title = request.title,
                    currentStatus = request.currentStatus,
                    isAnime = request.isAnime,
                    onResult = { newStatus ->
                        onEvent(ChronologyEvent.StatusChanged(request.id, newStatus))
                        onEvent(ChronologyEvent.StatusDialogClosed)
                    },
                    onDismiss = { onEvent(ChronologyEvent.StatusDialogClosed) }
            )
        }
    }
}

@Composable
private fun ChronologyRow(item: ChronologyViewModel, onClick: () -> Unit, onStatusClicked: () -> Unit) {
    Surface(
            onClick = onClick,
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().testTag("chronology_row")
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ShikimoriImage(
                    item.image.original,
                    contentDescription = stringResource(R.string.description_anime_cover),
                    modifier = Modifier.size(96.dp, 120.dp),
                    cornerRadius = 8.dp
            )
            Spacer(Modifier.width(12.dp))
            Box(Modifier.weight(1f).height(120.dp)) {
                Column {
                    Text(
                            item.title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                    )
                    Text(
                            item.description.toString(),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                    )
                    if (item.relation.isNotEmpty()) {
                        Text(
                                item.relation.uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                if (!item.isGuest) {
                    StatusButton(item.status, onStatusClicked, Modifier.align(Alignment.BottomEnd))
                }
            }
        }
    }
}

@Composable
private fun StatusButton(status: RateStatus?, onClick: () -> Unit, modifier: Modifier) {
    val visual = when (status) {
        RateStatus.PLANNED -> StatusVisual(
                R.drawable.ic_planned, R.color.rate_default_transparent, R.color.selector_circle_button_text_color, R.string.rate_planned
        )
        RateStatus.WATCHING -> StatusVisual(
                R.drawable.ic_play_rate, R.color.rate_default_transparent, R.color.selector_circle_button_text_color, R.string.rate_watching
        )
        RateStatus.REWATCHING -> StatusVisual(
                R.drawable.ic_replay, R.color.rate_default_transparent, R.color.selector_circle_button_text_color, R.string.rate_rewatch
        )
        RateStatus.DROPPED -> StatusVisual(
                R.drawable.ic_close, R.color.rate_dropped_transparent, R.color.selector_circle_button_text_color, R.string.rate_dropped
        )
        RateStatus.ON_HOLD -> StatusVisual(
                R.drawable.ic_pause_rate, R.color.rate_on_hold_transparent, R.color.selector_circle_button_text_color, R.string.rate_on_hold
        )
        RateStatus.COMPLETED -> StatusVisual(
                R.drawable.ic_check, R.color.rate_watched_transparent, R.color.selector_circle_button_text_color, R.string.rate_completed
        )
        null -> StatusVisual(
                R.drawable.ic_plus,
                R.color.selector_gray_circle_background_color,
                R.color.selector_circle_button_text_color,
                null
        )
    }
    Box(
            modifier = modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colorResource(visual.background))
                    .clickable(onClick = onClick)
                    .testTag("status_button"),
            contentAlignment = Alignment.Center
    ) {
        Icon(
                painterResource(visual.icon),
                contentDescription = visual.label?.let { stringResource(it) },
                tint = colorResource(visual.tint),
                modifier = Modifier.size(16.dp)
        )
    }
}