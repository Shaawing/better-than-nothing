package com.shaawing.betterthannothing.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

private val DefaultColors = DinerColors()
private val DefaultType = DinerTypography()

private val LocalDinerColors = staticCompositionLocalOf { DefaultColors }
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

/** Access the Diner theme: `Diner.colors.ink`, `Diner.type.hero`. */
object Diner {
    val colors: DinerColors
        @Composable @ReadOnlyComposable get() = LocalDinerColors.current
    val type: DinerTypography
        @Composable @ReadOnlyComposable get() = LocalDinerType.current
}

private val MaterialColors = with(DefaultColors) {
    lightColorScheme(
        primary = ketchupStrong,
        onPrimary = onKetchup,
        secondary = mustard,
        onSecondary = ink,
        tertiary = mint,
        onTertiary = ink,
        background = background,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = surfaceAlt,
        onSurfaceVariant = textMuted,
        outline = ink,
        inverseSurface = ink,
        inverseOnSurface = background,
        inversePrimary = mustard,
    )
}

private val MaterialType = Typography(
    bodyLarge = DefaultType.body,
    bodyMedium = DefaultType.body,
    bodySmall = DefaultType.bodySmall,
    labelLarge = DefaultType.bodyStrong,
)

@Composable
fun BetterThanNothingTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalDinerColors provides DefaultColors,
        LocalDinerType provides DefaultType,
    ) {
        MaterialTheme(colorScheme = MaterialColors, typography = MaterialType, content = content)
    }
}
