package com.shaawing.betterthannothing.ui.components

import androidx.compose.animation.core.Animatable
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.shaawing.betterthannothing.R
import kotlinx.coroutines.delay
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shaawing.betterthannothing.data.DayLog
import com.shaawing.betterthannothing.data.LogKind
import com.shaawing.betterthannothing.data.TrophyMetal
import com.shaawing.betterthannothing.ui.theme.Diner
import com.shaawing.betterthannothing.ui.theme.DinerColors
import com.shaawing.betterthannothing.units.formatShortDate
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class TrophyStyle {
    /** A day with any log. */
    Earned,

    /** A day whose run hit a streak milestone: star on the cup, ketchup base. */
    Milestone,

    /** A past day with no logs. */
    Missed,

    /** Today, not logged yet: up for grabs. */
    Pending,
}

// Trophy geometry on a 24-unit grid (same as the mockups and launcher icon).
private fun path(d: String) = PathParser().parsePathString(d).toPath()
private val Cup by lazy { path("M7 4h10v5a5 5 0 0 1-10 0V4z") }
private val Stem by lazy { path("M10 14h4v4h-4z") }
private val Base by lazy { path("M7 19h10v2H7z") }
private val Handles by lazy { path("M7 6H4a3 3 0 0 0 3 4M17 6h3a3 3 0 0 1-3 4") }
private val ClassicOutline by lazy { path("M7 4h10v5a5 5 0 0 1-10 0V4zM10 14h4v4h-4zM7 19h10v2H7z") }
private val Shine by lazy { path("M9.3 5.8v2.6") }
private val CupStar by lazy { starPath(cx = 12f, cy = 8.3f, outer = 2.5f, inner = 1.05f) }

/** Metals are the same in every theme so bronze/silver/gold always read as such. */
private val Bronze = Color(0xFFCD8A4E)
private val Silver = Color(0xFFC7CDD6)
private val Gold = Color(0xFFEDB33C)
private val Cream = Color(0xFFFFF8EC)

private fun starPath(cx: Float, cy: Float, outer: Float, inner: Float, points: Int = 5): Path = Path().apply {
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outer else inner
        val a = -PI / 2 + i * PI / points
        val x = cx + (r * cos(a)).toFloat()
        val y = cy + (r * sin(a)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** Cup colour: bronze for 1 kind logged, silver for 2, gold for all 3; theme mustard when unspecified. */
fun trophyMetalColor(kinds: Set<LogKind>, c: DinerColors): Color = when (TrophyMetal.of(kinds)) {
    null -> c.mustard
    TrophyMetal.Bronze -> Bronze
    TrophyMetal.Silver -> Silver
    TrophyMetal.Gold -> Gold
}

/**
 * Draws a trophy in a [box]-sized square at the current origin (default: the whole canvas).
 * Its metal shows how many kinds were logged ([kinds]): bronze 1, silver 2, gold 3; empty =
 * the classic mustard trophy. *Which* kinds is shown separately by [KindSticker]s.
 * [strokeUnits] is outline width in 24-grid units.
 * [outline] edges the filled metal shapes: dark in every theme so the metals read.
 * [lines] draws the free-standing handles and must contrast with whatever is *behind*
 * the trophy: ink on the page, light on the dark celebration, dark on a mustard badge.
 */
fun DrawScope.drawTrophy(
    style: TrophyStyle,
    c: DinerColors,
    strokeUnits: Float = 1.8f,
    box: Float = size.minDimension,
    lines: Color = c.ink,
    kinds: Set<LogKind> = emptySet(),
    outline: Color = c.onAccent,
) {
    scale(scale = box / 24f, pivot = Offset.Zero) {
        if (style == TrophyStyle.Missed || style == TrophyStyle.Pending) {
            drawPath(
                ClassicOutline,
                if (style == TrophyStyle.Pending) c.mustard else c.dashed,
                style = Stroke(
                    width = if (style == TrophyStyle.Pending) 1.8f else 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 2f)),
                ),
            )
            return@scale
        }
        val metal = trophyMetalColor(kinds, c)
        val line = Stroke(width = strokeUnits, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun filled(p: Path) {
            drawPath(p, metal)
            drawPath(p, outline, style = line)
        }
        drawPath(Handles, lines, style = line)
        filled(Stem)
        filled(Base)
        filled(Cup)
        if (style == TrophyStyle.Milestone) {
            drawPath(CupStar, Cream)
            drawPath(CupStar, outline, style = Stroke(width = strokeUnits * 0.45f, join = StrokeJoin.Round))
        } else {
            drawPath(Shine, Cream, style = Stroke(width = strokeUnits * 0.7f, cap = StrokeCap.Round))
        }
    }
}

@Composable
fun TrophyIcon(
    style: TrophyStyle,
    modifier: Modifier = Modifier.size(30.dp),
    strokeUnits: Float = 1.8f,
    /** Free-standing strokes; see [drawTrophy]. Ink suits the normal page background. */
    lines: Color = Diner.colors.ink,
    kinds: Set<LogKind> = emptySet(),
) {
    val c = Diner.colors
    Canvas(modifier) { drawTrophy(style, c, strokeUnits, lines = lines, kinds = kinds) }
}

/** Same icon and colour as the kind's log button on Today, so the mapping is obvious. */
private data class KindLook(@DrawableRes val icon: Int, val fill: Color, val onFill: Color)

@Composable
private fun lookFor(kind: LogKind): KindLook {
    val c = Diner.colors
    return when (kind) {
        LogKind.Food -> KindLook(R.drawable.ic_food, c.ketchupStrong, c.onKetchup)
        LogKind.Weight -> KindLook(R.drawable.ic_scale, c.mustard, c.onAccent)
        LogKind.Workout -> KindLook(R.drawable.ic_dumbbell, c.mint, c.onAccent)
    }
}

/** Round sticker for one kind of log: the log button's icon on the log button's colour. */
@Composable
fun KindSticker(kind: LogKind, size: Dp, modifier: Modifier = Modifier) {
    val look = lookFor(kind)
    val edge = (size.value / 11f).coerceIn(1.2f, 3f).dp
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(look.fill)
            .border(edge, Diner.colors.onAccent, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(look.icon), contentDescription = null, tint = look.onFill, modifier = Modifier.size(size * 0.62f))
    }
}

/**
 * A day's trophy: metal = how many kinds were logged, with a sticker per kind in front of its base.
 * [newKind]'s sticker pops in (used when a later log upgrades the trophy).
 */
@Composable
fun LoggedTrophy(
    style: TrophyStyle,
    kinds: Set<LogKind>,
    trophySize: Dp,
    stickerSize: Dp,
    modifier: Modifier = Modifier,
    lines: Color = Diner.colors.ink,
    strokeUnits: Float = 1.8f,
    newKind: LogKind? = null,
) {
    val showStickers = style == TrophyStyle.Earned || style == TrophyStyle.Milestone
    // Fixed footprint, with or without stickers, so trophies line up on the shelf.
    Box(
        modifier
            .width(maxOf(trophySize, stickerSize * 3))
            .height(maxOf(trophySize, trophySize * 0.62f + stickerSize)),
        contentAlignment = Alignment.TopCenter,
    ) {
        TrophyIcon(style, Modifier.size(trophySize), strokeUnits, lines, kinds)
        if (showStickers && kinds.isNotEmpty()) {
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(top = trophySize * 0.62f), // stickers sit over the stem and base
                horizontalArrangement = Arrangement.spacedBy(-stickerSize * 0.18f),
            ) {
                LogKind.entries.filter { it in kinds }.forEach { kind ->
                    val pop = remember { Animatable(if (kind == newKind) 0f else 1f) }
                    LaunchedEffect(kind, newKind) {
                        if (kind == newKind) {
                            delay(450)
                            pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow))
                        }
                    }
                    KindSticker(kind, stickerSize, Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value })
                }
            }
        }
    }
}

/** "food, workout" for screen readers. */
fun describeKinds(kinds: Set<LogKind>): String =
    LogKind.entries.filter { it in kinds }.joinToString(", ") { it.label.lowercase() }

fun DayLog.trophyStyle(): TrophyStyle = when {
    logged && milestone != null -> TrophyStyle.Milestone
    logged -> TrophyStyle.Earned
    isToday -> TrophyStyle.Pending
    else -> TrophyStyle.Missed
}

/** Single-letter day initial. The en-AU locale's narrow names include dots ("Th."). */
private fun dayInitial(day: DayOfWeek): String = when (day) {
    DayOfWeek.MONDAY -> "M"
    DayOfWeek.TUESDAY -> "T"
    DayOfWeek.WEDNESDAY -> "W"
    DayOfWeek.THURSDAY -> "T"
    DayOfWeek.FRIDAY -> "F"
    DayOfWeek.SATURDAY -> "S"
    DayOfWeek.SUNDAY -> "S"
}

/** Rows of 7 trophies on wooden planks, with day initials underneath. Trophies wobble when tapped. */
@Composable
fun TrophyShelf(days: List<DayLog>, modifier: Modifier = Modifier) {
    val c = Diner.colors
    val plank = RoundedCornerShape(4.dp)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        days.chunked(7).forEach { week ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        ShelfTrophy(day, Modifier.weight(1f))
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(plank)
                        .background(c.wood)
                        .border(2.dp, c.ink, plank),
                )
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        Text(
                            text = dayInitial(day.date.dayOfWeek),
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = Diner.type.captionStrong.copy(fontSize = Diner.type.caption.fontSize),
                            color = if (day.isToday) c.ink else c.textMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShelfTrophy(day: DayLog, modifier: Modifier) {
    val c = Diner.colors
    val style = day.trophyStyle()
    val wobble = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val description = buildString {
        append(formatShortDate(day.date))
        append(
            when (style) {
                TrophyStyle.Milestone -> ": ${describeKinds(day.kinds)}, ${day.milestone}-day streak"
                TrophyStyle.Earned -> ": ${describeKinds(day.kinds)}"
                TrophyStyle.Pending -> ": today, up for grabs"
                TrophyStyle.Missed -> ": not logged"
            },
        )
    }

    // Only today's cell runs a (cheap, alpha-only) infinite animation.
    val pulse = if (day.isToday) {
        rememberInfiniteTransition(label = "today").animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "todayPulse",
        ).value
    } else {
        1f
    }

    Box(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.launch {
                    wobble.snapTo(0f)
                    wobble.animateTo(0f, keyframes {
                        durationMillis = 480
                        -14f at 70
                        11f at 170
                        -7f at 270
                        3f at 370
                    })
                }
            }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        LoggedTrophy(
            style,
            kinds = day.kinds,
            trophySize = 34.dp,
            stickerSize = 13.dp, // three fit in a 1/7-width shelf cell on a 360dp phone
            modifier = Modifier
                .graphicsLayer {
                    rotationZ = wobble.value
                    transformOrigin = TransformOrigin(0.5f, 1f) // wobble on its base
                    alpha = if (style == TrophyStyle.Pending) pulse else 1f
                },
        )
        if (day.isToday && day.logged) {
            Sparkle(
                Modifier
                    .size(10.dp)
                    .align(Alignment.TopEnd)
                    .graphicsLayer { alpha = pulse },
            )
        }
    }
}

/** Small four-point twinkle. */
@Composable
fun Sparkle(modifier: Modifier = Modifier, color: Color = Diner.colors.ketchup) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(w / 2, 0f)
            quadraticTo(w / 2, h / 2, w, h / 2)
            quadraticTo(w / 2, h / 2, w / 2, h)
            quadraticTo(w / 2, h / 2, 0f, h / 2)
            quadraticTo(w / 2, h / 2, w / 2, 0f)
            close()
        }
        drawPath(p, color)
    }
}
