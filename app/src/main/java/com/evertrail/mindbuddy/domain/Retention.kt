package com.evertrail.mindbuddy.domain

import java.time.LocalDate
import kotlin.math.sqrt

/**
 * Retention logic (UI3 Lane C): streak freezes, planned rest days,
 * never-miss-twice comeback, level-up celebration, weekly review and
 * descriptive mood correlations. Pure Kotlin, unit-tested in RetentionTest.
 *
 * Design rule: nothing here punishes a missed day. A freeze or a planned
 * rest day covers it; if neither applies, today is simply the day that
 * matters. Copy in the UI follows the same rule.
 */

// ------------------------------------------------------------------ freezes

/** Active days needed to earn one streak freeze. */
const val FREEZE_EARN_EVERY_ACTIVE_DAYS = 7

/** Most freezes that can be held at once. Earning past the cap is lost. */
const val FREEZE_MAX_HELD = 2

/** Planned rest days allowed inside any rolling 7-day window. */
const val REST_MAX_PER_7_DAYS = 2

enum class ComebackState {
    /** Yesterday was covered (or there is no history to come back from). */
    NONE,

    /** A freeze covered yesterday. The streak is intact; say so calmly. */
    FROZEN_YESTERDAY,

    /** Yesterday was a planned rest day. Rest was the plan, not a miss. */
    RESTED_YESTERDAY,

    /** Yesterday was missed and uncovered. Never miss twice: today counts. */
    MISSED_YESTERDAY,

    /** Two or more uncovered days. A fresh start, with no debt attached. */
    LONGER_GAP,
}

data class RetentionStatus(
    /** Consecutive covered days ending today/yesterday (active, frozen or rest). */
    val streak: Int,
    val freezesHeld: Int,
    /** Total freezes ever earned (including spent and cap-lost ones are excluded). */
    val freezesEarned: Int,
    val frozenDays: Set<LocalDate>,
    val restDays: Set<LocalDate>,
    /** Active + frozen + rest days: the days the streak counts. */
    val coveredDays: Set<LocalDate>,
    val totalActiveDays: Int,
    /** Active days until the next freeze, or null when already at the cap. */
    val activeDaysToNextFreeze: Int?,
    val todayActive: Boolean,
    val todayIsRest: Boolean,
    val comeback: ComebackState,
) {
    val todayCovered: Boolean get() = todayActive || todayIsRest
}

/**
 * Reconciles freezes from history. Deterministic and idempotent: the same
 * [activeDays] + [restDays] always produce the same result, so freezes need
 * no persistence of their own — only planned rest days are stored.
 *
 * Rules, simulated day by day from the first active day to yesterday
 * (today is never "missed" yet):
 * - every [FREEZE_EARN_EVERY_ACTIVE_DAYS] cumulative active days earns one
 *   freeze, held up to [FREEZE_MAX_HELD];
 * - a missed day auto-spends a held freeze, but only while a streak is
 *   alive (yesterday covered) — a freeze is never wasted on a gap that
 *   has already broken the streak, and never before the first active day;
 * - a planned rest day covers the day without earning or spending.
 */
fun retentionStatus(
    activeDays: Set<LocalDate>,
    restDays: Set<LocalDate>,
    today: LocalDate,
): RetentionStatus {
    val active = activeDays.filter { !it.isAfter(today) }.toSet()
    val rest = restDays.filter { !it.isAfter(today) && it !in active }.toSet()

    var held = 0
    var pending = 0 // earned at cap, banked instead of lost
    var earned = 0
    var activeCount = 0
    val frozen = mutableSetOf<LocalDate>()
    val covered = mutableSetOf<LocalDate>()

    val first = active.minOrNull()
    if (first != null) {
        var day: LocalDate = first
        var yesterdayCovered = false
        while (day.isBefore(today)) {
            when {
                day in active -> {
                    activeCount++
                    covered += day
                    yesterdayCovered = true
                    if (activeCount % FREEZE_EARN_EVERY_ACTIVE_DAYS == 0) {
                        earned++
                        if (held < FREEZE_MAX_HELD) held++ else pending++
                    }
                }
                day in rest && yesterdayCovered -> {
                    // Rest preserves a streak; it never creates one.
                    covered += day
                    yesterdayCovered = true
                }
                yesterdayCovered && held > 0 -> {
                    held--
                    if (pending > 0) { pending--; held++ }
                    frozen += day
                    covered += day
                    yesterdayCovered = true
                }
                else -> yesterdayCovered = false
            }
            day = day.plusDays(1)
        }
    }
    // Today: active or rest covers it; a freeze is only spent once the
    // day has actually passed, so today can still be earned normally.
    if (today in active) {
        activeCount++
        covered += today
        if (activeCount % FREEZE_EARN_EVERY_ACTIVE_DAYS == 0) {
            earned++
            if (held < FREEZE_MAX_HELD) held++ else pending++
        }
    } else if (today in rest && today.minusDays(1) in covered) {
        // Rest preserves a live streak; after a gap it creates none.
        covered += today
    }

    val yesterday = today.minusDays(1)
    val comeback = when {
        first == null -> ComebackState.NONE
        yesterday in frozen -> ComebackState.FROZEN_YESTERDAY
        yesterday in rest && yesterday in covered -> ComebackState.RESTED_YESTERDAY
        yesterday in covered -> ComebackState.NONE
        // No covered day before yesterday means there is no streak to
        // come back to yet (e.g. first active day is today).
        covered.none { it.isBefore(yesterday) } -> ComebackState.NONE
        yesterday.minusDays(1) in covered -> ComebackState.MISSED_YESTERDAY
        else -> ComebackState.LONGER_GAP
    }

    return RetentionStatus(
        streak = currentStreak(covered, today),
        freezesHeld = held,
        freezesEarned = earned,
        frozenDays = frozen,
        restDays = rest,
        coveredDays = covered,
        totalActiveDays = activeCount,
        activeDaysToNextFreeze =
            FREEZE_EARN_EVERY_ACTIVE_DAYS -
                (activeCount % FREEZE_EARN_EVERY_ACTIVE_DAYS),
        todayActive = today in active,
        todayIsRest = today in rest,
        comeback = comeback,
    )
}

/**
 * Whether [day] can be planned as a rest day: today or tomorrow only,
 * not already active/rest, and at most [REST_MAX_PER_7_DAYS] rest days
 * in the rolling 7-day window ending on [day] (so rest can protect a
 * streak but never replace showing up entirely).
 */
fun canPlanRestDay(
    day: LocalDate,
    today: LocalDate,
    activeDays: Set<LocalDate>,
    restDays: Set<LocalDate>,
): Boolean {
    if (day != today && day != today.plusDays(1)) return false
    if (day in activeDays || day in restDays) return false
    val windowStart = day.minusDays(6)
    val inWindow = restDays.count { !it.isBefore(windowStart) && !it.isAfter(day) }
    return inWindow < REST_MAX_PER_7_DAYS
}

// ---------------------------------------------------------- level celebration

/**
 * The level to celebrate, or null. [lastCelebratedThreshold] is the stored
 * threshold of the last celebrated level; null means "never recorded"
 * (first run / pre-existing points) and never celebrates retroactively —
 * the caller stores the current threshold silently instead. Jumping
 * several levels at once celebrates only the highest. Points going
 * backwards (data wipe) never celebrates.
 */
fun levelToCelebrate(points: Int, lastCelebratedThreshold: Int?): Level? {
    val stored = lastCelebratedThreshold ?: return null
    val current = levelFor(points)
    return if (current.threshold > stored) current else null
}

/** Progress 0..1 from the current level's threshold to the next level. */
fun levelProgress(points: Int): Float {
    val current = levelFor(points)
    val next = LEVELS.firstOrNull { it.threshold > points } ?: return 1f
    val span = (next.threshold - current.threshold).coerceAtLeast(1)
    return ((points - current.threshold).toFloat() / span).coerceIn(0f, 1f)
}

// ------------------------------------------------------------- weekly review

/** One mood check-in, mapped from the DB entity by the UI layer. */
data class MoodPoint(
    val day: LocalDate,
    val score: Int, // 1..5
    val energy: Int = 5, // 0..10, the closest current field to sleep quality
    val tags: List<String> = emptyList(),
)

data class WeeklyReview(
    /** Inclusive 7-day window ending today. */
    val startDay: LocalDate,
    val endDay: LocalDate,
    val checkinCount: Int,
    val checkinDays: Int,
    /** Mean mood this week, null with no check-ins. */
    val moodAverage: Double?,
    /** Mean mood the previous 7 days, null with no check-ins then. */
    val previousMoodAverage: Double?,
    /** moodAverage - previousMoodAverage, null unless both exist. */
    val moodTrend: Double?,
    val topTag: TagStat?,
    val energyNote: EnergyMood?,
    val worksheetsCompleted: Int,
    val pointsEarned: Int,
    val activeDays: Int,
    val streak: Int,
    /** Exactly one suggestion, derived from the data above. */
    val suggestion: String,
)

data class TagStat(val tag: String, val count: Int, val moodAverage: Double)

/**
 * Energy (0..10) vs mood, bucketed. [buckets] always has low/mid/high
 * entries; a bucket average is null when it has no check-ins.
 * [correlation] is Pearson r, null below [MIN_CORRELATION_N] points or
 * when either side never varies. Descriptive only — never causal copy.
 */
data class EnergyMood(
    val buckets: List<Bucket>,
    val correlation: Double?,
    val sampleSize: Int,
) {
    data class Bucket(val label: String, val count: Int, val moodAverage: Double?)
}

const val MIN_CORRELATION_N = 14
const val MIN_TAG_N = 3
const val MIN_GROUP_N = 3

fun energyMood(points: List<MoodPoint>): EnergyMood {
    // Per-day means first: five check-ins on one day are one observation,
    // not five. Correlation needs >=14 distinct days; r=0.4 is not
    // significant at small n, so below that we show buckets only.
    val byDay = points.groupBy { it.day }.map { (day, dayPoints) ->
        MoodPoint(
            day = day,
            score = dayPoints.map { it.score }.average().toInt(),
            energy = dayPoints.map { it.energy }.average().toInt(),
        )
    }
    fun bucket(label: String, range: IntRange): EnergyMood.Bucket {
        val inRange = byDay.filter { it.energy in range }
        return EnergyMood.Bucket(
            label = label,
            count = inRange.size,
            moodAverage = inRange.takeIf { it.size >= MIN_GROUP_N }
                ?.map { it.score }?.average(),
        )
    }
    val correlation = if (byDay.size < MIN_CORRELATION_N) {
        null
    } else {
        pearson(
            byDay.map { it.energy.toDouble() },
            byDay.map { it.score.toDouble() },
        )
    }
    return EnergyMood(
        buckets = listOf(
            bucket("Low energy", 0..3),
            bucket("Steady energy", 4..6),
            bucket("High energy", 7..10),
        ),
        correlation = correlation,
        sampleSize = byDay.size,
    )
}

fun pearson(xs: List<Double>, ys: List<Double>): Double? {
    if (xs.size != ys.size || xs.size < 2) return null
    val mx = xs.average()
    val my = ys.average()
    var cov = 0.0
    var vx = 0.0
    var vy = 0.0
    for (i in xs.indices) {
        val dx = xs[i] - mx
        val dy = ys[i] - my
        cov += dx * dy
        vx += dx * dx
        vy += dy * dy
    }
    if (vx == 0.0 || vy == 0.0) return null
    return (cov / sqrt(vx * vy)).coerceIn(-1.0, 1.0)
}

/** Most frequent tags first; averages only shown from [MIN_TAG_N] check-ins. */
fun tagStats(points: List<MoodPoint>, limit: Int = 5): List<TagStat> {
    // Count distinct days, average per-day mood: repeated check-ins on
    // one day must not inflate a tag's frequency or weight.
    val dayScore = points.groupBy { it.day }
        .mapValues { (_, v) -> v.map { it.score }.average() }
    val tagDays = mutableMapOf<String, MutableSet<LocalDate>>()
    for (point in points) {
        for (tag in point.tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct()) {
            tagDays.getOrPut(tag) { mutableSetOf() } += point.day
        }
    }
    return tagDays.map { (tag, days) ->
        TagStat(tag, days.size, days.map { dayScore[it] ?: 0.0 }.average())
    }.sortedWith(compareByDescending<TagStat> { it.count }.thenBy { it.tag })
        .take(limit)
}

/**
 * Mood on days with vs without a practice (completed worksheet,
 * behavioural plan, lesson…). Null unless both sides have at least
 * [MIN_GROUP_N] check-in days, so the UI can say "not enough data yet"
 * instead of inventing a difference.
 */
data class PracticeEffect(
    val withCount: Int,
    val withAverage: Double,
    val withoutCount: Int,
    val withoutAverage: Double,
) {
    val difference: Double get() = withAverage - withoutAverage
}

fun practiceEffect(points: List<MoodPoint>, practiceDays: Set<LocalDate>): PracticeEffect? {
    // One mood value per day (mean of that day's check-ins) so a day with
    // three check-ins does not outweigh a day with one.
    val byDay = points.groupBy { it.day }
        .mapValues { (_, dayPoints) -> dayPoints.map { it.score }.average() }
    val with = byDay.filterKeys { it in practiceDays }.values.toList()
    val without = byDay.filterKeys { it !in practiceDays }.values.toList()
    if (with.size < MIN_GROUP_N || without.size < MIN_GROUP_N) return null
    return PracticeEffect(with.size, with.average(), without.size, without.average())
}

/**
 * Sleep signal from emotion tags, defensively: the current DB has no
 * sleep field (Lane A expands the mood catalog), so this only reads tags
 * that literally mention sleep and carry a quality word, e.g.
 * "sleep:poor" / "Slept well". Returns null when no such tags exist —
 * the UI then shows the energy pattern and says sleep is not tracked yet.
 */
data class SleepMood(val poorCount: Int, val poorAverage: Double?, val goodCount: Int, val goodAverage: Double?)

fun sleepMoodFromTags(points: List<MoodPoint>): SleepMood? {
    // Real sleep field, encoded as sleep:poor|okay|good|awesome by the
    // UI mapper. "Okay" is neither poor nor good and is excluded from
    // both buckets (previously anything not-poor counted as better
    // sleep). Per-day means; each bucket needs >=3 distinct days before
    // an average is shown.
    val dayScore = points.groupBy { it.day }
        .mapValues { (_, v) -> v.map { it.score }.average() }
    val poorDays = mutableSetOf<LocalDate>()
    val goodDays = mutableSetOf<LocalDate>()
    for (point in points) {
        for (raw in point.tags) {
            when (raw.trim().lowercase()) {
                "sleep:poor" -> poorDays += point.day
                "sleep:good", "sleep:awesome" -> goodDays += point.day
            }
        }
    }
    if (poorDays.isEmpty() && goodDays.isEmpty()) return null
    return SleepMood(
        poorCount = poorDays.size,
        poorAverage = poorDays.takeIf { it.size >= MIN_GROUP_N }
            ?.map { dayScore[it] ?: 0.0 }?.average(),
        goodCount = goodDays.size,
        goodAverage = goodDays.takeIf { it.size >= MIN_GROUP_N }
            ?.map { dayScore[it] ?: 0.0 }?.average(),
    )
}

/**
 * Builds the weekly review from real records only. [pointsByDay] is
 * MindPoints earned per day; [worksheetCompletedDays] holds one entry
 * per completed worksheet. Every number is null/zero-honest when the
 * underlying data does not exist.
 */
fun weeklyReview(
    moods: List<MoodPoint>,
    worksheetCompletedDays: List<LocalDate>,
    pointsByDay: Map<LocalDate, Int>,
    retention: RetentionStatus,
    today: LocalDate,
): WeeklyReview {
    val start = today.minusDays(6)
    val prevStart = today.minusDays(13)
    val thisWeek = moods.filter { !it.day.isBefore(start) && !it.day.isAfter(today) }
    val lastWeek = moods.filter { !it.day.isBefore(prevStart) && it.day.isBefore(start) }
    fun perDayAverage(list: List<MoodPoint>): Double? = list
        .groupBy { it.day }.values
        .takeIf { it.isNotEmpty() }
        ?.map { dayPoints -> dayPoints.map { it.score }.average() }?.average()
    val average = perDayAverage(thisWeek)
    val previous = perDayAverage(lastWeek)
    val topTag = tagStats(thisWeek, limit = 1).firstOrNull()
    val energy = energyMood(thisWeek).takeIf { it.sampleSize >= MIN_CORRELATION_N }
    val worksheets = worksheetCompletedDays.count {
        !it.isBefore(start) && !it.isAfter(today)
    }
    val points = pointsByDay.entries
        .filter { !it.key.isBefore(start) && !it.key.isAfter(today) }
        .sumOf { it.value }
    val active = retention.coveredDays.count {
        !it.isBefore(start) && !it.isAfter(today)
    }
    val thisDays = thisWeek.map { it.day }.distinct().size
    val lastDays = lastWeek.map { it.day }.distinct().size
    val trend = if (average != null && previous != null &&
        thisDays >= 3 && lastDays >= 3
    ) average - previous else null

    val suggestion = when {
        thisWeek.isEmpty() ->
            "One 60-second check-in today is enough to start next week's picture."
        trend != null && trend <= -0.5 ->
            "This week ran heavier than last. A planned rest day, or the " +
                "60-second version on rough days, keeps the thread without forcing it."
        energy?.correlation != null && energy.correlation >= 0.55 ->
            "Steadier energy and steadier mood showed up together this week. " +
                "Keeping a regular rhythm is a kind place to start."
        topTag != null && topTag.count >= MIN_TAG_N && topTag.moodAverage <= 2.5 ->
            "\"${topTag.tag}\" came up ${topTag.count} times on heavier days. " +
                "The Identify Triggers worksheet can help you spot what sets it off."
        worksheets == 0 && thisWeek.size >= 3 ->
            "You checked in ${thisWeek.size} times. One short worksheet this " +
                "week would give those check-ins somewhere to go."
        retention.comeback == ComebackState.MISSED_YESTERDAY ||
            retention.comeback == ComebackState.LONGER_GAP ->
            "Yesterday is done. Today's smallest step is the one that counts."
        else ->
            "Keep the rhythm that worked this week: one small step a day is plenty."
    }

    return WeeklyReview(
        startDay = start,
        endDay = today,
        checkinCount = thisWeek.size,
        checkinDays = thisWeek.map { it.day }.distinct().size,
        moodAverage = average,
        previousMoodAverage = previous,
        moodTrend = trend,
        topTag = topTag,
        energyNote = energy,
        worksheetsCompleted = worksheets,
        pointsEarned = points,
        activeDays = active,
        streak = retention.streak,
        suggestion = suggestion,
    )
}
