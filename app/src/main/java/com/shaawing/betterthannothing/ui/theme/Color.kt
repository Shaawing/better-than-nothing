package com.shaawing.betterthannothing.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * A palette. Token names come from the original Diner theme (ketchup, mustard…) but
 * are roles, not literal colours: in Milkshake, "ketchup" is raspberry. Keep the
 * table in CLAUDE.md in sync.
 */
@Immutable
data class DinerColors(
    val isDark: Boolean = false,
    /** Screen background. */
    val background: Color = Color(0xFFFBF3E4),
    /** Cards. */
    val surface: Color = Color(0xFFFFFDF8),
    /** Plate fill, stat tiles, developer card. */
    val surfaceAlt: Color = Color(0xFFF3E6CF),
    /** Ring/progress tracks, chart gridlines. */
    val track: Color = Color(0xFFEAD9BD),
    /** Main text and outlines. */
    val ink: Color = Color(0xFF2B1D14),
    val textMuted: Color = Color(0xFF7A6555),
    val textBodyMuted: Color = Color(0xFF5C4A3D),
    /** Primary accent for graphics (energy ring). */
    val ketchup: Color = Color(0xFFD6452F),
    /** Primary accent for buttons and accent text (passes 4.5:1 on background). */
    val ketchupStrong: Color = Color(0xFFC23B26),
    val onKetchup: Color = Color(0xFFFFF8EC),
    /** Chart fill under the weight line. */
    val ketchupWash: Color = Color(0xFFF6D9CF),
    /** Secondary accent: trophies, badges, active nav pill. */
    val mustard: Color = Color(0xFFE9A92B),
    /** Tertiary accent: workout button. */
    val mint: Color = Color(0xFF8CC5A8),
    /** Positive trend text and sparklines. */
    val mintStrong: Color = Color(0xFF2F6B52),
    /** Text and icons on mustard or mint. */
    val onAccent: Color = Color(0xFF2B1D14),
    /** Trophy shelf plank. */
    val wood: Color = Color(0xFFB98A5A),
    val dashed: Color = Color(0xFFB79F86),
    /** Solid offset "shadow" under cards and buttons. */
    val shadow: Color = Color(0xFF2B1D14),
    /** Bottom bar and snackbar background. */
    val navBackground: Color = Color(0xFF2B1D14),
    val navInactive: Color = Color(0xFFD9C8B4),
    val onNavSelected: Color = Color(0xFFFBF3E4),
    /** Celebration backdrop and its text. */
    val scrim: Color = Color(0xFF2B1D14),
    val onScrim: Color = Color(0xFFFBF3E4),
)

val DinerPalette = DinerColors(wood = Color(0xFFB9773E))

/** Dark theme: a diner after closing time. */
val LateNightPalette = DinerColors(
    isDark = true,
    background = Color(0xFF17120E),
    surface = Color(0xFF241C16),
    surfaceAlt = Color(0xFF30261E),
    track = Color(0xFF3D3128),
    ink = Color(0xFFF5E9D6),
    textMuted = Color(0xFFB8A48E),
    textBodyMuted = Color(0xFFCDBBA6),
    ketchup = Color(0xFFE5583F),
    ketchupStrong = Color(0xFFE5583F),
    onKetchup = Color(0xFF140E0A),
    ketchupWash = Color(0xFF4A2A22),
    mustard = Color(0xFFEDB03A),
    mint = Color(0xFF8CC5A8),
    mintStrong = Color(0xFF86D4AC),
    onAccent = Color(0xFF140E0A),
    wood = Color(0xFF8A5A30),
    dashed = Color(0xFF7A6857),
    shadow = Color(0xFF050302),
    navBackground = Color(0xFF0D0907),
    navInactive = Color(0xFFA8957F),
    onNavSelected = Color(0xFFF5E9D6),
    scrim = Color(0xFF0D0907),
    onScrim = Color(0xFFF5E9D6),
)

/** Pastel milk bar: strawberry, banana, pistachio. */
val MilkshakePalette = DinerColors(
    background = Color(0xFFFFF0F3),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFFFE0E8),
    track = Color(0xFFF6CCD7),
    ink = Color(0xFF3A1F2B),
    textMuted = Color(0xFF845A6B),
    textBodyMuted = Color(0xFF6A4655),
    ketchup = Color(0xFFE0457B),
    ketchupStrong = Color(0xFFC2306A),
    onKetchup = Color(0xFFFFF5F8),
    ketchupWash = Color(0xFFFAD4E1),
    mustard = Color(0xFFF7D154),
    mint = Color(0xFF9BDCC8),
    mintStrong = Color(0xFF1F7A63),
    onAccent = Color(0xFF3A1F2B),
    wood = Color(0xFFD9A066),
    dashed = Color(0xFFC79BAC),
    shadow = Color(0xFF3A1F2B),
    navBackground = Color(0xFF3A1F2B),
    navInactive = Color(0xFFE3C3CF),
    onNavSelected = Color(0xFFFFF0F3),
    scrim = Color(0xFF3A1F2B),
    onScrim = Color(0xFFFFF0F3),
)

/** Beach kiosk: sand, navy, coral and sea glass. */
val SeasidePalette = DinerColors(
    background = Color(0xFFF5EDDC),
    surface = Color(0xFFFFFCF5),
    surfaceAlt = Color(0xFFE9DEC5),
    track = Color(0xFFDCCFB2),
    ink = Color(0xFF13324A),
    textMuted = Color(0xFF5B6B78),
    textBodyMuted = Color(0xFF3F5262),
    ketchup = Color(0xFFEF6B4D),
    ketchupStrong = Color(0xFFC24A2F),
    onKetchup = Color(0xFFFFF8F0),
    ketchupWash = Color(0xFFF9D9CF),
    mustard = Color(0xFFF4B942),
    mint = Color(0xFF7CCAD0),
    mintStrong = Color(0xFF1D6F74),
    onAccent = Color(0xFF13324A),
    wood = Color(0xFFB98A5A),
    dashed = Color(0xFFA9A08A),
    shadow = Color(0xFF13324A),
    navBackground = Color(0xFF13324A),
    navInactive = Color(0xFFBFD0DA),
    onNavSelected = Color(0xFFF5EDDC),
    scrim = Color(0xFF13324A),
    onScrim = Color(0xFFF5EDDC),
)
