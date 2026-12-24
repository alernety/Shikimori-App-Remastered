package com.gnoemes.shikimori.ui.settings

import android.content.Context
import android.os.Build
import com.gnoemes.shikimori.BuildConfig
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.app.domain.AscentTheme
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.app.domain.SettingsExtras
import com.gnoemes.shikimori.entity.app.domain.Theme
import com.gnoemes.shikimori.entity.app.domain.ThemeExtras
import com.gnoemes.shikimori.entity.rates.domain.RateSwipeAction
import com.gnoemes.shikimori.entity.series.domain.PlayerType
import com.gnoemes.shikimori.entity.series.domain.TranslationType
import com.gnoemes.shikimori.utils.HostingFilter
import com.gnoemes.shikimori.utils.firstUpperCase
import com.gnoemes.shikimori.utils.getDefaultSharedPreferences
import com.gnoemes.shikimori.utils.getThemeSharedPreferences
import com.gnoemes.shikimori.utils.putBoolean
import com.gnoemes.shikimori.utils.putLong
import com.gnoemes.shikimori.utils.putString
import com.gnoemes.shikimori.utils.putStringSet
import com.gnoemes.shikimori.utils.remove
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import org.joda.time.LocalTime

class SettingsStateHolder(private val context: Context) {

    private val prefs = context.getDefaultSharedPreferences()
    private val userPrefs = context.getSharedPreferences("user_preferences", Context.MODE_PRIVATE)
    private val themePrefs = context.getThemeSharedPreferences()
    private val anime365Key = context.getString(R.string.settings_anime_365_key)

    private val _uiState = MutableStateFlow(readState())
    val uiState: StateFlow<SettingsUiState> = _uiState

    private val _events = MutableSharedFlow<SettingsEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<SettingsEvent> = _events

    fun sync() {
        val token = userPrefs.getString(SettingsExtras.ANIME_365_TOKEN, null)
        prefs.putBoolean(anime365Key, !token.isNullOrBlank())
        _uiState.value = readState().copy(destination = _uiState.value.destination)
    }

    fun openGeneral() = navigate(SettingsDestination.GENERAL)

    fun openAnime() = navigate(SettingsDestination.ANIME)

    fun openTheme() = navigate(SettingsDestination.THEME)

    fun openHostingFilter() = navigate(SettingsDestination.HOSTING_FILTER)

    fun goRoot() = navigate(SettingsDestination.ROOT)

    private fun navigate(destination: SettingsDestination) {
        _uiState.value = _uiState.value.copy(destination = destination)
    }

    fun onVersionClicked() {
        _events.tryEmit(SettingsEvent.ShowChangelog)
    }

    fun onFeedbackClicked() = openWeb(Constants.GITHUB_ISSUES_URL)

    fun onForumClicked() = openWeb(Constants.FOUR_PDA_THEME_URL)

    fun onClubClicked() = openWeb(Constants.APP_CLUB_URL)

    fun onDonationClicked() = openWeb(
        prefs.getString(SettingsExtras.DONATION_LINK, Constants.DEFAULT_DONATION_LINK)
            ?: Constants.DEFAULT_DONATION_LINK,
    )

    private fun openWeb(url: String) {
        _events.tryEmit(SettingsEvent.OpenWeb(url))
    }

    fun setRomadji(enabled: Boolean) {
        prefs.putBoolean(SettingsExtras.IS_ROMADZI_NAMING, enabled)
        sync()
    }

    fun setR18(enabled: Boolean) {
        prefs.putBoolean(SettingsExtras.ALLOW_R18_CONTENT, enabled)
        sync()
    }

    fun openFolderPicker() {
        _events.tryEmit(SettingsEvent.OpenFolderPicker)
    }

    fun setDownloadFolder(path: String) {
        prefs.putString(SettingsExtras.DOWNLOAD_FOLDER, path)
        sync()
    }

    fun setLeftSwipeAction(action: RateSwipeAction) = setSwipe(SettingsExtras.RATE_SWIPE_TO_LEFT_ACTION, action)

    fun setRightSwipeAction(action: RateSwipeAction) = setSwipe(SettingsExtras.RATE_SWIPE_TO_RIGHT_ACTION, action)

    private fun setSwipe(key: String, action: RateSwipeAction) {
        prefs.putString(key, action.name)
        sync()
    }

    fun setAutoIncrement(enabled: Boolean) {
        prefs.putBoolean(SettingsExtras.IS_AUTO_INCREMENT, enabled)
        sync()
    }

    fun setAutoStatus(enabled: Boolean) {
        prefs.putBoolean(SettingsExtras.IS_AUTO_STATUS, enabled)
        sync()
    }

    fun setCheckUpdates(enabled: Boolean) {
        prefs.putBoolean(SettingsExtras.CHECK_UPDATES_ON_START, enabled)
        sync()
    }

    fun openBackup() {
        _events.tryEmit(SettingsEvent.ShowBackup)
    }

    fun setAnime365(enabled: Boolean) {
        if (enabled) {
            _events.tryEmit(SettingsEvent.Anime365Auth)
        } else {
            userPrefs.remove(SettingsExtras.ANIME_365_TOKEN)
            prefs.putBoolean(anime365Key, false)
        }
        sync()
    }

    fun setHideAnime365(enabled: Boolean) {
        prefs.putBoolean(SettingsExtras.HIDE_ANIME_365, enabled)
        sync()
    }

    fun setTranslationType(type: TranslationType) {
        prefs.putString(SettingsExtras.TRANSLATION_TYPE, type.type)
        sync()
    }

    fun setLocalTranslation(enabled: Boolean) {
        prefs.putBoolean(SettingsExtras.IS_USE_LOCAL_TRANSLATION_SETTINGS, enabled)
        sync()
    }

    fun setPlayerType(type: PlayerType) {
        prefs.putString(SettingsExtras.PLAYER_TYPE, type.name)
        sync()
    }

    fun setRememberPlayer(enabled: Boolean) {
        prefs.putBoolean(SettingsExtras.IS_REMEMBER_PLAYER, enabled)
        sync()
    }

    fun setBestExternalQuality(enabled: Boolean) {
        prefs.putBoolean(SettingsExtras.IS_BEST_EXTERNAL_QUALITY, enabled)
        sync()
    }

    fun setOpenLandscape(enabled: Boolean) {
        prefs.putBoolean(SettingsExtras.PLAYER_IS_OPEN_LANDSCAPE, enabled)
        sync()
    }

    fun setAutoPip(enabled: Boolean) {
        prefs.putBoolean(SettingsExtras.PLAYER_IS_AUTO_PIP, enabled)
        sync()
    }

    fun setGestures(enabled: Boolean) {
        prefs.putBoolean(SettingsExtras.PLAYER_IS_GESTURES_ENABLED, enabled)
        sync()
    }

    fun setForwardRewindSlide(enabled: Boolean) {
        if (enabled) {
            prefs.putBoolean(SettingsExtras.PLAYER_IS_VOLUME_BRIGHTNESS_GESTURES_ENABLED, false)
        }
        prefs.putBoolean(SettingsExtras.PLAYER_IS_FORWARD_REWIND_SLIDE, enabled)
        sync()
    }

    fun setVolumeBrightness(enabled: Boolean) {
        prefs.putBoolean(SettingsExtras.PLAYER_IS_VOLUME_BRIGHTNESS_GESTURES_ENABLED, enabled)
        sync()
    }

    fun setInvertAreas(enabled: Boolean) {
        prefs.putBoolean(SettingsExtras.PLAYER_IS_VOLUME_AND_BRIGHTNESS_INVERTED, enabled)
        sync()
    }

    fun setZoomProportional(enabled: Boolean) {
        prefs.putBoolean(SettingsExtras.PLAYER_IS_ZOOM_PROPORTIONAL, enabled)
        sync()
    }

    fun setOffsetSmall(valueSeconds: Int) {
        prefs.putLong(SettingsExtras.PLAYER_FORWARD_REWIND_OFFSET, valueSeconds * 1000L)
        sync()
    }

    fun setOffsetBig(valueSeconds: Int) {
        prefs.putLong(SettingsExtras.PLAYER_FORWARD_REWIND_OFFSET_BIG, valueSeconds * 1000L)
        sync()
    }

    fun selectTheme(theme: Theme) {
        val state = _uiState.value
        _uiState.value = state.copy(
            theme = theme,
            nightTheme = if (state.nightTheme == theme) null else state.nightTheme,
        )
    }

    fun toggleNightTheme(theme: Theme) {
        val state = _uiState.value
        _uiState.value = state.copy(nightTheme = if (state.nightTheme == theme) null else theme)
    }

    fun setNightStartTime(millisOfDay: Int) {
        _uiState.value = _uiState.value.copy(nightStartMillis = millisOfDay)
    }

    fun setNightEndTime(millisOfDay: Int) {
        _uiState.value = _uiState.value.copy(nightEndMillis = millisOfDay)
    }

    fun selectAscent(ascent: AscentTheme) {
        _uiState.value = _uiState.value.copy(ascent = ascent)
    }

    fun saveTheme() {
        val state = _uiState.value
        themePrefs.edit()
            .putInt(ThemeExtras.THEME_KEY, state.theme.index)
            .putInt(ThemeExtras.ASCENT_KEY, state.ascent.index)
            .putInt(ThemeExtras.NIGHT_THEME_KEY, state.nightTheme?.index ?: -1)
            .putInt(ThemeExtras.NIGHT_THEME_START_KEY, state.nightStartMillis)
            .putInt(ThemeExtras.NIGHT_THEME_END_KEY, state.nightEndMillis)
            .apply()
        goRoot()
    }

    fun toggleHosting(domain: String, hide: Boolean) {
        val hidden = hiddenHostings().toMutableSet()
        if (hide) hidden.add(domain) else hidden.remove(domain)
        prefs.putStringSet(SettingsExtras.HIDDEN_HOSTINGS, hidden)
        sync()
    }

    fun addHosting(raw: String): Boolean {
        val domain = HostingFilter.normalize(raw) ?: return false
        prefs.putStringSet(SettingsExtras.MANUAL_HOSTINGS, manualHostings() + domain)
        prefs.putStringSet(SettingsExtras.HIDDEN_HOSTINGS, hiddenHostings() + domain)
        sync()
        return true
    }

    fun deleteHosting(domain: String) {
        prefs.putStringSet(SettingsExtras.MANUAL_HOSTINGS, manualHostings() - domain)
        prefs.putStringSet(SettingsExtras.HIDDEN_HOSTINGS, hiddenHostings() - domain)
        sync()
    }

    private fun seenHostings(): Set<String> = prefs.getStringSet(SettingsExtras.SEEN_HOSTINGS, emptySet()) ?: emptySet()

    private fun manualHostings(): Set<String> = prefs.getStringSet(SettingsExtras.MANUAL_HOSTINGS, emptySet()) ?: emptySet()

    private fun hiddenHostings(): Set<String> = prefs.getStringSet(SettingsExtras.HIDDEN_HOSTINGS, emptySet()) ?: emptySet()

    private fun readState(): SettingsUiState {
        val folder = prefs.getString(SettingsExtras.DOWNLOAD_FOLDER, "")
        val gestures = prefs.getBoolean(SettingsExtras.PLAYER_IS_GESTURES_ENABLED, true)
        val slide = prefs.getBoolean(SettingsExtras.PLAYER_IS_FORWARD_REWIND_SLIDE, false)
        val offsetSmallMillis = prefs.getLong(SettingsExtras.PLAYER_FORWARD_REWIND_OFFSET, 10000)
        val offsetBigMillis = prefs.getLong(SettingsExtras.PLAYER_FORWARD_REWIND_OFFSET_BIG, 90000)
        val themeIndex = themePrefs.getInt(ThemeExtras.THEME_KEY, Theme.DEFAULT.index)
        val nightIndex = themePrefs.getInt(ThemeExtras.NIGHT_THEME_KEY, -1)
        val ascentIndex = themePrefs.getInt(ThemeExtras.ASCENT_KEY, AscentTheme.AUTO.index)
        val token = userPrefs.getString(SettingsExtras.ANIME_365_TOKEN, null)
        val notSelected = context.getString(R.string.filter_not_selected)
        val hidden = hiddenHostings()
        val seen = seenHostings()
        val all = (seen + manualHostings() + hidden).distinct().sorted()

        return SettingsUiState(
            version = BuildConfig.VERSION_NAME.replace(Regex("[^0-9.]"), ""),
            hasUpdate = prefs.getBoolean(SettingsExtras.NEW_VERSION_AVAILABLE, false),
            romadji = prefs.getBoolean(SettingsExtras.IS_ROMADZI_NAMING, true),
            r18Visible = userPrefs.getLong(SettingsExtras.USER_ID, Constants.NO_ID) != Constants.NO_ID,
            r18 = prefs.getBoolean(SettingsExtras.ALLOW_R18_CONTENT, false),
            downloadFolderSummary = if (folder.isNullOrEmpty()) {
                context.getString(R.string.settings_content_download_folder_summary)
            } else {
                folder
            },
            autoIncrement = prefs.getBoolean(SettingsExtras.IS_AUTO_INCREMENT, true),
            autoStatus = prefs.getBoolean(SettingsExtras.IS_AUTO_STATUS, true),
            leftSwipeSummary = swipeSummary(prefs.getString(SettingsExtras.RATE_SWIPE_TO_LEFT_ACTION, RateSwipeAction.INCREMENT.name)!!),
            rightSwipeSummary = swipeSummary(prefs.getString(SettingsExtras.RATE_SWIPE_TO_RIGHT_ACTION, RateSwipeAction.CHANGE.name)!!),
            checkUpdates = prefs.getBoolean(SettingsExtras.CHECK_UPDATES_ON_START, true),
            anime365 = !token.isNullOrBlank(),
            hideAnime365 = prefs.getBoolean(SettingsExtras.HIDE_ANIME_365, false),
            translationSummary = prefs.getString(SettingsExtras.TRANSLATION_TYPE, notSelected)
                ?.let { value -> TranslationType.values().find { it.isEqualType(value) }?.localizedType }
                ?: notSelected,
            localTranslation = prefs.getBoolean(SettingsExtras.IS_USE_LOCAL_TRANSLATION_SETTINGS, true),
            playerSummary = playerSummary(),
            rememberPlayer = prefs.getBoolean(SettingsExtras.IS_REMEMBER_PLAYER, true),
            bestExternalQuality = prefs.getBoolean(SettingsExtras.IS_BEST_EXTERNAL_QUALITY, false),
            openLandscape = prefs.getBoolean(SettingsExtras.PLAYER_IS_OPEN_LANDSCAPE, true),
            autoPip = prefs.getBoolean(SettingsExtras.PLAYER_IS_AUTO_PIP, true),
            pipSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N,
            gesturesEnabled = gestures,
            forwardRewindSlide = slide,
            volumeBrightness = prefs.getBoolean(SettingsExtras.PLAYER_IS_VOLUME_BRIGHTNESS_GESTURES_ENABLED, true),
            invertAreas = prefs.getBoolean(SettingsExtras.PLAYER_IS_VOLUME_AND_BRIGHTNESS_INVERTED, false),
            offsetSmallSummary = offsetSummary(offsetSmallMillis, gestures, slide, R.string.settings_player_gestures_offset_small_summary_format),
            offsetBigSummary = offsetSummary(offsetBigMillis, gestures, slide, R.string.settings_player_gestures_offset_big_summary_format),
            offsetSmallSeconds = (offsetSmallMillis / 1000).toInt(),
            offsetBigSeconds = (offsetBigMillis / 1000).toInt(),
            zoomProportional = prefs.getBoolean(SettingsExtras.PLAYER_IS_ZOOM_PROPORTIONAL, true),
            theme = Theme.values().find { it.index == themeIndex } ?: Theme.DEFAULT,
            nightTheme = Theme.values().find { it.index == nightIndex },
            nightStartMillis = themePrefs.getInt(ThemeExtras.NIGHT_THEME_START_KEY, LocalTime(20, 0, 0, 0).millisOfDay),
            nightEndMillis = themePrefs.getInt(ThemeExtras.NIGHT_THEME_END_KEY, LocalTime(8, 0, 0, 0).millisOfDay),
            ascent = AscentTheme.values().find { it.index == ascentIndex } ?: AscentTheme.AUTO,
            hostings = all.map { HostingItem(it, hidden.contains(it), !seen.contains(it)) },
        )
    }

    private fun playerSummary(): String {
        val stored = prefs.getString(SettingsExtras.PLAYER_TYPE, PlayerType.EMBEDDED.name)
        val type = PlayerType.values().find { it.name == stored } ?: PlayerType.EMBEDDED
        val localized = when (type) {
            PlayerType.WEB -> context.getString(R.string.player_web)
            PlayerType.EXTERNAL -> context.getString(R.string.player_external)
            else -> context.getString(R.string.player_embedded)
        }
        return localized.firstUpperCase().orEmpty()
    }

    private fun swipeSummary(action: String): String = when (action) {
        RateSwipeAction.INCREMENT.name -> context.getString(R.string.rate_swipe_increment)
        RateSwipeAction.CHANGE.name -> context.getString(R.string.rate_swipe_change)
        RateSwipeAction.ON_HOLD.name -> context.getString(R.string.rate_swipe_hold)
        RateSwipeAction.DROP.name -> context.getString(R.string.rate_swipe_drop)
        else -> context.getString(R.string.rate_swipe_disabled)
    }

    private fun offsetSummary(millis: Long, gestures: Boolean, slide: Boolean, formatRes: Int): String = when {
        gestures && !slide -> String.format(context.getString(formatRes), millis / 1000)
        !gestures -> context.getString(R.string.settings_player_gestures_offset_off)
        else -> context.getString(R.string.settings_player_gestures_offset_small_big_summary_off)
    }
}