package com.gnoemes.shikimori.ui.rates

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.common.domain.Type
import com.gnoemes.shikimori.entity.rates.presentation.RateViewModel
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun RateRow(
    rate: RateViewModel,
    onRateClick: () -> Unit,
    onWatchOnline: () -> Unit,
    onEdit: () -> Unit,
    onPin: () -> Unit,
    onSwiped: (toLeft: Boolean) -> Unit
) {
    val translation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Card(
        onClick = onRateClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rate_row")
            .graphicsLayer { translationX = translation.value }
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            .pointerInput(Unit) {
                var total = 0f
                var fired = false
                detectHorizontalDragGestures(
                    onDragStart = {
                        total = 0f
                        fired = false
                    },
                    onDragEnd = {
                        if (!fired) {
                            total = 0f
                            scope.launch { translation.animateTo(0f) }
                        }
                    },
                    onDragCancel = {
                        total = 0f
                        fired = false
                        scope.launch { translation.animateTo(0f) }
                    }
                ) { _, dragAmount ->
                    if (!fired) {
                        total += dragAmount
                        scope.launch { translation.snapTo(total) }
                        if (abs(total) >= size.width / 2f) {
                            fired = true
                            onSwiped(total < 0)
                            scope.launch {
                                translation.animateTo(
                                    if (total < 0) -size.width.toFloat() else size.width.toFloat()
                                )
                            }
                        }
                    }
                }
            },
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 96.dp, height = 120.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .combinedClickable(onClick = onRateClick, onLongClick = onPin)
            ) {
                AsyncImage(
                    model = rate.image.original ?: rate.image.preview,
                    contentDescription = rate.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (rate.rating != "-") {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .size(24.dp)
                            .background(
                                Color(0xDE000000),
                                RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp, bottomEnd = 8.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = rate.rating.uppercase(),
                            fontSize = 10.sp,
                            color = Color(0xDEFFFFFF)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.weight(1f).height(120.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = rate.name,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = rate.description.toString(),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = rate.progress,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (rate.isPinned) {
                    Image(
                        painter = painterResource(R.drawable.ic_pin_badge),
                        contentDescription = null,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(24.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(start = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RateCircleButton(
                        icon = R.drawable.ic_edit_small,
                        description = stringResource(R.string.rates_edit),
                        onClick = onEdit
                    )
                    if (rate.type == Type.ANIME) {
                        RateCircleButton(
                            icon = R.drawable.ic_play_arrow,
                            description = stringResource(R.string.details_watch_online),
                            onClick = onWatchOnline
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RateCircleButton(icon: Int, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(18.dp)
        )
    }
}
