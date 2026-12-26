package com.gnoemes.shikimori.ui.details

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.common.domain.Genre
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.common.presentation.ContentItem
import com.gnoemes.shikimori.entity.common.presentation.DetailsAction
import com.gnoemes.shikimori.entity.common.presentation.DetailsActionType
import com.gnoemes.shikimori.entity.common.presentation.DetailsHeadItem
import com.gnoemes.shikimori.entity.common.presentation.DetailsInfoItem
import com.gnoemes.shikimori.entity.common.presentation.DetailsTagItem
import com.gnoemes.shikimori.entity.common.presentation.InfoClickableItem
import com.gnoemes.shikimori.entity.common.presentation.InfoItem
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.ui.components.ContentItemCard
import com.gnoemes.shikimori.ui.components.ShikimoriImage

@Composable
internal fun DetailsHead(head: DetailsHeadItem, onEditRate: () -> Unit, onRateStatus: () -> Unit) {
    Column(
            modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
    ) {
        Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
        ) {
            ShikimoriImage(
                    url = head.image.original,
                    contentDescription = stringResource(R.string.description_anime_poster),
                    cornerRadius = 8.dp,
                    modifier = Modifier.size(width = 160.dp, height = 208.dp)
            )
            if (!head.isGuest) {
                Column(
                        modifier = Modifier
                                .padding(start = 16.dp)
                                .align(Alignment.Bottom),
                        horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RoundActionButton(
                            icon = R.drawable.ic_edit_small,
                            background = R.color.selector_gray_circle_background_color,
                            tint = R.color.selector_circle_button_text_color,
                            contentDescription = null,
                            onClick = onEditRate
                    )
                    Spacer(Modifier.height(24.dp))
                    val status = head.rateStatus
                    RoundActionButton(
                            icon = when (status) {
                                RateStatus.PLANNED -> R.drawable.ic_planned
                                RateStatus.WATCHING -> R.drawable.ic_play_rate
                                RateStatus.REWATCHING -> R.drawable.ic_replay
                                RateStatus.DROPPED -> R.drawable.ic_close
                                RateStatus.ON_HOLD -> R.drawable.ic_pause_rate
                                RateStatus.COMPLETED -> R.drawable.ic_check
                                null -> R.drawable.ic_plus
                            },
                            background = when (status) {
                                RateStatus.DROPPED -> R.color.rate_dropped_transparent
                                RateStatus.ON_HOLD -> R.color.rate_on_hold_transparent
                                RateStatus.COMPLETED -> R.color.rate_watched_transparent
                                else -> R.color.rate_default_transparent
                            },
                            tint = when (status) {
                                RateStatus.DROPPED -> R.color.rate_dropped_dark
                                RateStatus.ON_HOLD -> R.color.rate_on_hold_dark
                                RateStatus.COMPLETED -> R.color.rate_watched_dark
                                null -> R.color.selector_circle_button_text_color
                                else -> R.color.rate_default_dark
                            },
                            contentDescription = if (status == null) stringResource(R.string.rate_add) else null,
                            onClick = onRateStatus
                    )
                }
            }
        }
        Row(
                modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(5) { index ->
                val filled = index < head.score / 2
                Icon(
                        painter = painterResource(if (filled) R.drawable.ic_small_star_filled else R.drawable.ic_small_star_empty),
                        contentDescription = null,
                        tint = if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                )
            }
            Text(
                    text = head.score.toString(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 8.dp)
            )
        }
        Text(
                text = head.name,
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, start = 16.dp, end = 16.dp)
        )
    }
}

@Composable
private fun RoundActionButton(
        icon: Int,
        background: Int,
        tint: Int,
        contentDescription: String?,
        onClick: () -> Unit
) {
    Box(
            modifier = Modifier
                    .size(32.dp)
                    .background(colorResource(background), CircleShape)
                    .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
    ) {
        Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                tint = colorResource(tint),
                modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
internal fun DetailsInfo(
        info: DetailsInfoItem,
        onStudioClicked: (Long) -> Unit,
        onGenreClicked: (Genre) -> Unit,
        onInfoClicked: (Type, Long) -> Unit
) {
    Column(
            modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
    ) {
        info.nameSecond?.let {
            Text(
                    text = it,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
            )
        }
        if (info.tags.isNotEmpty()) {
            LazyRow(
                    modifier = Modifier.padding(top = 12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(info.tags) { tag ->
                    Box(
                            modifier = Modifier
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(4.dp))
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable {
                                        if (tag.type == DetailsTagItem.TagType.STUDIO) onStudioClicked(tag.id)
                                        else onGenreClicked(tag.raw as Genre)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                                text = tag.name,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        HorizontalDivider(
                modifier = Modifier.padding(top = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant
        )
        LazyRow(
                modifier = Modifier.padding(top = 16.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(info.info) { item ->
                when (item) {
                    is InfoItem -> InfoCard(item)
                    is InfoClickableItem -> InfoClickableCard(item, onInfoClicked)
                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun InfoCard(item: InfoItem) {
    Column(
            modifier = Modifier
                    .widthIn(max = 200.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
                text = item.description.toString(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
        )
        Text(
                text = item.category.toString(),
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun InfoClickableCard(item: InfoClickableItem, onInfoClicked: (Type, Long) -> Unit) {
    Row(
            modifier = Modifier
                    .widthIn(max = 240.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    .clickable { onInfoClicked(item.type, item.id) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
    ) {
        if (item.image != null) {
            ShikimoriImage(
                    url = item.image.original,
                    contentDescription = null,
                    circle = true,
                    modifier = Modifier.size(32.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Column {
            Text(
                    text = item.description.toString(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                    text = item.category.toString(),
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun DetailsActions(actions: List<DetailsActionType>, onAction: (DetailsAction) -> Unit) {
    if (actions.isEmpty()) return
    LazyRow(
            modifier = Modifier.padding(top = 16.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(actions) { action ->
            ActionCard(action, onAction)
        }
    }
}

@Composable
private fun ActionCard(action: DetailsActionType, onAction: (DetailsAction) -> Unit) {
    val icon = when (action) {
        DetailsActionType.CHRONOLOGY -> R.drawable.ic_chronology
        DetailsActionType.SIMILAR -> R.drawable.ic_similar
        DetailsActionType.DISCUSSION -> R.drawable.ic_comment
        DetailsActionType.STATISTIC -> R.drawable.ic_stats
        DetailsActionType.LINKS -> R.drawable.ic_links
    }
    val label = when (action) {
        DetailsActionType.CHRONOLOGY -> R.string.common_chronology
        DetailsActionType.SIMILAR -> R.string.common_similar
        DetailsActionType.DISCUSSION -> R.string.common_discussion
        DetailsActionType.STATISTIC -> R.string.common_statistic
        DetailsActionType.LINKS -> R.string.common_links
    }
    Column(
            modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    .clickable { onAction(action.toDetailsAction()) }
                    .padding(start = 16.dp, end = 16.dp, top = 11.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(
                text = stringResource(label),
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
        )
    }
}

private fun DetailsActionType.toDetailsAction(): DetailsAction = when (this) {
    DetailsActionType.CHRONOLOGY -> DetailsAction.Chronology
    DetailsActionType.SIMILAR -> DetailsAction.Similar
    DetailsActionType.DISCUSSION -> DetailsAction.Discussion
    DetailsActionType.STATISTIC -> DetailsAction.Statistic
    DetailsActionType.LINKS -> DetailsAction.Links
}

@Composable
internal fun CharactersSection(
        items: List<ContentItem>,
        onContentClicked: (ContentItem) -> Unit,
        onSearch: (String?) -> Unit
) {
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }

    if (items.isEmpty() && !searching) return

    Column(
            modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 8.dp)
    ) {
        if (!searching) {
            Row(
                    modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                        text = stringResource(R.string.common_characters),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                )
                CircleIconButton(onClick = { searching = true })
            }
        } else {
            Row(
                    modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                        value = query,
                        onValueChange = {
                            query = it
                            onSearch(it)
                        },
                        placeholder = { Text(stringResource(R.string.details_character_search_hint)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                )
                CircleIconButton(
                        icon = R.drawable.ic_close,
                        contentDescription = null,
                        onClick = {
                            searching = false
                            query = ""
                            onSearch(null)
                        }
                )
            }
        }
        when {
            items.isEmpty() && query.isNotBlank() -> Text(
                    text = stringResource(R.string.details_character_search_empty),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp)
            )
            else -> LazyRow(
                    modifier = Modifier.padding(top = 16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items) { item ->
                    ContentItemCard(item = item, onClick = { onContentClicked(item) })
                }
            }
        }
    }
}

@Composable
private fun CircleIconButton(
        icon: Int = R.drawable.ic_search,
        contentDescription: String? = stringResource(R.string.common_search),
        onClick: () -> Unit
) {
    Box(
            modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
    ) {
        Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
        )
    }
}