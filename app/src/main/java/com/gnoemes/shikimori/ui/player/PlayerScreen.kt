package com.gnoemes.shikimori.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.util.TypedValue
import com.gnoemes.shikimori.R

private const val TOOLBAR_HEIGHT_DP = 56
private const val CONTROL_GAP_DP = 64
private const val PROGRESS_BAR_HEIGHT_DP = 4

@Composable
fun PlayerScreen(
    uiState: PlayerUiState,
    controlsState: PlayerControlsUiState,
    commands: PlayerCommands,
    gestures: PlayerGestureEvents,
    onBack: () -> Unit,
    videoContent: (@Composable () -> Unit)? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        videoContent?.invoke()
        PlayerGestureLayer(gestures = gestures)
        if (controlsState.toolbarVisible) {
            PlayerToolbar(
                uiState = uiState,
                onBack = onBack,
                commands = commands,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding(),
            )
        }
        if (controlsState.controlsVisible) {
            PlayerBottomBar(
                uiState = uiState,
                controlsState = controlsState,
                commands = commands,
                gestures = gestures,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding(),
            )
        }
        PlayerForwardRewind(controlsState = controlsState, label = uiState.forwardRewindLabel)
        PlayerParamChanges(controlsState = controlsState)
        if (controlsState.unlockVisible) {
            FloatingActionButton(
                onClick = commands::unlock,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                containerColor = colorResource(R.color.player_unlock_background),
                contentColor = Color.Black,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_lock_open),
                    contentDescription = null,
                )
            }
        }
    }
}

@Composable
private fun PlayerGestureLayer(gestures: PlayerGestureEvents) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { gestures.onSingleTap() },
                    onDoubleTap = { gestures.onDoubleTap(it.x / size.width) },
                    onLongPress = { gestures.onLongPress(it.x / size.width) },
                )
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { gestures.onDragStart() },
                    onDragEnd = { gestures.onDragEnd() },
                    onVerticalDrag = { change, dragAmount ->
                        gestures.onVerticalDrag(dragAmount, change.position.x / size.width)
                    },
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { gestures.onDragStart() },
                    onDragEnd = { gestures.onDragEnd() },
                    onHorizontalDrag = { change, dragAmount ->
                        gestures.onHorizontalDrag(dragAmount, change.position.x / size.width)
                    },
                )
            },
    )
}

@Composable
private fun PlayerToolbar(
    uiState: PlayerUiState,
    onBack: () -> Unit,
    commands: PlayerCommands,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val speedRates = remember(context) {
        context.resources.getStringArray(R.array.player_speed_rates).toList()
    }
    val controlsColor = colorResource(R.color.player_controls)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(TOOLBAR_HEIGHT_DP.dp)
            .background(
                Brush.verticalGradient(
                    listOf(colorResource(R.color.player_surface), Color.Transparent),
                ),
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back_player),
                contentDescription = null,
                tint = controlsColor,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = uiState.title,
                color = controlsColor,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
            )
            if (uiState.episodeNumber > 0) {
                Text(
                    text = stringResource(R.string.episode_number, uiState.episodeNumber),
                    color = controlsColor,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                )
            }
        }
        SpinnerMenu(
            options = speedRates,
            selected = uiState.speedIndex,
            onSelected = commands::changePlaySpeed,
        )
        if (uiState.resolutions.isNotEmpty()) {
            SpinnerMenu(
                options = uiState.resolutions,
                selected = uiState.selectedResolution,
                onSelected = { commands.selectResolution(uiState.resolutions[it]) },
            )
        }
    }
}

@Composable
private fun SpinnerMenu(
    options: List<String>,
    selected: Int,
    onSelected: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val controlsColor = colorResource(R.color.player_controls)
    Box {
        Text(
            text = options.getOrNull(selected) ?: "",
            color = controlsColor,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .clickable { expanded = true }
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    text = { Text(text = option) },
                    onClick = {
                        expanded = false
                        onSelected(index)
                    },
                )
            }
        }
    }
}

@Composable
private fun PlayerBottomBar(
    uiState: PlayerUiState,
    controlsState: PlayerControlsUiState,
    commands: PlayerCommands,
    gestures: PlayerGestureEvents,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        PlayerProgress(
            uiState = uiState,
            controlsState = controlsState,
            gestures = gestures,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
                onClick = commands::loadPrevEpisode,
                enabled = uiState.prevEnabled,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_prev),
                    contentDescription = null,
                    tint = colorResource(R.color.player_controls),
                )
            }
            Spacer(modifier = Modifier.width(CONTROL_GAP_DP.dp))
            IconButton(onClick = commands::togglePlayPause) {
                val controlsColor = colorResource(R.color.player_controls)
                Icon(
                    painter = painterResource(
                        if (uiState.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
                    ),
                    contentDescription = stringResource(
                        if (uiState.isPlaying) R.string.player_pause else R.string.player_play,
                    ),
                    tint = controlsColor,
                )
            }
            Spacer(modifier = Modifier.width(CONTROL_GAP_DP.dp))
            IconButton(
                onClick = commands::loadNextEpisode,
                enabled = uiState.nextEnabled,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_next),
                    contentDescription = null,
                    tint = colorResource(R.color.player_controls),
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = commands::lock) {
                Icon(
                    painter = painterResource(R.drawable.ic_lock),
                    contentDescription = null,
                    tint = colorResource(R.color.player_controls),
                )
            }
            if (uiState.hasPip) {
                IconButton(onClick = commands::enterPip) {
                    Icon(
                        painter = painterResource(R.drawable.ic_pip),
                        contentDescription = null,
                        tint = colorResource(R.color.player_controls),
                    )
                }
            }
            IconButton(onClick = commands::toggleOrientation) {
                Icon(
                    painter = painterResource(R.drawable.ic_screen_rotation),
                    contentDescription = null,
                    tint = colorResource(R.color.player_controls),
                )
            }
        }
    }
}

@Composable
private fun PlayerProgress(
    uiState: PlayerUiState,
    controlsState: PlayerControlsUiState,
    gestures: PlayerGestureEvents,
    modifier: Modifier = Modifier,
) {
    val playedFraction = if (uiState.durationMs > 0) {
        (uiState.positionMs.toFloat() / uiState.durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }
    val controlsColor = colorResource(R.color.player_controls)
    val playedColor = themeColor(R.attr.colorSecondary)
    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { gestures.onDragStart() },
                    onDragEnd = { gestures.onDragEnd() },
                    onHorizontalDrag = { change, dragAmount ->
                        gestures.onHorizontalDrag(dragAmount, change.position.x / size.width)
                    },
                )
            }
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Column {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = formatTime(uiState.positionMs),
                    color = controlsColor,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = " / ",
                    color = controlsColor,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = formatTime(uiState.durationMs),
                    color = controlsColor,
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(modifier = Modifier.weight(1f))
                controlsState.dragText?.let {
                    Text(
                        text = it,
                        color = controlsColor,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(PROGRESS_BAR_HEIGHT_DP.dp)
                    .background(controlsColor.copy(alpha = 0.4f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(playedFraction)
                        .height(PROGRESS_BAR_HEIGHT_DP.dp)
                        .background(playedColor),
                )
            }
        }
    }
}

@Composable
private fun PlayerForwardRewind(controlsState: PlayerControlsUiState, label: String) {
    val controlsColor = colorResource(R.color.player_controls)
    if (controlsState.forwardVisible) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = BiasAlignment(horizontalBias = 0.6f, verticalBias = 0f),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    painter = painterResource(R.drawable.ic_forward),
                    contentDescription = null,
                    tint = controlsColor,
                )
                Text(text = label, color = controlsColor)
            }
        }
    }
    if (controlsState.rewindVisible) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = BiasAlignment(horizontalBias = -0.6f, verticalBias = 0f),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    painter = painterResource(R.drawable.ic_rewind),
                    contentDescription = null,
                    tint = controlsColor,
                )
                Text(text = label, color = controlsColor)
            }
        }
    }
}

@Composable
private fun PlayerParamChanges(controlsState: PlayerControlsUiState) {
    val text = controlsState.paramText ?: return
    val iconRes = when (controlsState.paramIcon) {
        ParamIcon.BRIGHTNESS -> R.drawable.ic_brightness
        ParamIcon.VOLUME -> R.drawable.ic_volume
        ParamIcon.NONE -> null
    }
    val controlsColor = colorResource(R.color.player_controls)
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = BiasAlignment(horizontalBias = 0f, verticalBias = -0.5f),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .background(
                    color = colorResource(R.color.player_levels_background),
                    shape = RoundedCornerShape(24.dp),
                )
                .padding(12.dp),
        ) {
            iconRes?.let {
                Icon(
                    painter = painterResource(it),
                    contentDescription = null,
                    tint = controlsColor,
                    modifier = Modifier.size(24.dp),
                )
            }
            Text(
                text = text,
                color = controlsColor,
                fontSize = 20.sp,
            )
        }
    }
}

@Composable
private fun themeColor(attr: Int): Color {
    val context = LocalContext.current
    return remember(context) {
        val typed = TypedValue()
        context.theme.resolveAttribute(attr, typed, true)
        Color(typed.data)
    }
}

private fun formatTime(millis: Long): String = "%d:%02d".format(millis / 60000, (millis / 1000) % 60)