package com.gnoemes.shikimori.ui.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.user.presentation.UserStatisticItem

@Composable
internal fun StatisticDialog(
        dialog: DetailsDialog.Statistic,
        onDismiss: () -> Unit
) {
    val defaultTitle = stringResource(R.string.common_statistic)
    DialogScaffold(
            onDismiss = onDismiss,
            title = if (dialog.title.isNotEmpty()) "$defaultTitle «${dialog.title}»" else defaultTitle,
            navigationIcon = {
                IconButton(onClick = onDismiss) {
                    Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
    ) {
        Column(
                modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
        ) {
            dialog.scores.takeIf { it.isNotEmpty() }?.let {
                StatisticSection(stringResource(R.string.profile_score), it)
            }
            dialog.statuses.takeIf { it.isNotEmpty() }?.let {
                StatisticSection(stringResource(R.string.common_rates), it)
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun StatisticSection(header: String, items: List<UserStatisticItem>) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
                modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 32.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                    text = header,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
            )
            Text(
                    text = items.sumOf { it.count }.toString(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(
                modifier = Modifier.padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { item ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                                text = item.category,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                        )
                        Text(
                                text = item.count.toString(),
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                            modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Box(
                                modifier = Modifier
                                        .fillMaxWidth(item.progress.coerceIn(0f, 1f))
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                        )
                    }
                }
            }
        }
    }
}