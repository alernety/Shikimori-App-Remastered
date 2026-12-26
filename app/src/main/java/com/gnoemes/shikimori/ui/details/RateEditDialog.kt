package com.gnoemes.shikimori.ui.details

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.domain.UserRate
import com.gnoemes.shikimori.presentation.presenter.common.provider.RatingResourceProviderImpl
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RateEditDialog(
        title: String,
        isAnime: Boolean,
        rate: UserRate?,
        onDismiss: () -> Unit,
        onUpdateRate: (UserRate) -> Unit,
        onDeleteRate: (Long) -> Unit
) {
    val context = LocalContext.current
    val ratingProvider = remember { RatingResourceProviderImpl(context) }
    var selectedStatus by remember { mutableStateOf(rate?.status) }
    var rating by remember { mutableStateOf((rate?.score ?: 0.0).roundToInt()) }
    var progressText by remember {
        mutableStateOf((if (isAnime) rate?.episodes else rate?.chapters)?.toString() ?: "0")
    }
    var rewatchesText by remember { mutableStateOf(rate?.rewatches?.toString() ?: "0") }
    var commentText by remember { mutableStateOf(rate?.text.orEmpty()) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Row(
                modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp)
            )
            if (rate?.status != null) {
                IconButton(onClick = {
                    onDeleteRate(rate?.id ?: Constants.NO_ID)
                    onDismiss()
                }) {
                    Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            IconButton(onClick = {
                onUpdateRate(
                        UserRate(
                                id = rate?.id ?: Constants.NO_ID,
                                score = rating.toDouble(),
                                status = selectedStatus,
                                rewatches = rewatchesText.toIntOrNull(),
                                episodes = if (isAnime) progressText.toIntOrNull() else null,
                                chapters = if (isAnime) null else progressText.toIntOrNull(),
                                text = commentText
                        )
                )
                onDismiss()
            }) {
                Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        DialogDivider()
        Column(
                modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
        ) {
            Row(
                    modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                RateChip(
                        status = RateStatus.WATCHING,
                        label = stringResource(if (isAnime) R.string.rate_watching else R.string.rate_reading),
                        selected = selectedStatus == RateStatus.WATCHING,
                        onClick = { selectedStatus = RateStatus.WATCHING }
                )
                RateChip(
                        status = RateStatus.PLANNED,
                        label = stringResource(R.string.rate_planned_short),
                        selected = selectedStatus == RateStatus.PLANNED,
                        onClick = { selectedStatus = RateStatus.PLANNED }
                )
                RateChip(
                        status = RateStatus.REWATCHING,
                        label = stringResource(if (isAnime) R.string.rate_rewatch_short else R.string.rate_rereading),
                        selected = selectedStatus == RateStatus.REWATCHING,
                        onClick = { selectedStatus = RateStatus.REWATCHING }
                )
            }
            Row(
                    modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                RateChip(
                        status = RateStatus.COMPLETED,
                        label = stringResource(if (isAnime) R.string.rate_completed else R.string.rate_readed),
                        selected = selectedStatus == RateStatus.COMPLETED,
                        onClick = { selectedStatus = RateStatus.COMPLETED }
                )
                RateChip(
                        status = RateStatus.ON_HOLD,
                        label = stringResource(R.string.rate_on_hold),
                        selected = selectedStatus == RateStatus.ON_HOLD,
                        onClick = { selectedStatus = RateStatus.ON_HOLD }
                )
                RateChip(
                        status = RateStatus.DROPPED,
                        label = stringResource(R.string.rate_dropped),
                        selected = selectedStatus == RateStatus.DROPPED,
                        onClick = { selectedStatus = RateStatus.DROPPED }
                )
            }
            DialogDivider()
            Column(
                    modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StarRating(rating = rating) { rating = it }
                Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                                .clickable { rating = if (rating == 10) 0 else rating + 1 }
                                .padding(top = 8.dp)
                ) {
                    Text(
                            text = rating.toString(),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                            text = ratingProvider.getRatingDescription(rating),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            DialogDivider()
            ProgressRow(
                    isAnime = isAnime,
                    progressText = progressText,
                    onProgressChanged = { progressText = it },
                    rewatchesText = rewatchesText
            )
            DialogDivider()
            OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    placeholder = {
                        Text(
                                text = stringResource(R.string.rate_comment_hint),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                            .heightIn(min = 96.dp)
            )
        }
    }
}

@Composable
private fun RateChip(status: RateStatus, label: String, selected: Boolean, onClick: () -> Unit) {
    val context = LocalContext.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = if (selected) Color(ContextCompat.getColor(context, selectedBackgroundColor(status))) else Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            IconButton(onClick = onClick) {
                Icon(
                        painter = painterResource(rateStatusIcon(status)),
                        contentDescription = null,
                        tint = if (selected) Color(ContextCompat.getColor(context, selectedIconColor(status))) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
                text = label.uppercase(),
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
private fun StarRating(rating: Int, onRatingChanged: (Int) -> Unit) {
    Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
    ) {
        for (star in 1..5) {
            val filled = rating >= star * 2
            Box(
                    modifier = Modifier
                            .size(40.dp)
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    onRatingChanged(if (offset.x < size.width / 2f) star * 2 - 1 else star * 2)
                                }
                            }
            ) {
                Icon(
                        painter = painterResource(if (filled) R.drawable.ic_big_star_filled else R.drawable.ic_big_star_empty),
                        contentDescription = null,
                        tint = if (filled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
private fun ProgressRow(
        isAnime: Boolean,
        progressText: String,
        onProgressChanged: (String) -> Unit,
        rewatchesText: String
) {
    Row(
            modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 24.dp),
            verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = Modifier.weight(5f)) {
            Column(
                    modifier = Modifier
                            .weight(1f)
                            .padding(start = 16.dp)
            ) {
                Text(
                        text = progressText,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                        text = stringResource(if (isAnime) R.string.profile_rate_watched else R.string.profile_rate_readed),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StepAction(icon = R.drawable.ic_minus) {
                onProgressChanged(((progressText.toIntOrNull() ?: 0) - 1).coerceAtLeast(0).toString())
            }
            StepAction(icon = R.drawable.ic_plus) {
                onProgressChanged(((progressText.toIntOrNull() ?: 0) + 1).toString())
            }
        }
        Box(
                modifier = Modifier
                        .width(1.dp)
                        .height(48.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
        )
        Column(
                modifier = Modifier
                        .weight(1.5f)
                        .padding(start = 24.dp)
        ) {
            Text(
                    text = rewatchesText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                    text = stringResource(if (isAnime) R.string.profile_rate_rewatched else R.string.profile_rate_reread),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StepAction(icon: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(32.dp)) {
        Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

internal fun rateStatusIcon(status: RateStatus): Int = when (status) {
    RateStatus.WATCHING -> R.drawable.ic_play_rate
    RateStatus.PLANNED -> R.drawable.ic_planned
    RateStatus.REWATCHING -> R.drawable.ic_replay
    RateStatus.COMPLETED -> R.drawable.ic_check
    RateStatus.ON_HOLD -> R.drawable.ic_pause_rate
    RateStatus.DROPPED -> R.drawable.ic_close
}

private fun selectedIconColor(status: RateStatus): Int = when (status) {
    RateStatus.COMPLETED -> R.color.rate_watched_dark
    RateStatus.ON_HOLD -> R.color.rate_on_hold_dark
    RateStatus.DROPPED -> R.color.rate_dropped_dark
    else -> R.color.rate_default_dark
}

private fun selectedBackgroundColor(status: RateStatus): Int = when (status) {
    RateStatus.COMPLETED -> R.color.rate_watched_transparent
    RateStatus.ON_HOLD -> R.color.rate_on_hold_transparent
    RateStatus.DROPPED -> R.color.rate_dropped_transparent
    else -> R.color.rate_default_transparent
}