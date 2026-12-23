package com.evertrail.mindbuddy.ui

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * Calm motion: one easing family, 150–800ms, no bouncing or parallax.
 * Motion explains a change (enter, press, progress) or breathes very
 * gently in the one signature mark on a screen (sun / sprout). At most
 * one entrance per screen. Everything honours [rememberReducedMotion].
 */
object MindMotion {
    /** The single easing curve for the app (gentle ease-out). */
    val easing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** Sine-like ease for breathing (slow at both ends, never a pulse). */
    val breathEasing: Easing = CubicBezierEasing(0.37f, 0f, 0.63f, 1f)

    const val fastMs = 150       // press feedback, colour changes
    const val standardMs = 240   // entrances, screen/tab change
    const val slowMs = 350       // progress, tick draw
    const val drawMs = 700       // scene path draw-in, count-up, leaf burst
    const val breathMs = 1800    // half-cycle of a breathing mark

    /** Stagger step between siblings in one entrance; total is capped. */
    const val staggerMs = 40
    const val maxStaggerMs = 200
}

/**
 * True when the user has turned animations off system-wide
 * (Settings.Global.ANIMATOR_DURATION_SCALE == 0, e.g. "Remove animations"
 * in accessibility settings). Read once per composition tree entry;
 * entrances, breathing, bursts and count-ups all collapse to static.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * One quiet entrance: fade + 8dp rise. Give siblings increasing [index]
 * (0, 1, 2…) for a small stagger; do not put this on every card.
 */
@Composable
fun Modifier.entrance(index: Int = 0, enabled: Boolean = true): Modifier {
    val reduced = rememberReducedMotion()
    if (!enabled || reduced) return this
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val delay = (index.coerceAtLeast(0) * MindMotion.staggerMs)
        .coerceAtMost(MindMotion.maxStaggerMs)
    val progress by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(
            durationMillis = MindMotion.standardMs,
            delayMillis = delay,
            easing = MindMotion.easing,
        ),
        label = "entrance",
    )
    val risePx = with(LocalDensity.current) { 8.dp.toPx() }
    return this.graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * risePx
    }
}

/** Tiny press scale (0.98) for buttons/rows that own an [InteractionSource]. */
@Composable
fun Modifier.pressFeedback(interactionSource: InteractionSource): Modifier {
    val reduced = rememberReducedMotion()
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) 0.98f else 1f,
        animationSpec = tween(MindMotion.fastMs, easing = MindMotion.easing),
        label = "press",
    )
    return this.graphicsLayer { scaleX = scale; scaleY = scale }
}

/** Animates a 0f–1f progress value with the house easing (for lines/rings). */
@Composable
fun rememberAnimatedProgress(progress: Float): Float {
    val reduced = rememberReducedMotion()
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(MindMotion.slowMs, easing = MindMotion.easing),
        label = "progress",
    )
    return if (reduced) progress.coerceIn(0f, 1f) else animated
}

/**
 * Screen/tab change: crossfade with a slight (16dp) slide in the direction
 * of travel. Wrap the changing content; [targetState] is the screen/tab key.
 * [forward] = moving to a later tab/step.
 */
@Composable
fun <T> CalmCrossfade(
    targetState: T,
    modifier: Modifier = Modifier,
    forward: Boolean = true,
    label: String = "screen",
    content: @Composable (T) -> Unit,
) {
    if (rememberReducedMotion()) {
        Box(modifier) { content(targetState) }
        return
    }
    val slidePx = with(LocalDensity.current) { 16.dp.toPx() }.toInt()
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = {
            val dir = if (forward) 1 else -1
            (fadeIn(tween(MindMotion.standardMs, easing = MindMotion.easing)) +
                slideInHorizontally(
                    tween(MindMotion.standardMs, easing = MindMotion.easing),
                ) { dir * slidePx }) togetherWith
                fadeOut(tween(MindMotion.fastMs, easing = MindMotion.easing))
        },
        label = label,
    ) { state -> content(state) }
}
