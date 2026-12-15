package com.shaawing.betterthannothing.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shaawing.betterthannothing.data.StreakTier
import com.shaawing.betterthannothing.ui.theme.Diner
import com.shaawing.betterthannothing.ui.theme.DinerColors

// Flame geometry on a 24-unit grid.
private val FlameOuter by lazy {
    PathParser().parsePathString(
        "M12 2C13.5 5.5 18 8 18 13.5A6 6 0 0 1 6 13.5C6 10.5 7.5 9 8.5 7.5C9 9.5 10 10.5 11 10.5C10.5 7.5 11 4.5 12 2Z",
    ).toPath()
}
private val FlameInner by lazy {
    PathParser().parsePathString(
        "M12 10.5C13.2 12.2 15.2 13.4 15.2 16A3.2 3.2 0 0 1 8.8 16C8.8 14.4 9.8 13.4 10.4 12.6C10.9 13.5 11.5 13.9 12 13.9C11.8 12.8 11.8 11.6 12 10.5Z",
    ).toPath()
}
private val FlameCore by lazy {
    PathParser().parsePathString("M12 14.2C12.8 15.2 13.4 15.8 13.4 16.8A1.4 1.4 0 0 1 10.6 16.8C10.6 15.9 11.4 15.2 12 14.2Z").toPath()
}

/** Visual recipe per tier: every step up adds something. */
private data class TierLook(
    val container: Color,
    val outline: Color,
    val outlineWidth: Dp,
    val number: Color,
    val text: Color,
    val icon: Dp,
    val sparkles: Int,
    val sparkleColor: Color,
    val flicker: Boolean,
    val rays: Color?,
)

private fun lookFor(tier: StreakTier, c: DinerColors): TierLook = when (tier) {
    StreakTier.None, StreakTier.Spark -> TierLook(c.surface, c.ink, 2.dp, c.ink, c.ink, 18.dp, 0, c.mustard, false, null)
    StreakTier.Flame -> TierLook(c.mustard, c.ink, 2.dp, c.onAccent, c.onAccent, 20.dp, 0, c.ketchup, false, null)
    StreakTier.Blaze -> TierLook(c.ketchupStrong, c.ink, 2.dp, c.onKetchup, c.onKetchup, 22.dp, 1, c.mustard, false, null)
    StreakTier.Bonfire -> TierLook(c.navBackground, c.mustard, 2.dp, c.mustard, c.onNavSelected, 24.dp, 2, c.mustard, true, null)
    StreakTier.Inferno -> TierLook(c.navBackground, c.mustard, 2.5.dp, c.mustard, c.onNavSelected, 26.dp, 2, c.mustard, true, c.mustard)
    StreakTier.Legend -> TierLook(c.mustard, c.ink, 2.5.dp, c.onAccent, c.onAccent, 28.dp, 3, c.ketchup, true, c.ketchup)
}

/** The flame itself; more layers at higher tiers. */
@Composable
fun FlameIcon(tier: StreakTier, modifier: Modifier = Modifier) {
    val c = Diner.colors
    Canvas(modifier) {
        val outline = Stroke(width = 1.5f, join = StrokeJoin.Round)
        scale(scale = size.minDimension / 24f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            if (tier >= StreakTier.Bonfire) {
                // A smaller second flame behind and to the left.
                translate(left = -4.5f, top = 4f) {
                    scale(0.62f, pivot = androidx.compose.ui.geometry.Offset(12f, 22f)) {
                        drawPath(FlameOuter, c.mustard)
                        drawPath(FlameOuter, c.onAccent, style = outline)
                    }
                }
            }
            drawPath(FlameOuter, if (tier <= StreakTier.Spark) c.mustard else c.ketchup)
            if (tier >= StreakTier.Flame) drawPath(FlameInner, c.mustard)
            if (tier >= StreakTier.Bonfire) drawPath(FlameCore, Color(0xFFFFF8EC))
            drawPath(FlameOuter, c.onAccent, style = outline)
        }
    }
}

/**
 * "4-day streak" with the number front and centre, styled by tier.
 * [atRisk] fades it while today is still unlogged. [scale] enlarges it (celebration).
 */
@Composable
fun StreakBadge(
    streak: Int,
    modifier: Modifier = Modifier,
    atRisk: Boolean = false,
    scale: Float = 1f,
    /** Inside another pill (the combined Today badge): no own outline or rounding; the flame bounces instead. */
    embedded: Boolean = false,
) {
    val tier = StreakTier.of(streak)
    if (tier == StreakTier.None) return
    val c = Diner.colors
    val t = Diner.type
    val look = lookFor(tier, c)
    val reduceMotion = rememberReduceMotion()
    val animate = !reduceMotion && !atRisk

    // Bounce when the streak grows.
    val bump = remember { Animatable(1f) }
    var lastStreak by remember { mutableIntStateOf(streak) }
    LaunchedEffect(streak) {
        if (streak > lastStreak && !reduceMotion) {
            bump.snapTo(1.25f)
            bump.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow))
        }
        lastStreak = streak
    }

    val infinite = rememberInfiniteTransition(label = "streak")
    val flicker = if (look.flicker && animate) {
        infinite.animateFloat(0.92f, 1.06f, infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "flicker").value
    } else {
        1f
    }
    val spin = if (look.rays != null && animate) {
        infinite.animateFloat(0f, 360f, infiniteRepeatable(tween(9_000, easing = LinearEasing)), label = "rays").value
    } else {
        0f
    }
    val twinkle = if (look.sparkles > 0 && animate) {
        infinite.animateFloat(0.3f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "twinkle").value
    } else {
        1f
    }

    val shell = if (embedded) {
        Modifier.background(look.container)
    } else {
        Modifier
            .graphicsLayer {
                alpha = if (atRisk) 0.55f else 1f
                scaleX = bump.value
                scaleY = bump.value
            }
            .clip(CircleShape)
            .background(look.container)
            .border(look.outlineWidth, look.outline, CircleShape)
    }
    Row(
        modifier = modifier
            .then(shell)
            .padding(start = (if (embedded) 8.dp else 6.dp) * scale, end = 12.dp * scale, top = 2.dp * scale, bottom = 2.dp * scale)
            .semantics(mergeDescendants = true) {
                contentDescription = "$streak-day streak" + if (atRisk) ", log today to keep it" else ""
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp * scale),
    ) {
        val iconBump = if (embedded) Modifier.graphicsLayer { scaleX = bump.value; scaleY = bump.value } else Modifier
        Box(Modifier.size(look.icon * scale + 6.dp).then(iconBump), contentAlignment = Alignment.Center) {
            look.rays?.let { rayColor ->
                Canvas(
                    Modifier
                        .size(look.icon * scale + 6.dp)
                        .graphicsLayer { rotationZ = spin },
                ) {
                    val rays = 12
                    val sweep = 360f / rays
                    for (i in 0 until rays step 2) {
                        drawArc(rayColor.copy(alpha = 0.45f), i * sweep, sweep, useCenter = true)
                    }
                }
            }
            FlameIcon(
                tier,
                Modifier
                    .size(look.icon * scale)
                    .graphicsLayer {
                        scaleY = flicker
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    },
            )
            repeat(look.sparkles) { i ->
                Sparkle(
                    color = look.sparkleColor,
                    modifier = Modifier
                        .size((7 - i).dp * scale)
                        .align(if (i % 2 == 0) Alignment.TopEnd else Alignment.BottomStart)
                        .offset(x = if (i == 2) (-2).dp else 0.dp)
                        .graphicsLayer { alpha = if (i % 2 == 0) twinkle else 1.3f - twinkle },
                )
            }
        }
        // One text run so the big number and "-day streak" share a baseline with no gap.
        Text(
            buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        fontFamily = t.cardTitle.fontFamily,
                        fontWeight = t.cardTitle.fontWeight,
                        fontSize = 20.sp * scale,
                        color = look.number,
                    ),
                ) { append("$streak") }
                append("-day streak")
            },
            style = t.captionStrong.copy(fontSize = t.captionStrong.fontSize * scale),
            color = look.text,
        )
    }
}
