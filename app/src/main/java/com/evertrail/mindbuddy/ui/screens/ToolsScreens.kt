package com.evertrail.mindbuddy.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.evertrail.mindbuddy.data.ACTIVITIES
import com.evertrail.mindbuddy.data.BehavioralEntity
import com.evertrail.mindbuddy.data.Snapshot
import com.evertrail.mindbuddy.data.WORKSHEETS
import com.evertrail.mindbuddy.data.WorksheetEntity
import com.evertrail.mindbuddy.data.worksheetById
import com.evertrail.mindbuddy.domain.isValidBehavioralItems
import com.evertrail.mindbuddy.domain.isValidBehavioralPlan
import com.evertrail.mindbuddy.domain.worksheetAnsweredCount
import com.evertrail.mindbuddy.domain.worksheetComplete
import com.evertrail.mindbuddy.ui.theme.MindRadius
import com.evertrail.mindbuddy.ui.theme.MindTheme
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private const val SEP = "\u001F"

/** One quiet line icon per worksheet, from material-icons-core only. */
private fun worksheetIcon(id: String): ImageVector = when (id) {
    "thought_record" -> Icons.Filled.Edit
    "abc_model" -> Icons.AutoMirrored.Filled.List
    "challenging_anxious_thoughts" -> Icons.Filled.Info
    "examining_evidence" -> Icons.Filled.Search
    "identify_triggers" -> Icons.Filled.Place
    "socratic_questions" -> Icons.Filled.Face
    "keeping_thought_as_thought" -> Icons.Filled.Refresh
    "distractions_cope" -> Icons.Filled.PlayArrow
    "behavioral_action" -> Icons.Filled.CheckCircle
    "challenge_avoidance" -> Icons.Filled.Star
    "manage_stress" -> Icons.Filled.DateRange
    "positive_reframing" -> Icons.Filled.Favorite
    "prepare_negative_emotions" -> Icons.Filled.Notifications
    "self_esteem" -> Icons.Filled.FavoriteBorder
    "sentence_completion" -> Icons.Filled.Create
    "adhd_planner" -> Icons.Filled.CheckCircle
    else -> Icons.Filled.Edit
}

/** One quiet line icon per moment group in the library. */
private fun groupIcon(group: String): ImageVector = when (group) {
    "For anxious thoughts" -> Icons.Filled.Face
    "For low days" -> Icons.Filled.Favorite
    "For overthinking" -> Icons.Filled.Refresh
    "For focus" -> Icons.Filled.Star
    else -> Icons.Filled.Edit
}

/** A library entry: a worksheet, the planner, or a learn-and-keep-going tile. */
private data class ToolEntry(
    val title: String,
    val description: String,
    val minutes: Int,
    val icon: ImageVector,
    val meta: String? = null,
    val onClick: () -> Unit,
)

@Composable
fun ToolsScreen(vm: AppViewModel, snap: Snapshot, navigate: (Screen) -> Unit) {
    val colors = MindTheme.colors
    val spacing = MindTheme.spacing
    val scheme = MaterialTheme.colorScheme
    val dateFormat = remember { DateTimeFormatter.ofPattern("d MMM") }
    val hour = remember { LocalTime.now().hour }
    var query by remember { mutableStateOf("") }
    val searching = query.isNotBlank()

    fun matches(vararg texts: String): Boolean =
        !searching || texts.any { it.contains(query.trim(), ignoreCase = true) }

    // Moment groups come from the worksheet data; this only fixes their order
    // (anxious thoughts, low days, overthinking, focus) and keeps any future
    // group visible after them rather than dropping it. The behavioural
    // planner leads the low-days group, as in the design.
    val grouped = remember { WORKSHEETS.groupBy { it.group } }
    val groupOrder = remember(grouped) {
        val preferred = listOf("For anxious thoughts", "For low days", "For overthinking", "For focus")
        preferred.filter { it in grouped } + grouped.keys.filter { it !in preferred }
    }
    val planner = ToolEntry(
        title = "Behavioral activation planner",
        description = "Plan enjoyable activities and small responsibilities",
        minutes = 10,
        icon = Icons.Filled.CheckCircle,
        onClick = { navigate(Screen.Behavioral) },
    )
    val groups: List<Pair<String, List<ToolEntry>>> = groupOrder.map { group ->
        val worksheets = grouped[group].orEmpty().map { type ->
            ToolEntry(
                title = type.title,
                description = type.description.trimEnd('.'),
                minutes = type.minutes,
                icon = worksheetIcon(type.id),
                onClick = { navigate(Screen.WorksheetPlayer(type.id)) },
            )
        }
        val entries = if (group == "For low days") listOf(planner) + worksheets else worksheets
        group to entries.filter { matches(it.title, it.description, group) }
    }.filter { it.second.isNotEmpty() }

    val learnEntries = listOf(
        ToolEntry(
            title = "Wellness kit courses",
            description = "Short lessons and knowledge tests, here in Tools",
            minutes = 0,
            icon = Icons.Filled.PlayArrow,
            meta = if (snap.courseProgress.isEmpty()) {
                "Start a kit"
            } else {
                "${snap.courseProgress.size} started"
            },
            onClick = { navigate(Screen.Courses) },
        ),
        ToolEntry(
            title = "Challenges",
            description = "Gentle multi-day streaks",
            minutes = 0,
            icon = Icons.Filled.DateRange,
            meta = "${snap.challenges.count { !it.completed }} active",
            onClick = { navigate(Screen.Challenges) },
        ),
    ).filter { matches(it.title, it.description) }

    val myWorksheets = snap.worksheets.filter { matches(it.title) }
    val nothingMatches = searching && groups.isEmpty() &&
        learnEntries.isEmpty() && myWorksheets.isEmpty()

    // The garden grows with the share of worksheet kinds finished at least
    // once — real progress, not decoration.
    val completedKinds = remember(snap.worksheets) {
        snap.worksheets.filter { it.status == "completed" }.map { it.typeId }.toSet().size
    }
    val gardenProgress = if (WORKSHEETS.isEmpty()) {
        0f
    } else {
        completedKinds.toFloat() / WORKSHEETS.size.toFloat()
    }

    var rowIndex = 0

    Page(title = "Tools") {
        // Hero: the garden band carries this screen's colour (and its one
        // amber sun), so the library below can stay quiet paper and pine.
        Box(
            Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(MindRadius.card))
                .border(1.dp, colors.hairline, RoundedCornerShape(MindRadius.card))
                .entrance(0),
        ) {
            GardenScene(
                modifier = Modifier.fillMaxSize(),
                hour = hour,
                dark = colors.isDark,
                progress = gardenProgress,
            )
        }
        Spacer(Modifier.height(spacing.md))
        Text(
            "Worksheets for the moment you're in",
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.entrance(1),
        )
        Spacer(Modifier.height(spacing.xxs))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.entrance(1),
        ) {
            CountUpText(
                value = WORKSHEETS.size + 1,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier,
            )
            Text(
                " tools, grouped by moment · all free, all yours",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }

        Spacer(Modifier.height(spacing.lg))
        QuietTextField(
            value = query,
            onValueChange = { query = it },
            label = "Search tools",
            placeholder = "Thought record, focus, low days",
            singleLine = true,
            modifier = Modifier.entrance(2),
        )
        if (searching) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (nothingMatches) "Nothing matches that yet" else "Matching tools",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    modifier = Modifier.weight(1f),
                )
                QuietTextButton("Clear search") { query = "" }
            }
        }

        if (nothingMatches) {
            EmptyState(
                title = "No tools match \"${query.trim()}\"",
                message = "Try a moment instead — anxious, low, focus — or browse the whole library.",
                icon = Icons.Filled.Search,
                actionLabel = "Show everything",
                onAction = { query = "" },
            )
        }

        // Grouped by moment: a tinted, illustrated band per group, the first
        // tool as a larger feature tile, the rest as a two-column tile grid.
        val bandTints = listOf(
            scheme.primaryContainer,
            colors.sageTint,
            scheme.surfaceContainer,
            scheme.surfaceContainerHigh,
        )
        groups.forEachIndexed { groupIndex, (group, entries) ->
            Spacer(Modifier.height(spacing.xl))
            GroupBand(
                group = group,
                entries = entries,
                tint = bandTints[groupIndex % bandTints.size],
                modifier = Modifier.entrance((rowIndex++).coerceAtMost(6)),
            )
            Spacer(Modifier.height(spacing.sm))
            FeatureTile(entry = entries.first(), modifier = Modifier.entrance((rowIndex++).coerceAtMost(6)))
            entries.drop(1).chunked(2).forEach { pair ->
                Spacer(Modifier.height(spacing.sm))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                        .entrance((rowIndex++).coerceAtMost(6)),
                ) {
                    pair.forEach { entry ->
                        ToolTile(entry = entry, modifier = Modifier.weight(1f))
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        if (!searching || learnEntries.isNotEmpty()) {
            Spacer(Modifier.height(spacing.xl))
            HillsDivider(modifier = Modifier.fillMaxWidth().height(24.dp), dark = colors.isDark)
            SectionTitle("Learn and keep going")
            val learn = if ("For low days" in grouped || searching) {
                learnEntries
            } else {
                // No low-days group in the data: the planner still needs a home.
                listOf(planner) + learnEntries
            }
            learn.chunked(2).forEach { pair ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                        .entrance((rowIndex++).coerceAtMost(6)),
                ) {
                    pair.forEach { entry ->
                        ToolTile(entry = entry, modifier = Modifier.weight(1f))
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(spacing.sm))
            }
        }

        if (!searching || myWorksheets.isNotEmpty()) {
            SectionTitle("Your worksheets")
            if (snap.worksheets.isEmpty()) {
                EmptyState(
                    title = "No worksheets yet",
                    message = "Drafts and finished worksheets will live here.",
                    icon = Icons.Filled.Edit,
                )
            } else {
                myWorksheets.take(20).forEach { entry ->
                    val statusLabel = when (entry.status) {
                        "completed" -> "Completed"
                        "draft" -> "Draft"
                        "planned" -> "Planned"
                        else -> entry.status
                    }
                    val date = LocalDate.ofEpochDay(entry.updatedAt / 86_400_000).format(dateFormat)
                    FlatRow(
                        title = entry.title,
                        subtitle = "$statusLabel · $date",
                        trailing = if (entry.status == "completed") null else "Continue",
                        chevron = entry.status != "completed",
                        leading = { IconChip(worksheetIcon(entry.typeId)) },
                        trailingContent = if (entry.status == "completed") {
                            { AnimatedTick(done = true, contentDescription = "Completed") }
                        } else {
                            null
                        },
                        modifier = Modifier.entrance((rowIndex++).coerceAtMost(6)),
                        onClick = { navigate(Screen.WorksheetPlayer(entry.typeId, entry.id)) },
                    )
                }
            }
        }

        if (snap.behaviorals.isNotEmpty() && !searching) {
            SectionTitle("Behavioral plans")
            snap.behaviorals.take(10).forEach { plan ->
                FlatRow(
                    title = plan.activities.replace(SEP, ", ").ifBlank { "Activity plan" },
                    subtitle = if (plan.done) "Completed" else "Planned · ${plan.durationMinutes} min",
                    chevron = true,
                    leading = { IconChip(Icons.Filled.CheckCircle) },
                    trailingContent = if (plan.done) {
                        { AnimatedTick(done = true, contentDescription = "Completed") }
                    } else {
                        null
                    },
                    modifier = Modifier.entrance((rowIndex++).coerceAtMost(6)),
                    onClick = { navigate(Screen.Behavioral) },
                )
            }
        }
    }
}

/** Illustrated moment header: tint band, icon in a paper circle, quiet meta. */
@Composable
private fun GroupBand(
    group: String,
    entries: List<ToolEntry>,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val colors = MindTheme.colors
    val spacing = MindTheme.spacing
    val minutes = entries.map { it.minutes }.filter { it > 0 }
    val meta = buildString {
        append("${entries.size} ${if (entries.size == 1) "tool" else "tools"}")
        if (minutes.isNotEmpty()) {
            val lo = minutes.min()
            val hi = minutes.max()
            append(if (lo == hi) " · $lo min" else " · $lo–$hi min")
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MindRadius.inner))
            .background(tint)
            .padding(horizontal = spacing.md, vertical = spacing.sm),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface),
        ) {
            LineIcon(
                groupIcon(group),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            group,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        Text(meta, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
    }
}

/** The first tool in a group, larger: big icon chip, full description, start. */
@Composable
private fun FeatureTile(entry: ToolEntry, modifier: Modifier = Modifier) {
    val colors = MindTheme.colors
    val spacing = MindTheme.spacing
    val interaction = remember { MutableInteractionSource() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MindRadius.card))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, colors.hairline, RoundedCornerShape(MindRadius.card))
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = entry.onClick,
            )
            .pressFeedback(interaction)
            .padding(spacing.cardPadding),
    ) {
        IconChip(entry.icon, containerSize = 56.dp, iconSize = 28.dp)
        Column(Modifier.weight(1f)) {
            Text(entry.title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(spacing.xxs))
            Text(
                entry.description,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(spacing.sm))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    entry.meta ?: "${entry.minutes} min",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
                Spacer(Modifier.width(spacing.md))
                Text(
                    "Start",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                LineIcon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    size = 18.dp,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

/** A grid tile for the rest of a group: icon chip, title, description, minutes. */
@Composable
private fun ToolTile(entry: ToolEntry, modifier: Modifier = Modifier) {
    val colors = MindTheme.colors
    val spacing = MindTheme.spacing
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxHeight()
            .heightIn(min = 152.dp)
            .clip(RoundedCornerShape(MindRadius.inner))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, colors.hairline, RoundedCornerShape(MindRadius.inner))
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = entry.onClick,
            )
            .pressFeedback(interaction)
            .padding(spacing.md),
    ) {
        IconChip(entry.icon)
        Spacer(Modifier.height(spacing.sm))
        Text(
            entry.title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(spacing.xxs))
        Text(
            entry.description,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(spacing.sm))
        Text(
            entry.meta ?: "${entry.minutes} min",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted,
        )
    }
}

@Composable
fun WorksheetPlayerScreen(
    vm: AppViewModel,
    snap: Snapshot,
    typeId: String,
    existingId: Long,
    onDone: () -> Unit,
) {
    val type = worksheetById(typeId)
    val existing = snap.worksheets.firstOrNull { it.id == existingId }
    val answers = remember(existingId, typeId) {
        mutableStateListOf<String>().apply {
            val saved = existing?.answers?.split(SEP).orEmpty()
            addAll(List(type.prompts.size) { saved.getOrElse(it) { "" } })
        }
    }
    // Exact flow: prompts only, no mood before/after wrap. Step n = completion.
    var step by remember { mutableIntStateOf(0) }
    var lastStep by remember { mutableIntStateOf(0) }
    val total = type.prompts.size
    val answered = worksheetAnsweredCount(answers)
    val complete = worksheetComplete(answers, total)
    val colors = MindTheme.colors
    val spacing = MindTheme.spacing

    LaunchedEffect(step) { lastStep = step }

    fun save(status: String) {
        val now = System.currentTimeMillis()
        vm.act {
            saveWorksheet(
                WorksheetEntity(
                    id = existing?.id ?: 0,
                    typeId = type.id,
                    title = type.title,
                    status = status,
                    answers = answers.joinToString(SEP),
                    // Legacy columns kept for old rows; generic worksheets no
                    // longer collect mood before/after.
                    moodBefore = existing?.moodBefore ?: 0,
                    moodAfter = existing?.moodAfter ?: 0,
                    plannedEpochDay = if (status == "planned") vm.today.plusDays(1).toEpochDay() else 0,
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now,
                ),
                vm.today,
            )
        }
    }

    Page(title = type.title, subtitle = type.description, onBack = onDone) {
        // The step journey: a path of nodes you walk, one per prompt, instead
        // of a bare progress line. Amber waits for the completion sun.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                if (step < total) "Step ${step + 1} of $total" else "Review",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
                modifier = Modifier.weight(1f),
            )
            Text(
                "$answered of $total answered · ${type.minutes} min",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
            )
        }
        Spacer(Modifier.height(spacing.xs))
        PathNodes(
            total = total,
            done = answered,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(spacing.lg))
        CalmCrossfade(targetState = step, forward = step >= lastStep, label = "worksheetStep") { current ->
            Column(Modifier.fillMaxWidth()) {
                if (current < total) {
                    val idx = current
                    val hint = type.promptHint(idx)
                    StepCard {
                        Text(type.prompts[idx], style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(spacing.md))
                        QuietTextField(
                            value = answers[idx],
                            onValueChange = { answers[idx] = it },
                            label = "Your answer",
                            placeholder = "Write it as it comes",
                            minLines = 5,
                            modifier = Modifier.heightIn(min = 140.dp),
                        )
                        Spacer(Modifier.height(spacing.md))
                        // The element's own guidance when the schema has one,
                        // else the kind-scientist hint, warmed: sage band,
                        // the sprout beside it, no alarm-bell icon.
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(MindRadius.inner))
                                .background(colors.sageTint)
                                .padding(horizontal = spacing.md, vertical = spacing.sm),
                        ) {
                            SproutAvatar(size = 32.dp, breathing = false)
                            Text(
                                hint.ifBlank {
                                    if (type.id in setOf(
                                            "thought_record",
                                            "socratic_questions",
                                            "examining_evidence",
                                            "challenging_anxious_thoughts",
                                        )
                                    ) {
                                        "Think like a kind scientist, not a prosecutor."
                                    } else {
                                        "There are no right answers here. Brief and honest is enough."
                                    }
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(spacing.lg))
                    PrimaryButton(
                        if (current == total - 1) "Review" else "Continue",
                    ) { step++ }
                    Spacer(Modifier.height(spacing.xs))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        QuietTextButton("Back", enabled = step > 0) { if (step > 0) step-- }
                        Spacer(Modifier.weight(1f))
                        QuietTextButton("Save and finish later") { save("draft"); onDone() }
                    }
                    QuietTextButton(
                        "Plan for tomorrow",
                        modifier = Modifier.fillMaxWidth(),
                    ) { save("planned"); onDone() }
                } else {
                    // Completion moment: leaves burst around the screen's one
                    // amber sun once every element is answered.
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(104.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        LeafBurst(
                            trigger = if (complete) 1 else 0,
                            modifier = Modifier.fillMaxSize(),
                        )
                        SunMark(size = 56.dp, breathing = complete)
                    }
                    Spacer(Modifier.height(spacing.md))
                    Text(
                        if (complete) {
                            "Every step answered. That is the practice."
                        } else {
                            "${total - answered} step${if (total - answered == 1) "" else "s"} still blank — " +
                                "a worksheet completes when every step has an answer. " +
                                "Brief and honest is enough, or save a draft and return."
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(spacing.lg))
                    PrimaryButton("Save worksheet", enabled = complete) {
                        save("completed"); onDone()
                    }
                    if (!complete) {
                        Spacer(Modifier.height(spacing.xs))
                        QuietTextButton(
                            "Go to first blank step",
                            modifier = Modifier.fillMaxWidth(),
                        ) { step = answers.indexOfFirst { it.isBlank() }.coerceAtLeast(0) }
                        QuietTextButton(
                            "Save draft instead",
                            modifier = Modifier.fillMaxWidth(),
                        ) { save("draft"); onDone() }
                    }
                    QuietTextButton("Back", modifier = Modifier.fillMaxWidth()) {
                        if (step > 0) step--
                    }
                    if (existing != null) {
                        Spacer(Modifier.height(spacing.xs))
                        QuietTextButton(
                            "Delete this worksheet",
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            vm.act { deleteWorksheet(existing.id) }
                            onDone()
                        }
                    }
                }
            }
        }
    }
}

/** The elevated step card: flat paper lift, hairline, generous padding. */
@Composable
private fun StepCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(MindRadius.card),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MindTheme.colors.hairline),
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(MindTheme.spacing.cardPadding),
            content = content,
        )
    }
}


/**
 * Behavioural activation, exact shape: exactly 3 activities + exactly 3
 * responsibilities as free text (trimmed length >= 2), discrete 0–8 ratings
 * for depression/pleasure/achievement before and after. The 18-activity
 * catalog is suggestion chips only — tapping one fills the first empty field.
 * Stored unit-separator joined in the existing columns (migration-safe).
 */
@Composable
fun BehavioralScreen(vm: AppViewModel, snap: Snapshot, onDone: () -> Unit) {
    val activities = remember { mutableStateListOf("", "", "") }
    val responsibilities = remember { mutableStateListOf("", "", "") }
    var reminder by remember { mutableStateOf(false) }
    var depression by remember { mutableIntStateOf(4) }
    var pleasure by remember { mutableIntStateOf(4) }
    var achievement by remember { mutableIntStateOf(4) }
    var saved by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }
    // After-ratings start unset: prefilled 4/4/4 would fabricate a
    // delta of zero for anyone who never touched them.
    var depressionAfter by remember { mutableIntStateOf(-1) }
    var pleasureAfter by remember { mutableIntStateOf(-1) }
    var achievementAfter by remember { mutableIntStateOf(-1) }
    val colors = MindTheme.colors
    val spacing = MindTheme.spacing

    val planValid = isValidBehavioralPlan(activities, responsibilities)
    val activitiesValid = isValidBehavioralItems(activities)
    val responsibilitiesValid = isValidBehavioralItems(responsibilities)

    fun entity(done: Boolean): BehavioralEntity = BehavioralEntity(
        epochDay = vm.today.toEpochDay(),
        activities = activities.map { it.trim() }.joinToString(SEP),
        responsibilities = responsibilities.map { it.trim() }.joinToString(SEP),
        reminder = reminder,
        done = done,
        depressionBefore = depression,
        pleasureBefore = pleasure,
        achievementBefore = achievement,
        depressionAfter = if (done) depressionAfter else -1,
        pleasureAfter = if (done) pleasureAfter else -1,
        achievementAfter = if (done) achievementAfter else -1,
        createdAt = System.currentTimeMillis(),
    )

    Page(
        title = "Behavioral Activation",
        subtitle = "Action first, motivation follows",
        onBack = onDone,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            modifier = Modifier.fillMaxWidth().entrance(0),
        ) {
            Text(
                "Three small steps, honestly rated",
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.weight(1f),
            )
            SproutAvatar(size = 56.dp, breathing = true)
        }
        Spacer(Modifier.height(spacing.sm))
        HillsDivider(modifier = Modifier.fillMaxWidth().height(24.dp), dark = colors.isDark)
        Spacer(Modifier.height(spacing.md))
        Text(
            "When mood is low, action comes before motivation. Name three activities " +
                "you enjoy and three responsibilities you've been avoiding, then rate " +
                "how you feel before and after. The ratings are the proof it works.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )

        SectionTitle(
            "Activities you enjoy",
            trailing = "${activities.count { it.trim().length >= 2 }} of 3",
        )
        activities.indices.forEach { i ->
            QuietTextField(
                value = activities[i],
                onValueChange = { activities[i] = it },
                label = "Activity ${i + 1}",
                placeholder = listOf("Take a short walk", "Listen to music", "Call a friend")[i],
                singleLine = true,
            )
            Spacer(Modifier.height(spacing.sm))
        }
        Text(
            "Need ideas? Tap a suggestion to fill the next empty field.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted,
        )
        Spacer(Modifier.height(spacing.xs))
        ACTIVITIES.chunked(3).forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                modifier = Modifier.fillMaxWidth(),
            ) {
                row.forEach { activity ->
                    SelectChip(
                        activity.title,
                        selected = activities.any { it.trim() == activity.title },
                        modifier = Modifier.weight(1f),
                    ) {
                        val empty = activities.indexOfFirst { it.isBlank() }
                        if (empty >= 0) activities[empty] = activity.title
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(spacing.xs))
        }

        SectionTitle(
            "Responsibilities you've been avoiding",
            trailing = "${responsibilities.count { it.trim().length >= 2 }} of 3",
        )
        responsibilities.indices.forEach { i ->
            QuietTextField(
                value = responsibilities[i],
                onValueChange = { responsibilities[i] = it },
                label = "Responsibility ${i + 1}",
                singleLine = true,
            )
            Spacer(Modifier.height(spacing.sm))
        }

        Spacer(Modifier.height(spacing.sm))
        HairlineDivider()
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .semantics(mergeDescendants = true) {}
                .toggleable(value = reminder, role = Role.Switch) { reminder = it },
        ) {
            LineIcon(
                Icons.Filled.Notifications,
                contentDescription = null,
                tint = colors.textSecondary,
            )
            Column(Modifier.weight(1f)) {
                Text("Remind me", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Stored with the plan, on this device only",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }
            Switch(
                checked = reminder,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    checkedBorderColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = colors.textMuted,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    uncheckedBorderColor = colors.hairline,
                ),
            )
        }
        HairlineDivider()

        SectionTitle("How do you feel before?", trailing = "0 to 8")
        StepCard {
            RatingRow("Depression", depression) { depression = it }
            RatingRow("Pleasure", pleasure) { pleasure = it }
            RatingRow("Achievement", achievement) { achievement = it }
        }
        Spacer(Modifier.height(spacing.lg))

        if (!completed) {
            PrimaryButton("Save today's plan", enabled = planValid) {
                vm.act { saveBehavioral(entity(done = false), vm.today) }
                saved = true
            }
            if (!planValid) {
                Spacer(Modifier.height(spacing.xs))
                Text(
                    when {
                        !activitiesValid && !responsibilitiesValid ->
                            "Name all three activities and all three responsibilities to save."
                        !activitiesValid -> "Name all three activities to save."
                        else -> "Name all three responsibilities to save."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (saved) {
                Spacer(Modifier.height(spacing.md))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    AnimatedTick(done = true, contentDescription = "Plan saved")
                    Text(
                        "Plan saved. When you've done it, rate how you feel after.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.weight(1f),
                    )
                }
                SectionTitle("How do you feel after?", trailing = "0 to 8")
                StepCard {
                    RatingRow("Depression", depressionAfter) { depressionAfter = it }
                    RatingRow("Pleasure", pleasureAfter) { pleasureAfter = it }
                    RatingRow("Achievement", achievementAfter) { achievementAfter = it }
                }
                Spacer(Modifier.height(spacing.md))
                PrimaryButton("Mark completed", enabled = planValid && depressionAfter >= 0 && pleasureAfter >= 0 && achievementAfter >= 0) {
                    val plan = snap.behaviorals.firstOrNull {
                        it.epochDay == vm.today.toEpochDay() && !it.done
                    }
                    vm.act {
                        saveBehavioral(
                            plan?.copy(
                                activities = activities.map { it.trim() }.joinToString(SEP),
                                responsibilities = responsibilities.map { it.trim() }
                                    .joinToString(SEP),
                                reminder = reminder,
                                done = true,
                                depressionBefore = depression,
                                pleasureBefore = pleasure,
                                achievementBefore = achievement,
                                depressionAfter = depressionAfter,
                                pleasureAfter = pleasureAfter,
                                achievementAfter = achievementAfter,
                            ) ?: entity(done = true),
                            vm.today,
                        )
                    }
                    completed = true
                }
            }
        } else {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(104.dp),
                contentAlignment = Alignment.Center,
            ) {
                LeafBurst(trigger = 1, modifier = Modifier.fillMaxSize())
                SunMark(size = 56.dp, breathing = true)
            }
            Spacer(Modifier.height(spacing.md))
            Text(
                "Completed — well done. Depression $depression → $depressionAfter, " +
                    "pleasure $pleasure → $pleasureAfter, achievement " +
                    "$achievement → $achievementAfter. That shift is the data " +
                    "that matters.",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(spacing.lg))
            PrimaryButton("Back to tools") { onDone() }
        }
    }
}

/**
 * Discrete 0–8 rating (exact): nine tappable steps, None to Extreme,
 * instead of a slider. The chosen step fills sage; the value is spoken
 * for accessibility.
 */
@Composable
private fun RatingRow(label: String, value: Int, onChange: (Int) -> Unit) {
    val colors = MindTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = MindTheme.spacing.xs)
            .semantics { contentDescription = if (value < 0) "$label, not rated yet" else "$label, $value of 8" },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                if (value < 0) "–" else "$value",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textSecondary,
            )
        }
        Spacer(Modifier.height(MindTheme.spacing.xs))
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            (0..8).forEach { step ->
                val selected = step == value
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = MindTheme.spacing.touchTarget)
                        .clip(RoundedCornerShape(MindRadius.inner))
                        .background(
                            if (selected) colors.sageTint
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                        )
                        .border(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else colors.hairline,
                            RoundedCornerShape(MindRadius.inner),
                        )
                        .selectable(selected = selected, role = Role.RadioButton) {
                            onChange(step)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "$step",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            colors.textMuted
                        },
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "None",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
            )
            Text(
                "Extreme",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
            )
        }
    }
}
