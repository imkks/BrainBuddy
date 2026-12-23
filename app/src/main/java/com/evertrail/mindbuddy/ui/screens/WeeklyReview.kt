package com.evertrail.mindbuddy.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.evertrail.mindbuddy.data.Snapshot
import com.evertrail.mindbuddy.domain.EnergyMood
import com.evertrail.mindbuddy.domain.MIN_CORRELATION_N
import com.evertrail.mindbuddy.domain.MIN_GROUP_N
import com.evertrail.mindbuddy.domain.MIN_TAG_N
import com.evertrail.mindbuddy.domain.MoodPoint
import com.evertrail.mindbuddy.domain.PracticeEffect
import com.evertrail.mindbuddy.domain.TagStat
import com.evertrail.mindbuddy.domain.energyMood
import com.evertrail.mindbuddy.domain.practiceEffect
import com.evertrail.mindbuddy.domain.retentionStatus
import com.evertrail.mindbuddy.domain.sleepMoodFromTags
import com.evertrail.mindbuddy.domain.tagStats
import com.evertrail.mindbuddy.domain.weeklyReview
import com.evertrail.mindbuddy.ui.theme.MindRadius
import com.evertrail.mindbuddy.ui.theme.MindSpacing
import com.evertrail.mindbuddy.ui.theme.MindTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Weekly review + correlation visuals (UI3 Lane C). Real data only:
 * every section either shows numbers computed from the user's own
 * records or an honest "not enough data yet" state. Descriptive, never
 * causal. Current DB fields used: mood score/tags/energy, worksheet
 * status+updatedAt, behavioural done+epochDay, points epochDay/amount,
 * active/rest days. There is no sleep field yet — sleep is read
 * defensively from tags (see sleepMoodFromTags) and energy is labelled
 * as energy, not dressed up as sleep.
 */

internal fun Snapshot.moodPoints(): List<MoodPoint> = moods.map { mood ->
    fun labels(fieldKey: String, csv: String): List<String> {
        val byKey = com.evertrail.mindbuddy.data.moodSection(fieldKey).options.associateBy { it.key }
        return csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            .map { byKey[it]?.label ?: it }
    }
    val sleepTags = mood.sleep.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        .map { key -> "sleep:$key" } // poor|okay|good|awesome, kept distinct
    MoodPoint(
        day = LocalDate.ofEpochDay(mood.epochDay),
        score = mood.score,
        energy = mood.energy,
        // Namespaced so a trigger/activity/symptom can never pose as a
        // feeling; the bad-day provenance marker is not a statistic.
        tags = mood.tags.split(",").map { it.trim() }
            .filter { it.isNotEmpty() && it != "Bad-day mode" }
            .map { "feeling:$it" } +
            labels("trigger", mood.triggers).map { "trigger:$it" } +
            labels("mindful_activity", mood.mindfulActivities).map { "activity:$it" } +
            labels("symptomps", mood.symptoms).map { "symptom:$it" } +
            sleepTags,
    )
}

internal fun Snapshot.worksheetCompletedDays(): List<LocalDate> =
    worksheets.filter { it.status == "completed" }.map { sheet ->
        Instant.ofEpochMilli(sheet.updatedAt).atZone(ZoneId.systemDefault()).toLocalDate()
    }

/** Days with a completed worksheet or a done behavioural plan. */
internal fun Snapshot.practiceDays(): Set<LocalDate> =
    worksheetCompletedDays().toSet() +
        behaviorals.filter { it.done }.map { LocalDate.ofEpochDay(it.epochDay) }

@Composable
fun WeeklyReviewScreen(vm: AppViewModel, snap: Snapshot, onDone: () -> Unit) {
    val today = vm.today
    val retention = snap.retention ?: retentionStatus(snap.activeDays, snap.restDays, today)
    val review = weeklyReview(
        moods = snap.moodPoints(),
        worksheetCompletedDays = snap.worksheetCompletedDays(),
        pointsByDay = snap.points.groupBy { LocalDate.ofEpochDay(it.epochDay) }
            .mapValues { (_, entries) -> entries.sumOf { it.amount } },
        retention = retention,
        today = today,
    )
    val fmt = DateTimeFormatter.ofPattern("d MMM")

    Page(
        title = "Your week",
        subtitle = "${review.startDay.format(fmt)} – ${review.endDay.format(fmt)}",
        onBack = onDone,
    ) {
        // One suggestion, derived from this week's data, up top.
        QuietCard(modifier = Modifier.entrance(1)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SproutAvatar(44.dp, breathing = true)
                Spacer(Modifier.width(MindSpacing.sm))
                Column(Modifier.weight(1f)) {
                    Text("One gentle suggestion", style = MaterialTheme.typography.titleMedium)
                    Text(
                        review.suggestion,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MindTheme.colors.textSecondary,
                    )
                }
            }
        }

        SectionTitle("Mood this week")
        if (review.moodAverage == null) {
            EmptyState(
                title = "No check-ins this week yet",
                message = "A single 60-second check-in starts the picture. " +
                    "Nothing here is guessed from thin air.",
            )
        } else {
            WeekMoodBars(snap, today)
            Spacer(Modifier.height(MindSpacing.sm))
            Text(
                "Average ${"%.1f".format(review.moodAverage)} of 5 across " +
                    "${review.checkinCount} check-ins on ${review.checkinDays} " +
                    (if (review.checkinDays == 1) "day" else "days") +
                    when {
                        review.moodTrend == null ->
                            ". Next week there will be something to compare with."
                        review.moodTrend > 0.3 ->
                            ", up from ${"%.1f".format(review.previousMoodAverage)} last week."
                        review.moodTrend < -0.3 ->
                            ", down from ${"%.1f".format(review.previousMoodAverage)} " +
                                "last week. Heavier weeks happen; they pass."
                        else -> ", about the same as last week."
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = MindTheme.colors.textSecondary,
            )
        }

        SectionTitle("What showed up")
        val top = review.topTag
        if (top == null) {
            Text(
                "Tag a feeling in your check-ins and the most frequent one " +
                    "will appear here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MindTheme.colors.textMuted,
            )
        } else {
            FlatRow(
                title = top.tag.substringAfter(":"),
                subtitle = if (top.count >= MIN_TAG_N) {
                    "Most frequent feeling · mood averaged " +
                        "${"%.1f".format(top.moodAverage)} of 5 on those check-ins"
                } else {
                    "Most frequent feeling so far"
                },
                trailing = "${top.count}×",
                showDivider = false,
            )
        }
        SleepEnergyNote(snap.moodPoints().filter { !it.day.isBefore(review.startDay) })

        SectionTitle("Your practice")
        FlatRow(
            title = "Days tended",
            trailing = "${review.activeDays} of 7",
        )
        FlatRow(
            title = "Current streak",
            subtitle = freezeSubtitle(retention.freezesHeld, retention.activeDaysToNextFreeze),
            trailing = "${review.streak} " + if (review.streak == 1) "day" else "days",
        )
        FlatRow(
            title = "Worksheets completed",
            trailing = "${review.worksheetsCompleted}",
        )
        FlatRow(
            title = "MindPoints earned",
            trailing = "+${review.pointsEarned}",
            showDivider = false,
        )

        Spacer(Modifier.height(MindSpacing.lg))
        Text(
            "Patterns here come only from what you logged on this device. " +
                "A pattern is a hint, not proof of cause.",
            style = MaterialTheme.typography.bodySmall,
            color = MindTheme.colors.textMuted,
        )
    }
}

internal fun freezeSubtitle(held: Int, daysToNext: Int?): String = when {
    held > 0 && daysToNext != null ->
        "$held streak ${if (held == 1) "freeze" else "freezes"} held · " +
            "next in $daysToNext active ${if (daysToNext == 1) "day" else "days"}"
    held > 0 -> "$held streak freezes held · that is the most you can hold"
    daysToNext != null ->
        "Next streak freeze in $daysToNext active ${if (daysToNext == 1) "day" else "days"}"
    else -> "Streak freezes cover a missed day for you"
}

/** Seven day-bars, height = that day's mean mood; empty days stay soil. */
@Composable
private fun WeekMoodBars(snap: Snapshot, today: LocalDate) {
    val byDay = snap.moodPoints().groupBy { it.day }
    val days = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val checked = days.count { byDay.containsKey(it) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val reduced = rememberReducedMotion()
    val reveal by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(
            if (reduced) 0 else MindMotion.drawMs,
            easing = MindMotion.easing,
        ),
        label = "weekBarsReveal",
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(MindSpacing.xs),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "Mood by day: checked in on $checked of the last 7 days"
            },
    ) {
        days.forEach { day ->
            val mean = byDay[day]?.map { it.score }?.average()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    Modifier.height(88.dp).fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    if (mean == null) {
                        Box(
                            Modifier
                                .width(22.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(MindRadius.chip))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow),
                        )
                    } else {
                        val fraction = (mean / 5.0).toFloat().coerceIn(0.12f, 1f)
                        Box(
                            Modifier
                                .width(22.dp)
                                .fillMaxHeight(fraction * reveal)
                                .clip(RoundedCornerShape(MindRadius.chip))
                                .background(
                                    if (day == today) MindTheme.colors.amber
                                    else MaterialTheme.colorScheme.primary,
                                ),
                        )
                    }
                }
                Spacer(Modifier.height(MindSpacing.xxs))
                Text(
                    if (day == today) "Today"
                    else day.format(DateTimeFormatter.ofPattern("EEE")).take(2),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (day == today) MaterialTheme.colorScheme.primary
                    else MindTheme.colors.textMuted,
                )
                Text(
                    mean?.let { "%.1f".format(it) } ?: "—",
                    style = MaterialTheme.typography.bodySmall,
                    color = MindTheme.colors.textMuted,
                )
            }
        }
    }
}

/**
 * Sleep note when sleep tags exist; otherwise the energy pattern with an
 * honest label. Never presents energy as sleep.
 */
@Composable
internal fun SleepEnergyNote(points: List<MoodPoint>) {
    val sleep = sleepMoodFromTags(points)
    Spacer(Modifier.height(MindSpacing.sm))
    if (sleep != null && sleep.poorAverage != null && sleep.goodAverage != null) {
        Text(
            "After poorer sleep your mood averaged " +
                "${"%.1f".format(sleep.poorAverage)} of 5 (${sleep.poorCount} check-ins); " +
                "after better sleep, ${"%.1f".format(sleep.goodAverage)} " +
                "(${sleep.goodCount} check-ins).",
            style = MaterialTheme.typography.bodyMedium,
            color = MindTheme.colors.textSecondary,
        )
        return
    }
    val energy = energyMood(points)
    val low = energy.buckets.firstOrNull { it.label.startsWith("Low") }
    val high = energy.buckets.firstOrNull { it.label.startsWith("High") }
    Text(
        when {
            energy.sampleSize < MIN_CORRELATION_N ->
                "Sleep is not tracked yet. After a few more check-ins, how " +
                    "your energy and mood move together will show here."
            low?.moodAverage != null && high?.moodAverage != null ->
                "Sleep is not tracked yet, but energy is: on low-energy " +
                    "check-ins mood averaged ${"%.1f".format(low.moodAverage)} of 5, " +
                    "on high-energy ones ${"%.1f".format(high.moodAverage)}."
            else ->
                "Sleep is not tracked yet. Your energy and mood pattern " +
                    "needs a wider range of days before it means anything."
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MindTheme.colors.textSecondary,
    )
}

// ------------------------------------------------------- correlation visuals
// Shared with Insights (MoreScreens). Bars draw in once; static under
// reduced motion. Every visual carries a text equivalent.

@Composable
internal fun DrawInBar(
    fraction: Float,
    contentDescription: String,
    emphasised: Boolean = false,
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val reduced = rememberReducedMotion()
    val reveal by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(
            if (reduced) 0 else MindMotion.drawMs,
            easing = MindMotion.easing,
        ),
        label = "barReveal",
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(MindRadius.chip))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .semantics { this.contentDescription = contentDescription },
    ) {
        Box(
            Modifier
                .fillMaxWidth((fraction.coerceIn(0f, 1f) * reveal).coerceAtLeast(0.01f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(MindRadius.chip))
                .background(
                    if (emphasised) MindTheme.colors.amber
                    else MaterialTheme.colorScheme.primary,
                ),
        )
    }
}

/** Energy buckets vs mood. Caller decides the insufficient-data copy. */
@Composable
internal fun EnergyMoodBars(energy: EnergyMood) {
    Column(verticalArrangement = Arrangement.spacedBy(MindSpacing.sm)) {
        energy.buckets.forEach { bucket ->
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        bucket.label,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        bucket.moodAverage?.let {
                            "mood ${"%.1f".format(it)} · ${bucket.count} check-ins"
                        } ?: "no check-ins yet",
                        style = MaterialTheme.typography.bodySmall,
                        color = MindTheme.colors.textMuted,
                    )
                }
                Spacer(Modifier.height(MindSpacing.xxs))
                DrawInBar(
                    fraction = ((bucket.moodAverage ?: 0.0) / 5.0).toFloat(),
                    contentDescription = bucket.moodAverage?.let {
                        "${bucket.label}: average mood ${"%.1f".format(it)} of 5 " +
                            "across ${bucket.count} check-ins"
                    } ?: "${bucket.label}: no check-ins yet",
                )
            }
        }
        val r = energy.correlation
        Text(
            when {
                r == null ->
                    "Not enough varied days yet to call this a pattern " +
                        "(${energy.sampleSize} check-ins so far)."
                r >= 0.4 ->
                    "Energy and mood tend to rise together in your check-ins. " +
                        "A hint, not proof of cause."
                r <= -0.4 ->
                    "Your mood tends to run higher on lower-energy days — " +
                        "rest may be doing quiet work. A hint, not proof."
                else ->
                    "Energy and mood do not move together much in your " +
                        "check-ins so far."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MindTheme.colors.textMuted,
        )
    }
}

/** Tag frequency bars with the mood that came with each tag. */
@Composable
internal fun TagFrequencyBars(stats: List<TagStat>) {
    val maxCount = stats.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
    Column(verticalArrangement = Arrangement.spacedBy(MindSpacing.sm)) {
        stats.forEachIndexed { index, stat ->
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stat.tag,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        if (stat.count >= MIN_TAG_N) {
                            "${stat.count}× · mood ${"%.1f".format(stat.moodAverage)}"
                        } else {
                            "${stat.count}×"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MindTheme.colors.textMuted,
                    )
                }
                Spacer(Modifier.height(MindSpacing.xxs))
                DrawInBar(
                    fraction = stat.count.toFloat() / maxCount,
                    emphasised = index == 0,
                    contentDescription = "${stat.tag}: tagged ${stat.count} times" +
                        if (stat.count >= MIN_TAG_N) {
                            ", average mood ${"%.1f".format(stat.moodAverage)} of 5"
                        } else {
                            ""
                        },
                )
            }
        }
    }
}

/** Mood on practice days vs other days, or an honest empty state. */
@Composable
internal fun PracticeEffectSection(snap: Snapshot) {
    val points = snap.moodPoints()
    val effect: PracticeEffect? = practiceEffect(points, snap.practiceDays())
    if (effect == null) {
        Text(
            "Once you have checked in on at least $MIN_GROUP_N days with a " +
                "worksheet or activity plan, and $MIN_GROUP_N without, the " +
                "difference will show here. Not enough data yet — nothing " +
                "is guessed.",
            style = MaterialTheme.typography.bodyMedium,
            color = MindTheme.colors.textMuted,
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(MindSpacing.sm)) {
        listOf(
            Triple("Practice days", effect.withAverage, effect.withCount),
            Triple("Other days", effect.withoutAverage, effect.withoutCount),
        ).forEach { (label, average, count) ->
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "mood ${"%.1f".format(average)} · $count days",
                        style = MaterialTheme.typography.bodySmall,
                        color = MindTheme.colors.textMuted,
                    )
                }
                Spacer(Modifier.height(MindSpacing.xxs))
                DrawInBar(
                    fraction = (average / 5.0).toFloat(),
                    contentDescription = "$label: average mood " +
                        "${"%.1f".format(average)} of 5 across $count days",
                )
            }
        }
        Text(
            when {
                effect.difference >= 0.3 ->
                    "Mood runs a little higher on days you practise. " +
                        "Small steps seem to suit you."
                effect.difference <= -0.3 ->
                    "You tend to practise on heavier days — that is the " +
                        "tools doing their job, not failing."
                else ->
                    "Practice days and other days look similar so far. " +
                        "Consistency is its own result."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MindTheme.colors.textMuted,
        )
    }
}

/** Tag stats for Insights, capped for display. */
internal fun Snapshot.topTags(limit: Int = 5): List<TagStat> =
    tagStats(moodPoints(), limit)
