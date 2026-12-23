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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evertrail.mindbuddy.R
import com.evertrail.mindbuddy.data.CHALLENGES
import com.evertrail.mindbuddy.data.COURSE_KITS
import com.evertrail.mindbuddy.data.Settings
import com.evertrail.mindbuddy.data.Snapshot
import com.evertrail.mindbuddy.domain.LEVELS
import com.evertrail.mindbuddy.domain.MIN_CORRELATION_N
import com.evertrail.mindbuddy.domain.Route
import com.evertrail.mindbuddy.domain.challengeProgress
import com.evertrail.mindbuddy.domain.energyMood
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
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * Lane E screens: wellness kit, lesson, knowledge test, challenges,
 * insights, history, points, profile. Warm paper journal that still
 * delights: garden scenes, journey paths, a week of plants, a badge
 * shelf — all drawn from real data, amber rationed, sentence case,
 * flat hairlines over card-soup. Note: FlatRow clicks are always passed
 * as the named `onClick` argument — a trailing lambda would bind to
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

/** Leading tick aligned to the 40dp icon-chip column. */
@Composable
private fun TickSlot(done: Boolean) {
    Box(Modifier.size(MindIconSize.chip), contentAlignment = Alignment.Center) {
        AnimatedTick(done = done)
    }
}

/**
 * A tappable tile: flat fill, hairline border, 16dp radius. [emphasised]
 * lifts it to the sage tint so a grid can have a rhythm instead of
 * identical boxes.
 */
@Composable
private fun Tile(
    modifier: Modifier = Modifier,
    emphasised: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(MindRadius.card),
        color = if (emphasised) MindTheme.colors.sageTint
        else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MindTheme.colors.hairline),
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
        ),
    ) {
        Column(Modifier.padding(MindSpacing.md)) { content() }
    }
}

/** Icon chip + title + quiet subtitle, the head of most tiles. */
@Composable
private fun TileHead(icon: ImageVector, title: String, subtitle: String? = null) {
    IconChip(icon, contentDescription = null)
    Spacer(Modifier.height(MindSpacing.sm))
    Text(title, style = MaterialTheme.typography.titleMedium)
    if (subtitle != null) {
        Spacer(Modifier.height(MindSpacing.xxs))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MindTheme.colors.textSecondary,
        )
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
    // Hero target when nothing is in progress: the first lesson not yet
    // done anywhere, so the card always points at real next work.
    val heroKit = continueKit ?: COURSE_KITS.firstOrNull { kit ->
        kit.lessons.any { lesson ->
            snap.courseProgress.none { it.lessonId == lesson.id && it.completedAt > 0 }
        }
    } ?: COURSE_KITS.firstOrNull()
    val heroLesson = continueLesson ?: heroKit?.lessons?.firstOrNull { lesson ->
        snap.courseProgress.none { it.lessonId == lesson.id && it.completedAt > 0 }
    } ?: heroKit?.lessons?.firstOrNull()
    val dark = MindTheme.colors.isDark

    Page(title = "Wellness kit", subtitle = "Short courses, at your pace") {
        if (COURSE_KITS.isEmpty() || heroKit == null || heroLesson == null) {
            GardenEmptyState(
                title = "No courses yet",
                message = "Short lessons will gather here when they are ready. " +
                    "Until then, a guided exercise with Mindy takes two minutes.",
                actionLabel = "Talk with Mindy",
                onAction = { navigate(Screen.Mindy) },
                secondaryLabel = "Open a thought record",
                onSecondary = { navigate(Screen.WorksheetPlayer("thought_record")) },
            )
            return@Page
        }

        // Hero: the garden scene tinted by the hour and by real progress,
        // with the next lesson waiting underneath it.
        Column(Modifier.entrance(1)) {
            SectionTitle(if (continueKit != null) "Continue" else "Start here")
            val done = doneCount(heroKit.lessons.map { it.id })
            val lessonNumber = heroKit.lessons.indexOf(heroLesson) + 1
            Surface(
                shape = RoundedCornerShape(MindRadius.card),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MindTheme.colors.hairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { navigate(Screen.LessonDetail(heroKit.id, heroLesson.id)) },
            ) {
                Column {
                    GardenScene(
                        Modifier.fillMaxWidth().height(104.dp),
                        LocalTime.now().hour,
                        dark,
                        if (heroKit.lessons.isEmpty()) 0f
                        else done.toFloat() / heroKit.lessons.size,
                    )
                    Column(Modifier.padding(MindSpacing.cardPadding)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(heroKit.title, style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.height(MindSpacing.xxs))
                                Text(
                                    "Lesson $lessonNumber of ${heroKit.lessons.size} · ${heroLesson.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MindTheme.colors.textSecondary,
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
                            progress = if (heroKit.lessons.isEmpty()) 0f
                            else done.toFloat() / heroKit.lessons.size,
                            contentDescription = "$done of ${heroKit.lessons.size} lessons done",
                        )
                        Spacer(Modifier.height(MindSpacing.xs))
                        Text(
                            when {
                                done == 0 -> "Not started yet · ${heroLesson.minutes} min"
                                done >= heroKit.lessons.size -> "Every lesson done"
                                else -> "$done of ${heroKit.lessons.size} lessons done"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MindTheme.colors.textMuted,
                        )
                    }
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
            COURSE_KITS.forEachIndexed { kitIndex, kit ->
                val done = doneCount(kit.lessons.map { it.id })
                val quiz = snap.courseProgress.firstOrNull { it.lessonId == "quiz:${kit.id}" }
                val passed = (quiz?.quizScore ?: 0) >= 67
                Spacer(Modifier.height(MindSpacing.md))
                // Varied emphasis: the kit you are inside gets the sage
                // tint; the other rests on the quiet surface.
                Tile(
                    modifier = Modifier.fillMaxWidth(),
                    emphasised = kit.id == heroKit.id && done > 0 || kitIndex == 0 && continueKit == null,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconChip(
                            if (kit.id == "growth") Icons.Filled.Favorite else Icons.Filled.Star,
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(MindSpacing.sm))
                        Column(Modifier.weight(1f)) {
                            Text(kit.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                kit.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MindTheme.colors.textSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(MindSpacing.sm))
                    PathNodes(
                        kit.lessons.size,
                        done,
                        Modifier.semantics {
                            contentDescription =
                                "$done of ${kit.lessons.size} lessons done in ${kit.title}"
                        },
                    )
                    Spacer(Modifier.height(MindSpacing.xs))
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
                    FlatRow(
                        title = "Knowledge test",
                        subtitle = when {
                            quiz == null -> "${kit.test.size} questions · pass at 67%"
                            passed -> "Passed · ${quiz.quizScore}%"
                            else -> "Last score ${quiz.quizScore}% · retry after 48 hours"
                        },
                        chevron = true,
                        showDivider = false,
                        leading = {
                            if (passed) TickSlot(true)
                            else IconChip(Icons.Filled.Edit, contentDescription = null)
                        },
                        onClick = { navigate(Screen.KnowledgeTest(kit.id)) },
                    )
                }
            }
        }

        Column(Modifier.entrance(3)) {
            SectionTitle("Quick resets")
            Row(horizontalArrangement = Arrangement.spacedBy(MindSpacing.sm)) {
                Tile(
                    modifier = Modifier.weight(1f).heightIn(min = 148.dp),
                    onClick = { navigate(Screen.WorksheetPlayer("thought_record")) },
                ) {
                    TileHead(Icons.Filled.Edit, "Thought record", "Examine one sticky thought")
                    Spacer(Modifier.height(MindSpacing.sm))
                    Text(
                        "8 min",
                        style = MaterialTheme.typography.bodySmall,
                        color = MindTheme.colors.textMuted,
                    )
                }
                Tile(
                    modifier = Modifier.weight(1f).heightIn(min = 148.dp),
                    emphasised = true,
                    onClick = { navigate(Screen.Affirmation) },
                ) {
                    // Sun carries the amber only when no hero dot does;
                    // the hero always has one, so this tile rests sage.
                    TileHead(Icons.Filled.Star, "Daily affirmation", "One kind, believable line")
                }
            }
            Spacer(Modifier.height(MindSpacing.sm))
            Tile(
                modifier = Modifier.fillMaxWidth(),
                onClick = { navigate(Screen.Mindy) },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SproutAvatar(44.dp, false)
                    Spacer(Modifier.width(MindSpacing.sm))
                    Column(Modifier.weight(1f)) {
                        Text("Talk with Mindy", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Local CBT companion",
                            style = MaterialTheme.typography.bodySmall,
                            color = MindTheme.colors.textSecondary,
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MindTheme.colors.textMuted,
                        modifier = Modifier.size(MindIconSize.standard),
                    )
                }
            }
        }
    }
}

@Composable
fun LessonScreen(vm: AppViewModel, snap: Snapshot, kitId: String, lessonId: String, onDone: () -> Unit) {
    val kit = COURSE_KITS.firstOrNull { it.id == kitId }
    val lesson = kit?.lessons?.firstOrNull { it.id == lessonId }
    if (kit == null || lesson == null) {
        // Never silently substitute a different lesson: say so, one way back.
        Page(title = "Lesson", onBack = onDone) {
            GardenErrorState(
                title = "This lesson could not be found",
                message = "It may have moved in an update. Your progress and " +
                    "journal on this device are untouched.",
                retryLabel = "Back to courses",
                onRetry = onDone,
            )
        }
        return
    }
    val lessonNumber = kit.lessons.indexOf(lesson) + 1
    val completed = snap.courseProgress.any { it.lessonId == lesson.id && it.completedAt > 0 }
    val doneCount = kit.lessons.count { l ->
        snap.courseProgress.any { it.lessonId == l.id && it.completedAt > 0 }
    }
    val context = LocalContext.current
    val tts = remember { TextToSpeech(context) { } }
    var listening by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { tts.shutdown() } }

    Page(title = lesson.title, subtitle = kit.title, onBack = onDone) {
        Column(Modifier.entrance(1)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Lesson $lessonNumber of ${kit.lessons.size} · ${lesson.minutes} min",
                    style = MaterialTheme.typography.labelMedium,
                    color = MindTheme.colors.textMuted,
                    modifier = Modifier.weight(1f),
                )
                if (completed) {
                    AnimatedTick(done = true, size = 20.dp)
                    Spacer(Modifier.width(MindSpacing.xxs))
                    Text(
                        "Done",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(Modifier.height(MindSpacing.sm))
            PathNodes(
                kit.lessons.size,
                doneCount,
                Modifier.semantics {
                    contentDescription = "$doneCount of ${kit.lessons.size} lessons done"
                },
            )
            Spacer(Modifier.height(MindSpacing.md))
            Tile(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (listening) {
                        tts.stop()
                        listening = false
                    } else {
                        tts.speak(lesson.body, TextToSpeech.QUEUE_FLUSH, null, "lesson")
                        listening = true
                    }
                },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconChip(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(MindSpacing.sm))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (listening) "Stop listening" else "Listen to this lesson",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            if (listening) "Tap again to stop" else "Read aloud on this device",
                            style = MaterialTheme.typography.bodySmall,
                            color = MindTheme.colors.textSecondary,
                        )
                    }
                }
            }
        }
        Column(Modifier.entrance(2)) {
            Spacer(Modifier.height(MindSpacing.lg))
            // Reading measure: 18/30 body, capped width so lines stay
            // short enough for evening reading in both themes.
            val readingStyle = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 18.sp,
                lineHeight = 30.sp,
            )
            lesson.body.split("\n\n").forEachIndexed { index, paragraph ->
                if (paragraph.startsWith("Try today:")) {
                    HillsDivider(Modifier.fillMaxWidth(), MindTheme.colors.isDark)
                    Spacer(Modifier.height(MindSpacing.md))
                    Tile(modifier = Modifier.fillMaxWidth(), emphasised = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // The sun is this screen's one amber element.
                            SunMark(24.dp, false)
                            Spacer(Modifier.width(MindSpacing.sm))
                            Text(
                                "Try today",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(Modifier.height(MindSpacing.sm))
                        Text(
                            paragraph.removePrefix("Try today:").trim(),
                            style = readingStyle,
                        )
                    }
                } else {
                    Text(
                        paragraph,
                        style = if (index == 0) {
                            readingStyle.copy(fontSize = 19.sp, lineHeight = 31.sp)
                        } else {
                            readingStyle
                        },
                        color = MindTheme.colors.textPrimary,
                        modifier = Modifier.widthIn(max = 640.dp),
                    )
                }
                Spacer(Modifier.height(MindSpacing.md))
            }
            if (completed) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SproutAvatar(40.dp, false)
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
                Tile(modifier = Modifier.fillMaxWidth(), emphasised = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SproutAvatar(48.dp, true)
                        Spacer(Modifier.width(MindSpacing.sm))
                        Text("Retry is resting", style = MaterialTheme.typography.titleLarge)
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (result == null) "$answered of ${kit.test.size} answered"
                    else "Test complete",
                    style = MaterialTheme.typography.labelMedium,
                    color = MindTheme.colors.textMuted,
                    modifier = Modifier.weight(1f),
                )
                if (result == null && answered == kit.test.size && kit.test.isNotEmpty()) {
                    Text(
                        "Ready to submit",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(Modifier.height(MindSpacing.sm))
            PathNodes(
                kit.test.size,
                answered,
                Modifier.semantics {
                    contentDescription = "$answered of ${kit.test.size} questions answered"
                },
            )
        }

        Column(Modifier.entrance(2)) {
            kit.test.forEachIndexed { qi, question ->
                SectionTitle("Question ${qi + 1} of ${kit.test.size}")
                Text(question.question, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(MindSpacing.sm))
                question.options.forEachIndexed { oi, option ->
                    val selected = answers[qi] == oi
                    // Options lock after submit and the correct answer is
                    // never revealed — the score is the only feedback.
                    Surface(
                        shape = RoundedCornerShape(MindRadius.inner),
                        color = if (selected) MindTheme.colors.sageTint
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary
                            else MindTheme.colors.hairline,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .then(
                                if (result == null) {
                                    Modifier.clickable { answers[qi] = oi }
                                } else Modifier,
                            ),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(
                                horizontal = MindSpacing.md,
                                vertical = MindSpacing.sm,
                            ),
                        ) {
                            RadioMark(selected)
                            Spacer(Modifier.width(MindSpacing.sm))
                            Text(
                                option,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (result != null && !selected) {
                                    MindTheme.colors.textMuted
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                    Spacer(Modifier.height(MindSpacing.xs))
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
            Tile(modifier = Modifier.fillMaxWidth(), emphasised = passed) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedTick(done = passed, size = 36.dp)
                    Spacer(Modifier.width(MindSpacing.sm))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CountUpText(
                                result!!,
                                MaterialTheme.typography.headlineSmall,
                                MaterialTheme.colorScheme.onSurface,
                                Modifier,
                            )
                            Text("%", style = MaterialTheme.typography.headlineSmall)
                        }
                        Text(
                            if (passed) "Passed" else "Not yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = MindTheme.colors.textSecondary,
                        )
                    }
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

@Composable
fun ChallengesScreen(vm: AppViewModel, snap: Snapshot, onDone: () -> Unit) {
    val joined = CHALLENGES.filter { def -> snap.challenges.any { it.id == def.id } }
    val open = CHALLENGES.filter { def -> snap.challenges.none { it.id == def.id } }
    val level = levelFor(snap.totalPoints)

    Page(title = "Challenges", subtitle = "Small steps, one day at a time", onBack = onDone) {
        if (CHALLENGES.isEmpty()) {
            EmptyState(
                title = "No challenges yet",
                message = "Gentle, shared challenges will appear here.",
            )
            return@Page
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painterResource(badgeRes(level.badgeResName)),
                contentDescription = level.name,
                modifier = Modifier.size(44.dp),
            )
            Spacer(Modifier.width(MindSpacing.sm))
            Text(
                "Check in once a day. Missing a day just pauses progress.",
                style = MaterialTheme.typography.bodyMedium,
                color = MindTheme.colors.textSecondary,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(MindSpacing.md))
        HillsDivider(Modifier.fillMaxWidth(), MindTheme.colors.isDark)

        if (joined.isNotEmpty()) {
            Column(Modifier.entrance(1)) {
                SectionTitle("Your challenges")
                joined.forEachIndexed { index, def ->
                    val state = snap.challenges.first { it.id == def.id }
                    val days = state.checkinDays.split(",").filter { it.isNotBlank() }
                        .map { LocalDate.ofEpochDay(it.toLong()) }.toSet()
                    val checkedToday = vm.today in days
                    if (index > 0) Spacer(Modifier.height(MindSpacing.md))
                    Tile(
                        modifier = Modifier.fillMaxWidth(),
                        emphasised = index == 0 && !state.completed,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // The sun is this screen's one amber element,
                            // on the first active challenge only.
                            if (index == 0 && !state.completed) {
                                SunMark(MindIconSize.large, true)
                                Spacer(Modifier.width(MindSpacing.sm))
                            }
                            Text(
                                def.title.removeSuffix("!"),
                                style = MaterialTheme.typography.headlineSmall,
                                modifier = Modifier.weight(1f),
                            )
                            if (state.completed) {
                                AnimatedTick(done = true, size = 28.dp)
                            }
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
                                Text(
                                    "Completed",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            } else if (checkedToday) {
                                Text(
                                    "Checked in today",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Spacer(Modifier.height(MindSpacing.sm))
                        // The journey path: one node per day, walked so far.
                        PathNodes(
                            def.targetDays,
                            days.size,
                            Modifier.semantics {
                                contentDescription =
                                    "${days.size} of ${def.targetDays} days checked in"
                            },
                        )
                        Spacer(Modifier.height(MindSpacing.sm))
                        ProgressLine(
                            progress = challengeProgress(days, def.targetDays),
                            showAmberDot = false,
                            contentDescription = "${days.size} of ${def.targetDays} days checked in",
                        )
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
                    }
                }
            }
        }

        Column(Modifier.entrance(2)) {
            SectionTitle("Join a challenge")
            if (open.isEmpty()) {
                Tile(modifier = Modifier.fillMaxWidth(), emphasised = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SproutAvatar(44.dp, false)
                        Spacer(Modifier.width(MindSpacing.sm))
                        Text(
                            "You have joined every challenge here. One day at a time.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MindTheme.colors.textSecondary,
                        )
                    }
                }
            } else {
                open.chunked(2).forEachIndexed { rowIndex, pair ->
                    if (rowIndex > 0) Spacer(Modifier.height(MindSpacing.sm))
                    Row(horizontalArrangement = Arrangement.spacedBy(MindSpacing.sm)) {
                        pair.forEachIndexed { colIndex, def ->
                            Tile(
                                modifier = Modifier.weight(1f).heightIn(min = 168.dp),
                                emphasised = (rowIndex + colIndex) % 2 == 1,
                                onClick = { vm.act { joinChallenge(def.id, vm.today) } },
                            ) {
                                Text(
                                    def.title.removeSuffix("!"),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Spacer(Modifier.height(MindSpacing.xxs))
                                Text(
                                    def.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MindTheme.colors.textSecondary,
                                )
                                Spacer(Modifier.height(MindSpacing.sm))
                                PathNodes(
                                    def.targetDays,
                                    0,
                                    Modifier.semantics {
                                        contentDescription = "${def.targetDays} days"
                                    },
                                )
                                Spacer(Modifier.height(MindSpacing.sm))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "${def.targetDays} days",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MindTheme.colors.textMuted,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        "Join",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- insights

/**
 * One plant in the garden week. Height and leaves come from the day's
 * real mood score; a day with no check-in is a seed ring in the soil,
 * never invented data. Today's plant carries the amber sun.
 */
@Composable
private fun GardenPlant(score: Int?, isToday: Boolean, modifier: Modifier = Modifier) {
    val pine = MaterialTheme.colorScheme.primary
    val sage = MaterialTheme.colorScheme.secondary
    val soil = MindTheme.colors.hairline
    val ring = MaterialTheme.colorScheme.outline
    val amber = MindTheme.colors.amber
    Box(modifier.height(96.dp), contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val groundY = size.height - 6.dp.toPx()
            drawLine(soil, Offset(2.dp.toPx(), groundY), Offset(size.width - 2.dp.toPx(), groundY), 1.5.dp.toPx(), StrokeCap.Round)
            if (score == null) {
                val r = 5.dp.toPx()
                drawCircle(
                    ring, radius = r, center = Offset(cx, groundY - r - 2.dp.toPx()),
                    style = Stroke(1.5.dp.toPx()),
                )
                return@Canvas
            }
            val s = score.coerceIn(1, 5)
            val stemH = (22 + s * 9).dp.toPx()
            val topY = groundY - stemH
            drawLine(pine, Offset(cx, groundY), Offset(cx, topY), 2.5.dp.toPx(), StrokeCap.Round)
            // Leaves alternate up the stem; brighter days grow more.
            val leaves = s + 1
            for (i in 0 until leaves) {
                val t = (i + 1).toFloat() / (leaves + 1)
                val y = groundY - stemH * t
                val dir = if (i % 2 == 0) 1f else -1f
                val len = (9 + s).dp.toPx()
                val leaf = Path().apply {
                    moveTo(cx, y)
                    quadraticTo(cx + dir * len * 0.7f, y - len * 0.55f, cx + dir * len, y - len * 0.15f)
                    quadraticTo(cx + dir * len * 0.45f, y + len * 0.12f, cx, y)
                    close()
                }
                drawPath(leaf, if (i % 2 == 0) sage else pine)
            }
            if (isToday) {
                // The garden's one amber sun, over today's plant.
                val sunC = Offset(cx, topY - 12.dp.toPx())
                val r = 6.dp.toPx()
                drawCircle(amber, radius = r * 0.55f, center = sunC, style = Stroke(1.5.dp.toPx()))
                for (i in 0 until 8) {
                    val a = i * Math.PI / 4.0
                    drawLine(
                        amber,
                        Offset(sunC.x + (r * 0.8f * kotlin.math.cos(a)).toFloat(), sunC.y + (r * 0.8f * kotlin.math.sin(a)).toFloat()),
                        Offset(sunC.x + (r * 1.25f * kotlin.math.cos(a)).toFloat(), sunC.y + (r * 1.25f * kotlin.math.sin(a)).toFloat()),
                        strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round,
                    )
                }
            } else if (s >= 4) {
                drawCircle(sage, radius = 4.dp.toPx(), center = Offset(cx, topY - 3.dp.toPx()))
            } else {
                drawCircle(pine, radius = 3.dp.toPx(), center = Offset(cx, topY - 2.dp.toPx()))
            }
        }
    }
}

/** Last 7 days as a garden row, sized by real check-ins. */
@Composable
private fun GardenWeek(snap: Snapshot, today: LocalDate) {
    val byDay = snap.moods.groupBy { LocalDate.ofEpochDay(it.epochDay) }
    val days = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val checked = days.count { byDay.containsKey(it) }
    Column {
        Row(
            horizontalArrangement = Arrangement.spacedBy(MindSpacing.xxs),
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription =
                        "Garden week: $checked of the last 7 days checked in"
                },
        ) {
            days.forEach { day ->
                val score = byDay[day]?.maxByOrNull { it.createdAt }?.score
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                ) {
                    GardenPlant(score = score, isToday = day == today, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(MindSpacing.xxs))
                    Text(
                        if (day == today) "Today"
                        else day.format(DateTimeFormatter.ofPattern("EEE")).take(2),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (day == today) MaterialTheme.colorScheme.primary
                        else MindTheme.colors.textMuted,
                    )
                    Text(
                        score?.let { MoodLevel.fromScore(it.coerceIn(1, 5))?.label } ?: "—",
                        style = MaterialTheme.typography.bodySmall,
                        color = MindTheme.colors.textMuted,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(MindSpacing.xs))
        Text(
            when (checked) {
                0 -> "No check-ins this week yet. The first seed is today's."
                7 -> "Every day this week has a plant. Lovely tending."
                else -> "$checked of 7 days tended this week. Taller plants, steadier days."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MindTheme.colors.textMuted,
        )
    }
}

/**
 * One calm mood line: pine line, sage fill beneath, single amber dot on
 * the latest check-in. Draws itself in once; tap or drag to scrub and
 * read any day. [entries] is oldest-first, scores 1–5.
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
    var selected by remember(entries) { mutableIntStateOf(entries.lastIndex.coerceAtLeast(0)) }
    val selectedEntry = entries.getOrNull(selected)

    Column {
        // Scrub readout: defaults to the latest check-in.
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selectedEntry != null) {
                val level = MoodLevel.fromScore(selectedEntry.second.coerceIn(1, 5))
                MoodFaceIcon(level ?: MoodLevel.Okay, size = 28.dp)
                Spacer(Modifier.width(MindSpacing.xs))
                Text(
                    "${selectedEntry.first.format(DateTimeFormatter.ofPattern("EEE d MMM"))} · " +
                        "${level?.label ?: ""} · ${selectedEntry.second} of 5",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                if (selected == entries.lastIndex) {
                    Text(
                        "Latest",
                        style = MaterialTheme.typography.bodySmall,
                        color = MindTheme.colors.textMuted,
                    )
                }
            }
        }
        Spacer(Modifier.height(MindSpacing.xs))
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
                    .semantics { contentDescription = summary }
                    .pointerInput(entries) {
                        if (entries.size > 1) {
                            detectTapGestures { offset ->
                                val inset = 8.dp.toPx()
                                val plotW = (size.width - inset * 2).coerceAtLeast(1f)
                                selected = (((offset.x - inset) / plotW) * (entries.size - 1))
                                    .roundToInt().coerceIn(0, entries.lastIndex)
                            }
                        }
                    }
                    .pointerInput(entries) {
                        if (entries.size > 1) {
                            detectHorizontalDragGestures { change, _ ->
                                val inset = 8.dp.toPx()
                                val plotW = (size.width - inset * 2).coerceAtLeast(1f)
                                selected = (((change.position.x - inset) / plotW) * (entries.size - 1))
                                    .roundToInt().coerceIn(0, entries.lastIndex)
                                change.consume()
                            }
                        }
                    },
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
                            quadraticTo(points[i].x, points[i].y, mid.x, mid.y)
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
                // Scrub marker on the chosen day.
                if (selected in points.indices && reveal >= 1f) {
                    val p = points[selected]
                    drawLine(
                        pine.copy(alpha = 0.35f),
                        Offset(p.x, insetY), Offset(p.x, size.height - insetY),
                        strokeWidth = 1.dp.toPx(),
                    )
                    drawCircle(paper, radius = 7.dp.toPx(), center = p)
                    drawCircle(pine, radius = 7.dp.toPx(), center = p, style = Stroke(2.dp.toPx()))
                    drawCircle(pine, radius = 3.dp.toPx(), center = p)
                }
                // Latest check-in: the chart's amber dot.
                val dotAlpha = ((reveal - 0.85f) / 0.15f).coerceIn(0f, 1f)
                if (dotAlpha > 0f && selected != points.lastIndex) {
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
                "Tap or drag to explore",
                style = MaterialTheme.typography.bodySmall,
                color = MindTheme.colors.textMuted,
            )
            Spacer(Modifier.width(MindSpacing.sm))
            Text(
                entries.lastOrNull()?.first
                    ?.format(DateTimeFormatter.ofPattern("d MMM")) ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = MindTheme.colors.textMuted,
            )
        }
    }
}

/**
 * Five weeks of practice as a heatmap, from real active days, mood
 * check-ins and completed tasks in the snapshot. Quiet sage to pine;
 * today ringed. No data, no colour — cells stay soil-pale.
 */
@Composable
private fun StreakHeatmap(snap: Snapshot, today: LocalDate) {
    val moodDays = snap.moods.map { LocalDate.ofEpochDay(it.epochDay) }.toSet()
    // Full-history practice days (not snap.tasks, which is today only and
    // made past days structurally paler than today).
    val practiceDays = snap.worksheets.filter { it.status == "completed" }
        .map {
            java.time.Instant.ofEpochMilli(it.updatedAt)
                .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
        }.toSet() + snap.behaviorals.filter { it.done }
        .map { LocalDate.ofEpochDay(it.epochDay) }
    val coveredDays = snap.retention?.coveredDays ?: snap.activeDays
    val start = today.minusDays(34)
    val days = (0..34).map { start.plusDays(it.toLong()) }
    fun intensity(day: LocalDate): Int {
        var n = 0
        if (day in coveredDays) n++
        if (day in moodDays) n++
        if (day in practiceDays) n++
        return n
    }
    val activeCount = days.count { intensity(it) > 0 }
    Column(
        Modifier.semantics {
            contentDescription = "Practice heatmap: active on $activeCount of the last 35 days"
        },
    ) {
        days.chunked(7).forEachIndexed { rowIndex, week ->
            if (rowIndex > 0) Spacer(Modifier.height(MindSpacing.xxs))
            Row(horizontalArrangement = Arrangement.spacedBy(MindSpacing.xxs)) {
                week.forEach { day ->
                    val n = intensity(day)
                    val cellColor = when (n) {
                        0 -> MaterialTheme.colorScheme.surfaceContainerLow
                        1 -> MindTheme.colors.sageTint
                        2 -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(MindRadius.chip))
                            .background(cellColor)
                            .then(
                                if (day == today) {
                                    Modifier.border(
                                        2.dp,
                                        MaterialTheme.colorScheme.primary,
                                        RoundedCornerShape(MindRadius.chip),
                                    )
                                } else Modifier,
                            ),
                    )
                }
            }
        }
        Spacer(Modifier.height(MindSpacing.xs))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Last 35 days · active on $activeCount",
                style = MaterialTheme.typography.bodySmall,
                color = MindTheme.colors.textMuted,
                modifier = Modifier.weight(1f),
            )
            Text(
                "Less",
                style = MaterialTheme.typography.bodySmall,
                color = MindTheme.colors.textMuted,
            )
            Spacer(Modifier.width(MindSpacing.xxs))
            listOf(
                MaterialTheme.colorScheme.surfaceContainerLow,
                MindTheme.colors.sageTint,
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f),
                MaterialTheme.colorScheme.primary,
            ).forEach { c ->
                Box(
                    Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(c),
                )
                Spacer(Modifier.width(MindSpacing.xxs))
            }
            Text(
                "More",
                style = MaterialTheme.typography.bodySmall,
                color = MindTheme.colors.textMuted,
            )
        }
    }
}

/** Stat row whose figure counts up; [suffix] rides quietly after it. */
@Composable
private fun StatCountRow(label: String, value: Int, suffix: String = "") {
    FlatRow(
        title = label,
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CountUpText(
                    value,
                    MaterialTheme.typography.titleSmall,
                    MaterialTheme.colorScheme.onSurface,
                    Modifier,
                )
                if (suffix.isNotEmpty()) {
                    Text(suffix, style = MaterialTheme.typography.titleSmall)
                }
            }
        },
    )
}

@Composable
fun InsightsScreen(vm: AppViewModel, snap: Snapshot, navigate: (Screen) -> Unit) {
    // Lane C: weekly review lives under Insights, no extra route needed.
    var showWeeklyReview by remember { mutableStateOf(false) }
    if (showWeeklyReview) {
        WeeklyReviewScreen(vm, snap) { showWeeklyReview = false }
        return
    }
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
                GardenEmptyState(
                    title = "Your garden is waiting",
                    message = "Check in with your mood for a few days and " +
                        "patterns from your own days will grow here — " +
                        "nothing is guessed before then.",
                    actionLabel = "Mood check-in",
                    onAction = { navigate(Screen.MoodCheckin) },
                    secondaryLabel = "Talk with Mindy instead",
                    onSecondary = { navigate(Screen.Mindy) },
                )
                Spacer(Modifier.height(MindSpacing.md))
                GardenWeek(snap, vm.today)
                Spacer(Modifier.height(MindSpacing.sm))
                QuietButton("Your weekly review") { showWeeklyReview = true }
            }
            return@Page
        }

        Column(Modifier.entrance(1)) {
            FlatRow(
                title = "Your weekly review",
                subtitle = "The week in one page, plus one gentle suggestion",
                chevron = true,
                showDivider = false,
                onClick = { showWeeklyReview = true },
            )
            SectionTitle("Your garden week")
            Tile(modifier = Modifier.fillMaxWidth()) {
                GardenWeek(snap, vm.today)
            }
        }

        Column(Modifier.entrance(2)) {
            SectionTitle("Mood over time")
            if (chartEntries.size < 3) {
                EmptyState(
                    title = "A few more check-ins",
                    message = "With three or more check-ins, your mood line will draw itself here.",
                    actionLabel = "Mood check-in",
                    onAction = { navigate(Screen.MoodCheckin) },
                )
            } else {
                MoodChart(
                    entries = chartEntries,
                    summary = "Mood chart. Average ${"%.1f".format(stats.average)} of 5 " +
                        "across ${stats.count} check-ins.",
                )
                Spacer(Modifier.height(MindSpacing.sm))
                Text(
                    "Average ${"%.1f".format(stats.average)} of 5 across ${stats.count} days, " +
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

        Column(Modifier.entrance(3)) {
            SectionTitle("Days you showed up")
            StreakHeatmap(snap, vm.today)
        }

        Column(Modifier.entrance(4)) {
            SectionTitle("Your practice")
            StatCountRow("Current streak", streak, if (streak == 1) " day" else " days")
            StatCountRow("MindPoints", snap.totalPoints)
            StatCountRow(
                "Check-ins this month",
                checkinDaysThisMonth,
                " of ${vm.today.dayOfMonth} days",
            )
            StatCountRow("Worksheets completed", worksheetsDone)
            StatCountRow("Lessons completed", lessonsDone)
            StatCountRow("Behavioural plans completed", snap.behaviorals.count { it.done })
            StatCountRow("Challenges completed", snap.challenges.count { it.completed })
        }

        Column(Modifier.entrance(5)) {
            SectionTitle("What seems to help")
            // Descriptive only: a tag needs at least three check-ins before
            // its average is shown, and the caveat stays on screen.
            // Mindful activities vs your overall per-day average. Emotion
            // tags are excluded: "Happy" sitting on high-mood days is
            // tautology, not evidence something helps.
            val dayScores = snap.moods.groupBy { LocalDate.ofEpochDay(it.epochDay) }
                .mapValues { (_, v) -> v.map { it.score }.average() }
            val overallAvg = dayScores.values.average()
            val tagAverages = snap.moods
                .flatMap { mood ->
                    val day = LocalDate.ofEpochDay(mood.epochDay)
                    mood.mindfulActivities.split(",").filter { it.isNotBlank() }
                        .map { key ->
                            com.evertrail.mindbuddy.data.moodSection("mindful_activity")
                                .labelFor(key.trim()) to day
                        }
                }
                .groupBy({ it.first }, { it.second })
                .mapValues { (_, days) -> days.distinct() }
                .filterValues { it.size >= 3 }
                .map { (tag, days) ->
                    Triple(tag, days.map { dayScores[it] ?: overallAvg }.average(), days.size)
                }
                .sortedByDescending { it.second - overallAvg }
                .take(3)
            if (tagAverages.isEmpty()) {
                Tile(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SproutAvatar(44.dp, false)
                        Spacer(Modifier.width(MindSpacing.sm))
                        Text(
                            "Log mindful activities in your check-ins. After a few days with the " +
                                "same tag, patterns from your own days will show here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MindTheme.colors.textSecondary,
                        )
                    }
                }
            } else {
                Text(
                    "From your own check-ins. A pattern is a hint, not proof of cause.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MindTheme.colors.textMuted,
                )
                Spacer(Modifier.height(MindSpacing.sm))
                tagAverages.forEachIndexed { index, (tag, average, count) ->
                    if (index > 0) Spacer(Modifier.height(MindSpacing.sm))
                    Tile(modifier = Modifier.fillMaxWidth(), emphasised = index == 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                tag,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "mood ${"%.1f".format(average)} · $count days",
                                style = MaterialTheme.typography.bodySmall,
                                color = MindTheme.colors.textSecondary,
                            )
                        }
                        Spacer(Modifier.height(MindSpacing.sm))
                        ProgressLine(
                            progress = (average / 5.0).toFloat().coerceIn(0f, 1f),
                            showAmberDot = false,
                            contentDescription = "Average mood ${"%.1f".format(average)} of 5 on $tag days",
                        )
                    }
                }
            }
        }

        Column(Modifier.entrance(6)) {
            SectionTitle("Energy and mood")
            val energy = energyMood(snap.moodPoints())
            if (energy.sampleSize < MIN_CORRELATION_N) {
                Text(
                    "Not enough data yet: after $MIN_CORRELATION_N days of check-ins, " +
                        "how your energy and mood move together will show here. " +
                        "This uses the energy you " +
                        "log at check-in — labelled as what it is.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MindTheme.colors.textMuted,
                )
            } else {
                EnergyMoodBars(energy)
                SleepEnergyNote(snap.moodPoints())
            }
        }

        Column(Modifier.entrance(7)) {
            SectionTitle("Feelings that visit most")
            val tags = snap.topTags()
            if (tags.isEmpty()) {
                Text(
                    "No feeling tags yet. Tagging a feeling at check-in is " +
                        "what lets patterns grow here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MindTheme.colors.textMuted,
                )
            } else {
                Text(
                    "How often each feeling was tagged, and the mood that " +
                        "came with it. Averages appear after three tags.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MindTheme.colors.textMuted,
                )
                Spacer(Modifier.height(MindSpacing.sm))
                TagFrequencyBars(tags)
            }
        }

        Column(Modifier.entrance(8)) {
            SectionTitle("Practice and mood")
            PracticeEffectSection(snap)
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
            Column(Modifier.entrance(1)) {
                GardenEmptyState(
                    title = "No check-ins yet",
                    message = "Your mood check-ins will gather here, one day " +
                        "at a time. The first one takes about a minute.",
                    actionLabel = "Back to profile",
                    onAction = onDone,
                )
            }
            return@Page
        }
        Column(Modifier.entrance(1)) {
            var lastDay: LocalDate? = null
            snap.moods.forEachIndexed { index, mood ->
                val date = LocalDate.ofEpochDay(mood.epochDay)
                val dateLabel = date.format(DateTimeFormatter.ofPattern("EEE d MMM"))
                val level = MoodLevel.fromScore(mood.score.coerceIn(1, 5)) ?: MoodLevel.Okay
                val armed = armedDeleteId == mood.id
                val isLast = index == snap.moods.lastIndex
                if (date != lastDay) {
                    lastDay = date
                    Spacer(Modifier.height(if (index == 0) MindSpacing.xs else MindSpacing.md))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.width(52.dp))
                        Text(
                            when (date) {
                                vm.today -> "Today"
                                vm.today.minusDays(1) -> "Yesterday"
                                else -> date.format(DateTimeFormatter.ofPattern("EEEE d MMMM"))
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.height(MindSpacing.xs))
                }
                // Timeline row: mood face as the day node, a hairline stem
                // running down to the next entry.
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(52.dp).fillMaxHeight(),
                    ) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MindTheme.colors.sageTint),
                            contentAlignment = Alignment.Center,
                        ) {
                            MoodFaceIcon(level, size = 30.dp)
                        }
                        if (!isLast) {
                            val stem = MindTheme.colors.hairline
                            Canvas(Modifier.width(2.dp).weight(1f)) {
                                drawLine(
                                    stem,
                                    Offset(size.width / 2f, 0f),
                                    Offset(size.width / 2f, size.height),
                                    strokeWidth = 2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(MindSpacing.sm))
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(bottom = if (isLast) 0.dp else MindSpacing.md),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(MindRadius.inner),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(
                                1.dp,
                                if (armed) MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                                else MindTheme.colors.hairline,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(
                                    start = MindSpacing.md,
                                    end = MindSpacing.xs,
                                    top = MindSpacing.sm,
                                    bottom = MindSpacing.sm,
                                ),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(level.label, style = MaterialTheme.typography.titleMedium)
                                    val detail = listOf(
                                        dateLabel,
                                        "energy ${mood.energy} of 10",
                                        mood.tags.replace(",", ", "),
                                        mood.note,
                                    ).filter { it.isNotBlank() }.joinToString(" · ")
                                    Text(
                                        detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MindTheme.colors.textMuted,
                                    )
                                }
                                // Two-tap delete, kept exactly: first tap
                                // arms, second tap removes.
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
                            }
                        }
                    }
                }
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
    val nextLevel = LEVELS.firstOrNull { it.threshold > snap.totalPoints }
    val earnedCount = LEVELS.count { snap.totalPoints >= it.threshold }
    val levelProgress = if (nextLevel == null) 1f else {
        val band = (nextLevel.threshold - level.threshold).coerceAtLeast(1)
        ((snap.totalPoints - level.threshold).toFloat() / band).coerceIn(0f, 1f)
    }

    Page(title = "MindPoints", subtitle = "A quiet record of practice", onBack = onDone) {
        Column(Modifier.entrance(1)) {
            Tile(modifier = Modifier.fillMaxWidth(), emphasised = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(contentAlignment = Alignment.Center) {
                        ProgressRing(
                            progress = levelProgress,
                            size = 88.dp,
                            strokeWidth = 5.dp,
                            contentDescription = toNext?.let { "$it points to the next level" }
                                ?: "Top level reached",
                        )
                        Image(
                            painterResource(badgeRes(level.badgeResName)),
                            contentDescription = level.name,
                            modifier = Modifier.size(56.dp),
                        )
                    }
                    Spacer(Modifier.width(MindSpacing.md))
                    Column(Modifier.weight(1f)) {
                        Text(level.name, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(MindSpacing.xxs))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painterResource(R.drawable.mindpoint_coin),
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(MindSpacing.xs))
                            CountUpText(
                                snap.totalPoints,
                                MaterialTheme.typography.titleLarge,
                                MaterialTheme.colorScheme.onSurface,
                                Modifier,
                            )
                            Spacer(Modifier.width(MindSpacing.xxs))
                            Text(
                                "MindPoints",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MindTheme.colors.textSecondary,
                            )
                        }
                        Spacer(Modifier.height(MindSpacing.xxs))
                        Text(
                            toNext?.let { "$it points to ${nextLevel?.name ?: "the next level"}" }
                                ?: "Top level reached",
                            style = MaterialTheme.typography.bodySmall,
                            color = MindTheme.colors.textMuted,
                        )
                    }
                }
                Spacer(Modifier.height(MindSpacing.md))
                // Growing toward the next badge, node by node. The ring's
                // amber end-dot is this screen's one amber element.
                PathNodes(
                    LEVELS.size,
                    earnedCount,
                    Modifier.semantics {
                        contentDescription = "$earnedCount of ${LEVELS.size} badges earned"
                    },
                )
            }
        }

        Column(Modifier.entrance(2)) {
            SectionTitle("Badge shelf")
            Text(
                "$earnedCount of ${LEVELS.size} earned. Locked badges wait, muted, until their points arrive.",
                style = MaterialTheme.typography.bodySmall,
                color = MindTheme.colors.textMuted,
            )
            Spacer(Modifier.height(MindSpacing.sm))
            LEVELS.chunked(5).forEachIndexed { rowIndex, shelf ->
                if (rowIndex > 0) {
                    Spacer(Modifier.height(MindSpacing.sm))
                    HillsDivider(Modifier.fillMaxWidth(), MindTheme.colors.isDark)
                    Spacer(Modifier.height(MindSpacing.sm))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(MindSpacing.xs)) {
                    shelf.forEach { badge ->
                        val earned = snap.totalPoints >= badge.threshold
                        val isCurrent = badge.name == level.name
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (earned) MindTheme.colors.sageTint
                                        else MaterialTheme.colorScheme.surfaceContainerLow,
                                    )
                                    .then(
                                        if (isCurrent) {
                                            Modifier.border(
                                                2.dp,
                                                MaterialTheme.colorScheme.primary,
                                                CircleShape,
                                            )
                                        } else Modifier,
                                    ),
                            ) {
                                Image(
                                    painterResource(badgeRes(badge.badgeResName)),
                                    contentDescription = if (earned) {
                                        "${badge.name}, earned"
                                    } else {
                                        "${badge.name}, locked, needs ${badge.threshold} points"
                                    },
                                    alpha = if (earned) 1f else 0.45f,
                                    colorFilter = if (earned) null else {
                                        ColorFilter.colorMatrix(
                                            ColorMatrix().apply { setToSaturation(0f) },
                                        )
                                    },
                                    modifier = Modifier.size(48.dp),
                                )
                            }
                            Spacer(Modifier.height(MindSpacing.xxs))
                            Text(
                                badge.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (earned) MaterialTheme.colorScheme.onSurface
                                else MindTheme.colors.textMuted,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                if (earned) "Earned" else "${badge.threshold} pts",
                                style = MaterialTheme.typography.bodySmall,
                                color = MindTheme.colors.textMuted,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    repeat(5 - shelf.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        Column(Modifier.entrance(3)) {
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
            earnRows.chunked(2).forEachIndexed { rowIndex, pair ->
                if (rowIndex > 0) Spacer(Modifier.height(MindSpacing.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(MindSpacing.sm)) {
                    pair.forEachIndexed { colIndex, (label, icon, amount) ->
                        Tile(
                            modifier = Modifier.weight(1f).heightIn(min = 124.dp),
                            emphasised = (rowIndex + colIndex) % 2 == 1,
                        ) {
                            IconChip(icon, contentDescription = null)
                            Spacer(Modifier.height(MindSpacing.sm))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                            Spacer(Modifier.height(MindSpacing.xxs))
                            Text(
                                amount,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        Column(Modifier.entrance(4)) {
            SectionTitle("Recent activity")
            if (snap.points.isEmpty()) {
                Tile(modifier = Modifier.fillMaxWidth(), emphasised = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painterResource(R.drawable.mindpoint_coin),
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(Modifier.width(MindSpacing.sm))
                        Column {
                            Text("No points yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Complete a practice today to earn your first points.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MindTheme.colors.textSecondary,
                            )
                        }
                    }
                }
            } else {
                snap.points.take(30).forEach { p ->
                    FlatRow(
                        title = p.reason,
                        subtitle = LocalDate.ofEpochDay(p.epochDay)
                            .format(DateTimeFormatter.ofPattern("d MMM")),
                        leading = {
                            Box(Modifier.size(MindIconSize.chip), contentAlignment = Alignment.Center) {
                                Image(
                                    painterResource(R.drawable.mindpoint_coin),
                                    contentDescription = null,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        },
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
    val nextLevel = LEVELS.firstOrNull { it.threshold > snap.totalPoints }
    val levelProgress = if (nextLevel == null) 1f else {
        val band = (nextLevel.threshold - level.threshold).coerceAtLeast(1)
        ((snap.totalPoints - level.threshold).toFloat() / band).coerceIn(0f, 1f)
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val text = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader()?.readText().orEmpty()
                    val imported = vm.repo.importMoodsJson(text, vm.today)
                    message = "Imported $imported mood entries."
                    vm.refresh()
                }.onFailure {
                    message = "Import failed, nothing was changed: ${it.message}"
                }
            }
        }
    }

    Page(title = "Profile") {
        Column(Modifier.entrance(1)) {
            // Identity header: the journal-and-sprout mark, who you are,
            // and the level ring growing around your sprout. The ring's
            // amber end-dot is this screen's one amber element.
            Tile(modifier = Modifier.fillMaxWidth(), emphasised = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(MindRadius.card))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painterResource(R.drawable.app_logo),
                            contentDescription = "MindBuddy",
                            modifier = Modifier.size(52.dp),
                        )
                    }
                    Spacer(Modifier.width(MindSpacing.md))
                    Column(Modifier.weight(1f)) {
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
                    Box(contentAlignment = Alignment.Center) {
                        ProgressRing(
                            progress = levelProgress,
                            size = 76.dp,
                            strokeWidth = 5.dp,
                            contentDescription = "${level.name}, ${snap.totalPoints} MindPoints",
                        )
                        SproutAvatar(42.dp, false)
                    }
                }
                Spacer(Modifier.height(MindSpacing.md))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painterResource(badgeRes(level.badgeResName)),
                        contentDescription = level.name,
                        modifier = Modifier.size(36.dp),
                    )
                    Spacer(Modifier.width(MindSpacing.sm))
                    Column(Modifier.weight(1f)) {
                        Text(level.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "$streak-day streak",
                            style = MaterialTheme.typography.bodySmall,
                            color = MindTheme.colors.textSecondary,
                        )
                    }
                    Image(
                        painterResource(R.drawable.mindpoint_coin),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(MindSpacing.xxs))
                    CountUpText(
                        snap.totalPoints,
                        MaterialTheme.typography.titleMedium,
                        MaterialTheme.colorScheme.onSurface,
                        Modifier,
                    )
                    Spacer(Modifier.width(MindSpacing.xxs))
                    Text(
                        "MindPoints",
                        style = MaterialTheme.typography.bodySmall,
                        color = MindTheme.colors.textSecondary,
                    )
                }
            }
            if (message != null) {
                val failed = message!!.contains("failed", ignoreCase = true)
                Spacer(Modifier.height(MindSpacing.sm))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!failed) {
                        AnimatedTick(done = true, size = 20.dp)
                        Spacer(Modifier.width(MindSpacing.xs))
                    }
                    Text(
                        if (failed) {
                            "That did not work, and nothing was changed. ${message!!}"
                        } else {
                            message!!
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (failed) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        Column(Modifier.entrance(2)) {
            SectionTitle("Your practice")
            Tile(modifier = Modifier.fillMaxWidth()) {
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
                    showDivider = false,
                    leading = { IconChip(Icons.Filled.Refresh, contentDescription = null) },
                    onClick = { navigate(Screen.Onboarding) },
                )
            }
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
            Tile(modifier = Modifier.fillMaxWidth()) {
                Route.entries.forEachIndexed { index, r ->
                    FlatRow(
                        title = r.title,
                        subtitle = r.planName,
                        selected = r == route,
                        showDivider = index != Route.entries.lastIndex,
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
            }

            SectionTitle("Reminders")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                IconChip(Icons.Filled.Notifications, contentDescription = null)
                Spacer(Modifier.width(MindSpacing.sm))
                Column(Modifier.weight(1f)) {
                    Text("Daily reminder", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        if (settings.reminderEnabled) {
                            "${settings.reminderDays.size} days a week at ${hourLabel(settings.reminderHour)}"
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
            Spacer(Modifier.height(MindSpacing.sm))
            Row(
                horizontalArrangement = Arrangement.spacedBy(MindSpacing.xs),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                    .forEachIndexed { day, label ->
                        SelectChip(label, day in settings.reminderDays) {
                            val days = if (day in settings.reminderDays) {
                                settings.reminderDays - day
                            } else {
                                settings.reminderDays + day
                            }
                            if (days.isNotEmpty()) {
                                vm.saveSettings(settings.copy(reminderDays = days))
                            }
                        }
                    }
            }
            Text(
                "On the days you choose — rest days stay quiet.",
                style = MaterialTheme.typography.bodySmall,
                color = MindTheme.colors.textMuted,
            )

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
            // Locale-picked tap-to-call helplines (24 countries +
            // International), identical to the Mindy crisis card.
            CrisisHelpCard()
            Spacer(Modifier.height(MindSpacing.sm))
            Tile(modifier = Modifier.fillMaxWidth()) {
                FlatRow(
                    title = "Feedback",
                    subtitle = "No support inbox yet — a real address will " +
                        "appear here before release. Your data stays on " +
                        "this device either way.",
                    leading = { IconChip(Icons.Filled.Email, contentDescription = null) },
                )
                FlatRow(
                    title = "Privacy",
                    subtitle = "Local-first: your data stays on this device. No accounts, ads or trackers.",
                    leading = { IconChip(Icons.Filled.Lock, contentDescription = null) },
                )
                FlatRow(
                    title = "Terms",
                    subtitle = "MindBuddy supports self-reflection; it is not a therapist or a diagnosis.",
                    showDivider = false,
                    leading = { IconChip(Icons.Filled.Info, contentDescription = null) },
                )
            }

            SectionTitle("Your data")
            Tile(modifier = Modifier.fillMaxWidth()) {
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
                    showDivider = false,
                    leading = { IconChip(Icons.Filled.Delete, contentDescription = null) },
                    onClick = {
                        vm.act { clearChats() }
                        message = "Chat history cleared."
                    },
                )
            }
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
            HillsDivider(Modifier.fillMaxWidth(), MindTheme.colors.isDark)
            Spacer(Modifier.height(MindSpacing.md))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painterResource(R.drawable.app_logo),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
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
