package com.gnoemes.shikimori.ui.calendar

import android.text.Spanned
import android.text.style.ForegroundColorSpan
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.text.getSpans
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.calendar.presentation.CalendarAnimeItem
import com.gnoemes.shikimori.entity.calendar.presentation.CalendarViewModel
import com.gnoemes.shikimori.entity.rates.domain.RateStatus
import com.gnoemes.shikimori.ui.components.ShikimoriImage

@Composable
fun CalendarScreen(holder: CalendarStateHolder, modifier: Modifier = Modifier) {
    val state by holder.state.collectAsState()
    var query by remember { mutableStateOf("") }

    Column(modifier.fillMaxSize()) {
        OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    holder.onQueryChanged(it)
                },
                modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text(stringResource(R.string.calendar_search_hint)) },
                singleLine = true
        )
        Column(
                modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
        ) {
            when (val current = state) {
                CalendarUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(top = 32.dp))
                CalendarUiState.NetworkError -> NetworkErrorContent(onRetry = holder::load)
                is CalendarUiState.Content -> GroupsContent(current.groups, onAnimeClicked = holder::onAnimeClicked)
            }
        }
    }
}

@Composable
private fun GroupsContent(groups: List<CalendarViewModel>, onAnimeClicked: (Long) -> Unit) {
    if (groups.isEmpty()) {
        Column(
                modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
        ) {
            Text(
                    text = stringResource(R.string.calendar_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                    text = stringResource(R.string.calendar_empty_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
            )
        }
        return
    }

    LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        items(groups, key = { it.date }) { group ->
            Column(Modifier.fillMaxWidth()) {
                Text(
                        text = group.date,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 16.dp)
                )
                LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(group.items, key = { it.id }) { item ->
                        AnimeCard(item, onClick = { onAnimeClicked(item.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimeCard(item: CalendarAnimeItem, onClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme

    Column(
            modifier = Modifier
                    .width(128.dp)
                    .clickable(onClick = onClick),
            horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                elevation = CardDefaults.cardElevation(0.dp)
        ) {
            Box {
                ShikimoriImage(
                        url = item.image.original,
                        contentDescription = stringResource(R.string.description_anime_cover),
                        modifier = Modifier.size(width = 128.dp, height = 160.dp)
                )
                if (item.status != null) {
                    Icon(
                            painter = painterResource(rateIcon(item.status)),
                            contentDescription = null,
                            tint = colorScheme.onPrimary,
                            modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(32.dp)
                                    .background(colorScheme.primary, CircleShape)
                                    .padding(6.dp)
                    )
                }
                if (item.isLast) {
                    Text(
                            text = stringResource(R.string.calendar_season_end).uppercase(),
                            fontSize = 10.sp,
                            color = Color.White,
                            modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .background(Color(0xDE000000), RoundedCornerShape(topEnd = 8.dp))
                                    .padding(start = 7.dp, top = 5.dp, end = 5.dp, bottom = 5.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
                text = item.name,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(3.dp))
        Text(
                text = item.description.toAnnotatedString(),
                fontSize = 10.sp,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun NetworkErrorContent(onRetry: () -> Unit) {
    Column(
            modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
    ) {
        Text(
                text = stringResource(R.string.common_error_message_without_pull),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text(stringResource(R.string.common_repeat))
        }
    }
}

private fun rateIcon(status: RateStatus): Int = when (status) {
    RateStatus.WATCHING -> R.drawable.ic_play_rate
    RateStatus.PLANNED -> R.drawable.ic_planned
    RateStatus.REWATCHING -> R.drawable.ic_replay
    RateStatus.COMPLETED -> R.drawable.ic_check
    RateStatus.ON_HOLD -> R.drawable.ic_pause_rate
    RateStatus.DROPPED -> R.drawable.ic_close
}

private fun CharSequence.toAnnotatedString(): AnnotatedString {
    if (this !is Spanned) return AnnotatedString(toString())
    val raw = toString()
    return buildAnnotatedString {
        append(raw)
        getSpans<ForegroundColorSpan>().forEach { span ->
            val start = getSpanStart(span)
            val end = getSpanEnd(span)
            if (start >= 0 && end > start && end <= raw.length) {
                addStyle(SpanStyle(color = Color(span.foregroundColor)), start, end)
            }
        }
    }
}