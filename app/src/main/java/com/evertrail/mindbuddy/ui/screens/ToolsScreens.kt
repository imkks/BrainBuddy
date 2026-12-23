package com.evertrail.mindbuddy.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.evertrail.mindbuddy.data.ACTIVITIES
import com.evertrail.mindbuddy.data.BehavioralEntity
import com.evertrail.mindbuddy.data.Snapshot
import com.evertrail.mindbuddy.data.WORKSHEETS
import com.evertrail.mindbuddy.data.WorksheetEntity
import com.evertrail.mindbuddy.data.worksheetById
import com.evertrail.mindbuddy.ui.theme.MindTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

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

/** One quiet line icon per activity category, from material-icons-core only. */
private fun activityIcon(category: String): ImageVector = when (category) {
    "Connect" -> Icons.Filled.Call
    "Home" -> Icons.Filled.Home
    "Rest" -> Icons.Filled.Star
    "Calm" -> Icons.Filled.Face
    "Move" -> Icons.Filled.Refresh
    "Reflect" -> Icons.Filled.Edit
    "Care" -> Icons.Filled.Favorite
    "Create" -> Icons.Filled.Create
    else -> Icons.Filled.CheckCircle
}

@Composable
fun ToolsScreen(vm: AppViewModel, snap: Snapshot, navigate: (Screen) -> Unit) {
    val dateFormat = remember { DateTimeFormatter.ofPattern("d MMM") }
    // Moment groups come from the worksheet data; this only fixes their order
    // (anxious thoughts, low days, overthinking, focus) and keeps any future
    // group visible after them rather than dropping it.
    val grouped = remember { WORKSHEETS.groupBy { it.group } }
    val groupOrder = remember(grouped) {
        val preferred = listOf("For anxious thoughts", "For low days", "For overthinking", "For focus")
        preferred.filter { it in grouped } + grouped.keys.filter { it !in preferred }
    }
    var rowIndex = 0

    Page(
        title = "Tools",
        subtitle = "Worksheets and planners for the moment you're in. All free, all yours.",
    ) {
        groupOrder.forEach { group ->
            SectionTitle(group)
            if (group == "For low days") {
                // The planner belongs with the low-days moment, as in the design.
                FlatRow(
                    title = "Behavioral activation planner",
                    subtitle = "Plan enjoyable activities and small responsibilities · 10 min",
                    chevron = true,
                    leading = { IconChip(Icons.Filled.CheckCircle) },
                    modifier = Modifier.entrance((rowIndex++).coerceAtMost(5)),
                    onClick = { navigate(Screen.Behavioral) },
                )
            }
            grouped[group].orEmpty().forEach { type ->
                FlatRow(
                    title = type.title,
                    subtitle = "${type.description.trimEnd('.')} · ${type.minutes} min",
                    chevron = true,
                    leading = { IconChip(worksheetIcon(type.id)) },
                    // The amber sun on the thought record is this screen's one amber element.
                    trailingContent = if (type.id == "thought_record") {
                        { SunMark(size = 18.dp) }
                    } else {
                        null
                    },
                    modifier = Modifier.entrance((rowIndex++).coerceAtMost(5)),
                    onClick = { navigate(Screen.WorksheetPlayer(type.id)) },
                )
            }
        }

        SectionTitle("Learn and keep going")
        if ("For low days" !in grouped) {
            FlatRow(
                title = "Behavioral activation planner",
                subtitle = "Plan enjoyable activities and small responsibilities · 10 min",
                chevron = true,
                leading = { IconChip(Icons.Filled.CheckCircle) },
                modifier = Modifier.entrance((rowIndex++).coerceAtMost(5)),
                onClick = { navigate(Screen.Behavioral) },
            )
        }
        FlatRow(
            title = "Wellness kit courses",
            subtitle = "Short lessons and knowledge tests, here in Tools",
            trailing = "2 kits",
            chevron = true,
            leading = { IconChip(Icons.Filled.PlayArrow) },
            modifier = Modifier.entrance((rowIndex++).coerceAtMost(5)),
            onClick = { navigate(Screen.Courses) },
        )
        FlatRow(
            title = "Challenges",
            subtitle = "Gentle multi-day streaks",
            trailing = "${snap.challenges.count { !it.completed }} active",
            chevron = true,
            leading = { IconChip(Icons.Filled.DateRange) },
            modifier = Modifier.entrance((rowIndex++).coerceAtMost(5)),
            onClick = { navigate(Screen.Challenges) },
        )

        SectionTitle("Your worksheets")
        if (snap.worksheets.isEmpty()) {
            EmptyState(
                title = "No worksheets yet",
                message = "Drafts and finished worksheets will live here.",
                icon = Icons.Filled.Edit,
            )
        } else {
            snap.worksheets.take(20).forEach { entry ->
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
                    modifier = Modifier.entrance((rowIndex++).coerceAtMost(5)),
                    onClick = { navigate(Screen.WorksheetPlayer(entry.typeId, entry.id)) },
                )
            }
        }

        if (snap.behaviorals.isNotEmpty()) {
            SectionTitle("Behavioral plans")
            snap.behaviorals.take(10).forEach { plan ->
                FlatRow(
                    title = plan.activities.ifBlank { "Activity plan" },
                    subtitle = if (plan.done) "Completed" else "Planned · ${plan.durationMinutes} min",
                    chevron = true,
                    leading = { IconChip(Icons.Filled.CheckCircle) },
                    trailingContent = if (plan.done) {
                        { AnimatedTick(done = true, contentDescription = "Completed") }
                    } else {
                        null
                    },
                    modifier = Modifier.entrance((rowIndex++).coerceAtMost(5)),
                    onClick = { navigate(Screen.Behavioral) },
                )
            }
        }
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
    var step by remember { mutableIntStateOf(0) } // 0 mood-before, 1..n prompts, n+1 mood-after
    var lastStep by remember { mutableIntStateOf(0) }
    var moodBefore by remember { mutableIntStateOf(existing?.moodBefore ?: 0) }
    var moodAfter by remember { mutableIntStateOf(existing?.moodAfter ?: 0) }
    val total = type.prompts.size + 2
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
                    moodBefore = moodBefore,
                    moodAfter = moodAfter,
                    plannedEpochDay = if (status == "planned") vm.today.plusDays(1).toEpochDay() else 0,
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now,
                ),
                vm.today,
            )
        }
    }

    Page(title = type.title, subtitle = type.description, onBack = onDone) {
        // The amber dot on this line is the screen's one amber element.
        StepProgress(currentStep = step + 1, totalSteps = total)
        Spacer(Modifier.height(spacing.lg))
        CalmCrossfade(targetState = step, forward = step >= lastStep, label = "worksheetStep") { current ->
            Column(Modifier.fillMaxWidth()) {
                when {
                    current == 0 -> {
                        Text(
                            "Before you start — how is your mood?",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Spacer(Modifier.height(spacing.xs))
                        Text(
                            "There is no right answer. This just marks where you started.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                        Spacer(Modifier.height(spacing.lg))
                        MoodSelector(selected = moodBefore) { moodBefore = it }
                        Spacer(Modifier.height(spacing.xl))
                        PrimaryButton("Begin", enabled = moodBefore > 0) { step = 1 }
                        Spacer(Modifier.height(spacing.xs))
                        QuietTextButton(
                            "Skip mood check",
                            modifier = Modifier.fillMaxWidth(),
                        ) { step = 1 }
                    }
                    current <= type.prompts.size -> {
                        val idx = current - 1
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            LineIcon(
                                Icons.Filled.Info,
                                contentDescription = null,
                                tint = colors.textMuted,
                            )
                            Text(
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
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(spacing.xl))
                        PrimaryButton(
                            if (current == type.prompts.size) "Finish" else "Continue",
                        ) { step++ }
                        Spacer(Modifier.height(spacing.xs))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            QuietTextButton("Back") { if (step > 0) step-- }
                            Spacer(Modifier.weight(1f))
                            QuietTextButton("Save and finish later") { save("draft"); onDone() }
                        }
                        QuietTextButton(
                            "Plan for tomorrow",
                            modifier = Modifier.fillMaxWidth(),
                        ) { save("planned"); onDone() }
                    }
                    else -> {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            AnimatedTick(
                                done = moodAfter > 0,
                                size = 44.dp,
                                contentDescription = if (moodAfter > 0) {
                                    "Worksheet complete"
                                } else {
                                    "One last check-in"
                                },
                            )
                        }
                        Spacer(Modifier.height(spacing.md))
                        Text(
                            "And now — how is your mood?",
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(spacing.lg))
                        MoodSelector(selected = moodAfter) { moodAfter = it }
                        if (moodBefore > 0 && moodAfter > 0) {
                            Spacer(Modifier.height(spacing.lg))
                            QuietCard {
                                Text(
                                    when {
                                        moodAfter > moodBefore ->
                                            "A little lighter than when you started. Notice what helped."
                                        moodAfter < moodBefore ->
                                            "Heavier right now is okay — looking at hard thoughts can stir feelings before they settle."
                                        else -> "Steady. The practice still counts."
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                        Spacer(Modifier.height(spacing.xl))
                        PrimaryButton("Save worksheet") { save("completed"); onDone() }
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
}

@Composable
fun BehavioralScreen(vm: AppViewModel, snap: Snapshot, onDone: () -> Unit) {
    val selected = remember { mutableStateListOf<String>() }
    val responsibilities = remember { mutableStateListOf("", "", "") }
    var duration by remember { mutableIntStateOf(15) }
    var reminder by remember { mutableStateOf(false) }
    var depression by remember { mutableIntStateOf(5) }
    var pleasure by remember { mutableIntStateOf(5) }
    var achievement by remember { mutableIntStateOf(5) }
    var savedId by remember { mutableStateOf<Long?>(null) }
    var completed by remember { mutableStateOf(false) }
    var depressionAfter by remember { mutableIntStateOf(5) }
    var pleasureAfter by remember { mutableIntStateOf(5) }
    var achievementAfter by remember { mutableIntStateOf(5) }
    val colors = MindTheme.colors
    val spacing = MindTheme.spacing

    Page(title = "Behavioral activation", onBack = onDone) {
        Text(
            "When mood is low, action comes before motivation. Choose enjoyable activities, " +
                "add up to three responsibilities you've been avoiding, and notice mood before and after.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )

        SectionTitle(
            "Choose activities",
            trailing = if (selected.isEmpty()) null else "${selected.size} chosen",
        )
        if (ACTIVITIES.isEmpty()) {
            EmptyState(
                title = "No activities to choose from yet",
                message = "Activities will appear here when they are available.",
                icon = Icons.Filled.CheckCircle,
            )
        } else {
            ACTIVITIES.forEachIndexed { index, activity ->
                val chosen = activity.title in selected
                FlatRow(
                    title = activity.title,
                    subtitle = "${activity.category} · ${activity.effort} · ${activity.minutes} min",
                    selected = chosen,
                    leading = { IconChip(activityIcon(activity.category)) },
                    trailingContent = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            // The amber sun marks the first chosen activity, and
                            // is this screen's one amber element.
                            if (chosen && selected.firstOrNull() == activity.title) {
                                SunMark(size = 18.dp)
                            }
                            AnimatedTick(
                                done = chosen,
                                contentDescription = if (chosen) "Selected" else "Not selected",
                            )
                        }
                    },
                    modifier = Modifier.entrance(index.coerceAtMost(5)),
                    onClick = {
                        if (activity.title in selected) {
                            selected.remove(activity.title)
                        } else {
                            selected.add(activity.title)
                        }
                    },
                )
            }
        }

        SectionTitle("Responsibilities, up to three")
        responsibilities.indices.forEach { i ->
            QuietTextField(
                value = responsibilities[i],
                onValueChange = { responsibilities[i] = it },
                label = "Responsibility ${i + 1}",
                singleLine = true,
            )
            Spacer(Modifier.height(spacing.sm))
        }

        SectionTitle("Duration")
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
            listOf(10, 15, 30, 45).forEach { mins ->
                SelectChip(
                    "$mins min",
                    duration == mins,
                    modifier = Modifier.weight(1f),
                ) { duration = mins }
            }
        }

        Spacer(Modifier.height(spacing.lg))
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
                    "A gentle nudge for today's plan",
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

        SectionTitle("Mood before", trailing = "0 to 10")
        MoodSlider("Depression", depression) { depression = it }
        MoodSlider("Pleasure", pleasure) { pleasure = it }
        MoodSlider("Achievement", achievement) { achievement = it }
        Spacer(Modifier.height(spacing.lg))

        if (!completed) {
            PrimaryButton("Save today's plan", enabled = selected.isNotEmpty()) {
                vm.act {
                    saveBehavioral(
                        BehavioralEntity(
                            epochDay = vm.today.toEpochDay(),
                            activities = selected.joinToString(", "),
                            responsibilities = responsibilities.filter { it.isNotBlank() }.joinToString(", "),
                            durationMinutes = duration,
                            reminder = reminder,
                            depressionBefore = depression,
                            pleasureBefore = pleasure,
                            achievementBefore = achievement,
                            createdAt = System.currentTimeMillis(),
                        ),
                        vm.today,
                    )
                }
                savedId = 1L
            }
            if (selected.isEmpty()) {
                Spacer(Modifier.height(spacing.xs))
                Text(
                    "Choose at least one activity to save today's plan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (savedId != null) {
                Spacer(Modifier.height(spacing.md))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    AnimatedTick(done = true, contentDescription = "Plan saved")
                    Text(
                        "Plan saved. When you've done it, record mood after below.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.weight(1f),
                    )
                }
                SectionTitle("Mood after", trailing = "0 to 10")
                MoodSlider("Depression", depressionAfter) { depressionAfter = it }
                MoodSlider("Pleasure", pleasureAfter) { pleasureAfter = it }
                MoodSlider("Achievement", achievementAfter) { achievementAfter = it }
                Spacer(Modifier.height(spacing.md))
                PrimaryButton("Mark completed") {
                    val plan = snap.behaviorals.firstOrNull { it.epochDay == vm.today.toEpochDay() && !it.done }
                    vm.act {
                        saveBehavioral(
                            (plan ?: BehavioralEntity(
                                epochDay = vm.today.toEpochDay(),
                                activities = selected.joinToString(", "),
                                responsibilities = responsibilities.filter { it.isNotBlank() }.joinToString(", "),
                                durationMinutes = duration, reminder = reminder,
                                depressionBefore = depression, pleasureBefore = pleasure,
                                achievementBefore = achievement,
                                createdAt = System.currentTimeMillis(),
                            )).copy(
                                done = true,
                                depressionAfter = depressionAfter,
                                pleasureAfter = pleasureAfter,
                                achievementAfter = achievementAfter,
                            ),
                            vm.today,
                        )
                    }
                    completed = true
                }
            }
        } else {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                AnimatedTick(done = true, size = 44.dp, contentDescription = "Plan completed")
            }
            Spacer(Modifier.height(spacing.md))
            Text(
                "Completed — well done. Notice any shift in pleasure or achievement; that is the data that matters.",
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

@Composable
private fun MoodSlider(label: String, value: Int, onChange: (Int) -> Unit) {
    val colors = MindTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MindTheme.spacing.touchTarget),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.width(112.dp),
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = 0f..10f,
            steps = 9,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = colors.hairline,
                activeTickColor = MaterialTheme.colorScheme.onPrimary,
                inactiveTickColor = colors.textMuted,
            ),
            modifier = Modifier
                .weight(1f)
                .semantics { contentDescription = "$label, $value of 10" },
        )
        Text(
            "$value",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.End,
            modifier = Modifier.width(32.dp),
        )
    }
}
