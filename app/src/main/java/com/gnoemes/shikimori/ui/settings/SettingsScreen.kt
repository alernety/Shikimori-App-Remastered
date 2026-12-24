@file:OptIn(ExperimentalMaterial3Api::class)

package com.gnoemes.shikimori.ui.settings

import android.widget.ImageView
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.app.domain.AscentTheme
import org.joda.time.LocalTime

internal enum class OffsetKind { SMALL, BIG }

internal enum class SwipeKind { LEFT, RIGHT }

internal enum class TimeSlot { START, END }

@Composable
fun SettingsScreen(holder: SettingsStateHolder) {
    val state by holder.uiState.collectAsState()
    var showHint by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { SettingsTopBar(state, holder, onShowHint = { showHint = true }) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            when (state.destination) {
                SettingsDestination.ROOT -> RootScreen(holder)
                SettingsDestination.GENERAL -> GeneralScreen(holder, state)
                SettingsDestination.ANIME -> AnimeScreen(holder, state)
                SettingsDestination.THEME -> ThemeScreen(holder, state)
                SettingsDestination.HOSTING_FILTER -> HostingFilterScreen(holder, state)
            }
        }
    }

    if (showHint) {
        HostingHintDialog(onDismiss = { showHint = false })
    }
}

@Composable
private fun SettingsTopBar(state: SettingsUiState, holder: SettingsStateHolder, onShowHint: () -> Unit) {
    val titleRes = when (state.destination) {
        SettingsDestination.ROOT -> R.string.more_settings
        SettingsDestination.GENERAL -> R.string.settings_general
        SettingsDestination.ANIME -> R.string.settings_anime
        SettingsDestination.THEME -> R.string.settings_theme
        SettingsDestination.HOSTING_FILTER -> R.string.settings_hosting_filter_title
    }
    val backIcon: (@Composable () -> Unit)? = if (state.destination == SettingsDestination.ROOT) null else {
        {
            IconButton(onClick = { holder.goRoot() }) {
                Icon(painterResource(R.drawable.ic_arrow_back), null)
            }
        }
    }
    TopAppBar(
        title = { Text(stringResource(titleRes)) },
        navigationIcon = backIcon ?: {},
        actions = {
            when (state.destination) {
                SettingsDestination.ROOT -> Row(
                    Modifier
                        .clickable { holder.onVersionClicked() }
                        .padding(end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.hasUpdate) {
                        Icon(
                            painterResource(R.drawable.ic_version_indicator),
                            null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(state.version, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                }

                SettingsDestination.THEME -> IconButton(onClick = { holder.saveTheme() }) {
                    Icon(painterResource(R.drawable.ic_check), stringResource(R.string.common_save))
                }

                SettingsDestination.HOSTING_FILTER -> IconButton(onClick = onShowHint) {
                    Icon(painterResource(R.drawable.ic_info), stringResource(R.string.settings_hosting_filter_hint_title))
                }

                else -> {}
            }
        },
    )
}

@Composable
internal fun PreferenceRow(
    title: String,
    summary: String?,
    icon: Int? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled && onClick != null) { onClick?.invoke() }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            AndroidView(
                modifier = Modifier
                    .padding(start = 16.dp, end = 8.dp)
                    .size(40.dp),
                factory = { ctx ->
                    ImageView(ctx).apply {
                        setImageResource(icon)
                        scaleType = ImageView.ScaleType.CENTER_INSIDE
                    }
                },
            )
        }
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
            if (summary != null) {
                Text(
                    summary,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
internal fun SwitchRow(
    titleRes: Int,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    summaryOnRes: Int = 0,
    summaryOffRes: Int = 0,
    staticSummaryRes: Int = 0,
) {
    val summaryRes = when {
        summaryOnRes != 0 && summaryOffRes != 0 -> if (checked) summaryOnRes else summaryOffRes
        staticSummaryRes != 0 -> staticSummaryRes
        else -> 0
    }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(titleRes), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
            if (summaryRes != 0) {
                Text(
                    stringResource(summaryRes),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@Composable
internal fun CategoryHeader(titleRes: Int) {
    Text(
        stringResource(titleRes),
        Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.primary,
    )
}

internal fun formatTime(millis: Int): String = LocalTime.MIDNIGHT.plusMillis(millis).toString("HH:mm")

internal fun AscentTheme.colorRes(): Int = when (this) {
    AscentTheme.RED -> R.color.colorSecondary_red
    AscentTheme.ORANGE -> R.color.colorSecondary_orange
    AscentTheme.YELLOW -> R.color.colorSecondary_yellow
    AscentTheme.GREEN -> R.color.colorSecondary_green
    AscentTheme.CYAN -> R.color.colorSecondary_cyan
    AscentTheme.BLUE -> R.color.colorSecondary_blue
    AscentTheme.PURPLE -> R.color.colorSecondary_purple
    AscentTheme.AUTO -> R.color.colorSecondary_purple
}