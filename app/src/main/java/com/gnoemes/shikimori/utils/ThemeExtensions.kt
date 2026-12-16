package com.gnoemes.shikimori.utils

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.util.Log
import androidx.annotation.StyleRes
import androidx.appcompat.view.ContextThemeWrapper
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.app.domain.AppearanceResolver
import com.gnoemes.shikimori.entity.app.domain.AscentTheme
import com.gnoemes.shikimori.entity.app.domain.Constants
import com.gnoemes.shikimori.entity.app.domain.Palette
import com.gnoemes.shikimori.entity.app.domain.PaletteVariant
import com.gnoemes.shikimori.entity.app.domain.ResolvedAppearance
import com.gnoemes.shikimori.entity.app.domain.Theme
import com.gnoemes.shikimori.entity.app.domain.ThemeExtras
import com.google.android.material.R as MaterialR
import com.google.android.material.color.DynamicColors
import com.google.android.material.color.DynamicColorsOptions
import org.joda.time.Duration
import org.joda.time.LocalTime

private fun Context.parsedTheme(): Theme? {
    val themeIndex = getThemeSharedPreferences().getInt(ThemeExtras.THEME_KEY, Theme.DEFAULT.index)
    return Theme.values().find { it.index == themeIndex }
}

private fun Context.parsedNightTheme(): Theme? {
    val themeIndex = getThemeSharedPreferences().getInt(ThemeExtras.NIGHT_THEME_KEY, Constants.NO_ID.toInt())
    return Theme.values().find { it.index == themeIndex }
}

private fun Context.parsedAscent(): AscentTheme {
    val ascentIndex = getThemeSharedPreferences().getInt(ThemeExtras.ASCENT_KEY, AscentTheme.AUTO.index)
    return AscentTheme.values().find { it.index == ascentIndex } ?: AscentTheme.AUTO
}

private fun themeStyle(theme: Theme): Int = when (theme) {
    Theme.DEFAULT -> R.style.ShikimoriAppTheme_Default
    Theme.DARK -> R.style.ShikimoriAppTheme_Dark
    Theme.AMOLED -> R.style.ShikimoriAppTheme_Amoled
}

private fun ascentStyle(ascent: AscentTheme, light: Boolean): Int = when (ascent) {
    AscentTheme.RED -> if (light) R.style.AscentStyle_Red_Light else R.style.AscentStyle_Red
    AscentTheme.ORANGE -> if (light) R.style.AscentStyle_Orange_Light else R.style.AscentStyle_Orange
    AscentTheme.YELLOW -> if (light) R.style.AscentStyle_Yellow_Light else R.style.AscentStyle_Yellow
    AscentTheme.GREEN -> if (light) R.style.AscentStyle_Green_Light else R.style.AscentStyle_Green
    AscentTheme.CYAN -> if (light) R.style.AscentStyle_Cyan_Light else R.style.AscentStyle_Cyan
    AscentTheme.BLUE -> if (light) R.style.AscentStyle_Blue_Light else R.style.AscentStyle_Blue
    AscentTheme.PURPLE -> if (light) R.style.AscentStyle_Purple_Light else R.style.AscentStyle_Purple
    AscentTheme.AUTO -> R.style.AscentStyle_Auto
}

fun Context.resolveAppearance(): ResolvedAppearance = AppearanceResolver.resolve(
    theme = parsedTheme() ?: Theme.DEFAULT,
    nightTheme = parsedNightTheme(),
    isNightTime = isNightTime,
    ascent = parsedAscent(),
    dynamicColorsSupported = DynamicColors.isDynamicColorAvailable(),
)

private fun dynamicOverlay(resolved: ResolvedAppearance): Int = when {
    resolved.palette is Palette.Dynamic &&
            (resolved.palette as Palette.Dynamic).variant == PaletteVariant.DARK ->
        MaterialR.style.ThemeOverlay_Material3_DynamicColors_Dark
    else -> MaterialR.style.ThemeOverlay_Material3_DynamicColors_Light
}

var Context.getCurrentTheme: Int
    get() = themeStyle(parsedTheme() ?: Theme.DEFAULT)
    set(value) = getThemeSharedPreferences().putInt(ThemeExtras.THEME_KEY, value)

var Context.getCurrentNightTheme: Int
    get() = parsedNightTheme()?.let(::themeStyle) ?: Constants.NO_ID.toInt()
    set(value) = getThemeSharedPreferences().putInt(ThemeExtras.NIGHT_THEME_KEY, value)

var Context.getCurrentAscentTheme: Int
    get() = ascentStyle(parsedAscent(), resolveAppearance().theme == Theme.DEFAULT)
    set(value) = getThemeSharedPreferences().putInt(ThemeExtras.ASCENT_KEY, value)

var Context.getNightThemeStartTime: LocalTime
    get() = LocalTime(getThemeSharedPreferences().getInt(ThemeExtras.NIGHT_THEME_START_KEY, LocalTime(20, 0, 0, 0).millisOfDay).toLong())
    set(value) = getThemeSharedPreferences().putInt(ThemeExtras.NIGHT_THEME_START_KEY, value.millisOfDay)

var Context.getNightThemeEndTime: LocalTime
    get() = LocalTime(getThemeSharedPreferences().getInt(ThemeExtras.NIGHT_THEME_END_KEY, LocalTime(8, 0, 0, 0).millisOfDay).toLong())
    set(value) = getThemeSharedPreferences().putInt(ThemeExtras.NIGHT_THEME_END_KEY, value.millisOfDay)

val Context.isNightTime: Boolean
    get() {
        val now = LocalTime.now()
        val startTime = getNightThemeStartTime
        val endTime = getNightThemeEndTime
        return if (startTime.isBefore(endTime)) startTime.isBeforeOrEqual(now) && now.isBeforeOrEqual(endTime)
        else startTime.isBeforeOrEqual(now) && now.isBeforeOrEqual(LocalTime(23, 59, 59, 999)) || LocalTime.MIDNIGHT.isBeforeOrEqual(now) && now.isBeforeOrEqual(endTime)
    }

fun Context.getThemeSharedPreferences(): SharedPreferences {
    return getSharedPreferences(packageName + "_theme" + "preferences", Context.MODE_PRIVATE)
}

fun Activity.setTheme(recreationRunnable: Runnable? = null) {
    val resolved = resolveAppearance()
    setTheme(themeStyle(resolved.theme))

    if (parsedNightTheme() != null) scheduleNightTheme(recreationRunnable)

    when {
        resolved.ascent != AscentTheme.AUTO ->
            theme.applyStyle(ascentStyle(resolved.ascent, resolved.theme == Theme.DEFAULT), true)
        resolved.palette is Palette.Dynamic -> applyDynamicPalette(resolved)
    }
}

private fun Activity.applyDynamicPalette(resolved: ResolvedAppearance) {
    DynamicColors.applyToActivityIfAvailable(
        this,
        DynamicColorsOptions.Builder().setThemeOverlay(dynamicOverlay(resolved)).build()
    )
    if (resolved.theme == Theme.AMOLED) theme.applyStyle(R.style.ThemeOverlay_Shikimori_AmoledSurfaces, true)
}

val themeHandler: Handler by lazy { Handler() }

fun Activity.scheduleNightTheme(runnable: Runnable?) {
    if (runnable == null) return
    val now = LocalTime.now()
    val startTime = getNightThemeStartTime
    val endTime = getNightThemeEndTime
    val lastDayTime = LocalTime(23, 59, 59, 999)
    val delayMills =
            if (isNightTime) {
                if (endTime.isBefore(now)) lastDayTime.millisOfDay - now.millisOfDay + endTime.millisOfDay
                else endTime.millisOfDay - now.millisOfDay
            } else {
                if (startTime.isBefore(now)) lastDayTime.millisOfDay - now.millisOfDay + startTime.millisOfDay
                else startTime.millisOfDay - now.millisOfDay
            }
    Log.i("NIGHT_THEME_KEY", "mills: $delayMills human: ${Duration.millis(delayMills.toLong())}")
    themeHandler.postDelayed(runnable, delayMills.toLong())
}

fun Context.wrapTheme(@StyleRes style: Int): ContextThemeWrapper {
    val resolved = resolveAppearance()
    val themed = ContextThemeWrapper(ContextThemeWrapper(this, style), themeStyle(resolved.theme))
    return when {
        resolved.ascent != AscentTheme.AUTO -> {
            themed.theme.applyStyle(ascentStyle(resolved.ascent, resolved.theme == Theme.DEFAULT), true)
            themed
        }

        resolved.palette is Palette.Dynamic -> {
            val dynamic = DynamicColors.wrapContextIfAvailable(themed, dynamicOverlay(resolved))
            if (dynamic is ContextThemeWrapper) {
                if (resolved.theme == Theme.AMOLED) dynamic.theme.applyStyle(R.style.ThemeOverlay_Shikimori_AmoledSurfaces, true)
                dynamic
            } else {
                themed
            }
        }

        else -> themed
    }
}