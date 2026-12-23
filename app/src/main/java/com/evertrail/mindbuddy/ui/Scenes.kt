package com.evertrail.mindbuddy.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.evertrail.mindbuddy.ui.theme.Amber
import com.evertrail.mindbuddy.ui.theme.HillFar
import com.evertrail.mindbuddy.ui.theme.HillFarDark
import com.evertrail.mindbuddy.ui.theme.HillMid
import com.evertrail.mindbuddy.ui.theme.HillMidDark
import com.evertrail.mindbuddy.ui.theme.HillNear
import com.evertrail.mindbuddy.ui.theme.HillNearDark
import com.evertrail.mindbuddy.ui.theme.MindTheme
import com.evertrail.mindbuddy.ui.theme.MoonPaper
import com.evertrail.mindbuddy.ui.theme.Paper
import com.evertrail.mindbuddy.ui.theme.PineDeep
import com.evertrail.mindbuddy.ui.theme.Sage
import com.evertrail.mindbuddy.ui.theme.SceneSkyDawn
import com.evertrail.mindbuddy.ui.theme.SceneSkyDay
import com.evertrail.mindbuddy.ui.theme.SceneSkyDusk
import com.evertrail.mindbuddy.ui.theme.SceneSkyNight
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The garden world, drawn flat in Canvas: layered hills, a dotted path,
 * sprouts, one amber sun. This is where the app's richness lives — the
 * chrome around it stays quiet paper, hairlines and sentence case.
 * No gradients, glows or glass; every band is one flat colour, and every
 * animation collapses to static under reduced motion.
 */

// ------------------------------------------------------------------ helpers

/** 0..1 breathing phase (0.5 = rest). Static when disabled/reduced. */
@Composable
private fun rememberBreath(enabled: Boolean): Float {
    val reduced = rememberReducedMotion()
    if (!enabled || reduced) return 0.5f
    val transition = rememberInfiniteTransition(label = "breath")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(MindMotion.breathMs, easing = MindMotion.breathEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breathPhase",
    )
    return phase
}

/** Point on a cubic Bézier at [t]. */
private fun cubicAt(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = 1f - t
    val a = u * u * u
    val b = 3f * u * u * t
    val c = 3f * u * t * t
    val d = t * t * t
    return Offset(
        a * p0.x + b * p1.x + c * p2.x + d * p3.x,
        a * p0.y + b * p1.y + c * p2.y + d * p3.y,
    )
}

/** Evenly spaced points (by arc length) along a sampled polyline. */
private fun spacedPoints(samples: List<Offset>, spacingPx: Float): List<Pair<Offset, Float>> {
    if (samples.size < 2 || spacingPx <= 0f) return emptyList()
    val lengths = FloatArray(samples.size)
    for (i in 1 until samples.size) {
        val dx = samples[i].x - samples[i - 1].x
        val dy = samples[i].y - samples[i - 1].y
        lengths[i] = lengths[i - 1] + sqrt(dx * dx + dy * dy)
    }
    val total = lengths.last()
    if (total <= 0f) return emptyList()
    val out = ArrayList<Pair<Offset, Float>>()
    var target = 0f
    var i = 1
    while (target <= total) {
        while (i < samples.size - 1 && lengths[i] < target) i++
        val seg = lengths[i] - lengths[i - 1]
        val f = if (seg <= 0f) 0f else (target - lengths[i - 1]) / seg
        val p = Offset(
            samples[i - 1].x + (samples[i].x - samples[i - 1].x) * f,
            samples[i - 1].y + (samples[i].y - samples[i - 1].y) * f,
        )
        out += p to (target / total)
        target += spacingPx
    }
    return out
}

/** A hill band: smooth crest through [crests] (fractions of w/h), filled to the bottom. */
private fun DrawScope.drawHill(crests: List<Offset>, color: Color) {
    val w = size.width
    val h = size.height
    val pts = crests.map { Offset(it.x * w, it.y * h) }
    val path = Path().apply {
        moveTo(0f, h)
        lineTo(pts.first().x, pts.first().y)
        for (i in 1 until pts.size) {
            val mid = Offset((pts[i - 1].x + pts[i].x) / 2f, (pts[i - 1].y + pts[i].y) / 2f)
            quadraticTo(pts[i - 1].x, pts[i - 1].y, mid.x, mid.y)
        }
        lineTo(pts.last().x, pts.last().y)
        lineTo(w, h)
        close()
    }
    drawPath(path, color)
}

/** Mini sprout silhouette standing on [base]: stem + two leaves. */
private fun DrawScope.drawSprout(base: Offset, heightPx: Float, color: Color) {
    val stroke = (heightPx * 0.09f).coerceAtLeast(1.2f)
    val top = Offset(base.x, base.y - heightPx)
    drawLine(color, base, top, strokeWidth = stroke, cap = StrokeCap.Round)
    fun leaf(dir: Float, lift: Float, len: Float) {
        val tip = Offset(base.x + dir * len, top.y + heightPx * lift)
        val leaf = Path().apply {
            moveTo(base.x, top.y + heightPx * (lift + 0.28f))
            quadraticTo(base.x + dir * len * 0.9f, top.y + heightPx * lift, tip.x, tip.y)
            quadraticTo(
                base.x + dir * len * 0.25f, top.y + heightPx * (lift + 0.30f),
                base.x, top.y + heightPx * (lift + 0.28f),
            )
            close()
        }
        drawPath(leaf, color)
    }
    leaf(-1f, 0.10f, heightPx * 0.62f)
    leaf(1f, -0.06f, heightPx * 0.72f)
}

/** Round-canopy tree silhouette standing on [base]. */
private fun DrawScope.drawTree(base: Offset, heightPx: Float, color: Color) {
    val trunkW = (heightPx * 0.07f).coerceAtLeast(1.2f)
    drawLine(
        color, base, Offset(base.x, base.y - heightPx * 0.45f),
        strokeWidth = trunkW, cap = StrokeCap.Round,
    )
    val r = heightPx * 0.34f
    val cy = base.y - heightPx * 0.72f
    drawCircle(color, r, Offset(base.x, cy))
    drawCircle(color, r * 0.72f, Offset(base.x - r * 0.75f, cy + r * 0.35f))
    drawCircle(color, r * 0.72f, Offset(base.x + r * 0.75f, cy + r * 0.35f))
}

/** Teardrop leaf centred on [center], pointing up before [rotationDeg]. */
private fun DrawScope.drawLeaf(center: Offset, lengthPx: Float, rotationDeg: Float, color: Color) {
    val s = lengthPx / 2f
    val leaf = Path().apply {
        moveTo(0f, -s)
        quadraticTo(s * 0.85f, -s * 0.1f, 0f, s)
        quadraticTo(-s * 0.85f, -s * 0.1f, 0f, -s)
        close()
    }
    withTransform({
        translate(center.x, center.y)
        rotate(rotationDeg)
    }) {
        drawPath(leaf, color)
        drawLine(
            color.copy(alpha = color.alpha * 0.55f),
            Offset(0f, -s * 0.8f), Offset(0f, s * 0.85f),
            strokeWidth = (lengthPx * 0.06f).coerceAtLeast(1f), cap = StrokeCap.Round,
        )
    }
}

// ------------------------------------------------------------------ scenes

/**
 * The garden: flat sky band by time of day, sun travelling its arc
 * (moon + stars at night or in dark theme), three layered hills, trees
 * and sprouts, and a dotted path winding across the near hill whose
 * amber-filled portion is [progress] (0..1), drawn in on entry.
 * Give it a height via [modifier] (defaults to 176dp); clip it yourself
 * if it sits in a card.
 */
@Composable
fun GardenScene(
    modifier: Modifier = Modifier,
    hour: Int,
    dark: Boolean,
    progress: Float = 0f,
) {
    val reduced = rememberReducedMotion()
    val target = progress.coerceIn(0f, 1f)
    val animated = remember { Animatable(0f) }
    LaunchedEffect(target, reduced) {
        if (reduced) animated.snapTo(target)
        else animated.animateTo(target, tween(MindMotion.drawMs + 100, easing = MindMotion.easing))
    }
    val shown = animated.value
    val night = dark || hour < 6 || hour >= 19
    val sky = when {
        night -> SceneSkyNight
        hour < 9 -> SceneSkyDawn
        hour >= 17 -> SceneSkyDusk
        else -> SceneSkyDay
    }
    val amber = MindTheme.colors.amber
    val description = when {
        night -> "A garden path under the moon"
        hour < 9 -> "A garden path at sunrise"
        hour >= 17 -> "A garden path at sunset"
        else -> "A garden path under the sun"
    } + ", ${(target * 100).roundToInt()} percent of the way along"

    Canvas(
        modifier
            .fillMaxWidth()
            .height(176.dp)
            .semantics { contentDescription = description },
    ) {
        val w = size.width
        val h = size.height
        drawRect(sky)

        if (night) {
            // Deterministic stars (same sky every visit).
            var seed = 1234567L
            fun next(): Float {
                seed = (seed * 1103515245L + 12345L) and 0x7fffffffL
                return seed / 2147483647f
            }
            repeat(30) {
                val sx = next() * w
                val sy = next() * h * 0.52f
                val r = (0.8f + next() * 1.1f).dp.toPx()
                val a = 0.30f + next() * 0.60f
                drawCircle(
                    if (it % 7 == 0) amber.copy(alpha = a) else MoonPaper.copy(alpha = a),
                    radius = r, center = Offset(sx, sy),
                )
            }
            // Crescent moon, top right.
            val moonC = Offset(w * 0.80f, h * 0.24f)
            val moonR = h * 0.11f
            drawCircle(MoonPaper, moonR, moonC)
            drawCircle(sky, moonR * 0.88f, Offset(moonC.x + moonR * 0.48f, moonC.y - moonR * 0.28f))
        } else {
            // Sun on its arc: 06:00 left horizon → noon high → 18:00 right.
            val t = ((hour - 6) / 12f).coerceIn(0f, 1f)
            val lift = sin(PI * t).toFloat()
            val sunC = Offset(w * (0.14f + 0.72f * t), h * (0.58f - 0.38f * lift))
            val sunR = h * 0.115f * (1.18f - 0.18f * lift)
            val sunColor = lerp(Color(0xFFDD8438), amber, lift)
            val rayStroke = 2.dp.toPx()
            for (i in 0 until 8) {
                val angle = i * PI / 4.0 + PI / 8.0
                val from = Offset(
                    sunC.x + (sunR * 1.35f * cos(angle)).toFloat(),
                    sunC.y + (sunR * 1.35f * sin(angle)).toFloat(),
                )
                val to = Offset(
                    sunC.x + (sunR * 1.85f * cos(angle)).toFloat(),
                    sunC.y + (sunR * 1.85f * sin(angle)).toFloat(),
                )
                drawLine(sunColor, from, to, strokeWidth = rayStroke, cap = StrokeCap.Round)
            }
            drawCircle(sunColor, sunR, sunC)
            // Two distant birds, one stroke each wing.
            val bird = PineDeep.copy(alpha = 0.55f)
            listOf(Offset(w * 0.66f, h * 0.17f) to 9.dp.toPx(), Offset(w * 0.75f, h * 0.24f) to 7.dp.toPx())
                .forEach { (c, s) ->
                    val wings = Path().apply {
                        moveTo(c.x - s, c.y)
                        quadraticTo(c.x - s * 0.4f, c.y - s * 0.55f, c.x, c.y)
                        quadraticTo(c.x + s * 0.4f, c.y - s * 0.55f, c.x + s, c.y)
                    }
                    drawPath(wings, bird, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
                }
        }

        // Layered hills, far → near.
        drawHill(
            listOf(Offset(0f, 0.60f), Offset(0.28f, 0.50f), Offset(0.55f, 0.58f), Offset(0.80f, 0.48f), Offset(1f, 0.56f)),
            if (dark) HillFarDark else HillFar,
        )
        drawHill(
            listOf(Offset(0f, 0.72f), Offset(0.30f, 0.63f), Offset(0.58f, 0.71f), Offset(0.85f, 0.62f), Offset(1f, 0.68f)),
            if (dark) HillMidDark else HillMid,
        )
        drawHill(
            listOf(Offset(0f, 0.86f), Offset(0.32f, 0.78f), Offset(0.62f, 0.85f), Offset(0.88f, 0.76f), Offset(1f, 0.82f)),
            if (dark) HillNearDark else HillNear,
        )

        val silhouette = if (dark) SceneSkyNight else PineDeep
        drawTree(Offset(w * 0.15f, h * 0.56f), h * 0.20f, silhouette.copy(alpha = 0.45f))
        drawTree(Offset(w * 0.70f, h * 0.68f), h * 0.24f, silhouette.copy(alpha = 0.65f))
        drawSprout(Offset(w * 0.10f, h * 0.855f), h * 0.10f, silhouette.copy(alpha = 0.80f))
        drawSprout(Offset(w * 0.44f, h * 0.83f), h * 0.085f, silhouette.copy(alpha = 0.70f))
        drawSprout(Offset(w * 0.67f, h * 0.855f), h * 0.11f, silhouette.copy(alpha = 0.85f))

        // Dotted path winding across the near hill.
        val seg1 = listOf(
            Offset(w * 0.04f, h * 1.02f), Offset(w * 0.22f, h * 0.88f),
            Offset(w * 0.30f, h * 0.97f), Offset(w * 0.48f, h * 0.90f),
        )
        val seg2 = listOf(
            seg1[3], Offset(w * 0.64f, h * 0.83f),
            Offset(w * 0.74f, h * 0.92f), Offset(w * 0.93f, h * 0.795f),
        )
        val samples = buildList {
            for (i in 0..120) add(cubicAt(seg1[0], seg1[1], seg1[2], seg1[3], i / 120f))
            for (i in 1..120) add(cubicAt(seg2[0], seg2[1], seg2[2], seg2[3], i / 120f))
        }
        val dots = spacedPoints(samples, 13.dp.toPx())
        val remaining = (if (dark) MoonPaper else Paper).copy(alpha = 0.38f)
        dots.forEach { (p, frac) ->
            if (frac <= shown) {
                drawCircle(amber, radius = 2.8.dp.toPx(), center = p)
            } else {
                drawCircle(remaining, radius = 2.1.dp.toPx(), center = p)
            }
        }
        // Destination: a small sun where the path ends (until you arrive).
        if (shown < 0.99f) {
            val end = seg2[3]
            drawCircle(amber, radius = 4.dp.toPx(), center = Offset(end.x, end.y - h * 0.07f))
        }
        // You are here: a paper sprout at the head of the filled path.
        val headFrac = shown.coerceIn(0f, 1f)
        val head = dots.minByOrNull { abs(it.second - headFrac) }?.first ?: seg1[0]
        drawSprout(
            Offset(head.x, head.y - 2.dp.toPx()),
            h * 0.13f,
            if (dark) MoonPaper else Paper,
        )
    }
}

/**
 * Mindy's face: a sprout character in a sage circle. Breathes very
 * gently and blinks now and then; completely still under reduced motion.
 */
@Composable
fun SproutAvatar(size: Dp = 44.dp, breathing: Boolean = true) {
    val colors = MindTheme.colors
    val breath = rememberBreath(breathing)
    val scale = 1f + (breath - 0.5f) * 0.06f

    var eyeOpen = 1f
    val reducedMotion = rememberReducedMotion()
    if (breathing && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "blink")
        val phase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(4600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "blinkPhase",
        )
        val d = abs(phase - 0.95f)
        eyeOpen = if (d < 0.02f) (d / 0.02f).coerceIn(0.08f, 1f) else 1f
    }

    val head = if (colors.isDark) Color(0xFF2A3B32) else Color(0xFFF7F3EA)
    val leafDark = colors.pine
    val leafLight = if (colors.isDark) Color(0xFF649C83) else Sage
    val face = colors.textPrimary
    val amber = colors.amber

    Canvas(
        Modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale },
    ) {
        val w = this.size.width
        val h = this.size.height
        val c = Offset(w / 2f, h / 2f)
        drawCircle(colors.sageTint, radius = w / 2f, center = c)

        val headC = Offset(c.x, h * 0.60f)
        val headR = w * 0.30f
        // Stem + leaves sprouting from the top of the head.
        val stemTop = Offset(c.x, headC.y - headR - h * 0.10f)
        drawLine(
            leafDark, Offset(c.x, headC.y - headR * 0.8f), stemTop,
            strokeWidth = (w * 0.035f).coerceAtLeast(1.2f), cap = StrokeCap.Round,
        )
        drawLeaf(Offset(c.x - w * 0.13f, stemTop.y + h * 0.02f), w * 0.30f, -38f, leafLight)
        drawLeaf(Offset(c.x + w * 0.14f, stemTop.y - h * 0.03f), w * 0.34f, 38f, leafDark)

        drawCircle(head, radius = headR, center = headC)
        // Eyes (blink by squashing), smile, amber cheeks.
        val eyeDx = headR * 0.38f
        val eyeY = headC.y - headR * 0.12f
        val eyeW = headR * 0.11f
        val eyeH = (headR * 0.16f * eyeOpen).coerceAtLeast(1f)
        drawOval(face, topLeft = Offset(headC.x - eyeDx - eyeW / 2f, eyeY - eyeH / 2f), size = Size(eyeW, eyeH))
        drawOval(face, topLeft = Offset(headC.x + eyeDx - eyeW / 2f, eyeY - eyeH / 2f), size = Size(eyeW, eyeH))
        drawArc(
            face,
            startAngle = 25f, sweepAngle = 130f, useCenter = false,
            topLeft = Offset(headC.x - headR * 0.34f, headC.y - headR * 0.18f),
            size = Size(headR * 0.68f, headR * 0.68f),
            style = Stroke((w * 0.032f).coerceAtLeast(1.2f), cap = StrokeCap.Round),
        )
        drawOval(
            amber.copy(alpha = 0.40f),
            topLeft = Offset(headC.x - headR * 0.78f, headC.y + headR * 0.18f),
            size = Size(headR * 0.34f, headR * 0.20f),
        )
        drawOval(
            amber.copy(alpha = 0.40f),
            topLeft = Offset(headC.x + headR * 0.44f, headC.y + headR * 0.18f),
            size = Size(headR * 0.34f, headR * 0.20f),
        )
    }
}

/**
 * A winding dotted path with [total] nodes: done nodes are pine discs
 * with a tick, the current node wears an amber ring with a sprout above
 * it, the rest wait as quiet rings. The fill animates to [done].
 * Decorative — put the words ("3 of 7 done") in text or semantics nearby.
 */
@Composable
fun PathNodes(total: Int, done: Int, modifier: Modifier = Modifier) {
    if (total <= 0) return
    val colors = MindTheme.colors
    val reduced = rememberReducedMotion()
    val doneClamped = done.coerceIn(0, total)
    val animated = remember { Animatable(0f) }
    LaunchedEffect(doneClamped, reduced) {
        if (reduced) animated.snapTo(doneClamped.toFloat())
        else animated.animateTo(doneClamped.toFloat(), tween(MindMotion.drawMs, easing = MindMotion.easing))
    }
    val shown = animated.value
    val pine = MaterialTheme.colorScheme.primary
    val onPine = MaterialTheme.colorScheme.onPrimary
    val surface = MaterialTheme.colorScheme.surface
    val ring = MaterialTheme.colorScheme.outline
    val amber = colors.amber

    Canvas(modifier.fillMaxWidth().height(56.dp)) {
        val w = size.width
        val h = size.height
        val nodeR = minOf(13.dp.toPx(), w / (total * 2.4f)).coerceAtLeast(5.dp.toPx())
        val inset = nodeR + 4.dp.toPx()
        val cy = h * 0.60f
        val amp = h * 0.17f
        val nodes = (0 until total).map { i ->
            val x = if (total == 1) w / 2f else inset + (w - inset * 2f) * i / (total - 1f)
            val y = cy + if (i % 2 == 0) -amp else amp
            Offset(x, y)
        }

        // Dotted trail through the nodes (quadratic via midpoints).
        if (total > 1) {
            val samples = buildList {
                add(nodes.first())
                for (i in 1 until total) {
                    val prev = nodes[i - 1]
                    val mid = Offset((prev.x + nodes[i].x) / 2f, cy)
                    for (s in 1..24) {
                        val t = s / 24f
                        val u = 1f - t
                        add(
                            Offset(
                                u * u * prev.x + 2f * u * t * mid.x + t * t * nodes[i].x,
                                u * u * prev.y + 2f * u * t * mid.y + t * t * nodes[i].y,
                            ),
                        )
                    }
                }
            }
            val fillFrac = (shown / (total - 1f)).coerceIn(0f, 1f)
            spacedPoints(samples, 9.dp.toPx()).forEach { (p, frac) ->
                if (frac <= fillFrac) {
                    drawCircle(pine.copy(alpha = 0.75f), radius = 1.9.dp.toPx(), center = p)
                } else {
                    drawCircle(ring.copy(alpha = 0.55f), radius = 1.6.dp.toPx(), center = p)
                }
            }
        }

        nodes.forEachIndexed { i, p ->
            val isDone = i < doneClamped
            val isCurrent = i == doneClamped
            val pop = 1f + 0.18f * (shown - i).coerceIn(0f, 1f) * if (isDone) 1f else 0f
            val r = nodeR * pop.coerceAtMost(1.12f)
            when {
                isDone -> {
                    drawCircle(pine, radius = r, center = p)
                    if (r > 7.dp.toPx()) {
                        val a = Offset(p.x - r * 0.42f, p.y + r * 0.02f)
                        val b = Offset(p.x - r * 0.12f, p.y + r * 0.36f)
                        val d = Offset(p.x + r * 0.46f, p.y - r * 0.32f)
                        val sw = 1.8.dp.toPx()
                        drawLine(onPine, a, b, strokeWidth = sw, cap = StrokeCap.Round)
                        drawLine(onPine, b, d, strokeWidth = sw, cap = StrokeCap.Round)
                    } else {
                        drawCircle(onPine, radius = r * 0.32f, center = p)
                    }
                }
                isCurrent -> {
                    drawCircle(surface, radius = r, center = p)
                    drawCircle(amber, radius = r, center = p, style = Stroke(2.5.dp.toPx()))
                    drawCircle(amber, radius = r * 0.34f, center = p)
                    drawSprout(Offset(p.x, p.y - r - 2.dp.toPx()), 13.dp.toPx(), colors.pine)
                }
                else -> {
                    drawCircle(surface, radius = r, center = p)
                    drawCircle(ring, radius = r, center = p, style = Stroke(1.5.dp.toPx()))
                }
            }
        }
    }
}

/**
 * One subtle burst of leaves when [trigger] increments — for the moment
 * a step is ticked or a worksheet saved. ~700ms, then invisible; never
 * loops, and never fires on first composition or under reduced motion.
 * Overlay it centred on the thing being celebrated (96dp by default).
 */
@Composable
fun LeafBurst(trigger: Int, modifier: Modifier = Modifier) {
    val colors = MindTheme.colors
    val reduced = rememberReducedMotion()
    val progress = remember { Animatable(0f) }
    var lastTrigger by remember { mutableStateOf(trigger) }
    LaunchedEffect(trigger) {
        if (trigger != lastTrigger) {
            lastTrigger = trigger
            if (!reduced) {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(MindMotion.drawMs, easing = MindMotion.easing))
            }
        }
    }
    val t = progress.value
    if (t <= 0f || t >= 1f) {
        Canvas(modifier.size(96.dp)) {}
        return
    }
    val palette = listOf(colors.pine, if (colors.isDark) Color(0xFF649C83) else Sage, colors.amber)
    // angle°, distance fraction, leaf length dp, palette index, spin°
    val particles = listOf(
        floatArrayOf(-95f, 0.95f, 11f, 0f, 140f),
        floatArrayOf(-65f, 0.80f, 9f, 1f, -120f),
        floatArrayOf(-125f, 0.85f, 10f, 1f, 100f),
        floatArrayOf(-35f, 0.70f, 8f, 2f, -160f),
        floatArrayOf(-155f, 0.72f, 9f, 0f, 180f),
        floatArrayOf(-80f, 0.60f, 8f, 2f, -90f),
        floatArrayOf(-110f, 0.62f, 8f, 0f, 90f),
        floatArrayOf(-50f, 0.95f, 10f, 1f, 150f),
        floatArrayOf(-140f, 0.55f, 7f, 2f, -140f),
        floatArrayOf(-20f, 0.55f, 7f, 1f, 110f),
    )
    Canvas(modifier.size(96.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension / 2f - 8.dp.toPx()
        val ease = 1f - (1f - t) * (1f - t)
        val alpha = (1f - t) * (1f - t * 0.4f)
        val pop = sin(PI * minOf(t * 1.2f, 1f)).toFloat()
        particles.forEach { p ->
            val angle = p[0] * PI / 180.0
            val dist = ease * maxR * p[1]
            val pos = Offset(
                c.x + (dist * cos(angle)).toFloat(),
                c.y + (dist * sin(angle)).toFloat() + t * t * 16.dp.toPx(),
            )
            drawLeaf(
                pos,
                p[2].dp.toPx() * pop.coerceAtLeast(0.01f),
                p[0] + 90f + p[4] * t,
                palette[p[3].toInt()].copy(alpha = alpha),
            )
        }
        // A few plain dots among the leaves.
        listOf(-75f, -105f, -45f, -135f).forEachIndexed { i, deg ->
            val angle = deg * PI / 180.0
            val dist = ease * maxR * (0.65f + i * 0.09f)
            drawCircle(
                palette[i % palette.size].copy(alpha = alpha * 0.8f),
                radius = 2.dp.toPx(),
                center = Offset(
                    c.x + (dist * cos(angle)).toFloat(),
                    c.y + (dist * sin(angle)).toFloat() + t * t * 12.dp.toPx(),
                ),
            )
        }
    }
}

/** A number that counts to [value] (from 0 on entry, then between values). */
@Composable
fun CountUpText(
    value: Int,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val reduced = rememberReducedMotion()
    val animated = remember { Animatable(0f) }
    LaunchedEffect(value, reduced) {
        if (reduced) animated.snapTo(value.toFloat())
        else animated.animateTo(value.toFloat(), tween(MindMotion.drawMs, easing = MindMotion.easing))
    }
    Text(
        text = animated.value.roundToInt().toString(),
        style = style.copy(fontFeatureSettings = "tnum"),
        color = color,
        modifier = modifier,
    )
}

/**
 * Small layered-hills band for section transitions — the garden's edge
 * peeking into a list. Transparent sky, so it sits on paper or dark bg.
 */
@Composable
fun HillsDivider(modifier: Modifier = Modifier, dark: Boolean) {
    val silhouette = if (dark) SceneSkyNight else PineDeep
    val amber = MindTheme.colors.amber
    Canvas(modifier.fillMaxWidth().height(28.dp)) {
        drawHill(
            listOf(Offset(0f, 0.62f), Offset(0.30f, 0.38f), Offset(0.58f, 0.58f), Offset(0.84f, 0.34f), Offset(1f, 0.52f)),
            if (dark) HillMidDark else HillFar,
        )
        drawHill(
            listOf(Offset(0f, 0.82f), Offset(0.34f, 0.60f), Offset(0.64f, 0.80f), Offset(0.90f, 0.58f), Offset(1f, 0.72f)),
            if (dark) HillNearDark else HillMid,
        )
        drawSprout(Offset(size.width * 0.16f, size.height * 0.74f), size.height * 0.42f, silhouette.copy(alpha = 0.65f))
        drawSprout(Offset(size.width * 0.78f, size.height * 0.70f), size.height * 0.5f, silhouette.copy(alpha = 0.8f))
        drawCircle(
            amber.copy(alpha = 0.9f),
            radius = 2.2.dp.toPx(),
            center = Offset(size.width * 0.48f, size.height * 0.82f),
        )
    }
}

/**
 * The amber sun — the signature mark, usually the one amber element on a
 * screen. Filled disc with round-cap rays; breathes gently unless told
 * not to (or reduced motion is on). Decorative by default.
 */
@Composable
fun SunMark(
    size: Dp = 28.dp,
    breathing: Boolean = true,
    modifier: Modifier = Modifier,
    color: Color = MindTheme.colors.amber,
    contentDescription: String? = null,
) {
    val breath = rememberBreath(breathing)
    val scale = 1f + (breath - 0.5f) * 0.08f
    Canvas(
        modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else Modifier,
            ),
    ) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.minDimension / 2f
        val rayStroke = maxOf(1.5.dp.toPx(), r * 0.14f)
        val rayFrom = r * 0.52f
        val rayTo = r * (0.86f + 0.10f * breath)
        for (i in 0 until 8) {
            val angle = i * PI / 4.0
            drawLine(
                color,
                Offset(c.x + (rayFrom * cos(angle)).toFloat(), c.y + (rayFrom * sin(angle)).toFloat()),
                Offset(c.x + (rayTo * cos(angle)).toFloat(), c.y + (rayTo * sin(angle)).toFloat()),
                strokeWidth = rayStroke, cap = StrokeCap.Round,
            )
        }
        drawCircle(color, radius = r * 0.38f, center = c)
    }
}
