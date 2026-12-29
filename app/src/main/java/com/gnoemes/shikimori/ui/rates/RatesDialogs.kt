package com.gnoemes.shikimori.ui.rates

import androidx.annotation.ColorRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.common.presentation.RateSort
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.ui.details.DialogDivider
import com.gnoemes.shikimori.ui.details.rateStatusIcon

@Composable
internal fun SortDialog(
    sorts: List<Pair<RateSort, String>>,
    selected: RateSort,
    descending: Boolean,
    onSortSelected: (RateSort) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sort)) },
        text = {
            Column {
                sorts.forEach { (sort, title) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSortSelected(sort) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(title, modifier = Modifier.weight(1f))
                        if (sort == selected) {
                            Icon(
                                painter = painterResource(R.drawable.ic_sort),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.graphicsLayer { scaleY = if (descending) 1f else -1f }
                            )
                        }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RateStatusDialogRequestDialog(
    title: String,
    currentStatus: RateStatus?,
    isAnime: Boolean,
    onResult: (RateStatus) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            RateStatusList(currentStatus, isAnime) { status ->
                onResult(status)
                onDismiss()
            }
            DialogDivider()
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    }
}

@Composable
internal fun RateStatusList(
    currentStatus: RateStatus?,
    isAnime: Boolean,
    onStatusSelected: (RateStatus) -> Unit
) {
    val statuses = stringArrayResource(
        if (isAnime) R.array.anime_rate_stasuses else R.array.manga_rate_stasuses
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        RateStatus.values().forEachIndexed { index, status ->
            val selected = status == currentStatus
            val tint = if (selected) colorResource(statusTintColor(status))
            else MaterialTheme.colorScheme.onSurfaceVariant
            TextButton(
                onClick = { onStatusSelected(status) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Icon(
                    painter = painterResource(rateStatusIcon(status)),
                    contentDescription = null,
                    tint = tint
                )
                Spacer(modifier = Modifier.width(24.dp))
                Text(
                    statuses.getOrNull(index) ?: status.status,
                    color = if (selected) tint else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@ColorRes
private fun statusTintColor(status: RateStatus): Int = when (status) {
    RateStatus.COMPLETED -> R.color.rate_watched_dark
    RateStatus.ON_HOLD -> R.color.rate_on_hold_dark
    RateStatus.DROPPED -> R.color.rate_dropped_dark
    else -> R.color.rate_default_dark
}