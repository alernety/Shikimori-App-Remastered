package com.gnoemes.shikimori.ui.theme

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.gnoemes.shikimori.R
import com.gnoemes.shikimori.entity.app.domain.AscentTheme
import com.gnoemes.shikimori.entity.app.domain.Palette
import com.gnoemes.shikimori.entity.app.domain.PaletteVariant
import com.gnoemes.shikimori.entity.app.domain.ResolvedAppearance
import com.gnoemes.shikimori.entity.app.domain.Theme
import com.gnoemes.shikimori.utils.resolveAppearance

val LocalShikimoriColorScheme = staticCompositionLocalOf { lightColorScheme() }

@Composable
fun ShikimoriAppTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val appearance = remember(context) { context.resolveAppearance() }
    val colorScheme = remember(context, appearance) { context.colorSchemeFor(appearance) }
    CompositionLocalProvider(LocalShikimoriColorScheme provides colorScheme) {
        MaterialTheme(colorScheme = colorScheme) {
            // MaterialTheme leaves LocalContentColor unspecified; without this,
            // uncolored Text/Icon outside a Surface draws black on dark themes.
            CompositionLocalProvider(LocalContentColor provides colorScheme.onSurface) {
                content()
            }
        }
    }
}

internal fun Context.colorSchemeFor(appearance: ResolvedAppearance): ColorScheme {
    var scheme = when (val palette = appearance.palette) {
        is Palette.Dynamic -> when (palette.variant) {
            PaletteVariant.LIGHT -> dynamicLightColorScheme(this)
            PaletteVariant.DARK -> dynamicDarkColorScheme(this)
        }
        Palette.SeededStatic -> seedColorScheme(appearance.theme)
    }
    if (appearance.theme == Theme.AMOLED) scheme = amoledSurfaces(scheme)
    if (appearance.ascent != AscentTheme.AUTO) scheme = ascentColors(scheme, appearance.ascent, appearance.theme == Theme.DEFAULT)
    return scheme
}

private fun Context.seedColorScheme(theme: Theme): ColorScheme {
    val dark = theme != Theme.DEFAULT
    fun slot(light: Int, darkRes: Int) = Color(ContextCompat.getColor(this, if (dark) darkRes else light))
    return (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = slot(R.color.seed_light_primary, R.color.seed_dark_primary),
        onPrimary = slot(R.color.seed_light_on_primary, R.color.seed_dark_on_primary),
        primaryContainer = slot(R.color.seed_light_primary_container, R.color.seed_dark_primary_container),
        onPrimaryContainer = slot(R.color.seed_light_on_primary_container, R.color.seed_dark_on_primary_container),
        secondary = slot(R.color.seed_light_secondary, R.color.seed_dark_secondary),
        onSecondary = slot(R.color.seed_light_on_secondary, R.color.seed_dark_on_secondary),
        secondaryContainer = slot(R.color.seed_light_secondary_container, R.color.seed_dark_secondary_container),
        onSecondaryContainer = slot(R.color.seed_light_on_secondary_container, R.color.seed_dark_on_secondary_container),
        tertiary = slot(R.color.seed_light_tertiary, R.color.seed_dark_tertiary),
        onTertiary = slot(R.color.seed_light_on_tertiary, R.color.seed_dark_on_tertiary),
        tertiaryContainer = slot(R.color.seed_light_tertiary_container, R.color.seed_dark_tertiary_container),
        onTertiaryContainer = slot(R.color.seed_light_on_tertiary_container, R.color.seed_dark_on_tertiary_container),
        error = slot(R.color.seed_light_error, R.color.seed_dark_error),
        onError = slot(R.color.seed_light_on_error, R.color.seed_dark_on_error),
        errorContainer = slot(R.color.seed_light_error_container, R.color.seed_dark_error_container),
        onErrorContainer = slot(R.color.seed_light_on_error_container, R.color.seed_dark_on_error_container),
        background = slot(R.color.seed_light_background, R.color.seed_dark_background),
        onBackground = slot(R.color.seed_light_on_surface, R.color.seed_dark_on_surface),
        surface = slot(R.color.seed_light_surface, R.color.seed_dark_surface),
        onSurface = slot(R.color.seed_light_on_surface, R.color.seed_dark_on_surface),
        surfaceVariant = slot(R.color.seed_light_surface_variant, R.color.seed_dark_surface_variant),
        onSurfaceVariant = slot(R.color.seed_light_on_surface_variant, R.color.seed_dark_on_surface_variant),
        inverseSurface = slot(R.color.seed_light_inverse_surface, R.color.seed_dark_inverse_surface),
        inverseOnSurface = slot(R.color.seed_light_inverse_on_surface, R.color.seed_dark_inverse_on_surface),
        inversePrimary = slot(R.color.seed_light_inverse_primary, R.color.seed_dark_inverse_primary),
        outline = slot(R.color.seed_light_outline, R.color.seed_dark_outline),
        outlineVariant = slot(R.color.seed_light_outline_variant, R.color.seed_dark_outline_variant),
        scrim = slot(R.color.seed_light_scrim, R.color.seed_dark_scrim),
        surfaceDim = slot(R.color.seed_light_surface_dim, R.color.seed_dark_surface_dim),
        surfaceBright = slot(R.color.seed_light_surface_bright, R.color.seed_dark_surface_bright),
        surfaceContainerLowest = slot(R.color.seed_light_surface_container_lowest, R.color.seed_dark_surface_container_lowest),
        surfaceContainerLow = slot(R.color.seed_light_surface_container_low, R.color.seed_dark_surface_container_low),
        surfaceContainer = slot(R.color.seed_light_surface_container, R.color.seed_dark_surface_container),
        surfaceContainerHigh = slot(R.color.seed_light_surface_container_high, R.color.seed_dark_surface_container_high),
        surfaceContainerHighest = slot(R.color.seed_light_surface_container_highest, R.color.seed_dark_surface_container_highest),
    )
}

private fun Context.amoledSurfaces(scheme: ColorScheme): ColorScheme {
    val surface = Color(ContextCompat.getColor(this, R.color.amoled_colorSurface))
    return scheme.copy(
        background = Color(ContextCompat.getColor(this, R.color.amoled_colorBackground)),
        onBackground = Color(ContextCompat.getColor(this, R.color.amoled_colorOnBackground)),
        surface = surface,
        onSurface = Color(ContextCompat.getColor(this, R.color.amoled_colorOnSurface)),
        surfaceDim = surface,
        surfaceBright = surface,
        surfaceContainerLowest = surface,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surface,
        surfaceContainerHighest = surface,
    )
}

private fun Context.ascentColors(scheme: ColorScheme, ascent: AscentTheme, light: Boolean): ColorScheme {
    val (hueRes, lightRes) = when (ascent) {
        AscentTheme.RED -> R.color.colorSecondary_red to R.color.colorAccentLight_red
        AscentTheme.ORANGE -> R.color.colorSecondary_orange to R.color.colorAccentLight_orange
        AscentTheme.YELLOW -> R.color.colorSecondary_yellow to R.color.colorAccentLight_yellow
        AscentTheme.GREEN -> R.color.colorSecondary_green to R.color.colorAccentLight_green
        AscentTheme.CYAN -> R.color.colorSecondary_cyan to R.color.colorAccentLight_cyan
        AscentTheme.BLUE -> R.color.colorSecondary_blue to R.color.colorAccentLight_blue
        AscentTheme.PURPLE -> R.color.colorSecondary_purple to R.color.colorAccentLight_purple
        AscentTheme.AUTO -> R.color.colorSecondary_orange to R.color.colorAccentLight_orange
    }
    val hue = Color(ContextCompat.getColor(this, hueRes))
    val primary = if (light) Color(ContextCompat.getColor(this, lightRes)) else hue
    return scheme.copy(
        primary = primary,
        secondary = primary,
        primaryContainer = hue,
        secondaryContainer = hue,
        onPrimaryContainer = Color.Black,
        onSecondaryContainer = Color.Black,
    )
}