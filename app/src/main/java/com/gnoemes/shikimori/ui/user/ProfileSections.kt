package com.gnoemes.shikimori.ui.user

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.entity.user.presentation.RateProgressStatus
import com.gnoemes.shikimori.entity.user.presentation.UserContentItem
import com.gnoemes.shikimori.entity.user.presentation.UserContentType
import com.gnoemes.shikimori.entity.user.presentation.UserContentViewModel
import com.gnoemes.shikimori.entity.user.presentation.UserProfileAction
import com.gnoemes.shikimori.entity.user.presentation.UserRateViewModel
import com.gnoemes.shikimori.entity.user.presentation.UserStatisticItem
import com.gnoemes.shikimori.ui.components.ShikimoriImage

@Composable
internal fun RateCard(
    rate: UserRateViewModel,
    expanded: Boolean,
    onAction: (UserProfileAction) -> Unit,
    onArrowClicked: (Boolean) -> Unit,
) {
    if (rate.rates.values.sum() <= 0) return

    var showHint by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(
                    if (rate.isAnime) R.string.profile_rate_anime else R.string.profile_rate_manga,
                ),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onAction(UserProfileAction.RateClicked(rate.isAnime, RateStatus.WATCHING)) }) {
                Icon(painterResource(R.drawable.ic_bookmark), contentDescription = null)
            }
            IconButton(onClick = { onArrowClicked(rate.isAnime) }) {
                Icon(
                    painterResource(R.drawable.ic_chevron_down),
                    contentDescription = null,
                    modifier = Modifier.rotate(if (expanded) 180f else 0f),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { showHint = true },
            ) {
                Icon(
                    painterResource(R.drawable.ic_mini_info),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.profile_statistic),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
        ) {
            val planned = rate.rates[RateProgressStatus.PLANNED] ?: 0
            val inProgress = rate.rates[RateProgressStatus.IN_PROGRESS] ?: 0
            val completed = rate.rates[RateProgressStatus.COMPLETED] ?: 0
            val dropped = rate.rates[RateProgressStatus.DROPPED] ?: 0
            Box(
                Modifier
                    .weight(planned.toFloat())
                    .background(Color(LocalContext.current.resources.getColor(R.color.rate_default_dark, null))),
            )
            Box(
                Modifier
                    .weight(inProgress.toFloat())
                    .background(Color(LocalContext.current.resources.getColor(R.color.rate_default_dark, null))),
            )
            Box(
                Modifier
                    .weight(completed.toFloat())
                    .background(Color(LocalContext.current.resources.getColor(R.color.rate_watched_dark, null))),
            )
            Box(
                Modifier
                    .weight(dropped.toFloat())
                    .background(Color(LocalContext.current.resources.getColor(R.color.rate_dropped_dark, null))),
            )
        }
        Row(
            Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RateCount(R.drawable.ic_planned, rate.rates[RateProgressStatus.PLANNED] ?: 0)
            RateCount(R.drawable.ic_play_rate, rate.rates[RateProgressStatus.IN_PROGRESS] ?: 0)
            RateCount(R.drawable.ic_check, rate.rates[RateProgressStatus.COMPLETED] ?: 0)
            RateCount(R.drawable.ic_close, rate.rates[RateProgressStatus.DROPPED] ?: 0)
        }
        if (expanded) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${stringResource(R.string.profile_middle_score)} ${rate.averageScore}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            rate.scores.let { items -> if (items.isNotEmpty()) StatisticRows(items) }
            rate.types.let { items -> if (items.isNotEmpty()) StatisticRows(items) }
            rate.ratings.let { items -> if (items.isNotEmpty()) StatisticRows(items) }
        }
    }

    if (showHint) {
        AlertDialog(
            onDismissRequest = { showHint = false },
            confirmButton = {
                TextButton(onClick = { showHint = false }) {
                    Text(stringResource(R.string.common_ok))
                }
            },
            text = {
                Text(stringResource(if (rate.isAnime) R.string.profile_anime_hint else R.string.profile_manga_hint))
            },
        )
    }
}

@Composable
private fun RateCount(iconRes: Int, count: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

@Composable
private fun StatisticRows(items: List<UserStatisticItem>) {
    Column(Modifier.fillMaxWidth()) {
        items.forEach { item ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.category,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.weight(1f),
                )
                LinearProgressIndicator(
                    progress = { item.progress },
                    modifier = Modifier
                        .width(96.dp)
                        .height(4.dp),
                )
                Text(
                    text = item.count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@Composable
internal fun ContentSection(
    section: UserContentViewModel,
    onAction: (UserProfileAction) -> Unit,
    onContentClicked: (com.gnoemes.shikimori.entity.common.domain.Type, Long) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    ) {
        Text(
            text = stringResource(
                when (section.type) {
                    UserContentType.FAVORITES -> R.string.common_favorite
                    UserContentType.FRIENDS -> R.string.common_friends
                    UserContentType.CLUBS -> R.string.common_clubs
                },
            ),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(section.content) { item: UserContentItem ->
                ShikimoriImage(
                    url = item.image,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .clickable { onContentClicked(item.type, item.id) },
                    placeholder = painterResource(R.drawable.ic_avatar_placeholder),
                )
            }
            if (section.needShowMore) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(72.dp)
                            .clickable { onAction(UserProfileAction.More(section.type)) },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "+${section.moreSize}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AuthContent(onSignUp: () -> Unit, onSignIn: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.profile_auth_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.profile_auth_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onSignUp) {
            Text(stringResource(R.string.profile_auth_register))
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onSignIn) {
            Text(stringResource(R.string.common_sign_in))
        }
    }
}