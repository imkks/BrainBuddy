package com.evertrail.mindbuddy.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.evertrail.mindbuddy.data.ACTIVITIES
import com.evertrail.mindbuddy.data.BehavioralEntity
import com.evertrail.mindbuddy.data.Snapshot
import com.evertrail.mindbuddy.data.WORKSHEETS
import com.evertrail.mindbuddy.data.WorksheetEntity
import com.evertrail.mindbuddy.data.worksheetById
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val SEP = "\u001F"

@Composable
fun ToolsScreen(vm: AppViewModel, snap: Snapshot, navigate: (Screen) -> Unit) {
    Page(title = "Tools") {
        Text(
            "Worksheets and planners for the moment you're in. All free, all yours.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlatRow("Behavioral Activation Planner", "Plan enjoyable activities and small responsibilities", trailing = "10 min") {
            navigate(Screen.Behavioral)
        }
        FlatRow("Wellness Kit courses", "Short lessons and knowledge tests", trailing = "2 kits") {
            navigate(Screen.Courses)
        }
        FlatRow("Challenges", "Gentle multi-day streaks", trailing = "${snap.challenges.count { !it.completed }} active") {
            navigate(Screen.Challenges)
        }
        WORKSHEETS.groupBy { it.group }.forEach { (group, types) ->
            SectionTitle(group)
            types.forEach { type ->
                FlatRow(type.title, type.description, trailing = "${type.minutes} min") {
                    navigate(Screen.WorksheetPlayer(type.id))
                }
            }
        }
        if (snap.worksheets.isNotEmpty()) {
            SectionTitle("Your worksheets")
            snap.worksheets.take(20).forEach { entry ->
                FlatRow(
                    entry.title,
                    "${entry.status} · ${LocalDate.ofEpochDay(entry.updatedAt / 86_400_000).format(DateTimeFormatter.ofPattern("d MMM"))}",
                    trailing = if (entry.status == "completed") "View" else "Continue",
                    done = entry.status == "completed",
                ) { navigate(Screen.WorksheetPlayer(entry.typeId, entry.id)) }
            }
        }
        if (snap.behaviorals.isNotEmpty()) {
            SectionTitle("Behavioral plans")
            snap.behaviorals.take(10).forEach { plan ->
                FlatRow(
                    plan.activities.ifBlank { "Activity plan" },
                    if (plan.done) "Completed" else "Planned · ${plan.durationMinutes} min",
                    done = plan.done,
                ) { navigate(Screen.Behavioral) }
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
    var moodBefore by remember { mutableIntStateOf(existing?.moodBefore ?: 0) }
    var moodAfter by remember { mutableIntStateOf(existing?.moodAfter ?: 0) }
    val total = type.prompts.size + 2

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

    Page(title = type.title, onBack = onDone) {
        Text(
            "Step ${step + 1} of $total · ${type.description}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))
        when {
            step == 0 -> {
                Text("Before you start — how is your mood?", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(16.dp))
                MoodFaces(selected = moodBefore) { moodBefore = it }
                Spacer(Modifier.height(24.dp))
                PrimaryButton("Begin", enabled = moodBefore > 0) { step = 1 }
                Spacer(Modifier.height(12.dp))
                QuietButton("Skip mood check") { step = 1 }
            }
            step <= type.prompts.size -> {
                val idx = step - 1
                Text(type.prompts[idx], style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = answers[idx],
                    onValueChange = { answers[idx] = it },
                    label = { Text("Your answer") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
                )
                Spacer(Modifier.height(24.dp))
                PrimaryButton(if (step == type.prompts.size) "Finish" else "Next") { step++ }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuietButton("Back") { if (step > 0) step-- }
                }
                Spacer(Modifier.height(12.dp))
                QuietButton("Save draft and leave") { save("draft"); onDone() }
                Spacer(Modifier.height(12.dp))
                QuietButton("Plan for tomorrow") { save("planned"); onDone() }
            }
            else -> {
                Text("And now — how is your mood?", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(16.dp))
                MoodFaces(selected = moodAfter) { moodAfter = it }
                if (moodBefore > 0 && moodAfter > 0) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        when {
                            moodAfter > moodBefore -> "A little lighter than when you started. Notice what helped."
                            moodAfter < moodBefore -> "Heavier right now is okay — looking at hard thoughts can stir feelings before they settle."
                            else -> "Steady. The practice still counts."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(24.dp))
                PrimaryButton("Save worksheet") { save("completed"); onDone() }
                if (existing != null) {
                    Spacer(Modifier.height(12.dp))
                    QuietButton("Delete this worksheet") {
                        vm.act { deleteWorksheet(existing.id) }
                        onDone()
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

    Page(title = "Behavioral activation", onBack = onDone) {
        Text(
            "When mood is low, action comes before motivation. Choose enjoyable activities, " +
                "add up to three responsibilities you've been avoiding, and notice mood before and after.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SectionTitle("Choose activities")
        ACTIVITIES.forEach { activity ->
            FlatRow(
                activity.title,
                "${activity.category} · ${activity.effort}",
                trailing = "${activity.minutes} min",
                done = activity.title in selected,
            ) {
                if (activity.title in selected) selected.remove(activity.title) else selected.add(activity.title)
            }
        }
        SectionTitle("Responsibilities (up to 3)")
        responsibilities.indices.forEach { i ->
            OutlinedTextField(
                value = responsibilities[i],
                onValueChange = { responsibilities[i] = it },
                label = { Text("Responsibility ${i + 1}") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
        }
        SectionTitle("Duration")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(10, 15, 30, 45).forEach { mins ->
                SelectChip("$mins min", duration == mins) { duration = mins }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Remind me", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Switch(checked = reminder, onCheckedChange = { reminder = it })
        }
        SectionTitle("Mood before (0–10)")
        MoodSlider("Depression", depression) { depression = it }
        MoodSlider("Pleasure", pleasure) { pleasure = it }
        MoodSlider("Achievement", achievement) { achievement = it }
        Spacer(Modifier.height(24.dp))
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
            if (savedId != null) {
                Spacer(Modifier.height(12.dp))
                Text("Plan saved. When you've done it, record mood after below.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary)
                SectionTitle("Mood after (0–10)")
                MoodSlider("Depression", depressionAfter) { depressionAfter = it }
                MoodSlider("Pleasure", pleasureAfter) { pleasureAfter = it }
                MoodSlider("Achievement", achievementAfter) { achievementAfter = it }
                Spacer(Modifier.height(16.dp))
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
            Text("Completed — well done. Notice any shift in pleasure or achievement; that is the data that matters.",
                style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.height(16.dp))
            PrimaryButton("Back to tools") { onDone() }
        }
    }
}

@Composable
private fun MoodSlider(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = 0f..10f, steps = 9,
            modifier = Modifier.weight(2f),
        )
        Text("$value", style = MaterialTheme.typography.labelLarge)
    }
}
