package com.evertrail.mindbuddy.ui

import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.evertrail.mindbuddy.R
import com.evertrail.mindbuddy.data.COURSE_KITS
import com.evertrail.mindbuddy.data.CHALLENGES
import com.evertrail.mindbuddy.data.MOOD_LABELS
import com.evertrail.mindbuddy.data.Settings
import com.evertrail.mindbuddy.data.Snapshot
import com.evertrail.mindbuddy.domain.Route
import com.evertrail.mindbuddy.domain.challengeProgress
import com.evertrail.mindbuddy.domain.levelFor
import com.evertrail.mindbuddy.domain.moodStats
import com.evertrail.mindbuddy.domain.pointsToNextLevel
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun CoursesScreen(vm: AppViewModel, snap: Snapshot, navigate: (Screen) -> Unit) {
    Page(title = "Wellness kit") {
        Text("Both kits are free. Short lessons, then a knowledge test per kit.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        COURSE_KITS.forEach { kit ->
            SectionTitle(kit.title)
            Text(kit.description, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            val done = kit.lessons.count { lesson ->
                snap.courseProgress.any { it.lessonId == lesson.id && it.completedAt > 0 }
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { if (kit.lessons.isEmpty()) 0f else done.toFloat() / kit.lessons.size },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("$done of ${kit.lessons.size} lessons done",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            kit.lessons.forEach { lesson ->
                val completed = snap.courseProgress.any { it.lessonId == lesson.id && it.completedAt > 0 }
                FlatRow(lesson.title, trailing = "${lesson.minutes} min", done = completed) {
                    navigate(Screen.LessonDetail(kit.id, lesson.id))
                }
            }
            val quiz = snap.courseProgress.firstOrNull { it.lessonId == "quiz:${kit.id}" }
            FlatRow(
                "Knowledge test",
                when {
                    quiz == null -> "3 questions · pass at 67%"
                    quiz.quizScore >= 67 -> "Passed · ${quiz.quizScore}%"
                    else -> "Last score ${quiz.quizScore}% · retry after 48h"
                },
                done = (quiz?.quizScore ?: 0) >= 67,
            ) { navigate(Screen.KnowledgeTest(kit.id)) }
        }
        SectionTitle("Quick resets")
        FlatRow("Thought Record", "Examine one sticky thought", trailing = "8 min") {
            navigate(Screen.WorksheetPlayer("thought_record"))
        }
        FlatRow("Daily affirmation", "One kind, believable line") { navigate(Screen.Affirmation) }
        FlatRow("Talk with Mindy", "Local CBT companion") { navigate(Screen.Mindy) }
    }
}

@Composable
fun LessonScreen(vm: AppViewModel, snap: Snapshot, kitId: String, lessonId: String, onDone: () -> Unit) {
    val kit = COURSE_KITS.firstOrNull { it.id == kitId } ?: COURSE_KITS.first()
    val lesson = kit.lessons.firstOrNull { it.id == lessonId } ?: kit.lessons.first()
    val completed = snap.courseProgress.any { it.lessonId == lesson.id && it.completedAt > 0 }
    val context = LocalContext.current
    val tts = remember { TextToSpeech(context) { } }
    DisposableEffect(Unit) { onDispose { tts.shutdown() } }

    Page(title = lesson.title, onBack = onDone) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${kit.title} · ${lesson.minutes} min", Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            IconButton(
                onClick = { tts.speak(lesson.body, TextToSpeech.QUEUE_FLUSH, null, "lesson") },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Listen to lesson")
            }
        }
        Spacer(Modifier.height(12.dp))
        lesson.body.split("\n\n").forEach { paragraph ->
            Text(paragraph, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(12.dp))
        }
        Spacer(Modifier.height(12.dp))
        PrimaryButton(if (completed) "Completed" else "Mark lesson complete") {
            vm.act { completeLesson(lesson.id, vm.today) }
            onDone()
        }
    }
}

@Composable
fun KnowledgeTestScreen(vm: AppViewModel, snap: Snapshot, kitId: String, onDone: () -> Unit) {
    val kit = COURSE_KITS.firstOrNull { it.id == kitId } ?: COURSE_KITS.first()
    val previous = snap.courseProgress.firstOrNull { it.lessonId == "quiz:${kit.id}" }
    val retryAt = (previous?.quizAttemptAt ?: 0) + 48L * 60 * 60 * 1000
    val locked = previous != null && previous.quizScore in 0 until 67 &&
        System.currentTimeMillis() < retryAt
    val answers = remember { mutableStateListOf<Int>().apply { addAll(List(kit.test.size) { -1 }) } }
    var result by remember { mutableStateOf<Int?>(null) }

    Page(title = "Knowledge test", onBack = onDone) {
        Text(kit.title, style = MaterialTheme.typography.titleMedium)
        if (locked) {
            Spacer(Modifier.height(12.dp))
            Text(
                "You scored ${previous?.quizScore}% last time. The original app asked you to wait 48 hours before retrying — " +
                    "use the time to revisit the lessons. Retry available ${formatDate(retryAt)}.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
            PrimaryButton("Back to wellness kit") { onDone() }
            return@Page
        }
        kit.test.forEachIndexed { qi, question ->
            SectionTitle("Question ${qi + 1}")
            Text(question.question, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))
            question.options.forEachIndexed { oi, option ->
                FlatRow(option, done = answers[qi] == oi) { answers[qi] = oi }
            }
        }
        Spacer(Modifier.height(24.dp))
        if (result == null) {
            PrimaryButton("Submit", enabled = answers.all { it >= 0 }) {
                val correct = kit.test.indices.count { answers[it] == kit.test[it].correctIndex }
                vm.act { recordQuiz(kit.id, correct, kit.test.size, vm.today) }
                result = correct * 100 / kit.test.size
            }
        } else {
            Text(
                if (result!! >= 67) "Passed with $result%. Well done — knowledge becomes skill with practice."
                else "You scored $result%. Revisit the lessons and retry after 48 hours.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton("Back to wellness kit") { onDone() }
        }
    }
}

@Composable
fun ChallengesScreen(vm: AppViewModel, snap: Snapshot, onDone: () -> Unit) {
    Page(title = "Challenges", onBack = onDone) {
        Text("Small, kind challenges. Check in once a day; missing a day just pauses progress.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        CHALLENGES.forEach { def ->
            val state = snap.challenges.firstOrNull { it.id == def.id }
            val days = state?.checkinDays?.split(",")?.filter { it.isNotBlank() }
                ?.map { LocalDate.ofEpochDay(it.toLong()) }?.toSet().orEmpty()
            SectionTitle(def.title)
            Text(def.description, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (state != null) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { challengeProgress(days, def.targetDays) },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "${days.size} of ${def.targetDays} days" +
                        if (state.completed) " · completed" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectChip(
                        if (vm.today in days) "Checked in today" else "Check in today",
                        vm.today in days,
                    ) { vm.act { checkinChallenge(def.id, vm.today) } }
                    SelectChip("Leave", false) { vm.act { leaveChallenge(def.id) } }
                }
            } else {
                Spacer(Modifier.height(8.dp))
                SelectChip("Join challenge", false) { vm.act { joinChallenge(def.id, vm.today) } }
            }
        }
    }
}

@Composable
fun InsightsScreen(vm: AppViewModel, snap: Snapshot, navigate: (Screen) -> Unit) {
    val entries = snap.moods.map { LocalDate.ofEpochDay(it.epochDay) to it.score }
    val stats = moodStats(entries)
    val streak = snap.streak(vm.today)
    val worksheetsDone = snap.worksheets.count { it.status == "completed" }
    val lessonsDone = snap.courseProgress.count { it.completedAt > 0 && !it.lessonId.startsWith("quiz:") }

    Page(title = "Insights", onBack = { navigate(Screen.Profile) }) {
        if (entries.isEmpty()) {
            Text("Check in with your mood for a few days and patterns will appear here.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(20.dp))
            PrimaryButton("Mood check-in") { navigate(Screen.MoodCheckin) }
            return@Page
        }
        SectionTitle("Mood over time")
        MoodChart(entries.sortedBy { it.first }.takeLast(30).map { it.second })
        Spacer(Modifier.height(8.dp))
        Text(
            "Average ${"%.1f".format(stats.average)} of 5 across ${stats.count} check-ins" +
                when {
                    stats.trend > 0.3 -> " · trending up"
                    stats.trend < -0.3 -> " · trending down — be gentle with yourself"
                    else -> " · broadly steady"
                },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SectionTitle("Your practice")
        FlatRow("Current streak", trailing = "$streak days")
        FlatRow("MindPoints", trailing = "${snap.totalPoints}")
        FlatRow("Worksheets completed", trailing = "$worksheetsDone")
        FlatRow("Lessons completed", trailing = "$lessonsDone")
        FlatRow("Behavioral plans completed", trailing = "${snap.behaviorals.count { it.done }}")
        FlatRow("Challenges completed", trailing = "${snap.challenges.count { it.completed }}")
        SectionTitle("What seems to help")
        val tagCounts = snap.moods.flatMap { it.tags.split(",") }
            .filter { it.isNotBlank() }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.take(3)
        if (tagCounts.isEmpty()) {
            Text("Tag emotions in check-ins to see which feelings visit most.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            tagCounts.forEach { (tag, count) -> FlatRow(tag, trailing = "$count×") }
        }
        Spacer(Modifier.height(16.dp))
        QuietButton("Mood history") { navigate(Screen.History) }
    }
}

@Composable
private fun MoodChart(scores: List<Int>) {
    val line = MaterialTheme.colorScheme.primary
    val dot = MaterialTheme.colorScheme.tertiary
    val grid = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(160.dp)) {
        val w = size.width
        val h = size.height
        for (i in 1..5) {
            val y = h - (i / 5f) * h
            drawLine(grid, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
        }
        if (scores.size == 1) {
            drawCircle(dot, radius = 6f, center = Offset(w / 2, h - scores[0] / 5f * h))
            return@Canvas
        }
        val path = Path()
        scores.forEachIndexed { i, score ->
            val x = i.toFloat() / (scores.size - 1) * w
            val y = h - score / 5f * h
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, line, style = Stroke(width = 3f))
        val lastX = w
        val lastY = h - scores.last() / 5f * h
        drawCircle(dot, radius = 6f, center = Offset(lastX - 6f, lastY))
    }
}

@Composable
fun HistoryScreen(vm: AppViewModel, snap: Snapshot, onDone: () -> Unit) {
    Page(title = "Mood history", onBack = onDone) {
        if (snap.moods.isEmpty()) {
            Text("No check-ins yet.", style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        snap.moods.forEach { mood ->
            FlatRow(
                "${MOOD_LABELS.getOrElse(mood.score - 1) { "Okay" }} · energy ${mood.energy}/10",
                listOf(
                    LocalDate.ofEpochDay(mood.epochDay).format(DateTimeFormatter.ofPattern("EEE d MMM")),
                    mood.tags.replace(",", ", "), mood.note,
                ).filter { it.isNotBlank() }.joinToString(" · "),
                trailing = "Delete",
            ) { vm.act { deleteMood(mood.id) } }
        }
    }
}

@Composable
fun PointsScreen(snap: Snapshot, onDone: () -> Unit) {
    val level = levelFor(snap.totalPoints)
    val toNext = pointsToNextLevel(snap.totalPoints)
    Page(title = "MindPoints", onBack = onDone) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Image(painterResource(badgeRes(level.badgeResName)), contentDescription = level.name,
                modifier = Modifier.size(72.dp))
            androidx.compose.foundation.layout.Column {
                Text(level.name, style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${snap.totalPoints} MindPoints" +
                        (toNext?.let { " · $it to the next level" } ?: " · top level"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        SectionTitle("How points are earned")
        FlatRow("Mood record", trailing = "+5")
        FlatRow("Worksheet completed", trailing = "+15")
        FlatRow("Behavioral activation", trailing = "+15")
        FlatRow("Course lesson", trailing = "+10")
        FlatRow("Knowledge test passed", trailing = "+20")
        FlatRow("Mindy chat", trailing = "+5")
        FlatRow("Challenge check-in / complete", trailing = "+5 / +30")
        FlatRow("7-day streak", trailing = "+10")
        SectionTitle("Recent activity")
        if (snap.points.isEmpty()) {
            Text("Complete a practice today to earn your first points.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        snap.points.take(30).forEach { p ->
            FlatRow(
                p.reason,
                LocalDate.ofEpochDay(p.epochDay).format(DateTimeFormatter.ofPattern("d MMM")),
                trailing = "+${p.amount}",
            )
        }
    }
}

@Composable
fun ProfileScreen(
    vm: AppViewModel,
    snap: Snapshot,
    settings: Settings,
    navigate: (Screen) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember(snap.profile.name) { mutableStateOf(snap.profile.name) }
    var nickname by remember(snap.profile.nickname) { mutableStateOf(snap.profile.nickname) }
    var confirmDelete by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val level = levelFor(snap.totalPoints)
    val route = Route.fromId(snap.profile.routeId)

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val text = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader()?.readText().orEmpty()
                    val json = JSONObject(text)
                    val moods = json.optJSONArray("moods")
                    var imported = 0
                    if (moods != null) {
                        for (i in 0 until moods.length()) {
                            val m = moods.getJSONObject(i)
                            vm.repo.addMood(
                                LocalDate.ofEpochDay(m.optLong("epochDay", vm.today.toEpochDay())),
                                m.optInt("score", 3),
                                m.optString("tags").split(",").filter { it.isNotBlank() },
                                m.optString("note"),
                                m.optInt("energy", 5),
                            )
                            imported++
                        }
                    }
                    message = "Imported $imported mood entries."
                    vm.refresh()
                }.onFailure { message = "Import failed: ${it.message}" }
            }
        }
    }

    Page(title = "Profile") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Image(painterResource(badgeRes(level.badgeResName)), contentDescription = level.name,
                modifier = Modifier.size(64.dp))
            androidx.compose.foundation.layout.Column {
                Text(snap.profile.name.ifBlank { "Welcome" }, style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${route.planName} · ${snap.totalPoints} MindPoints · ${snap.streak(vm.today)}-day streak",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (message != null) {
            Spacer(Modifier.height(12.dp))
            Text(message!!, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary)
        }
        SectionTitle("Your practice")
        FlatRow("Insights", "Mood trends and practice stats") { navigate(Screen.Insights) }
        FlatRow("Mood history", "Journal entries") { navigate(Screen.History) }
        FlatRow("MindPoints & levels", level.name) { navigate(Screen.Points) }
        FlatRow("Retake the quiz", "Rebuild your personal plan") { navigate(Screen.Onboarding) }

        SectionTitle("Personal settings")
        OutlinedTextField(value = name, onValueChange = { name = it },
            label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = nickname, onValueChange = { nickname = it },
            label = { Text("Nickname") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        QuietButton("Save profile") {
            vm.act { saveProfile(snap.profile.copy(name = name.trim(), nickname = nickname.trim())) }
            message = "Profile saved."
        }
        Spacer(Modifier.height(16.dp))
        Text("Focus area", style = MaterialTheme.typography.titleMedium)
        Route.entries.forEach { r ->
            FlatRow(r.title, done = r == route) {
                vm.act {
                    saveProfile(
                        snap.profile.copy(
                            routeId = r.id,
                            planStartEpochDay = vm.today.toEpochDay(),
                        ),
                    )
                }
            }
        }

        SectionTitle("Reminders")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Daily reminder", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Switch(
                checked = settings.reminderEnabled,
                onCheckedChange = { vm.saveSettings(settings.copy(reminderEnabled = it)) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(8, 9, 12, 18, 20).forEach { hour ->
                SelectChip("$hour:00", settings.reminderHour == hour) {
                    vm.saveSettings(settings.copy(reminderHour = hour))
                }
            }
        }

        SectionTitle("Appearance & language")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (mode, label) ->
                SelectChip(label, settings.themeMode == mode) {
                    vm.saveSettings(settings.copy(themeMode = mode))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Language: English (Spanish and Turkish copy exists in the original and can be added later).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)

        SectionTitle("Support & safety")
        FlatRow("Crisis support", "988 US/CA · 116 123 UK/IE · 14416 India · findahelpline.org") {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://findahelpline.org")))
        }
        FlatRow("Email support", "Feedback and help") {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:support@example.com"))
                .putExtra(Intent.EXTRA_SUBJECT, "MindBuddy feedback")
            runCatching { context.startActivity(intent) }
        }
        FlatRow("Privacy", "Local-first: your data stays on this device. No accounts, ads or trackers.")
        FlatRow("Terms", "MindBuddy supports self-reflection; it is not a therapist or a diagnosis.")

        SectionTitle("Your data")
        QuietButton("Export my data (JSON)") {
            scope.launch {
                val json = vm.repo.exportJson(vm.today)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_SUBJECT, "MindBuddy export")
                    putExtra(Intent.EXTRA_TEXT, json)
                }
                runCatching { context.startActivity(Intent.createChooser(intent, "Export MindBuddy data")) }
            }
        }
        Spacer(Modifier.height(12.dp))
        QuietButton("Import mood history (JSON)") {
            importLauncher.launch(arrayOf("application/json", "text/plain"))
        }
        Spacer(Modifier.height(12.dp))
        QuietButton("Clear Mindy chat history") {
            vm.act { clearChats() }
            message = "Chat history cleared."
        }
        Spacer(Modifier.height(12.dp))
        if (!confirmDelete) {
            QuietButton("Delete all my data") { confirmDelete = true }
        } else {
            Text("This permanently deletes your profile, moods, worksheets, chats and points from this device.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(12.dp))
            PrimaryButton("Yes, delete everything") {
                vm.act { wipeAll() }
                confirmDelete = false
                navigate(Screen.Onboarding)
            }
            Spacer(Modifier.height(12.dp))
            QuietButton("Keep my data") { confirmDelete = false }
        }
        Spacer(Modifier.height(24.dp))
        Image(painterResource(R.drawable.mindpoint_coin), contentDescription = null,
            modifier = Modifier.size(28.dp))
        Text("MindBuddy local recreation · everything free · no paywall",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
