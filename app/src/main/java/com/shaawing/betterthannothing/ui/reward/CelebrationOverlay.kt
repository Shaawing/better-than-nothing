package com.shaawing.betterthannothing.ui.reward

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shaawing.betterthannothing.data.LogKind
import com.shaawing.betterthannothing.data.RewardCopy
import com.shaawing.betterthannothing.data.StreakTier
import com.shaawing.betterthannothing.ui.components.StreakBadge
import com.shaawing.betterthannothing.ui.components.LoggedTrophy
import com.shaawing.betterthannothing.ui.components.rememberReduceMotion
import com.shaawing.betterthannothing.ui.components.TrophyStyle
import com.shaawing.betterthannothing.ui.theme.Diner
import com.shaawing.betterthannothing.ui.theme.DinerDimens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** The first-log-of-the-day moment. */
data class Celebration(
    val copy: RewardCopy,
    val streak: Int,
    val milestone: Boolean,
    /** What's been logged today: the trophy shows it (cutlery, dumbbells, scale; bronze/silver/gold). */
    val kinds: Set<LogKind> = setOf(LogKind.Food),
    /** For upgrades: the kind just added, whose sticker pops on. */
    val newKind: LogKind? = null,
)

private const val HOLD_MS = 2_600L
private const val CONFETTI_SECONDS = 1.7f
private const val GRAVITY_DP = 1_500f

private class Particle(
    val vx: Float, // dp/s
    val vy: Float,
    val spin: Float, // deg/s
    val angle: Float,
    val color: Color,
    val w: Float, // dp
    val h: Float,
)

/**
 * Full-screen celebration: trophy drops in on a spinning diner sunburst, confetti
 * bursts as it lands, then it fades away by itself (or on tap). Everything is drawn
 * on canvases with transforms and alpha only, with no blur, so it stays smooth.
 */
@Composable
fun CelebrationOverlay(celebration: Celebration, onDone: () -> Unit) {
    val c = Diner.colors
    val t = Diner.type
    val view = LocalView.current
    val reduceMotion = rememberReduceMotion()
    val scope = rememberCoroutineScope()

    val fade = remember { Animatable(0f) }
    val drop = remember { Animatable(if (reduceMotion) 0f else 1f) } // 1 = above screen, 0 = landed
    val confetti = remember { Animatable(0f) }
    var origin by remember { mutableStateOf(Offset.Unspecified) }
    var closing by remember { mutableStateOf(false) }
    val confettiColors = listOf(c.ketchup, c.mustard, c.mint, c.onKetchup, c.mustard)
    val particles = remember {
        val count = 60 + StreakTier.of(celebration.streak).ordinal * 16 // more confetti for bigger streaks
        makeParticles(Random(System.nanoTime()), confettiColors, count)
    }

    fun close() {
        if (closing) return
        closing = true
        scope.launch {
            fade.animateTo(0f, tween(200))
            onDone()
        }
    }

    LaunchedEffect(Unit) {
        launch { fade.animateTo(1f, tween(180)) }
        if (!reduceMotion) {
            launch { drop.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)) }
            delay(240) // roughly when the trophy first hits bottom
            confirmHaptic(view)
            launch { confetti.animateTo(1f, tween((CONFETTI_SECONDS * 1000).toInt(), easing = LinearEasing)) }
        } else {
            confirmHaptic(view)
        }
        delay(HOLD_MS)
        close()
    }

    val spin by rememberInfiniteTransition(label = "sunburst").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(24_000, easing = LinearEasing)),
        label = "sunburstSpin",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fade.value }
            .background(c.scrim.copy(alpha = 0.96f)) // near-solid: nothing behind competes with the moment
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() }
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = "${celebration.copy.title} ${celebration.copy.line}"
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            Box(Modifier.size(300.dp), contentAlignment = Alignment.Center) {
                Sunburst(
                    Modifier
                        .size(300.dp)
                        .graphicsLayer { rotationZ = if (reduceMotion) 0f else spin },
                )
                LoggedTrophy(
                    style = if (celebration.milestone) TrophyStyle.Milestone else TrophyStyle.Earned,
                    kinds = celebration.kinds,
                    trophySize = 150.dp,
                    stickerSize = 46.dp,
                    lines = c.onScrim, // light handles on the dark backdrop
                    strokeUnits = 1.1f,
                    newKind = celebration.newKind,
                    modifier = Modifier
                        .onGloballyPositioned { origin = it.boundsInRoot().center }
                        .graphicsLayer {
                            translationY = -drop.value * 700.dp.toPx()
                            rotationZ = drop.value * -25f
                        },
                )
            }
            Text(
                celebration.copy.title,
                style = t.screenTitle.copy(fontSize = t.screenTitle.fontSize * 1.1f),
                color = c.onScrim,
                textAlign = TextAlign.Center,
            )
            Text(
                celebration.copy.line,
                style = t.body.copy(fontSize = t.bodyStrong.fontSize * 1.15f),
                color = c.navInactive,
                textAlign = TextAlign.Center,
            )
            if (celebration.streak >= 2) {
                StreakBadge(celebration.streak, scale = 1.3f, modifier = Modifier.padding(top = 6.dp))
            }
            Text(
                "Tap anywhere",
                style = t.caption,
                color = c.dashed,
                modifier = Modifier.padding(top = 18.dp),
            )
        }

        if (!reduceMotion) {
            Confetti(particles, origin, confetti.value, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun Sunburst(modifier: Modifier) {
    val c = Diner.colors
    Canvas(modifier) {
        val rays = 16
        val sweep = 360f / rays
        for (i in 0 until rays step 2) {
            drawArc(
                color = c.mustard.copy(alpha = 0.22f),
                startAngle = i * sweep,
                sweepAngle = sweep,
                useCenter = true,
            )
        }
        drawCircle(c.mustard.copy(alpha = 0.18f), radius = size.minDimension * 0.3f)
    }
}

@Composable
private fun Confetti(particles: List<Particle>, origin: Offset, progress: Float, modifier: Modifier) {
    Canvas(modifier) {
        if (origin == Offset.Unspecified || progress <= 0f || progress >= 1f) return@Canvas
        val secs = progress * CONFETTI_SECONDS
        val fadeOut = if (progress > 0.7f) (1f - progress) / 0.3f else 1f
        val px = density
        particles.forEach { p ->
            val x = origin.x + p.vx * secs * px
            val y = origin.y + (p.vy * secs + 0.5f * GRAVITY_DP * secs * secs) * px
            rotate(degrees = p.angle + p.spin * secs, pivot = Offset(x, y)) {
                drawRect(
                    color = p.color.copy(alpha = fadeOut),
                    topLeft = Offset(x - p.w * px / 2, y - p.h * px / 2),
                    size = Size(p.w * px, p.h * px),
                )
            }
        }
    }
}

private fun makeParticles(rnd: Random, colors: List<Color>, count: Int): List<Particle> = List(count) {
    val angle = Math.toRadians(rnd.nextDouble(-165.0, -15.0)) // upward fan
    val speed = rnd.nextDouble(420.0, 1_050.0).toFloat()
    Particle(
        vx = (cos(angle) * speed).toFloat(),
        vy = (sin(angle) * speed).toFloat(),
        spin = rnd.nextDouble(-720.0, 720.0).toFloat(),
        angle = rnd.nextFloat() * 360f,
        color = colors[rnd.nextInt(colors.size)],
        w = rnd.nextDouble(5.0, 9.0).toFloat(),
        h = rnd.nextDouble(9.0, 15.0).toFloat(),
    )
}

private fun confirmHaptic(view: View) {
    view.performHapticFeedback(
        if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS,
    )
}
