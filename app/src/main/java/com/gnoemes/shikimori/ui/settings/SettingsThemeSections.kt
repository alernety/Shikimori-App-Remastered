package com.gnoemes.shikimori.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.app.domain.AscentTheme
import com.gnoemes.shikimori.entity.app.domain.Theme

@Composable
internal fun ThemeScreen(holder: SettingsStateHolder, state: SettingsUiState) {
    var timeSlot by remember { mutableStateOf<TimeSlot?>(null) }

    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ThemeTile(
            modifier = Modifier.weight(1f),
            previewRes = R.drawable.ic_theme_default,
            previewTint = colorResource(R.color.default_colorOnSurface),
            isDay = state.theme == Theme.DEFAULT,
            isNight = state.nightTheme == Theme.DEFAULT,
            onClick = { holder.selectTheme(Theme.DEFAULT) },
        )
        ThemeTile(
            modifier = Modifier.weight(1f),
            previewRes = R.drawable.ic_theme_dark,
            previewTint = colorResource(R.color.dark_colorOnSurface),
            isDay = state.theme == Theme.DARK,
            isNight = state.nightTheme == Theme.DARK,
            onClick = { holder.selectTheme(Theme.DARK) },
            onLongClick = { holder.toggleNightTheme(Theme.DARK) },
        )
        ThemeTile(
            modifier = Modifier.weight(1f),
            previewRes = R.drawable.ic_theme_amoled,
            previewTint = colorResource(R.color.amoled_colorOnSurface),
            isDay = state.theme == Theme.AMOLED,
            isNight = state.nightTheme == Theme.AMOLED,
            onClick = { holder.selectTheme(Theme.AMOLED) },
            onLongClick = { holder.toggleNightTheme(Theme.AMOLED) },
        )
    }

    Text(
        stringResource(if (state.nightTheme != null) R.string.settings_theme_night_mode_schedule_title else R.string.settings_theme_night_mode_title),
        Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (state.nightTheme != null) {
        PreferenceRow(stringResource(R.string.settings_theme_night_mode_schedule_start_title), formatTime(state.nightStartMillis), null, true) { timeSlot = TimeSlot.START }
        PreferenceRow(stringResource(R.string.settings_theme_night_mode_schedule_end_title), formatTime(state.nightEndMillis), null, true) { timeSlot = TimeSlot.END }
    }

    Text(
        stringResource(R.string.settings_theme_ascent_title),
        Modifier.padding(start = 16.dp, top = 24.dp),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.primary,
    )

    Row(
        Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AscentChip(
            selected = state.ascent == AscentTheme.AUTO,
            background = MaterialTheme.colorScheme.surfaceVariant,
            icon = painterResource(R.drawable.ic_auto_palette),
            iconTint = MaterialTheme.colorScheme.primary,
            onClick = { holder.selectAscent(AscentTheme.AUTO) },
        )
        AscentTheme.values().filter { it != AscentTheme.AUTO }.forEach { ascent ->
            AscentChip(
                selected = state.ascent == ascent,
                background = colorResource(ascent.colorRes()),
                onClick = { holder.selectAscent(ascent) },
            )
        }
    }

    if (state.ascent == AscentTheme.AUTO) {
        Text(
            stringResource(R.string.settings_theme_ascent_auto_summary),
            Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.primary,
        )
    }

    timeSlot?.let { slot ->
        TimeDialog(
            initialMillis = if (slot == TimeSlot.START) state.nightStartMillis else state.nightEndMillis,
            onAccept = { millis ->
                if (slot == TimeSlot.START) holder.setNightStartTime(millis) else holder.setNightEndTime(millis)
                timeSlot = null
            },
            onDismiss = { timeSlot = null },
        )
    }
}

@Composable
private fun ThemeTile(
    modifier: Modifier = Modifier,
    previewRes: Int,
    previewTint: Color,
    isDay: Boolean,
    isNight: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    Box(
        modifier
            .padding(horizontal = 4.dp)
            .then(
                if (onLongClick != null) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(onTap = { onClick() }, onLongPress = { onLongClick() })
                    }
                } else {
                    Modifier.clickable(onClick = onClick)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painterResource(previewRes),
                stringResource(R.string.description_theme_preview),
                tint = Color.Unspecified,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    isNight -> Icon(
                        painterResource(R.drawable.ic_moon),
                        stringResource(R.string.description_theme_status),
                        tint = previewTint,
                        modifier = Modifier.size(16.dp),
                    )

                    isDay -> Icon(
                        painterResource(R.drawable.ic_sun),
                        stringResource(R.string.description_theme_status),
                        tint = previewTint,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AscentChip(
    selected: Boolean,
    background: Color,
    onClick: () -> Unit,
    icon: Painter? = null,
    iconTint: Color = Color.Unspecified,
) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(background)
            .border(
                width = if (selected) 2.dp else 0.dp,
                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
internal fun HostingFilterScreen(holder: SettingsStateHolder, state: SettingsUiState) {
    var showAdd by remember { mutableStateOf(false) }
    var deleteDomain by remember { mutableStateOf<String?>(null) }

    if (state.hostings.isEmpty()) {
        Text(
            stringResource(R.string.settings_hosting_filter_empty),
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 24.dp),
            textAlign = TextAlign.Center,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    state.hostings.forEach { item ->
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { holder.toggleHosting(item.domain, !item.hidden) }
                .padding(start = 8.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = item.hidden, onCheckedChange = null)
            Text(
                item.domain,
                Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (item.canDelete) {
                IconButton(onClick = { deleteDomain = item.domain }) {
                    Icon(painterResource(R.drawable.ic_delete_outline), stringResource(R.string.settings_hosting_filter_delete))
                }
            }
        }
    }
    OutlinedButton(
        onClick = { showAdd = true },
        Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .heightIn(min = 48.dp),
    ) {
        Text(stringResource(R.string.settings_hosting_filter_add), fontSize = 14.sp)
    }

    if (showAdd) {
        AddHostingDialog(onAdd = { input -> holder.addHosting(input) }, onDismiss = { showAdd = false })
    }
    deleteDomain?.let { domain ->
        AlertDialog(
            onDismissRequest = { deleteDomain = null },
            title = { Text(stringResource(R.string.settings_hosting_filter_delete)) },
            text = { Text(stringResource(R.string.settings_hosting_filter_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    holder.deleteHosting(domain)
                    deleteDomain = null
                }) { Text(stringResource(R.string.settings_hosting_filter_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteDomain = null }) { Text(stringResource(R.string.common_cancel)) }
            },
        )
    }
}