package com.shaawing.betterthannothing.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/** The colour themes the user can pick. Stored by [name], so never rename a constant. */
enum class AppTheme(val label: String, val tagline: String, val colors: DinerColors) {
    Diner("Diner", "Cream, ketchup and mustard. The classic booth.", DinerPalette),
    LateNight("Late Night", "Same diner, after closing. Easy on the eyes.", LateNightPalette),
    Milkshake("Milkshake", "Strawberry, banana, pistachio. Extra sprinkles.", MilkshakePalette),
    Seaside("Seaside", "Sand, sea and a sunburnt kiosk.", SeasidePalette),
    ;

    companion object {
        val Default = LateNight // dark by default (the user's call, 16 Dec 2026)
        fun fromName(name: String?): AppTheme? = entries.firstOrNull { it.name == name }
    }
}

private val DefaultType = DinerTypography()

private val LocalDinerColors = staticCompositionLocalOf { DinerPalette }
private val LocalDinerType = staticCompositionLocalOf { DefaultType }

/** Shape and spacing tokens. Keep in sync with CLAUDE.md. */
object DinerDimens {
    val outline = 2.dp
    val shadow = 4.dp
    val buttonShadow = 3.dp
    val cardRadius = 24.dp
    val smallCardRadius = 20.dp
    val buttonRadius = 18.dp
    val screenPadding = 20.dp
    val sectionGap = 16.dp
}

/** Access the theme: `Diner.colors.ink`, `Diner.type.hero`. */
object Diner {
    val colors: DinerColors
        @Composable @ReadOnlyComposable get() = LocalDinerColors.current
    val type: DinerTypography
        @Composable @ReadOnlyComposable get() = LocalDinerType.current
}

private fun materialColorsFor(c: DinerColors) = if (c.isDark) {
    darkColorScheme(
        primary = c.ketchupStrong, onPrimary = c.onKetchup,
        secondary = c.mustard, onSecondary = c.onAccent,
        tertiary = c.mint, onTertiary = c.onAccent,
        background = c.background, onBackground = c.ink,
        surface = c.surface, onSurface = c.ink,
        surfaceVariant = c.surfaceAlt, onSurfaceVariant = c.textMuted,
        outline = c.ink,
        inverseSurface = c.navBackground, inverseOnSurface = c.onNavSelected, inversePrimary = c.mustard,
    )
} else {
    lightColorScheme(
        primary = c.ketchupStrong, onPrimary = c.onKetchup,
        secondary = c.mustard, onSecondary = c.onAccent,
        tertiary = c.mint, onTertiary = c.onAccent,
        background = c.background, onBackground = c.ink,
        surface = c.surface, onSurface = c.ink,
        surfaceVariant = c.surfaceAlt, onSurfaceVariant = c.textMuted,
        outline = c.ink,
        inverseSurface = c.navBackground, inverseOnSurface = c.onNavSelected, inversePrimary = c.mustard,
    )
}

/**
 * Colours the system nav-bar icons for whatever is drawn behind them:
 * our dark bottom bar ([darkBehind] = true) or the screen background.
 */
@Composable
fun SystemNavBarIcons(darkBehind: Boolean) {
    val view = LocalView.current
    val isDark = Diner.colors.isDark
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkBehind && !isDark
        }
    }
}

private val MaterialType = Typography(
    bodyLarge = DefaultType.body,
    bodyMedium = DefaultType.body,
    bodySmall = DefaultType.bodySmall,
    labelLarge = DefaultType.bodyStrong,
)

/** Provides the palette and matches the status-bar icons to it. */
@Composable
fun BetterThanNothingTheme(
    theme: AppTheme = AppTheme.Default,
    content: @Composable () -> Unit,
) {
    val colors = theme.colors
    val material = remember(colors) { materialColorsFor(colors) }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !colors.isDark
        }
    }

    CompositionLocalProvider(
        LocalDinerColors provides colors,
        LocalDinerType provides DefaultType,
    ) {
        MaterialTheme(colorScheme = material, typography = MaterialType, content = content)
    }
}
