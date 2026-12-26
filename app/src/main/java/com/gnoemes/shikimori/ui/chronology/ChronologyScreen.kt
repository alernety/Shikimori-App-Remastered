package com.gnoemes.shikimori.ui.chronology

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

private data class StatusVisual(val icon: Int, val background: Int, val tint: Int, val label: Int?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChronologyScreen(state: ChronologyUiState, onEvent: (ChronologyEvent) -> Unit) {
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

@Composable
private fun ChronologyRow(item: ChronologyViewModel, onClick: () -> Unit, onStatusClicked: () -> Unit) {
    Surface(
            onClick = onClick,
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().testTag("chronology_row")
    ) {
        Row(Modifier.fillMaxWidth()) {
            ShikimoriImage(
                    item.image.original,
                    contentDescription = stringResource(R.string.description_anime_cover),
                    modifier = Modifier.size(96.dp, 120.dp),
                    cornerRadius = 8.dp
            )
            Column(Modifier.weight(1f).padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 21.dp)) {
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
                StatusButton(item.status, onStatusClicked, Modifier.align(Alignment.Bottom))
            }
        }
    }
}

@Composable
private fun StatusButton(status: RateStatus?, onClick: () -> Unit, modifier: Modifier) {
    val visual = when (status) {
        RateStatus.PLANNED -> StatusVisual(
                R.drawable.ic_planned, R.color.rate_default_transparent, R.color.rate_default_dark, R.string.rate_planned
        )
        RateStatus.WATCHING -> StatusVisual(
                R.drawable.ic_play_rate, R.color.rate_default_transparent, R.color.rate_default_dark, R.string.rate_watching
        )
        RateStatus.REWATCHING -> StatusVisual(
                R.drawable.ic_replay, R.color.rate_default_transparent, R.color.rate_default_dark, R.string.rate_rewatch
        )
        RateStatus.DROPPED -> StatusVisual(
                R.drawable.ic_close, R.color.rate_dropped_transparent, R.color.rate_dropped_dark, R.string.rate_dropped
        )
        RateStatus.ON_HOLD -> StatusVisual(
                R.drawable.ic_pause_rate, R.color.rate_on_hold_transparent, R.color.rate_on_hold_dark, R.string.rate_on_hold
        )
        RateStatus.COMPLETED -> StatusVisual(
                R.drawable.ic_check, R.color.rate_watched_transparent, R.color.rate_watched_dark, R.string.rate_completed
        )
        null -> StatusVisual(
                R.drawable.ic_plus,
                R.color.selector_gray_circle_background_color,
                R.color.selector_circle_button_text_color,
                null
        )
    }
    IconButton(
            onClick = onClick,
            modifier = modifier
                    .padding(end = 12.dp, bottom = 12.dp)
                    .size(32.dp)
                    .background(colorResource(visual.background), CircleShape)
                    .testTag("status_button")
    ) {
        Icon(
                painterResource(visual.icon),
                contentDescription = visual.label?.let { stringResource(it) },
                tint = colorResource(visual.tint),
                modifier = Modifier.size(16.dp)
        )
    }
}