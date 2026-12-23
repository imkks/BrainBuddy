package com.evertrail.mindbuddy.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.evertrail.mindbuddy.R
import com.evertrail.mindbuddy.ui.theme.MindElevation
import com.evertrail.mindbuddy.ui.theme.MindIconSize
import com.evertrail.mindbuddy.ui.theme.MindRadius
import com.evertrail.mindbuddy.ui.theme.MindSpacing
import com.evertrail.mindbuddy.ui.theme.MindTheme

/**
 * Shared components, "calm paper journal meets a kind clinician":
 * flat hairline rows over card-soup, one primary action, sentence case,
 * 48dp touch targets, amber rationed to one element per screen.
 * Existing names/signatures are kept; new params all have defaults.
 */

/**
 * Standard screen scaffold: 24dp margins, quiet title header (no wordmark
 * bar), optional back + trailing slot, one calm entrance.
 * Set [scrollable] false when the screen manages its own scroll/list.
 */
@Composable
fun Page(
    title: String,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    scrollable: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxSize()
            .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = MindSpacing.pageMargin)
            .entrance(),
    ) {
        Spacer(Modifier.height(MindSpacing.md))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.size(MindSpacing.touchTarget)) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(MindIconSize.large),
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.headlineMedium)
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MindTheme.colors.textMuted,
                    )
                }
            }
            if (trailing != null) trailing()
        }
        Spacer(Modifier.height(MindSpacing.md))
        content()
        Spacer(Modifier.height(MindSpacing.xxl))
    }
}

/** Section heading: sentence case, ink, closer to its own items than the section above. */
@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
) {
    Spacer(Modifier.height(MindSpacing.lg))
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall)
        if (trailing != null) {
            Text(
                trailing,
                style = MaterialTheme.typography.bodySmall,
                color = MindTheme.colors.textMuted,
            )
        }
    }
    Spacer(Modifier.height(MindSpacing.xs))
}

/** The hairline that does the work shadows used to. */
@Composable
fun HairlineDivider(modifier: Modifier = Modifier, insetStart: Dp = 0.dp) {
    HorizontalDivider(
        modifier = modifier.padding(start = insetStart),
        thickness = 1.dp,
        color = MindTheme.colors.hairline,
    )
}

/**
 * Flat list row: optional line icon in an aligned column, title + quiet
 * subtitle, trailing meta as plain muted text (never a badge pill),
 * hairline below. [done] shows the animated tick and muted strikethrough.
 * [selected] tints the row sage (single-select lists). [chevron] for
 * rows that push a new screen.
 */
@Composable
fun FlatRow(
    title: String,
    subtitle: String? = null,
    trailing: String? = null,
    icon: ImageVector? = null,
    done: Boolean = false,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    chevron: Boolean = false,
    showDivider: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val fill by animateColorAsState(
        targetValue = if (selected) MindTheme.colors.sageTint else Color.Transparent,
        animationSpec = tween(MindMotion.fastMs, easing = MindMotion.easing),
        label = "rowFill",
    )
    Column(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(MindRadius.control))
                .background(fill)
                .then(
                    if (onClick != null) {
                        Modifier
                            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                            .pressFeedback(interaction)
                    } else Modifier,
                )
                .padding(horizontal = if (selected) MindSpacing.sm else 0.dp, vertical = MindSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MindSpacing.sm),
        ) {
            when {
                leading != null -> leading()
                icon != null -> Box(Modifier.size(28.dp), contentAlignment = Alignment.CenterStart) {
                    LineIcon(icon, contentDescription = null)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (done) MindTheme.colors.textMuted
                    else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                )
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MindTheme.colors.textMuted,
                    )
                }
            }
            when {
                trailingContent != null -> trailingContent()
                done -> AnimatedTick(done = true)
                trailing != null -> Text(
                    trailing,
                    style = MaterialTheme.typography.bodySmall,
                    color = MindTheme.colors.textMuted,
                )
            }
            if (chevron && !done) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MindTheme.colors.textMuted,
                    modifier = Modifier.size(MindIconSize.standard),
                )
            }
        }
        if (showDivider) HairlineDivider()
    }
}

/** The one primary action on a screen: pine fill, 8dp radius, flat. */
@Composable
fun PrimaryButton(
    text: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = RoundedCornerShape(MindRadius.control),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = MindElevation.flat,
            pressedElevation = MindElevation.flat,
            disabledElevation = MindElevation.flat,
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MindTheme.colors.textMuted,
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .pressFeedback(interaction),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Secondary action: hairline outline, ink text, flat. */
@Composable
fun QuietButton(
    text: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = RoundedCornerShape(MindRadius.control),
        border = BorderStroke(1.dp, MindTheme.colors.hairline),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContentColor = MindTheme.colors.textMuted,
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MindSpacing.touchTarget)
            .pressFeedback(interaction),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Tertiary action as quiet text ("Save and finish later", "Skip"). 48dp target. */
@Composable
fun QuietTextButton(
    text: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = MindSpacing.touchTarget)
            .clip(RoundedCornerShape(MindRadius.control))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = MindSpacing.md),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) MaterialTheme.colorScheme.primary
            else MindTheme.colors.textMuted,
        )
    }
}

/**
 * Selectable chip: 6dp radius, hairline when off, quiet sage tint + pine
 * text when on. Toggle semantics for screen readers; 48dp target.
 */
@Composable
fun SelectChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val fill by animateColorAsState(
        targetValue = if (selected) MindTheme.colors.sageTint else Color.Transparent,
        animationSpec = tween(MindMotion.fastMs, easing = MindMotion.easing),
        label = "chipFill",
    )
    Surface(
        shape = RoundedCornerShape(MindRadius.chip),
        color = fill,
        contentColor = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.secondary else MindTheme.colors.hairline,
        ),
        shadowElevation = MindElevation.flat,
        modifier = modifier
            .heightIn(min = MindSpacing.touchTarget)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.Checkbox,
                onClick = onClick,
            ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = MindSpacing.sm),
            )
        }
    }
}

/**
 * Thin progress line: hairline track, pine fill, amber end dot.
 * The dot is usually the screen's one amber element — set
 * [showAmberDot] false if something else already carries the amber.
 */
@Composable
fun ProgressLine(
    progress: Float,
    modifier: Modifier = Modifier,
    showAmberDot: Boolean = true,
    contentDescription: String? = null,
) {
    val animated = rememberAnimatedProgress(progress)
    val track = MindTheme.colors.hairline
    val fill = MaterialTheme.colorScheme.primary
    val amber = MindTheme.colors.amber
    Canvas(
        modifier
            .fillMaxWidth()
            .height(12.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(animated, 0f..1f)
                if (contentDescription != null) this.contentDescription = contentDescription
            },
    ) {
        val cy = size.height / 2f
        val stroke = 2.dp.toPx()
        drawLine(track, Offset(0f, cy), Offset(size.width, cy), stroke, StrokeCap.Round)
        if (animated > 0f) {
            drawLine(
                fill, Offset(0f, cy), Offset(size.width * animated, cy),
                stroke, StrokeCap.Round,
            )
        }
        if (showAmberDot) {
            drawCircle(
                amber, radius = 4.dp.toPx(),
                center = Offset((size.width * animated).coerceIn(4.dp.toPx(), size.width - 4.dp.toPx()), cy),
            )
        }
    }
}

/** Progress ring with optional centre label and amber end dot. */
@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    strokeWidth: Dp = 4.dp,
    showAmberDot: Boolean = true,
    centerLabel: String? = null,
    contentDescription: String? = null,
) {
    val animated = rememberAnimatedProgress(progress)
    val track = MindTheme.colors.hairline
    val fill = MaterialTheme.colorScheme.primary
    val amber = MindTheme.colors.amber
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(animated, 0f..1f)
                if (contentDescription != null) this.contentDescription = contentDescription
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f + if (showAmberDot) 3.dp.toPx() else 0f
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            drawArc(track, -90f, 360f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            if (animated > 0f) {
                drawArc(
                    fill, -90f, 360f * animated, false, topLeft, arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
            if (showAmberDot && animated > 0f) {
                val angle = Math.toRadians((-90f + 360f * animated).toDouble())
                val r = arcSize.width / 2f
                val c = Offset(this.size.width / 2f, this.size.height / 2f)
                drawCircle(
                    amber, radius = 4.dp.toPx(),
                    center = Offset(
                        c.x + (r * kotlin.math.cos(angle)).toFloat(),
                        c.y + (r * kotlin.math.sin(angle)).toFloat(),
                    ),
                )
            }
        }
        if (centerLabel != null) {
            Text(centerLabel, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** "Step 3 of 8" + progress line, for quiz/worksheet flows. */
@Composable
fun StepProgress(
    currentStep: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier,
    showAmberDot: Boolean = true,
) {
    val total = totalSteps.coerceAtLeast(1)
    val current = currentStep.coerceIn(1, total)
    Column(modifier.fillMaxWidth()) {
        Text(
            "Step $current of $total",
            style = MaterialTheme.typography.labelMedium,
            color = MindTheme.colors.textMuted,
        )
        Spacer(Modifier.height(MindSpacing.xs))
        ProgressLine(
            progress = current.toFloat() / total.toFloat(),
            showAmberDot = showAmberDot,
            contentDescription = "Step $current of $total",
        )
    }
}

/**
 * Empty state: quiet mark, one line of explanation, one action.
 * Pass [icon] for an icon chip, or leave null for the sprout illustration.
 */
@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(vertical = MindSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (icon != null) {
            IconChip(icon, containerSize = 56.dp, iconSize = MindIconSize.large)
        } else {
            SproutIllustration(Modifier.size(88.dp))
        }
        Spacer(Modifier.height(MindSpacing.md))
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (message != null) {
            Spacer(Modifier.height(MindSpacing.xxs))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MindTheme.colors.textMuted,
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(MindSpacing.md))
            QuietTextButton(actionLabel, onClick = onAction)
        }
    }
}

/**
 * The rare card: flat, hairline border, 16dp radius, 20dp padding.
 * Prefer flat rows; use this only when content truly groups (a form, a
 * continue-where-you-left-off block). Nested elements use [MindRadius.inner].
 */
@Composable
fun QuietCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(MindRadius.card),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MindTheme.colors.hairline),
        shadowElevation = MindElevation.flat,
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Column(Modifier.padding(MindSpacing.cardPadding), content = content)
    }
}

/** Text field: 8dp radius, hairline border, pine focus, paper fill. */
@Composable
fun QuietTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    enabled: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, color = MindTheme.colors.textMuted) } },
        singleLine = singleLine,
        minLines = minLines,
        enabled = enabled,
        shape = RoundedCornerShape(MindRadius.control),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MindTheme.colors.hairline,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = MindTheme.colors.textMuted,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            cursorColor = MaterialTheme.colorScheme.primary,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Initials in a quiet sage circle (profile/community). Not a badge. */
@Composable
fun InitialAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val initial = name.trim().firstOrNull()?.uppercase() ?: "?"
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MindTheme.colors.sageTint)
            .semantics { contentDescription = name },
    ) {
        Text(
            initial,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

fun badgeRes(resName: String): Int = when (resName) {
    "badge_beginner_l1" -> R.drawable.badge_beginner_l1
    "badge_beginner_l2" -> R.drawable.badge_beginner_l2
    "badge_beginner_l3" -> R.drawable.badge_beginner_l3
    "badge_explorer_l1" -> R.drawable.badge_explorer_l1
    "badge_explorer_l2" -> R.drawable.badge_explorer_l2
    "badge_explorer_l3" -> R.drawable.badge_explorer_l3
    "badge_mind_master_l1" -> R.drawable.badge_mind_master_l1
    "badge_mind_master_l2" -> R.drawable.badge_mind_master_l2
    "badge_mind_master_l3" -> R.drawable.badge_mind_master_l3
    else -> R.drawable.badge_mind_champion
}
