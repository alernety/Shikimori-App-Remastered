package com.gnoemes.shikimori.ui.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.common.presentation.DetailsAction
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.rates.domain.UserRate

@Composable
fun DetailsDialogHost(
        dialog: DetailsDialog,
        onDismiss: () -> Unit,
        onAction: (DetailsAction) -> Unit,
        onUpdateRate: (UserRate) -> Unit,
        onDeleteRate: (Long) -> Unit,
        onStatusChanged: (RateStatus) -> Unit
) {
    when (dialog) {
        is DetailsDialog.Rate -> RateEditDialog(
                title = dialog.title,
                isAnime = dialog.isAnime,
                rate = dialog.rate,
                onDismiss = onDismiss,
                onUpdateRate = onUpdateRate,
                onDeleteRate = onDeleteRate
        )
        is DetailsDialog.Status -> RateStatusPickerDialog(dialog, onDismiss, onStatusChanged)
        is DetailsDialog.Links -> LinksDialog(dialog, onDismiss, onAction)
        is DetailsDialog.Statistic -> StatisticDialog(dialog, onDismiss)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RateStatusPickerDialog(
        dialog: DetailsDialog.Status,
        onDismiss: () -> Unit,
        onStatusChanged: (RateStatus) -> Unit
) {
    val statuses = stringArrayResource(
            if (dialog.isAnime) R.array.anime_rate_stasuses else R.array.manga_rate_stasuses
    )
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            RateStatus.values().forEachIndexed { index, status ->
                TextButton(
                        onClick = {
                            onStatusChanged(status)
                            onDismiss()
                        },
                        modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp)
                ) {
                    Icon(
                            painter = painterResource(rateStatusIcon(status)),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(24.dp))
                    Text(
                            text = statuses.getOrNull(index) ?: status.status,
                            color = MaterialTheme.colorScheme.onSurface
                    )
                }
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
internal fun DialogScaffold(
        onDismiss: () -> Unit,
        title: String,
        navigationIcon: (@Composable () -> Unit)? = null,
        actions: (@Composable () -> Unit)? = null,
        content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(
                        modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                ) {
                    navigationIcon?.invoke()
                    Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                    )
                    actions?.invoke()
                }
                DialogDivider()
                content()
            }
        }
    }
}

@Composable
internal fun DialogDivider() {
    Box(
            modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
    )
}