package com.evertrail.mindbuddy.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.evertrail.mindbuddy.ui.theme.MindTheme

/**
 * Flat line illustrations in the journal world — the one rich moment on a
 * screen (onboarding welcome, empty states). Pine/sage line work on paper,
 * a single amber bookmark or sun. No gradients, no glow, no clip-art people.
 */

/**
 * Open journal with a small potted plant beside it, for the welcome screen.
 * Place at roughly 240–280dp wide; height follows the 4:3 frame.
 */
@Composable
fun JournalPlantIllustration(
    modifier: Modifier = Modifier,
    contentDescription: String? = "An open journal beside a small plant",
) {
    val pine = MindTheme.colors.pine
    val sage = MindTheme.colors.sageTint
    val hairline = MindTheme.colors.hairline
    val muted = MindTheme.colors.textMuted
    val amber = MindTheme.colors.amber
    Canvas(
        modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else Modifier,
            ),
    ) {
        val w = size.width
        val h = size.height
        val stroke = 1.5.dp.toPx()
        fun x(f: Float) = w * f
        fun y(f: Float) = h * f

        // The garden's edge: a soft hill band the journal and pot rest on.
        val hill = Path().apply {
            moveTo(x(0.02f), y(0.92f))
            quadraticBezierTo(x(0.30f), y(0.78f), x(0.55f), y(0.86f))
            quadraticBezierTo(x(0.78f), y(0.93f), x(0.98f), y(0.84f))
            lineTo(x(0.98f), y(0.98f))
            lineTo(x(0.02f), y(0.98f))
            close()
        }
        drawPath(hill, sage.copy(alpha = 0.65f))
        drawLine(
            hairline, Offset(x(0.08f), y(0.84f)), Offset(x(0.92f), y(0.84f)),
            strokeWidth = stroke, cap = StrokeCap.Round,
        )
        // Two distant birds, same stroke as the garden scene.
        listOf(Offset(x(0.80f), y(0.14f)) to x(0.035f), Offset(x(0.885f), y(0.20f)) to x(0.027f))
            .forEach { (c, s) ->
                val wings = Path().apply {
                    moveTo(c.x - s, c.y)
                    quadraticBezierTo(c.x - s * 0.4f, c.y - s * 0.55f, c.x, c.y)
                    quadraticBezierTo(c.x + s * 0.4f, c.y - s * 0.55f, c.x + s, c.y)
                }
                drawPath(wings, muted.copy(alpha = 0.7f), style = Stroke(stroke, cap = StrokeCap.Round))
            }

        // Open journal: two pages meeting at a centre spine, slight page curve.
        val bookLeft = x(0.14f); val bookRight = x(0.66f)
        val bookTop = y(0.30f); val bookBottom = y(0.82f)
        val spineX = (bookLeft + bookRight) / 2f
        val pageDip = y(0.035f)
        val leftPage = Path().apply {
            moveTo(bookLeft, bookTop + pageDip)
            quadraticBezierTo((bookLeft + spineX) / 2f, bookTop - pageDip, spineX, bookTop + pageDip)
            lineTo(spineX, bookBottom)
            quadraticBezierTo((bookLeft + spineX) / 2f, bookBottom - pageDip, bookLeft, bookBottom - pageDip * 0.4f)
            close()
        }
        val rightPage = Path().apply {
            moveTo(spineX, bookTop + pageDip)
            quadraticBezierTo((spineX + bookRight) / 2f, bookTop - pageDip, bookRight, bookTop + pageDip)
            lineTo(bookRight, bookBottom - pageDip * 0.4f)
            quadraticBezierTo((spineX + bookRight) / 2f, bookBottom - pageDip, spineX, bookBottom)
            close()
        }
        drawPath(leftPage, sage.copy(alpha = 0.55f))
        drawPath(rightPage, sage.copy(alpha = 0.35f))
        drawPath(leftPage, pine, style = Stroke(stroke))
        drawPath(rightPage, pine, style = Stroke(stroke))

        // Quiet ruled lines, shorter as the entry trails off.
        val lineWidths = listOf(0.82f, 0.82f, 0.6f, 0.82f, 0.45f)
        lineWidths.forEachIndexed { i, frac ->
            val ly = bookTop + y(0.11f) + i * y(0.085f)
            val inset = x(0.035f)
            drawLine(
                muted.copy(alpha = 0.55f),
                Offset(bookLeft + inset, ly),
                Offset(spineX - inset - (spineX - bookLeft - inset * 2) * (1f - frac), ly),
                strokeWidth = stroke, cap = StrokeCap.Round,
            )
            if (i < 3) {
                drawLine(
                    muted.copy(alpha = 0.55f),
                    Offset(spineX + inset, ly),
                    Offset(bookRight - inset - (bookRight - spineX - inset * 2) * (1f - frac), ly),
                    strokeWidth = stroke, cap = StrokeCap.Round,
                )
            }
        }

        // Amber bookmark ribbon over the right page — the one amber element.
        val bmX = x(0.545f); val bmW = x(0.032f)
        val bookmark = Path().apply {
            moveTo(bmX, bookTop - pageDip * 0.6f)
            lineTo(bmX + bmW, bookTop - pageDip * 0.6f)
            lineTo(bmX + bmW, y(0.52f))
            lineTo(bmX + bmW / 2f, y(0.475f))
            lineTo(bmX, y(0.52f))
            close()
        }
        drawPath(bookmark, amber)

        // Potted sprout to the right of the journal.
        val potCx = x(0.795f)
        val potTop = y(0.62f); val potBottom = y(0.84f)
        val potHalfTop = x(0.055f); val potHalfBottom = x(0.042f)
        val pot = Path().apply {
            moveTo(potCx - potHalfTop, potTop)
            lineTo(potCx + potHalfTop, potTop)
            lineTo(potCx + potHalfBottom, potBottom)
            lineTo(potCx - potHalfBottom, potBottom)
            close()
        }
        drawPath(pot, sage.copy(alpha = 0.7f))
        drawPath(pot, pine, style = Stroke(stroke))
        drawLine(
            pine, Offset(potCx - potHalfTop, potTop + y(0.045f)),
            Offset(potCx + potHalfTop, potTop + y(0.045f)),
            strokeWidth = stroke, cap = StrokeCap.Round,
        )
        // Stem and two leaves.
        drawLine(
            pine, Offset(potCx, potTop), Offset(potCx, y(0.40f)),
            strokeWidth = stroke, cap = StrokeCap.Round,
        )
        fun leaf(tipX: Float, tipY: Float, ctrlX: Float, ctrlY: Float, baseY: Float) {
            val leaf = Path().apply {
                moveTo(potCx, baseY)
                quadraticBezierTo(ctrlX, ctrlY, tipX, tipY)
                quadraticBezierTo(ctrlX, baseY - y(0.01f), potCx, baseY)
                close()
            }
            drawPath(leaf, sage)
            drawPath(leaf, pine, style = Stroke(stroke))
        }
        leaf(x(0.715f), y(0.36f), x(0.72f), y(0.47f), y(0.50f))
        leaf(x(0.875f), y(0.30f), x(0.87f), y(0.43f), y(0.44f))
        // New bud at the stem tip.
        drawCircle(pine, radius = stroke * 1.6f, center = Offset(potCx, y(0.385f)))
    }
}

/** Small sprout in a pot, for empty states. Square frame. */
@Composable
fun SproutIllustration(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val pine = MindTheme.colors.pine
    val sage = MindTheme.colors.sageTint
    val amber = MindTheme.colors.amber
    Canvas(
        modifier
            .aspectRatio(1f)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else Modifier,
            ),
    ) {
        val w = size.width
        val h = size.height
        val stroke = 1.5.dp.toPx()
        fun x(f: Float) = w * f
        fun y(f: Float) = h * f
        val cx = x(0.5f)
        // Hill the pot sits on, dotted path arriving, one small amber sun.
        val hill = Path().apply {
            moveTo(x(0.04f), y(0.94f))
            quadraticBezierTo(x(0.35f), y(0.82f), x(0.62f), y(0.90f))
            quadraticBezierTo(x(0.82f), y(0.96f), x(0.96f), y(0.88f))
            lineTo(x(0.96f), y(1f))
            lineTo(x(0.04f), y(1f))
            close()
        }
        drawPath(hill, sage.copy(alpha = 0.65f))
        listOf(0.14f to 0.955f, 0.24f to 0.93f, 0.34f to 0.915f).forEach { (fx, fy) ->
            drawCircle(pine.copy(alpha = 0.45f), radius = stroke * 1.1f, center = Offset(x(fx), y(fy)))
        }
        val sunC = Offset(x(0.82f), y(0.16f))
        drawCircle(amber, radius = x(0.045f), center = sunC)
        for (i in 0 until 8) {
            val angle = i * Math.PI / 4.0
            drawLine(
                amber,
                Offset(
                    sunC.x + (x(0.07f) * kotlin.math.cos(angle)).toFloat(),
                    sunC.y + (x(0.07f) * kotlin.math.sin(angle)).toFloat(),
                ),
                Offset(
                    sunC.x + (x(0.10f) * kotlin.math.cos(angle)).toFloat(),
                    sunC.y + (x(0.10f) * kotlin.math.sin(angle)).toFloat(),
                ),
                strokeWidth = stroke, cap = StrokeCap.Round,
            )
        }
        // Pot.
        val pot = Path().apply {
            moveTo(x(0.30f), y(0.58f))
            lineTo(x(0.70f), y(0.58f))
            lineTo(x(0.64f), y(0.88f))
            lineTo(x(0.36f), y(0.88f))
            close()
        }
        drawPath(pot, sage.copy(alpha = 0.7f))
        drawPath(pot, pine, style = Stroke(stroke))
        drawRoundRect(
            pine,
            topLeft = Offset(x(0.27f), y(0.52f)),
            size = Size(x(0.46f), y(0.07f)),
            cornerRadius = CornerRadius(stroke, stroke),
            style = Stroke(stroke),
        )
        // Stem + leaves.
        drawLine(pine, Offset(cx, y(0.52f)), Offset(cx, y(0.26f)), stroke, StrokeCap.Round)
        fun leaf(tipX: Float, tipY: Float, baseY: Float) {
            val leaf = Path().apply {
                moveTo(cx, baseY)
                quadraticBezierTo(tipX, baseY - y(0.04f), tipX, tipY)
                quadraticBezierTo(cx + (tipX - cx) * 0.25f, tipY + y(0.10f), cx, baseY)
                close()
            }
            drawPath(leaf, sage)
            drawPath(leaf, pine, style = Stroke(stroke))
        }
        leaf(x(0.24f), y(0.22f), y(0.40f))
        leaf(x(0.76f), y(0.14f), y(0.32f))
        drawCircle(pine, radius = stroke * 1.6f, center = Offset(cx, y(0.24f)))
    }
}
