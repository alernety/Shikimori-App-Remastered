package com.gnoemes.shikimori.ui.settings

import com.gnoemes.shikimori.entity.app.domain.AscentTheme
import com.gnoemes.shikimori.entity.app.domain.Theme
import org.joda.time.LocalTime

enum class SettingsDestination {
    ROOT,
    GENERAL,
    ANIME,
    THEME,
    HOSTING_FILTER,
}

sealed interface SettingsEvent {
    data class OpenWeb(val url: String) : SettingsEvent
    object OpenFolderPicker : SettingsEvent
    object Anime365Auth : SettingsEvent
    object ShowChangelog : SettingsEvent
    object ShowBackup : SettingsEvent
}

data class HostingItem(
    val domain: String,
    val hidden: Boolean,
    val canDelete: Boolean,
)

data class SettingsUiState(
    val destination: SettingsDestination = SettingsDestination.ROOT,
    val version: String = "",
    val hasUpdate: Boolean = false,
    val romadji: Boolean = true,
    val r18Visible: Boolean = false,
    val r18: Boolean = false,
    val downloadFolderSummary: String = "",
    val autoIncrement: Boolean = true,
    val autoStatus: Boolean = true,
    val leftSwipeSummary: String = "",
    val rightSwipeSummary: String = "",
    val checkUpdates: Boolean = true,
    val anime365: Boolean = false,
    val hideAnime365: Boolean = false,
    val translationSummary: String = "",
    val localTranslation: Boolean = true,
    val playerSummary: String = "",
    val rememberPlayer: Boolean = true,
    val bestExternalQuality: Boolean = false,
    val openLandscape: Boolean = true,
    val autoPip: Boolean = true,
    val pipSupported: Boolean = true,
    val gesturesEnabled: Boolean = true,
    val forwardRewindSlide: Boolean = false,
    val volumeBrightness: Boolean = true,
    val invertAreas: Boolean = false,
    val offsetSmallSummary: String = "",
    val offsetBigSummary: String = "",
    val offsetSmallSeconds: Int = 10,
    val offsetBigSeconds: Int = 90,
    val zoomProportional: Boolean = true,
    val theme: Theme = Theme.DEFAULT,
    val nightTheme: Theme? = null,
    val nightStartMillis: Int = LocalTime(20, 0, 0, 0).millisOfDay,
    val nightEndMillis: Int = LocalTime(8, 0, 0, 0).millisOfDay,
    val ascent: AscentTheme = AscentTheme.AUTO,
    val hostings: List<HostingItem> = emptyList(),
)