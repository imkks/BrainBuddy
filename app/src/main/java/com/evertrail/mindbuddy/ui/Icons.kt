package com.evertrail.mindbuddy.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.evertrail.mindbuddy.ui.theme.MindIconSize
import com.evertrail.mindbuddy.ui.theme.MindRadius
import com.evertrail.mindbuddy.ui.theme.MindTheme

/**
 * One line-icon set: material-icons-core (never extended) plus the drawn
 * marks below. One size ([MindIconSize.standard]), one stroke, colour from
 * the text role — icons never get their own colours. Mood faces and the
 * moon are Canvas-drawn, never emoji. The amber sun is SunMark in Scenes.kt.
 */

/** The five mood levels, score 1–5. Labels are the product's words. */
enum class MoodLevel(val score: Int, val label: String) {
    Heavy(1, "Heavy"),
    Low(2, "Low"),
    Okay(3, "Okay"),
    Steady(4, "Steady"),
    Bright(5, "Bright");

    companion object {
        fun fromScore(score: Int): MoodLevel? = entries.firstOrNull { it.score == score }
    }
}

/** A drawn line face for [level]. Decorative by default; pass a description if standalone. */
@Composable
fun MoodFaceIcon(
    level: MoodLevel,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    contentDescription: String? = null,
) {
    Canvas(
        modifier
            .size(size)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else Modifier,
            ),
    ) {
        val stroke = 1.5.dp.toPx()
        val r = this.size.minDimension / 2f - stroke
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(color, radius = r, center = c, style = Stroke(stroke))
        val eyeY = c.y - r * 0.28f
        val eyeDx = r * 0.36f
        drawCircle(color, radius = stroke * 0.9f, center = Offset(c.x - eyeDx, eyeY))
        drawCircle(color, radius = stroke * 0.9f, center = Offset(c.x + eyeDx, eyeY))
        // Mouth: Heavy frowns, Okay is near-flat, Bright smiles. One curve family.
        val curve = (level.score - 3) * r * 0.22f
        val mouthY = c.y + r * 0.34f
        val mouth = Path().apply {
            moveTo(c.x - r * 0.42f, mouthY - curve * 0.6f)
            quadraticBezierTo(c.x, mouthY + curve, c.x + r * 0.42f, mouthY - curve * 0.6f)
        }
        drawPath(mouth, color, style = Stroke(stroke, cap = StrokeCap.Round))
    }
}

/**
 * The five-face mood row (design-system replacement for App.kt's MoodFaces;
 * same contract: [selected] is a 1–5 score, 0 = none, [onPick] gets 1–5).
 * Selected face sits on the quiet sage tint; 56dp targets, labels below.
 */
@Composable
fun MoodSelector(
    selected: Int,
    modifier: Modifier = Modifier,
    onPick: (Int) -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        MoodLevel.entries.forEach { level ->
            val isSelected = selected == level.score
            val faceColor by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = tween(MindMotion.fastMs, easing = MindMotion.easing),
                label = "moodFace",
            )
            val fill by animateColorAsState(
                targetValue = if (isSelected) MindTheme.colors.sageTint else Color.Transparent,
                animationSpec = tween(MindMotion.fastMs, easing = MindMotion.easing),
                label = "moodFill",
            )
            val pop by animateFloatAsState(
                targetValue = if (isSelected && !reducedMotion) 1.10f else 1f,
                animationSpec = tween(MindMotion.standardMs, easing = MindMotion.easing),
                label = "moodPop",
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.selectable(
                    selected = isSelected,
                    role = Role.RadioButton,
                    onClick = { onPick(level.score) },
                ).semantics { contentDescription = level.label },
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(MindRadius.inner))
                        .background(fill),
                ) {
                    MoodFaceIcon(
                        level,
                        color = faceColor,
                        modifier = Modifier.graphicsLayer { scaleX = pop; scaleY = pop },
                    )
                }
                Text(
                    level.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface
                    else MindTheme.colors.textMuted,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

/**
 * Crescent moon in a text-role colour, for evening/wind-down rows.
 * (The amber sun lives in Scenes.kt as SunMark — one definition only.)
 */
@Composable
fun MoonMark(
    modifier: Modifier = Modifier,
    size: Dp = MindIconSize.standard,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    contentDescription: String? = null,
) {
    Canvas(
        modifier
            .size(size)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else Modifier,
            ),
    ) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.minDimension / 2f - 1.dp.toPx()
        // True crescent (path difference), so it sits on any background.
        val disc = Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(c.x - r, c.y - r, c.x + r, c.y + r))
        }
        val bite = Path().apply {
            val bc = Offset(c.x + r * 0.46f, c.y - r * 0.26f)
            val br = r * 0.86f
            addOval(androidx.compose.ui.geometry.Rect(bc.x - br, bc.y - br, bc.x + br, bc.y + br))
        }
        val crescent = Path().apply {
            op(disc, bite, androidx.compose.ui.graphics.PathOperation.Difference)
        }
        drawPath(crescent, color)
    }
}

/** A material-icons-core icon at the standard size, in a text-role colour. */
@Composable
fun LineIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = MindIconSize.standard,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Icon(icon, contentDescription = contentDescription, tint = tint, modifier = modifier.size(size))
}

/**
 * Quiet icon chip: sage tint (~15%) rounded square, pine icon. For row and
 * empty-state leading marks — not a badge, carries no count.
 */
@Composable
fun IconChip(
    icon: ImageVector,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    containerSize: Dp = MindIconSize.chip,
    iconSize: Dp = MindIconSize.standard,
    onClick: (() -> Unit)? = null,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(containerSize)
            .clip(RoundedCornerShape(MindRadius.inner))
            .background(MindTheme.colors.sageTint)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Completion tick: hairline circle when not done; pine disc with a check
 * that draws itself once when [done] becomes true. No looping.
 */
@Composable
fun AnimatedTick(
    done: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    contentDescription: String? = if (done) "Done" else "Not done",
) {
    val progress by animateFloatAsState(
        targetValue = if (done) 1f else 0f,
        animationSpec = tween(MindMotion.slowMs, easing = MindMotion.easing),
        label = "tick",
    )
    val pine = MaterialTheme.colorScheme.primary
    val onPine = MaterialTheme.colorScheme.onPrimary
    val ring = MaterialTheme.colorScheme.outline
    Canvas(
        modifier
            .size(size)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else Modifier,
            ),
    ) {
        val stroke = 1.5.dp.toPx()
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.minDimension / 2f - stroke / 2f
        if (progress > 0f) {
            drawCircle(pine.copy(alpha = progress), radius = r, center = c)
        }
        drawCircle(
            if (done) pine else ring,
            radius = r,
            center = c,
            style = Stroke(stroke),
        )
        if (progress > 0f) {
            // Check drawn in two segments, revealed by progress.
            val a = Offset(c.x - r * 0.45f, c.y + r * 0.02f)
            val b = Offset(c.x - r * 0.12f, c.y + r * 0.38f)
            val d = Offset(c.x + r * 0.5f, c.y - r * 0.34f)
            val first = (progress / 0.4f).coerceIn(0f, 1f)
            val second = ((progress - 0.4f) / 0.6f).coerceIn(0f, 1f)
            drawLine(
                onPine, a,
                Offset(a.x + (b.x - a.x) * first, a.y + (b.y - a.y) * first),
                strokeWidth = stroke * 1.4f, cap = StrokeCap.Round,
            )
            if (second > 0f) {
                drawLine(
                    onPine, b,
                    Offset(b.x + (d.x - b.x) * second, b.y + (d.y - b.y) * second),
                    strokeWidth = stroke * 1.4f, cap = StrokeCap.Round,
                )
            }
        }
    }
}
