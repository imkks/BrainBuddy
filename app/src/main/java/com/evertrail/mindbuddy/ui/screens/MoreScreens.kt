package com.evertrail.mindbuddy.ui

import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.evertrail.mindbuddy.R
import com.evertrail.mindbuddy.data.CHALLENGES
import com.evertrail.mindbuddy.data.COURSE_KITS
import com.evertrail.mindbuddy.data.Settings
import com.evertrail.mindbuddy.data.Snapshot
import com.evertrail.mindbuddy.domain.LEVELS
import com.evertrail.mindbuddy.domain.Route
import com.evertrail.mindbuddy.domain.challengeProgress
import com.evertrail.mindbuddy.domain.levelFor
import com.evertrail.mindbuddy.domain.moodStats
import com.evertrail.mindbuddy.domain.pointsToNextLevel
import com.evertrail.mindbuddy.ui.theme.MindIconSize
import com.evertrail.mindbuddy.ui.theme.MindRadius
import com.evertrail.mindbuddy.ui.theme.MindSpacing
import com.evertrail.mindbuddy.ui.theme.MindTheme
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Lane F screens: wellness kit, lesson, knowledge test, challenges,
 * insights, history, points, profile. Calm paper journal: flat hairline
 * rows, pine/sage, amber rationed to one element per screen, sentence
 * case, real data only. Note: FlatRow clicks are always passed as the
 * named `onClick` argument — a trailing lambda would bind to
 * `trailingContent` instead.
 */

// ---------------------------------------------------------------- helpers

/** Drawn radio mark for single-select rows (answers, focus area). */
@Composable
private fun RadioMark(selected: Boolean, modifier: Modifier = Modifier) {
    val pine = MaterialTheme.colorScheme.primary
    val ring = MaterialTheme.colorScheme.outline
    Canvas(modifier.size(22.dp)) {
        val stroke = 1.5.dp.toPx()
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f - stroke / 2f
        drawCircle(if (selected) pine else ring, radius = r, center = c, style = Stroke(stroke))
        if (selected) drawCircle(pine, radius = r * 0.45f, center = c)
    }
}

/** Flat stat row: quiet label, ink figure right-aligned. */
@Composable
private fun StatRow(label: String, value: String) {
    FlatRow(
        title = label,
        trailingContent = { Text(value, style = MaterialTheme.typography.titleSmall) },
    )
}

/** Leading tick aligned to the 40dp icon-chip column. */
@Composable
private fun TickSlot(done: Boolean) {
    Box(Modifier.size(MindIconSize.chip), contentAlignment = Alignment.Center) {
        AnimatedTick(done = done)
    }
}

// ---------------------------------------------------------------- courses

@Composable
fun CoursesScreen(vm: AppViewModel, snap: Snapshot, navigate: (Screen) -> Unit) {
    fun doneCount(lessonIds: List<String>): Int = lessonIds.count { id ->
        snap.courseProgress.any { it.lessonId == id && it.completedAt > 0 }
    }
    // Continue = first kit started but not finished, at its next lesson.
    val continueKit = COURSE_KITS.firstOrNull { kit ->
        val done = doneCount(kit.lessons.map { it.id })
        done in 1 until kit.lessons.size
    }
    val continueLesson = continueKit?.lessons?.firstOrNull { lesson ->
        snap.courseProgress.none { it.lessonId == lesson.id && it.completedAt > 0 }
    }

    Page(title = "Wellness kit", subtitle = "Short courses, at your pace") {
        if (COURSE_KITS.isEmpty()) {
            EmptyState(
                title = "No courses yet",
                message = "Short lessons will gather here when they are ready.",
            )
            return@Page
        }
        if (continueKit != null && continueLesson != null) {
            val done = doneCount(continueKit.lessons.map { it.id })
            val lessonNumber = continueKit.lessons.indexOf(continueLesson) + 1
            Column(Modifier.entrance(1)) {
                SectionTitle("Continue")
                QuietCard(onClick = { navigate(Screen.LessonDetail(continueKit.id, continueLesson.id)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconChip(Icons.Filled.Star, contentDescription = null)
                        Spacer(Modifier.width(MindSpacing.sm))
                        Column(Modifier.weight(1f)) {
                            Text(continueKit.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Lesson $lessonNumber of ${continueKit.lessons.size} · ${continueLesson.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MindTheme.colors.textMuted,
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MindTheme.colors.textMuted,
                            modifier = Modifier.size(MindIconSize.standard),
                        )
                    }
                    Spacer(Modifier.height(MindSpacing.md))
                    // The amber end-dot is this screen's one amber element.
                    ProgressLine(
                        progress = done.toFloat() / continueKit.lessons.size,
                        contentDescription = "$done of ${continueKit.lessons.size} lessons done",
                    )
                }
            }
        }

        Column(Modifier.entrance(2)) {
            SectionTitle("Courses")
            Text(
                "Both kits are free. Short lessons, then a knowledge test per kit.",
                style = MaterialTheme.typography.bodyMedium,
                color = MindTheme.colors.textSecondary,
            )
            COURSE_KITS.forEach { kit ->
                val done = doneCount(kit.lessons.map { it.id })
                Spacer(Modifier.height(MindSpacing.md))
                FlatRow(
                    title = kit.title,
                    subtitle = kit.description,
                    trailing = "$done of ${kit.lessons.size} done",
                    leading = {
                        IconChip(
                            if (kit.id == "growth") Icons.Filled.Favorite else Icons.Filled.Star,
                            contentDescription = null,
                        )
                    },
                )
                kit.lessons.forEach { lesson ->
                    val completed = snap.courseProgress.any {
                        it.lessonId == lesson.id && it.completedAt > 0
                    }
                    FlatRow(
                        title = lesson.title,
                        trailing = "${lesson.minutes} min",
                        chevron = true,
                        leading = { TickSlot(completed) },
                        onClick = { navigate(Screen.LessonDetail(kit.id, lesson.id)) },
                    )
                }
                val quiz = snap.courseProgress.firstOrNull { it.lessonId == "quiz:${kit.id}" }
                val passed = (quiz?.quizScore ?: 0) >= 67
                FlatRow(
                    title = "Knowledge test",
                    subtitle = when {
                        quiz == null -> "${kit.test.size} questions · pass at 67%"
                        passed -> "Passed · ${quiz.quizScore}%"
                        else -> "Last score ${quiz.quizScore}% · retry after 48 hours"
                    },
                    chevron = true,
                    leading = {
                        if (passed) TickSlot(true)
                        else IconChip(Icons.Filled.Edit, contentDescription = null)
                    },
                    onClick = { navigate(Screen.KnowledgeTest(kit.id)) },
                )
            }
        }

        Column(Modifier.entrance(3)) {
            SectionTitle("Quick resets")
            FlatRow(
                title = "Thought record",
                subtitle = "Examine one sticky thought",
                trailing = "8 min",
                chevron = true,
                leading = { IconChip(Icons.Filled.Edit, contentDescription = null) },
                onClick = { navigate(Screen.WorksheetPlayer("thought_record")) },
            )
            FlatRow(
                title = "Daily affirmation",
                subtitle = "One kind, believable line",
                chevron = true,
                leading = {
                    // Sun carries the amber only when no continue dot does.
                    if (continueKit == null) {
                        Box(Modifier.size(MindIconSize.chip), contentAlignment = Alignment.Center) {
                            SunMark(size = MindIconSize.large)
                        }
                    } else {
                        IconChip(Icons.Filled.Star, contentDescription = null)
                    }
                },
                onClick = { navigate(Screen.Affirmation) },
            )
            FlatRow(
                title = "Talk with Mindy",
                subtitle = "Local CBT companion",
                chevron = true,
                leading = { IconChip(Icons.Filled.Face, contentDescription = null) },
                onClick = { navigate(Screen.Mindy) },
            )
        }
    }
}

@Composable
fun LessonScreen(vm: AppViewModel, snap: Snapshot, kitId: String, lessonId: String, onDone: () -> Unit) {
    val kit = COURSE_KITS.firstOrNull { it.id == kitId } ?: COURSE_KITS.first()
    val lesson = kit.lessons.firstOrNull { it.id == lessonId } ?: kit.lessons.first()
    val lessonNumber = kit.lessons.indexOf(lesson) + 1
    val completed = snap.courseProgress.any { it.lessonId == lesson.id && it.completedAt > 0 }
    val context = LocalContext.current
    val tts = remember { TextToSpeech(context) { } }
    DisposableEffect(Unit) { onDispose { tts.shutdown() } }

    Page(title = lesson.title, subtitle = kit.title, onBack = onDone) {
        Column(Modifier.entrance(1)) {
            Text(
                "Lesson $lessonNumber of ${kit.lessons.size} · ${lesson.minutes} min",
                style = MaterialTheme.typography.labelMedium,
                color = MindTheme.colors.textMuted,
            )
            Spacer(Modifier.height(MindSpacing.xs))
            // Amber end-dot: this screen's one amber element.
            ProgressLine(
                progress = lessonNumber.toFloat() / kit.lessons.size,
                contentDescription = "Lesson $lessonNumber of ${kit.lessons.size}",
            )
            Spacer(Modifier.height(MindSpacing.md))
            FlatRow(
                title = "Listen to this lesson",
                subtitle = "Read aloud on this device",
                leading = { IconChip(Icons.Filled.PlayArrow, contentDescription = null) },
                onClick = { tts.speak(lesson.body, TextToSpeech.QUEUE_FLUSH, null, "lesson") },
            )
        }
        Column(Modifier.entrance(2)) {
            Spacer(Modifier.height(MindSpacing.md))
            lesson.body.split("\n\n").forEach { paragraph ->
                if (paragraph.startsWith("Try today:")) {
                    QuietCard {
                        Text(
                            "Try today",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(MindSpacing.xs))
                        Text(
                            paragraph.removePrefix("Try today:").trim(),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                } else {
                    Text(paragraph, style = MaterialTheme.typography.bodyLarge)
                }
                Spacer(Modifier.height(MindSpacing.md))
            }
            if (completed) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedTick(done = true)
                    Spacer(Modifier.width(MindSpacing.sm))
                    Text(
                        "You have completed this lesson",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MindTheme.colors.textSecondary,
                    )
                }
                Spacer(Modifier.height(MindSpacing.md))
            }
            PrimaryButton(if (completed) "Completed" else "Mark lesson complete") {
                vm.act { completeLesson(lesson.id, vm.today) }
                onDone()
            }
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
    val answered = answers.count { it >= 0 }

    Page(title = "Knowledge test", subtitle = kit.title, onBack = onDone) {
        if (locked) {
            Column(Modifier.entrance(1)) {
                Spacer(Modifier.height(MindSpacing.md))
                QuietCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconChip(Icons.Filled.Lock, contentDescription = null)
                        Spacer(Modifier.width(MindSpacing.sm))
                        Text("Retry is resting", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(MindSpacing.sm))
                    Text(
                        "You scored ${previous?.quizScore}% last time. The test opens again " +
                            "48 hours after an attempt, so the lessons have time to settle. " +
                            "Retry available ${formatDate(retryAt)}.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MindTheme.colors.textSecondary,
                    )
                }
                Spacer(Modifier.height(MindSpacing.lg))
                PrimaryButton("Back to wellness kit") { onDone() }
            }
            return@Page
        }

        Column(Modifier.entrance(1)) {
            Text(
                if (result == null) "$answered of ${kit.test.size} answered"
                else "Test complete",
                style = MaterialTheme.typography.labelMedium,
                color = MindTheme.colors.textMuted,
            )
            Spacer(Modifier.height(MindSpacing.xs))
            // Amber end-dot: this screen's one amber element.
            ProgressLine(
                progress = if (kit.test.isEmpty()) 0f else answered.toFloat() / kit.test.size,
                contentDescription = "$answered of ${kit.test.size} questions answered",
            )
        }

        Column(Modifier.entrance(2)) {
            kit.test.forEachIndexed { qi, question ->
                SectionTitle("Question ${qi + 1} of ${kit.test.size}")
                Text(question.question, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(MindSpacing.xs))
                question.options.forEachIndexed { oi, option ->
                    val selected = answers[qi] == oi
                    FlatRow(
                        title = option,
                        selected = selected,
                        leading = {
                            Box(Modifier.size(MindIconSize.chip), contentAlignment = Alignment.Center) {
                                RadioMark(selected)
                            }
                        },
                        onClick = if (result == null) ({ answers[qi] = oi }) else null,
                    )
                }
            }
        }

        Spacer(Modifier.height(MindSpacing.lg))
        if (result == null) {
            PrimaryButton("Submit answers", enabled = answers.all { it >= 0 }) {
                val correct = kit.test.indices.count { answers[it] == kit.test[it].correctIndex }
                vm.act { recordQuiz(kit.id, correct, kit.test.size, vm.today) }
                result = correct * 100 / kit.test.size
            }
            if (answered < kit.test.size) {
                Spacer(Modifier.height(MindSpacing.xs))
                Text(
                    "Answer every question to submit",
                    style = MaterialTheme.typography.bodySmall,
                    color = MindTheme.colors.textMuted,
                )
            }
        } else {
            val passed = result!! >= 67
            QuietCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedTick(done = passed, size = 32.dp)
                    Spacer(Modifier.width(MindSpacing.sm))
                    Text(
                        if (passed) "Passed with $result%"
                        else "You scored $result%",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Spacer(Modifier.height(MindSpacing.sm))
                Text(
                    if (passed) "Well done. Knowledge becomes skill with practice."
                    else "Revisit the lessons and retry after 48 hours. That pause is part of the learning.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MindTheme.colors.textSecondary,
                )
            }
            Spacer(Modifier.height(MindSpacing.md))
            PrimaryButton("Back to wellness kit") { onDone() }
        }
    }
}

// ---------------------------------------------------------------- challenges

/** Progress dots: pine filled, hairline-ringed empty. Drawn, never emoji. */
@Composable
private fun ProgressDots(total: Int, filled: Int) {
    val pine = MaterialTheme.colorScheme.primary
    val ring = MaterialTheme.colorScheme.outline
    Row(
        horizontalArrangement = Arrangement.spacedBy(MindSpacing.xs),
        modifier = Modifier.semantics {
            contentDescription = "$filled of $total days checked in"
        },
    ) {
        repeat(total.coerceAtLeast(0)) { i ->
            Canvas(Modifier.size(14.dp)) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                if (i < filled) {
                    drawCircle(pine, radius = r, center = c)
                } else {
                    val stroke = 1.5.dp.toPx()
                    drawCircle(ring, radius = r - stroke / 2f, center = c, style = Stroke(stroke))
                }
            }
        }
    }
}

@Composable
fun ChallengesScreen(vm: AppViewModel, snap: Snapshot, onDone: () -> Unit) {
    val joined = CHALLENGES.filter { def -> snap.challenges.any { it.id == def.id } }
    val open = CHALLENGES.filter { def -> snap.challenges.none { it.id == def.id } }

    Page(title = "Challenges", subtitle = "Small steps, one day at a time", onBack = onDone) {
        if (CHALLENGES.isEmpty()) {
            EmptyState(
                title = "No challenges yet",
                message = "Gentle, shared challenges will appear here.",
            )
            return@Page
        }
        Text(
            "Check in once a day. Missing a day just pauses progress.",
            style = MaterialTheme.typography.bodyMedium,
            color = MindTheme.colors.textSecondary,
        )

        if (joined.isNotEmpty()) {
            Column(Modifier.entrance(1)) {
                SectionTitle("Your challenges")
                joined.forEachIndexed { index, def ->
                    val state = snap.challenges.first { it.id == def.id }
                    val days = state.checkinDays.split(",").filter { it.isNotBlank() }
                        .map { LocalDate.ofEpochDay(it.toLong()) }.toSet()
                    val checkedToday = vm.today in days
                    if (index > 0) Spacer(Modifier.height(MindSpacing.lg))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // The sun is this screen's one amber element, on the
                        // first active challenge only.
                        if (index == 0) {
                            SunMark(size = MindIconSize.large)
                            Spacer(Modifier.width(MindSpacing.sm))
                        }
                        Text(
                            def.title.removeSuffix("!"),
                            style = MaterialTheme.typography.headlineSmall,
                        )
                    }
                    Spacer(Modifier.height(MindSpacing.xxs))
                    Text(
                        def.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MindTheme.colors.textSecondary,
                    )
                    Spacer(Modifier.height(MindSpacing.md))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Day ${days.size} of ${def.targetDays}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MindTheme.colors.textMuted,
                            modifier = Modifier.weight(1f),
                        )
                        if (state.completed) {
                            AnimatedTick(done = true, size = 20.dp)
                            Spacer(Modifier.width(MindSpacing.xxs))
                            Text(
                                "Completed",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Spacer(Modifier.height(MindSpacing.xs))
                    ProgressLine(
                        progress = challengeProgress(days, def.targetDays),
                        showAmberDot = false,
                        contentDescription = "${days.size} of ${def.targetDays} days checked in",
                    )
                    Spacer(Modifier.height(MindSpacing.sm))
                    ProgressDots(total = def.targetDays, filled = days.size)
                    Spacer(Modifier.height(MindSpacing.md))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MindSpacing.sm),
                    ) {
                        SelectChip(
                            label = if (checkedToday) "Checked in today" else "Check in today",
                            selected = checkedToday,
                        ) { vm.act { checkinChallenge(def.id, vm.today) } }
                        QuietTextButton("Leave challenge") {
                            vm.act { leaveChallenge(def.id) }
                        }
                    }
                    Spacer(Modifier.height(MindSpacing.md))
                    HairlineDivider()
                }
            }
        }

        Column(Modifier.entrance(2)) {
            SectionTitle("Join a challenge")
            if (open.isEmpty()) {
                Text(
                    "You have joined every challenge here. One day at a time.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MindTheme.colors.textSecondary,
                )
            } else {
                open.forEach { def ->
                    FlatRow(
                        title = def.title.removeSuffix("!"),
                        subtitle = "${def.targetDays} days · ${def.description}",
                        trailingContent = {
                            Text(
                                "Join",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        },
                        onClick = { vm.act { joinChallenge(def.id, vm.today) } },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- insights

/**
 * One calm mood line: pine line, sage fill beneath, single amber dot on
 * the latest check-in. Draws itself in once (350ms); muted hairline grid,
 * sentence-case axis labels. [entries] is oldest-first, scores 1–5.
 */
@Composable
private fun MoodChart(entries: List<Pair<LocalDate, Int>>, summary: String) {
    val pine = MaterialTheme.colorScheme.primary
    val fill = MindTheme.colors.sageTint
    val grid = MindTheme.colors.hairline
    val amber = MindTheme.colors.amber
    val paper = MaterialTheme.colorScheme.background
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val reveal by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(MindMotion.slowMs, easing = MindMotion.easing),
        label = "moodChartReveal",
    )

    Column {
        Row(Modifier.fillMaxWidth().height(180.dp)) {
            Column(
                Modifier.width(44.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                listOf("Bright", "Okay", "Heavy").forEach { label ->
                    Text(
                        label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MindTheme.colors.textMuted,
                    )
                }
            }
            Canvas(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .semantics { contentDescription = summary },
            ) {
                val insetX = 8.dp.toPx()
                val insetY = 10.dp.toPx()
                val plotW = size.width - insetX * 2
                val plotH = size.height - insetY * 2
                fun x(i: Int) = insetX + if (entries.size <= 1) plotW / 2f
                    else i.toFloat() / (entries.size - 1) * plotW
                fun y(score: Int) = insetY + (5 - score.coerceIn(1, 5)) / 4f * plotH

                for (level in 1..5) {
                    drawLine(
                        grid, Offset(0f, y(level)), Offset(size.width, y(level)),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                if (entries.isEmpty()) return@Canvas

                // Smooth curve through midpoints, so the line reads as a
                // journal trace rather than a zigzag.
                val points = entries.mapIndexed { i, (_, score) -> Offset(x(i), y(score)) }
                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    if (points.size == 2) {
                        lineTo(points.last().x, points.last().y)
                    } else {
                        for (i in 1 until points.size - 1) {
                            val mid = Offset(
                                (points[i].x + points[i + 1].x) / 2f,
                                (points[i].y + points[i + 1].y) / 2f,
                            )
                            quadraticBezierTo(points[i].x, points[i].y, mid.x, mid.y)
                        }
                        lineTo(points.last().x, points.last().y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(points.last().x, size.height - insetY)
                    lineTo(points.first().x, size.height - insetY)
                    close()
                }
                clipRect(right = size.width * reveal) {
                    drawPath(fillPath, fill.copy(alpha = 0.65f))
                    val measure = PathMeasure().apply { setPath(linePath, false) }
                    val segment = Path()
                    measure.getSegment(0f, measure.length * reveal, segment, true)
                    drawPath(
                        segment, pine,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
                // Latest check-in: the screen's one amber element.
                val dotAlpha = ((reveal - 0.85f) / 0.15f).coerceIn(0f, 1f)
                if (dotAlpha > 0f) {
                    drawCircle(paper.copy(alpha = dotAlpha), radius = 7.dp.toPx(), center = points.last())
                    drawCircle(amber.copy(alpha = dotAlpha), radius = 5.dp.toPx(), center = points.last())
                }
            }
        }
        Spacer(Modifier.height(MindSpacing.xs))
        Row(Modifier.fillMaxWidth().padding(start = 44.dp)) {
            Text(
                entries.firstOrNull()?.first
                    ?.format(DateTimeFormatter.ofPattern("d MMM")) ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = MindTheme.colors.textMuted,
                modifier = Modifier.weight(1f),
            )
            Text(
                entries.lastOrNull()?.first
                    ?.format(DateTimeFormatter.ofPattern("d MMM")) ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = MindTheme.colors.textMuted,
            )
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
    val chartEntries = entries.sortedBy { it.first }.takeLast(30)
    val checkinDaysThisMonth = snap.moods
        .map { LocalDate.ofEpochDay(it.epochDay) }
        .filter { it.year == vm.today.year && it.month == vm.today.month }
        .distinct().size

    Page(
        title = "Insights",
        subtitle = if (entries.isEmpty()) "Your mood, gently"
            else "Last ${chartEntries.size} check-ins",
        onBack = { navigate(Screen.Profile) },
    ) {
        if (entries.isEmpty()) {
            Column(Modifier.entrance(1)) {
                EmptyState(
                    title = "Nothing to show yet",
                    message = "Check in with your mood for a few days and patterns will appear here.",
                )
                PrimaryButton("Mood check-in") { navigate(Screen.MoodCheckin) }
            }
            return@Page
        }

        Column(Modifier.entrance(1)) {
            SectionTitle("Mood over time")
            if (chartEntries.size < 3) {
                EmptyState(
                    title = "A few more check-ins",
                    message = "With three or more check-ins, your mood line will draw itself here.",
                )
            } else {
                MoodChart(
                    entries = chartEntries,
                    summary = "Mood chart. Average ${"%.1f".format(stats.average)} of 5 " +
                        "across ${stats.count} check-ins.",
                )
                Spacer(Modifier.height(MindSpacing.sm))
                Text(
                    "Average ${"%.1f".format(stats.average)} of 5 across ${stats.count} check-ins, " +
                        when {
                            stats.trend > 0.3 -> "trending up."
                            stats.trend < -0.3 -> "trending down. Be gentle with yourself."
                            else -> "broadly steady."
                        },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MindTheme.colors.textSecondary,
                )
            }
        }

        Column(Modifier.entrance(2)) {
            SectionTitle("Your practice")
            StatRow("Current streak", if (streak == 1) "1 day" else "$streak days")
            StatRow("MindPoints", "${snap.totalPoints}")
            StatRow(
                "Check-ins this month",
                "$checkinDaysThisMonth of ${vm.today.dayOfMonth} days",
            )
            StatRow("Worksheets completed", "$worksheetsDone")
            StatRow("Lessons completed", "$lessonsDone")
            StatRow("Behavioural plans completed", "${snap.behaviorals.count { it.done }}")
            StatRow("Challenges completed", "${snap.challenges.count { it.completed }}")
        }

        Column(Modifier.entrance(3)) {
            SectionTitle("What seems to help")
            // Descriptive only: a tag needs at least three check-ins before
            // its average is shown, and the caveat stays on screen.
            val tagAverages = snap.moods
                .flatMap { mood ->
                    mood.tags.split(",").filter { it.isNotBlank() }
                        .map { tag -> tag.trim() to mood.score }
                }
                .groupBy({ it.first }, { it.second })
                .filterValues { it.size >= 3 }
                .map { (tag, scores) -> Triple(tag, scores.average(), scores.size) }
                .sortedByDescending { it.second }
                .take(3)
            if (tagAverages.isEmpty()) {
                Text(
                    "Tag feelings in your check-ins. After a few entries with the " +
                        "same tag, patterns from your own days will show here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MindTheme.colors.textSecondary,
                )
            } else {
                Text(
                    "From your own check-ins. A pattern is a hint, not proof of cause.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MindTheme.colors.textMuted,
                )
                Spacer(Modifier.height(MindSpacing.xs))
                tagAverages.forEach { (tag, average, count) ->
                    FlatRow(
                        title = tag,
                        trailing = "mood ${"%.1f".format(average)} · $count check-ins",
                    )
                }
            }
            Spacer(Modifier.height(MindSpacing.lg))
            QuietButton("Mood history") { navigate(Screen.History) }
        }
    }
}

// ---------------------------------------------------------------- history

@Composable
fun HistoryScreen(vm: AppViewModel, snap: Snapshot, onDone: () -> Unit) {
    var armedDeleteId by remember { mutableStateOf<Long?>(null) }
    Page(title = "Mood history", subtitle = "Newest first", onBack = onDone) {
        if (snap.moods.isEmpty()) {
            EmptyState(
                title = "No check-ins yet",
                message = "Your mood check-ins will gather here, one day at a time.",
            )
            return@Page
        }
        Column(Modifier.entrance(1)) {
            snap.moods.forEach { mood ->
                val date = LocalDate.ofEpochDay(mood.epochDay)
                val dateLabel = date.format(DateTimeFormatter.ofPattern("EEE d MMM"))
                val level = MoodLevel.fromScore(mood.score.coerceIn(1, 5)) ?: MoodLevel.Okay
                val armed = armedDeleteId == mood.id
                FlatRow(
                    title = level.label,
                    subtitle = listOf(
                        dateLabel,
                        "energy ${mood.energy} of 10",
                        mood.tags.replace(",", ", "),
                        mood.note,
                    ).filter { it.isNotBlank() }.joinToString(" · "),
                    leading = {
                        Box(Modifier.size(MindIconSize.chip), contentAlignment = Alignment.Center) {
                            MoodFaceIcon(level, size = 32.dp)
                        }
                    },
                    trailingContent = {
                        if (armed) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .heightIn(min = MindSpacing.touchTarget)
                                    .clickable {
                                        armedDeleteId = null
                                        vm.act { deleteMood(mood.id) }
                                    }
                                    .padding(horizontal = MindSpacing.sm),
                            ) {
                                Text(
                                    "Delete",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { armedDeleteId = mood.id },
                                modifier = Modifier.size(MindSpacing.touchTarget),
                            ) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Delete check-in from $dateLabel",
                                    tint = MindTheme.colors.textMuted,
                                    modifier = Modifier.size(MindIconSize.standard),
                                )
                            }
                        }
                    },
                )
            }
            if (armedDeleteId != null) {
                Spacer(Modifier.height(MindSpacing.sm))
                Text(
                    "Tap Delete again to remove that check-in. This cannot be undone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MindTheme.colors.textMuted,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- points

@Composable
fun PointsScreen(snap: Snapshot, onDone: () -> Unit) {
    val level = levelFor(snap.totalPoints)
    val toNext = pointsToNextLevel(snap.totalPoints)
    val nextThreshold = LEVELS.firstOrNull { it.threshold > snap.totalPoints }?.threshold
    val levelProgress = if (nextThreshold == null) 1f else {
        val band = (nextThreshold - level.threshold).coerceAtLeast(1)
        ((snap.totalPoints - level.threshold).toFloat() / band).coerceIn(0f, 1f)
    }

    Page(title = "MindPoints", subtitle = "A quiet record of practice", onBack = onDone) {
        Column(Modifier.entrance(1)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painterResource(badgeRes(level.badgeResName)),
                    contentDescription = level.name,
                    modifier = Modifier.size(56.dp),
                )
                Spacer(Modifier.width(MindSpacing.md))
                Column {
                    Text(level.name, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(MindSpacing.xxs))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painterResource(R.drawable.mindpoint_coin),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(MindSpacing.xs))
                        Text(
                            "${snap.totalPoints} MindPoints",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MindTheme.colors.textSecondary,
                        )
                    }
                }
            }
            Spacer(Modifier.height(MindSpacing.md))
            // Amber end-dot: this screen's one amber element.
            ProgressLine(
                progress = levelProgress,
                contentDescription = toNext?.let { "$it points to the next level" }
                    ?: "Top level reached",
            )
            Spacer(Modifier.height(MindSpacing.xs))
            Text(
                toNext?.let { "$it points to the next level" } ?: "Top level",
                style = MaterialTheme.typography.bodySmall,
                color = MindTheme.colors.textMuted,
            )
        }

        Column(Modifier.entrance(2)) {
            SectionTitle("How points are earned")
            val earnRows: List<Triple<String, ImageVector, String>> = listOf(
                Triple("Mood record", Icons.Filled.Face, "+5"),
                Triple("Worksheet completed", Icons.Filled.Edit, "+15"),
                Triple("Behavioural activation", Icons.Filled.DateRange, "+15"),
                Triple("Course lesson", Icons.Filled.Star, "+10"),
                Triple("Knowledge test passed", Icons.Filled.Check, "+20"),
                Triple("Mindy chat", Icons.AutoMirrored.Filled.Send, "+5"),
                Triple("Challenge check-in · completion", Icons.Filled.Favorite, "+5 / +30"),
                Triple("7-day streak", Icons.Filled.Refresh, "+10"),
            )
            earnRows.forEach { (label, icon, amount) ->
                FlatRow(title = label, trailing = amount, icon = icon)
            }
        }

        Column(Modifier.entrance(3)) {
            SectionTitle("Recent activity")
            if (snap.points.isEmpty()) {
                EmptyState(
                    title = "No points yet",
                    message = "Complete a practice today to earn your first points.",
                )
            } else {
                snap.points.take(30).forEach { p ->
                    FlatRow(
                        title = p.reason,
                        subtitle = LocalDate.ofEpochDay(p.epochDay)
                            .format(DateTimeFormatter.ofPattern("d MMM")),
                        trailingContent = {
                            Text(
                                "+${p.amount}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- profile

private fun hourLabel(hour: Int): String = when {
    hour == 0 -> "12 am"
    hour < 12 -> "$hour am"
    hour == 12 -> "12 pm"
    else -> "${hour - 12} pm"
}

/** Destructive action, careful styling: error outline, or filled when confirming. */
@Composable
private fun DestructiveButton(text: String, filled: Boolean, onClick: () -> Unit) {
    if (filled) {
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(MindRadius.control),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 0.dp, pressedElevation = 0.dp,
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) {
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            shape = RoundedCornerShape(MindRadius.control),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error,
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = MindSpacing.touchTarget),
        ) {
            Text(text, style = MaterialTheme.typography.labelLarge)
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
    val planDay = if (snap.profile.planStartEpochDay > 0) {
        (vm.today.toEpochDay() - snap.profile.planStartEpochDay + 1).coerceAtLeast(1)
    } else null
    val streak = snap.streak(vm.today)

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
        Column(Modifier.entrance(1)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialAvatar(
                    name = snap.profile.name.ifBlank { "Welcome" },
                    size = 56.dp,
                )
                Spacer(Modifier.width(MindSpacing.md))
                Column {
                    Text(
                        snap.profile.name.ifBlank { "Welcome" },
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        "Plan: ${route.planName}" + (planDay?.let { " · Day $it" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MindTheme.colors.textSecondary,
                    )
                }
            }
            Spacer(Modifier.height(MindSpacing.sm))
            Row(verticalAlignment = Alignment.CenterVertically) {
                // The amber dot is this screen's one amber element.
                val amber = MindTheme.colors.amber
                Canvas(Modifier.size(8.dp)) {
                    drawCircle(amber, radius = size.minDimension / 2f, center = center)
                }
                Spacer(Modifier.width(MindSpacing.xs))
                Text(
                    "$streak-day streak · ${snap.totalPoints} MindPoints · ${level.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MindTheme.colors.textSecondary,
                )
            }
            if (message != null) {
                Spacer(Modifier.height(MindSpacing.sm))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedTick(done = true, size = 20.dp)
                    Spacer(Modifier.width(MindSpacing.xs))
                    Text(
                        message!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        Column(Modifier.entrance(2)) {
            SectionTitle("Your practice")
            FlatRow(
                title = "Insights",
                subtitle = "Mood trends and practice stats",
                chevron = true,
                leading = { IconChip(Icons.Filled.Star, contentDescription = null) },
                onClick = { navigate(Screen.Insights) },
            )
            FlatRow(
                title = "Mood history",
                subtitle = "Journal entries",
                chevron = true,
                leading = { IconChip(Icons.Filled.DateRange, contentDescription = null) },
                onClick = { navigate(Screen.History) },
            )
            FlatRow(
                title = "MindPoints and levels",
                subtitle = level.name,
                chevron = true,
                leading = {
                    Box(Modifier.size(MindIconSize.chip), contentAlignment = Alignment.Center) {
                        Image(
                            painterResource(R.drawable.mindpoint_coin),
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                },
                onClick = { navigate(Screen.Points) },
            )
            FlatRow(
                title = "Retake the quiz",
                subtitle = "Rebuild your personal plan",
                chevron = true,
                leading = { IconChip(Icons.Filled.Refresh, contentDescription = null) },
                onClick = { navigate(Screen.Onboarding) },
            )
        }

        Column(Modifier.entrance(3)) {
            SectionTitle("Personal settings")
            QuietTextField(
                value = name,
                onValueChange = { name = it },
                label = "Name",
                singleLine = true,
            )
            Spacer(Modifier.height(MindSpacing.sm))
            QuietTextField(
                value = nickname,
                onValueChange = { nickname = it },
                label = "Nickname",
                singleLine = true,
            )
            Spacer(Modifier.height(MindSpacing.sm))
            QuietButton("Save profile") {
                vm.act { saveProfile(snap.profile.copy(name = name.trim(), nickname = nickname.trim())) }
                message = "Profile saved."
            }

            SectionTitle("Focus area")
            Text(
                "Changing focus restarts your plan at day 1.",
                style = MaterialTheme.typography.bodySmall,
                color = MindTheme.colors.textMuted,
            )
            Spacer(Modifier.height(MindSpacing.xs))
            Route.entries.forEach { r ->
                FlatRow(
                    title = r.title,
                    subtitle = r.planName,
                    selected = r == route,
                    leading = {
                        Box(Modifier.size(MindIconSize.chip), contentAlignment = Alignment.Center) {
                            RadioMark(r == route)
                        }
                    },
                    onClick = {
                        vm.act {
                            saveProfile(
                                snap.profile.copy(
                                    routeId = r.id,
                                    planStartEpochDay = vm.today.toEpochDay(),
                                ),
                            )
                        }
                    },
                )
            }

            SectionTitle("Reminders")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                LineIcon(Icons.Filled.Notifications, contentDescription = null)
                Spacer(Modifier.width(MindSpacing.sm))
                Column(Modifier.weight(1f)) {
                    Text("Daily reminder", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        if (settings.reminderEnabled) {
                            "Every day at ${hourLabel(settings.reminderHour)}"
                        } else {
                            "Off"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MindTheme.colors.textMuted,
                    )
                }
                Switch(
                    checked = settings.reminderEnabled,
                    onCheckedChange = { vm.saveSettings(settings.copy(reminderEnabled = it)) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MindTheme.colors.textMuted,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        uncheckedBorderColor = MindTheme.colors.hairline,
                    ),
                )
            }
            HairlineDivider()
            Spacer(Modifier.height(MindSpacing.sm))
            Row(
                horizontalArrangement = Arrangement.spacedBy(MindSpacing.xs),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                listOf(8, 9, 12, 18, 20).forEach { hour ->
                    SelectChip(hourLabel(hour), settings.reminderHour == hour) {
                        vm.saveSettings(settings.copy(reminderHour = hour))
                    }
                }
            }

            SectionTitle("Appearance and language")
            Row(horizontalArrangement = Arrangement.spacedBy(MindSpacing.xs)) {
                listOf("system" to "System", "light" to "Light", "dark" to "Dark")
                    .forEach { (mode, label) ->
                        SelectChip(label, settings.themeMode == mode) {
                            vm.saveSettings(settings.copy(themeMode = mode))
                        }
                    }
            }
            Spacer(Modifier.height(MindSpacing.sm))
            Text(
                "Language: English. Spanish and Turkish copy from the original " +
                    "can be added later.",
                style = MaterialTheme.typography.bodySmall,
                color = MindTheme.colors.textMuted,
            )
        }

        Column(Modifier.entrance(4)) {
            SectionTitle("Support and safety")
            // Crisis support in pine: the one row that should stand out.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MindSpacing.sm),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://findahelpline.org")),
                        )
                    }
                    .padding(vertical = MindSpacing.sm),
            ) {
                IconChip(Icons.Filled.Call, contentDescription = null)
                Column(Modifier.weight(1f)) {
                    Text(
                        "Help and crisis support",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        "988 US/CA · 116 123 UK/IE · 14416 India · findahelpline.org",
                        style = MaterialTheme.typography.bodySmall,
                        color = MindTheme.colors.textMuted,
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(MindIconSize.standard),
                )
            }
            HairlineDivider()
            FlatRow(
                title = "Email support",
                subtitle = "Feedback and help",
                chevron = true,
                leading = { IconChip(Icons.Filled.Email, contentDescription = null) },
                onClick = {
                    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:support@example.com"))
                        .putExtra(Intent.EXTRA_SUBJECT, "MindBuddy feedback")
                    runCatching { context.startActivity(intent) }
                },
            )
            FlatRow(
                title = "Privacy",
                subtitle = "Local-first: your data stays on this device. No accounts, ads or trackers.",
                leading = { IconChip(Icons.Filled.Lock, contentDescription = null) },
            )
            FlatRow(
                title = "Terms",
                subtitle = "MindBuddy supports self-reflection; it is not a therapist or a diagnosis.",
                leading = { IconChip(Icons.Filled.Info, contentDescription = null) },
            )

            SectionTitle("Your data")
            FlatRow(
                title = "Export my data",
                subtitle = "Share a JSON copy of your journal",
                chevron = true,
                leading = { IconChip(Icons.Filled.Share, contentDescription = null) },
                onClick = {
                    scope.launch {
                        val json = vm.repo.exportJson(vm.today)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "MindBuddy export")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        runCatching {
                            context.startActivity(
                                Intent.createChooser(intent, "Export MindBuddy data"),
                            )
                        }
                    }
                },
            )
            FlatRow(
                title = "Import mood history",
                subtitle = "From a JSON export",
                chevron = true,
                leading = { IconChip(Icons.Filled.Add, contentDescription = null) },
                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
            )
            FlatRow(
                title = "Clear Mindy chat history",
                subtitle = "Removes chat messages from this device",
                leading = { IconChip(Icons.Filled.Delete, contentDescription = null) },
                onClick = {
                    vm.act { clearChats() }
                    message = "Chat history cleared."
                },
            )
            Spacer(Modifier.height(MindSpacing.md))
            if (!confirmDelete) {
                DestructiveButton("Delete all my data", filled = false) {
                    confirmDelete = true
                }
            } else {
                QuietCard {
                    Text(
                        "Delete everything on this device?",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.height(MindSpacing.xs))
                    Text(
                        "This permanently deletes your profile, moods, worksheets, " +
                            "chats and points from this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MindTheme.colors.textSecondary,
                    )
                    Spacer(Modifier.height(MindSpacing.md))
                    DestructiveButton("Yes, delete everything", filled = true) {
                        vm.act { wipeAll() }
                        confirmDelete = false
                        navigate(Screen.Onboarding)
                    }
                    Spacer(Modifier.height(MindSpacing.sm))
                    QuietButton("Keep my data") { confirmDelete = false }
                }
            }

            Spacer(Modifier.height(MindSpacing.lg))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painterResource(R.drawable.mindpoint_coin),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(MindSpacing.xs))
                Text(
                    "MindBuddy local recreation · everything free · no paywall",
                    style = MaterialTheme.typography.bodySmall,
                    color = MindTheme.colors.textMuted,
                )
            }
        }
    }
}
