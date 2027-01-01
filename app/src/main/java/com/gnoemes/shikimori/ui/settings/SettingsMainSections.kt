package com.gnoemes.shikimori.ui.settings

import android.graphics.Typeface
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.text.HtmlCompat
import androidx.core.text.getSpans
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.rates.domain.RateSwipeAction
import com.gnoemes.shikimori.entity.series.domain.PlayerType
import com.gnoemes.shikimori.entity.series.domain.TranslationType

@Composable
internal fun RootScreen(holder: SettingsStateHolder) {
    PreferenceRow(
        stringResource(R.string.settings_general),
        stringResource(R.string.settings_general_summary),
        R.drawable.icon_app_setting,
        true,
        holder::openGeneral,
    )
    PreferenceRow(
        stringResource(R.string.settings_anime),
        stringResource(R.string.settings_anime_summary),
        R.drawable.icon_anime_setting,
        true,
        holder::openAnime,
    )
    PreferenceRow(
        stringResource(R.string.settings_theme),
        stringResource(R.string.settings_theme_summary),
        R.drawable.icon_theme_setting,
        true,
        holder::openTheme,
    )
    DonationGroup(holder)
}

@Composable
private fun DonationGroup(holder: SettingsStateHolder) {
    val context = LocalContext.current
    val title = remember(context) { context.getText(R.string.settings_donation_title).toAnnotatedString() }
    val message = remember(context) { HtmlCompat.fromHtml(context.getString(R.string.settings_donation_message), HtmlCompat.FROM_HTML_MODE_LEGACY).toAnnotatedString() }

    Card(
        Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        shape = RoundedCornerShape(4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            Modifier
                .clickable { holder.onDonationClicked() }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(message, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { holder.onDonationClicked() }) {
                Icon(painterResource(R.drawable.ic_wallet), null, tint = MaterialTheme.colorScheme.primary)
            }
        }
        HorizontalDivider()
        PreferenceRow(stringResource(R.string.settings_about_send_title), null, R.drawable.icon_github_setting, true, holder::onFeedbackClicked)
        PreferenceRow(stringResource(R.string.settings_about_forum_title), null, R.drawable.icon_4pda_setting, true, holder::onForumClicked)
        PreferenceRow(stringResource(R.string.settings_club_title), null, R.drawable.icon_shikimori_setting, true, holder::onClubClicked)
    }
}

private fun CharSequence.toAnnotatedString(): AnnotatedString {
    if (this !is Spanned) return AnnotatedString(toString())
    val raw = toString()
    return buildAnnotatedString {
        append(raw)
        getSpans<Any>().forEach { span ->
            val start = getSpanStart(span)
            val end = getSpanEnd(span)
            if (start >= 0 && end > start && end <= raw.length) {
                when (span) {
                    is StyleSpan -> if (span.style == Typeface.BOLD) {
                        addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, end)
                    }
                    is ForegroundColorSpan -> addStyle(SpanStyle(color = Color(span.foregroundColor)), start, end)
                }
            }
        }
    }
}

@Composable
internal fun GeneralScreen(holder: SettingsStateHolder, state: SettingsUiState) {
    var swipeKind by remember { mutableStateOf<SwipeKind?>(null) }

    CategoryHeader(R.string.settings_content)
    SwitchRow(
        R.string.settings_content_naming_title,
        state.romadji,
        true,
        holder::setRomadji,
        R.string.settings_content_naming_summary_on,
        R.string.settings_content_naming_summary_off,
    )
    if (state.r18Visible) {
        SwitchRow(
            R.string.settings_content_allow_r18_title,
            state.r18,
            true,
            holder::setR18,
            R.string.settings_content_allow_r18_summary_on,
            R.string.settings_content_allow_r18_summary_off,
        )
    }
    PreferenceRow(stringResource(R.string.settings_content_download_folder_title), state.downloadFolderSummary, null, true, holder::openFolderPicker)

    CategoryHeader(R.string.settings_statuses)
    SwitchRow(
        R.string.settings_statuses_auto_increment_title,
        state.autoIncrement,
        true,
        holder::setAutoIncrement,
        R.string.settings_statuses_auto_increment_summary_on,
        R.string.settings_statuses_auto_increment_summary_off,
    )
    SwitchRow(
        R.string.settings_statuses_auto_status_title,
        state.autoStatus,
        true,
        holder::setAutoStatus,
        R.string.settings_statuses_auto_status_summary_on,
        R.string.settings_statuses_auto_status_summary_off,
    )
    PreferenceRow(stringResource(R.string.settings_general_rate_swipe_to_left_title), state.leftSwipeSummary, null, true) { swipeKind = SwipeKind.LEFT }
    PreferenceRow(stringResource(R.string.settings_general_rate_swipe_to_right_title), state.rightSwipeSummary, null, true) { swipeKind = SwipeKind.RIGHT }

    CategoryHeader(R.string.settings_system_options)
    SwitchRow(
        R.string.settings_system_check_updates_title,
        state.checkUpdates,
        true,
        holder::setCheckUpdates,
        R.string.settings_system_check_updates_summary_on,
        R.string.settings_system_check_updates_summary_off,
    )
    PreferenceRow(stringResource(R.string.settings_backup_title), null, null, true, holder::openBackup)

    swipeKind?.let { kind ->
        OptionsDialog(
            items = stringArrayResource(R.array.rate_swipe_actions).toList(),
            onPick = { index ->
                val action = RateSwipeAction.values()[index]
                if (kind == SwipeKind.LEFT) holder.setLeftSwipeAction(action) else holder.setRightSwipeAction(action)
                swipeKind = null
            },
            onDismiss = { swipeKind = null },
        )
    }
}

@Composable
internal fun AnimeScreen(holder: SettingsStateHolder, state: SettingsUiState) {
    var translationDialog by remember { mutableStateOf(false) }
    var playerDialog by remember { mutableStateOf(false) }
    var offsetKind by remember { mutableStateOf<OffsetKind?>(null) }

    SwitchRow(R.string.settings_anime_365_title, state.anime365, true, holder::setAnime365, staticSummaryRes = R.string.settings_anime_365_summary)
    SwitchRow(R.string.settings_hide_anime_365_title, state.hideAnime365, true, holder::setHideAnime365)
    PreferenceRow(
        stringResource(R.string.settings_hosting_filter_title),
        stringResource(R.string.settings_hosting_filter_summary),
        null,
        true,
        holder::openHostingFilter,
    )

    CategoryHeader(R.string.settings_authors)
    PreferenceRow(stringResource(R.string.settings_anime_translation_type_title), state.translationSummary, null, true) { translationDialog = true }
    SwitchRow(
        R.string.settings_anime_remember_translation_settings_title,
        state.localTranslation,
        true,
        holder::setLocalTranslation,
        R.string.settings_anime_remember_translation_settings_summary_on,
        R.string.settings_anime_remember_translation_settings_summary_off,
    )

    CategoryHeader(R.string.settings_player)
    PreferenceRow(stringResource(R.string.settings_anime_player_type_title), state.playerSummary, null, true) { playerDialog = true }
    SwitchRow(
        R.string.settings_anime_player_remember_title,
        state.rememberPlayer,
        true,
        holder::setRememberPlayer,
        R.string.settings_anime_player_remember_summary_on,
        R.string.settings_anime_player_remember_summary_off,
    )
    SwitchRow(
        R.string.settings_anime_player_external_quality_title,
        state.bestExternalQuality,
        true,
        holder::setBestExternalQuality,
        R.string.settings_anime_player_external_quality_summary_on,
        R.string.settings_anime_player_external_quality_summary_off,
    )

    CategoryHeader(R.string.settings_player_embedded)
    SwitchRow(
        R.string.settings_player_orientation_title,
        state.openLandscape,
        true,
        holder::setOpenLandscape,
        R.string.settings_player_orientation_summary_on,
        R.string.settings_player_orientation_summary_off,
    )
    if (state.pipSupported) {
        SwitchRow(
            R.string.settings_player_pip_title,
            state.autoPip,
            true,
            holder::setAutoPip,
            R.string.settings_player_pip_summary_on,
            R.string.settings_player_pip_summary_off,
        )
    }
    SwitchRow(R.string.settings_player_gestures_title, state.gesturesEnabled, true, holder::setGestures)
    SwitchRow(
        R.string.settings_player_gestures_offset_title,
        state.forwardRewindSlide,
        !state.gesturesEnabled,
        holder::setForwardRewindSlide,
        R.string.settings_player_gestures_offset_summary_on,
        R.string.settings_player_gestures_offset_summary_off,
    )
    SwitchRow(
        R.string.settings_player_gestures_controls_title,
        state.volumeBrightness,
        state.forwardRewindSlide,
        holder::setVolumeBrightness,
        R.string.settings_player_gestures_controls_summary_on,
        R.string.settings_player_gestures_controls_summary_off,
    )
    SwitchRow(
        R.string.settings_player_gestures_controls_inverted_title,
        state.invertAreas,
        state.volumeBrightness,
        holder::setInvertAreas,
        R.string.settings_player_gestures_controls_inverted_summary_on,
        R.string.settings_player_gestures_controls_inverted_summary_off,
    )
    val offsetRowsEnabled = state.gesturesEnabled && !state.forwardRewindSlide
    PreferenceRow(stringResource(R.string.settings_player_gestures_offset_small_title), state.offsetSmallSummary, null, offsetRowsEnabled) { offsetKind = OffsetKind.SMALL }
    PreferenceRow(stringResource(R.string.settings_player_gestures_offset_big_title), state.offsetBigSummary, null, offsetRowsEnabled) { offsetKind = OffsetKind.BIG }
    SwitchRow(
        R.string.settings_player_gestures_zoom_type_title,
        state.zoomProportional,
        state.gesturesEnabled,
        holder::setZoomProportional,
        R.string.settings_player_gestures_zoom_type_on,
        R.string.settings_player_gestures_zoom_type_off,
    )

    if (translationDialog) {
        OptionsDialog(
            title = stringResource(R.string.settings_anime_translation_type_title),
            items = stringArrayResource(R.array.translation_types).toList(),
            onPick = { index ->
                holder.setTranslationType(TranslationType.values()[index])
                translationDialog = false
            },
            onDismiss = { translationDialog = false },
        )
    }
    if (playerDialog) {
        OptionsDialog(
            title = stringResource(R.string.settings_anime_player_type_title),
            items = stringArrayResource(R.array.players).toList(),
            onPick = { index ->
                holder.setPlayerType(PlayerType.values()[index])
                playerDialog = false
            },
            onDismiss = { playerDialog = false },
        )
    }
    offsetKind?.let { kind ->
        if (kind == OffsetKind.SMALL) {
            NumberDialog(
                message = stringResource(R.string.settings_player_gestures_offset_small_validation_error),
                prefill = state.offsetSmallSeconds,
                range = 5..30,
                onAccept = { holder.setOffsetSmall(it) },
                onDismiss = { offsetKind = null },
            )
        } else {
            NumberDialog(
                message = stringResource(R.string.settings_player_gestures_offset_big_validation_error),
                prefill = state.offsetBigSeconds,
                range = 80..180,
                onAccept = { holder.setOffsetBig(it) },
                onDismiss = { offsetKind = null },
            )
        }
    }
}