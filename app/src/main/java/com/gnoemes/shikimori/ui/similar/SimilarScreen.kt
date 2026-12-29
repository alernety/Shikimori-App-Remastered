package com.gnoemes.shikimori.ui.similar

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.ui.components.ShikimoriImage
import com.gnoemes.shikimori.ui.rates.RateStatusDialogRequestDialog
import com.gnoemes.shikimori.ui.series.collectScreenState
import com.gnoemes.shikimori.entity.similar.presentation.SimilarViewModel as SimilarItem

private data class StatusVisual(val icon: Int, val background: Int, val tint: Int, val label: Int?)

@Composable
fun SimilarScreen(viewModel: SimilarViewModel, onBack: () -> Unit) {
    val state = collectScreenState(viewModel.state)
    Scaffold(
            topBar = {
                Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = null)
                    }
                    Text(
                            stringResource(R.string.common_similar),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f)
                    )
                }
            },
            content = { padding ->
                when {
                    state.loading -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                        CircularProgressIndicator(Modifier.semantics { contentDescription = "Loading" })
                    }
                    state.networkError -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                    stringResource(R.string.common_error_message),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Button(onClick = viewModel::onRefresh) {
                                Text(stringResource(R.string.common_repeat))
                            }
                        }
                    }
                    state.empty -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                        Text(stringResource(R.string.similar_empty_description), textAlign = TextAlign.Center)
                    }
                    else -> LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(padding),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.items, key = { it.id }) { item ->
                            SimilarRow(
                                    item = item,
                                    onClick = { viewModel.onContentClicked(item.type, item.id) },
                                    onStatusClicked = { viewModel.onShowStatusDialog(item.id) }
                            )
                        }
                    }
                }
            }
    )
    state.statusDialogRequest?.let { request ->
        RateStatusDialogRequestDialog(
                title = request.title,
                currentStatus = request.currentStatus,
                isAnime = request.isAnime,
                onResult = { newStatus -> viewModel.onChangeRateStatus(request.id, newStatus) },
                onDismiss = { viewModel.onStatusDialogClosed() }
        )
    }
}

@Composable
private fun SimilarRow(item: SimilarItem, onClick: () -> Unit, onStatusClicked: () -> Unit) {
    Surface(
            onClick = onClick,
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ShikimoriImage(item.image.original, modifier = Modifier.size(96.dp, 120.dp))
            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium)
                Text(item.description.toString(), style = MaterialTheme.typography.bodyMedium)
                val score = item.score
                if (score != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                                painterResource(R.drawable.ic_mini_star),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(score.toString(), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            if (!item.isGuest) {
                StatusButton(item.status, onStatusClicked)
            }
        }
    }
}

@Composable
private fun StatusButton(status: RateStatus?, onClick: () -> Unit) {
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
            modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colorResource(visual.background))
                    .clickable(onClick = onClick),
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