package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.model.ColorPalette
import com.example.model.ThemeMode

@Composable
private fun animColor(target: Color): Color {
    return animateColorAsState(
        targetValue = target,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "themeColor",
    ).value
}

@Composable
fun animateColorScheme(target: ColorScheme): ColorScheme {
    return target.copy(
        primary = animColor(target.primary),
        onPrimary = animColor(target.onPrimary),
        primaryContainer = animColor(target.primaryContainer),
        onPrimaryContainer = animColor(target.onPrimaryContainer),
        secondary = animColor(target.secondary),
        onSecondary = animColor(target.onSecondary),
        secondaryContainer = animColor(target.secondaryContainer),
        onSecondaryContainer = animColor(target.onSecondaryContainer),
        tertiary = animColor(target.tertiary),
        onTertiary = animColor(target.onTertiary),
        tertiaryContainer = animColor(target.tertiaryContainer),
        onTertiaryContainer = animColor(target.onTertiaryContainer),
        background = animColor(target.background),
        onBackground = animColor(target.onBackground),
        surface = animColor(target.surface),
        onSurface = animColor(target.onSurface),
        surfaceVariant = animColor(target.surfaceVariant),
        onSurfaceVariant = animColor(target.onSurfaceVariant),
        surfaceContainerLowest = animColor(target.surfaceContainerLowest),
        surfaceContainerLow = animColor(target.surfaceContainerLow),
        surfaceContainer = animColor(target.surfaceContainer),
        surfaceContainerHigh = animColor(target.surfaceContainerHigh),
        surfaceContainerHighest = animColor(target.surfaceContainerHighest),
        outline = animColor(target.outline),
        outlineVariant = animColor(target.outlineVariant),
    )
}

fun resolveStaticPalette(palette: ColorPalette, darkTheme: Boolean): ColorScheme = when (palette) {
    ColorPalette.SOLAR_EMBER -> if (darkTheme) SolarDarkScheme else SolarLightScheme
    ColorPalette.ALPINE_MINT -> if (darkTheme) MintDarkScheme else MintLightScheme
    ColorPalette.ROSE_QUARTZ -> if (darkTheme) RoseDarkScheme else RoseLightScheme
    ColorPalette.NOCTURNE_COBALT -> if (darkTheme) CobaltDarkScheme else CobaltLightScheme
}

@Composable
fun FormaTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    palette: ColorPalette = ColorPalette.NOCTURNE_COBALT,
    useDynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val rawScheme = if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        resolveStaticPalette(palette, darkTheme)
    }

    val animatedScheme = animateColorScheme(rawScheme)

    MaterialTheme(
        colorScheme = animatedScheme,
        typography = FormaTypography,
        content = content,
    )
}
