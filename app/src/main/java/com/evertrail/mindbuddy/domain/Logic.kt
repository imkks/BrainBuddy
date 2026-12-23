package com.evertrail.mindbuddy.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.roundToInt

/** Pure domain logic — no Android dependencies, unit-tested in LogicTest. */

enum class Route(val id: String, val title: String, val planName: String) {
    ANXIETY("anxiety", "Anxiety", "Anxiety Self-Therapy Plan"),
    DEPRESSION("depression", "Depression", "Depression Self-Therapy Plan"),
    OVERTHINKING("overthinking", "Overthinking", "Overthinking Self-Therapy Plan"),
    PROCRASTINATION("procrastination", "Procrastination", "Procrastination Self-Therapy Plan"),
    ADHD("adhd", "ADHD", "ADHD Self-Therapy Plan"),
    GROWTH("growth", "Personal Growth", "Personal Growth Self-Therapy Plan");

    companion object {
        fun fromId(id: String?): Route = entries.firstOrNull { it.id == id } ?: GROWTH
    }
}

data class PlanDay(val dayOffset: Int, val title: String, val focus: String, val worksheetTypeId: String)

/** Deterministic 7-day starter plan per route; repeats weekly with rotation. */
fun generatePlan(route: Route): List<PlanDay> {
    val worksheets = when (route) {
        Route.ANXIETY -> listOf("challenging_anxious_thoughts", "identify_triggers", "thought_record", "examining_evidence", "challenge_avoidance", "manage_stress", "positive_reframing")
        Route.DEPRESSION -> listOf("behavioral_action", "positive_reframing", "self_esteem", "abc_model", "thought_record", "distractions_cope", "socratic_questions")
        Route.OVERTHINKING -> listOf("keeping_thought_as_thought", "thought_record", "examining_evidence", "socratic_questions", "distractions_cope", "positive_reframing", "manage_stress")
        Route.PROCRASTINATION -> listOf("behavioral_action", "challenge_avoidance", "abc_model", "thought_record", "prepare_negative_emotions", "positive_reframing", "socratic_questions")
        Route.ADHD -> listOf("adhd_planner", "behavioral_action", "identify_triggers", "thought_record", "manage_stress", "positive_reframing", "sentence_completion")
        Route.GROWTH -> listOf("self_esteem", "positive_reframing", "sentence_completion", "socratic_questions", "behavioral_action", "thought_record", "manage_stress")
    }
    val titles = listOf(
        "Notice the pattern", "Name it clearly", "Test the thought", "Act a little differently",
        "Make it easier", "Review what helped", "Plan the week ahead",
    )
    return (0..6).map { i ->
        PlanDay(i, "Day ${i + 1} · ${titles[i]}", planFocus(route, i), worksheets[i])
    }
}

private fun planFocus(route: Route, day: Int): String = when (route) {
    Route.ANXIETY -> listOf("Track anxious moments without judging them.", "Spot your most common triggers.", "Write the anxious thought down and examine it.", "Approach one small avoided thing.", "Slow the body first: breath, walk, rest.", "Notice what actually happened vs what you feared.", "Choose one brave step for next week.")[day]
    Route.DEPRESSION -> listOf("Do one tiny rewarding thing, even briefly.", "Notice one neutral or good moment.", "Speak to yourself as you would to a friend.", "Connect action and mood in writing.", "Question one harsh self-judgment.", "Rest on purpose, without guilt.", "Schedule three small pleasures for the week.")[day]
    Route.OVERTHINKING -> listOf("Label loops: 'I am having the thought that…'.", "Write the loop down to get it out of your head.", "Check the evidence for and against.", "Ask what you would tell a friend.", "Shift attention to senses and surroundings.", "Reframe one stuck story more kindly.", "Set a daily worry window for next week.")[day]
    Route.PROCRASTINATION -> listOf("Pick the smallest possible first step.", "Make the task visible and time-boxed.", "Notice the feeling you are avoiding.", "Work for ten minutes, then decide.", "Remove one friction point from starting.", "Record what helped you begin.", "Plan tomorrow's first step tonight.")[day]
    Route.ADHD -> listOf("Put the day on paper, not in your head.", "One task, one timer, one break.", "Notice when focus slips and why.", "Break one task into three tiny parts.", "Lower stimulation before demanding focus.", "Celebrate a finished small thing.", "Design next week with buffers, not hope.")[day]
    Route.GROWTH -> listOf("Notice one strength you used today.", "Reframe a setback as information.", "Finish the sentence: 'I am someone who…'.", "Question one limiting belief.", "Do one thing your future self will thank you for.", "Review the week with curiosity, not criticism.", "Choose one habit to grow next week.")[day]
}

fun planDayFor(route: Route, planStart: LocalDate, today: LocalDate): PlanDay {
    val offset = (today.toEpochDay() - planStart.toEpochDay()).toInt().coerceAtLeast(0)
    val week = offset / 7
    val day = offset % 7
    val base = generatePlan(route)
    if (week == 0) return base[day]
    // Week 2+: rotate worksheets so the plan does not repeat verbatim
    // forever, and keep the honest running day number in the title.
    val rotated = base[(day + week) % 7]
    return PlanDay(
        dayOffset = offset,
        title = "Day ${offset + 1} · Week ${week + 1} · ${base[day].title.substringAfter("· ")}",
        focus = base[day].focus,
        worksheetTypeId = rotated.worksheetTypeId,
    )
}

/** Consecutive active days ending today (or yesterday, so today can still extend it). */
fun currentStreak(activeDays: Set<LocalDate>, today: LocalDate): Int {
    var cursor = if (today in activeDays) today else today.minusDays(1)
    if (cursor !in activeDays) return 0
    var streak = 0
    while (cursor in activeDays) {
        streak++
        cursor = cursor.minusDays(1)
    }
    return streak
}

data class Level(val name: String, val threshold: Int, val badgeResName: String)

/** Exact embedded thresholds from the original: 0/50/150/300/500/800/1200/1700/2300/3000. */
val LEVELS = listOf(
    Level("Beginner L1", 0, "badge_beginner_l1"),
    Level("Beginner L2", 50, "badge_beginner_l2"),
    Level("Beginner L3", 150, "badge_beginner_l3"),
    Level("Explorer L4", 300, "badge_explorer_l1"),
    Level("Explorer L5", 500, "badge_explorer_l2"),
    Level("Explorer L6", 800, "badge_explorer_l3"),
    Level("Mind Master L7", 1200, "badge_mind_master_l1"),
    Level("Mind Master L8", 1700, "badge_mind_master_l2"),
    Level("Mind Master L9", 2300, "badge_mind_master_l3"),
    Level("Mind Champion L10", 3000, "badge_mind_champion"),
)

fun levelFor(points: Int): Level = LEVELS.lastOrNull { points >= it.threshold } ?: LEVELS.first()

fun pointsToNextLevel(points: Int): Int? =
    LEVELS.firstOrNull { it.threshold > points }?.let { it.threshold - points }

/**
 * MindPoint awards. Exact client constants from the original: course lesson 2,
 * knowledge test 1, mood 1, Mindy chat 1, weekly streak 7, worksheet 4,
 * content view 0. Challenge/affirmation/behavioural-activation had no original
 * constant (challenges were dead code; BA rides the worksheet value), so those
 * stay small and authored: challenge day 1, challenge complete 7, BA 4.
 */
object Points {
    const val MOOD = 1
    const val WORKSHEET = 4
    const val MINDY_CHAT = 1
    const val COURSE_LESSON = 2
    const val KNOWLEDGE_TEST = 1
    const val CHALLENGE_DAY = 1
    const val CHALLENGE_COMPLETE = 7
    const val BEHAVIORAL = 4
    const val AFFIRMATION = 0 // content view
    const val STREAK_7 = 7
}

/** Canonical award for a Today task kind, so stale task rows can't pay old amounts. */
fun pointsForTaskKind(kind: String): Int = when (kind) {
    "mood" -> Points.MOOD
    "worksheet" -> Points.WORKSHEET
    "mindy" -> Points.MINDY_CHAT
    "course" -> Points.COURSE_LESSON
    "knowledge_test", "test" -> Points.KNOWLEDGE_TEST
    "challenge" -> Points.CHALLENGE_DAY
    "affirmation", "tip" -> Points.AFFIRMATION
    else -> 0
}

/** Weekly-streak bonus is due on every 7th consecutive day, once that day. */
fun streakAwardDue(streak: Int, alreadyAwardedToday: Boolean): Boolean =
    streak > 0 && streak % 7 == 0 && !alreadyAwardedToday

// ---------------------------------------------------------------------------
// Today composition: proven render order mood -> knowledge tests -> courses
// -> tips -> affirmations. Other kinds (worksheet/mindy/challenge) are extras
// after the proven five, in that relative order. Lane C renders; this orders.
// ---------------------------------------------------------------------------

enum class TodaySection { MOOD, KNOWLEDGE_TESTS, COURSES, TIPS, AFFIRMATIONS, EXTRAS }

val TODAY_SECTION_ORDER: List<TodaySection> = listOf(
    TodaySection.MOOD, TodaySection.KNOWLEDGE_TESTS, TodaySection.COURSES,
    TodaySection.TIPS, TodaySection.AFFIRMATIONS, TodaySection.EXTRAS,
)

fun todaySectionFor(kind: String): TodaySection = when (kind) {
    "mood" -> TodaySection.MOOD
    "knowledge_test", "test" -> TodaySection.KNOWLEDGE_TESTS
    "course" -> TodaySection.COURSES
    "tip" -> TodaySection.TIPS
    "affirmation" -> TodaySection.AFFIRMATIONS
    else -> TodaySection.EXTRAS
}

private fun todayKindRank(kind: String): Int = when (kind) {
    "worksheet" -> 0; "mindy" -> 1; "challenge" -> 2; else -> 3
}

/** Stable ordering of Today items by proven section order. */
fun <T> orderToday(items: List<T>, kind: (T) -> String): List<T> =
    items.sortedWith(
        compareBy<T> { TODAY_SECTION_ORDER.indexOf(todaySectionFor(kind(it))) }
            .thenBy { todayKindRank(kind(it)) },
    )

/** Ordered (section, items) pairs, empty sections omitted, for Today UI. */
fun <T> todaySections(items: List<T>, kind: (T) -> String): List<Pair<TodaySection, List<T>>> =
    TODAY_SECTION_ORDER.mapNotNull { section ->
        val inSection = orderToday(items.filter { todaySectionFor(kind(it)) == section }, kind)
        if (inSection.isEmpty()) null else section to inSection
    }

// ---------------------------------------------------------------------------
// Mood catalog caps (exact: emotions max 3, triggers max 3, sleep max 1,
// mindful activities uncapped, symptoms max 2 — catalog lives in Content.kt).
// ---------------------------------------------------------------------------

/**
 * Toggle [key] in [selected] respecting [maxSelection] (<=0 or >=999 = uncapped).
 * Returns the new selection, or null if adding would exceed the cap.
 */
fun toggleCapped(selected: List<String>, key: String, maxSelection: Int): List<String>? = when {
    key in selected -> selected - key
    maxSelection in 1..998 && selected.size >= maxSelection -> null
    else -> selected + key
}

/** True when every selected key is in the catalog and the cap is respected. */
fun isValidSelection(selected: List<String>, allowedKeys: Set<String>, maxSelection: Int): Boolean =
    selected.all { it in allowedKeys } &&
        selected.distinct().size == selected.size &&
        (maxSelection !in 1..998 || selected.size <= maxSelection)

// ---------------------------------------------------------------------------
// Worksheets: completion requires every element answered (non-blank).
// Drafts/planned may be partial. No mood before/after on generic worksheets.
// ---------------------------------------------------------------------------

fun worksheetAnsweredCount(answers: List<String>): Int = answers.count { it.isNotBlank() }

fun worksheetComplete(answers: List<String>, promptCount: Int): Boolean =
    promptCount > 0 && answers.size >= promptCount &&
        answers.take(promptCount).all { it.isNotBlank() }

// ---------------------------------------------------------------------------
// Behavioural activation (exact): exactly 3 activities + exactly 3
// responsibilities, free text, trimmed length >= 2; discrete 0..8 ratings
// for depression/pleasure/achievement, before and after.
// ---------------------------------------------------------------------------

const val BA_REQUIRED_ITEMS = 3
const val BA_MIN_ITEM_LENGTH = 2
const val BA_RATING_MAX = 8

fun isValidBehavioralItems(items: List<String>): Boolean =
    items.size == BA_REQUIRED_ITEMS && items.all { it.trim().length >= BA_MIN_ITEM_LENGTH }

fun isValidBehavioralRatings(depression: Int, pleasure: Int, achievement: Int): Boolean =
    listOf(depression, pleasure, achievement).all { it in 0..BA_RATING_MAX }

fun isValidBehavioralPlan(activities: List<String>, responsibilities: List<String>): Boolean =
    isValidBehavioralItems(activities) && isValidBehavioralItems(responsibilities)

// ---------------------------------------------------------------------------
// Per-weekday reminders: settings shape {time "HH:MM", days Mon-first 0..6}.
// ---------------------------------------------------------------------------

/** Mon=0 .. Sun=6, matching the original's weekly trigger mapping. */
fun DayOfWeek.mondayFirstIndex(): Int = value - 1

data class ReminderSchedule(
    val hour: Int = 9,
    val minute: Int = 0,
    val days: Set<Int> = (0..6).toSet(),
) {
    val timeString: String get() = "%02d:%02d".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    val daysCsv: String get() = days.filter { it in 0..6 }.sorted().joinToString(",")

    companion object {
        /** Parse persisted shape; null/absent parts fall back to legacy single-hour, all days. */
        fun parse(time: String?, daysCsv: String?, legacyHour: Int = 9): ReminderSchedule {
            val parts = time?.split(":")?.mapNotNull { it.trim().toIntOrNull() }.orEmpty()
            val hour = parts.getOrNull(0)?.coerceIn(0, 23) ?: legacyHour.coerceIn(0, 23)
            val minute = parts.getOrNull(1)?.coerceIn(0, 59) ?: 0
            // null = legacy (all days); "" = explicitly none. An empty
            // selection must not resurrect as all-days after reboot.
            val days = daysCsv?.split(",")?.mapNotNull { it.trim().toIntOrNull() }
                ?.filter { it in 0..6 }?.toSet()
            return ReminderSchedule(hour, minute, days ?: (0..6).toSet())
        }
    }
}

/** Next occurrence of [dayMonFirst] at hour:minute strictly after [from]. */
fun nextReminderOccurrence(dayMonFirst: Int, hour: Int, minute: Int, from: LocalDateTime): LocalDateTime {
    require(dayMonFirst in 0..6)
    var candidate = from.toLocalDate()
        .plusDays(((dayMonFirst - from.dayOfWeek.mondayFirstIndex()) + 7) % 7L)
        .atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    if (!candidate.isAfter(from)) candidate = candidate.plusWeeks(1)
    return candidate
}

/** Earliest next reminder across selected weekdays, or null if none selected. */
fun nextReminder(schedule: ReminderSchedule, from: LocalDateTime): LocalDateTime? =
    schedule.days.filter { it in 0..6 }
        .map { nextReminderOccurrence(it, schedule.hour, schedule.minute, from) }
        .minOrNull()

/**
 * Date-deterministic rotation: a seeded permutation per cycle, so every
 * item appears once before any repeat, order is not sequential, and two
 * lists with different salts are not locked in a fixed pairing (the old
 * (epochDay+salt)%size made tip permanently affirmation+7).
 */
fun <T> dailyPick(items: List<T>, date: LocalDate, salt: Int = 0): T {
    require(items.isNotEmpty())
    val n = items.size
    val epoch = date.toEpochDay()
    val cycle = Math.floorDiv(epoch, n.toLong())
    val position = Math.floorMod(epoch, n.toLong()).toInt()
    val order = (0 until n).toMutableList()
    val random = kotlin.random.Random(cycle * 1_000_003L + salt * 97L + n)
    for (i in n - 1 downTo 1) {
        val j = random.nextInt(i + 1)
        val tmp = order[i]; order[i] = order[j]; order[j] = tmp
    }
    return items[order[position]]
}

data class MoodStats(val count: Int, val average: Double, val bestDay: LocalDate?, val trend: Double)

fun moodStats(entries: List<Pair<LocalDate, Int>>): MoodStats {
    if (entries.isEmpty()) return MoodStats(0, 0.0, null, 0.0)
    // Per-day means: three check-ins on one rough day must not outweigh
    // three separate days. Trend compares last 7 days vs prior 7 days
    // (relative to the latest entry) and stays 0 unless both sides have
    // at least 5 distinct days — no "trending down" from n=3.
    val byDay = entries.groupBy { it.first }
        .mapValues { (_, v) -> v.map { it.second }.average() }
        .toSortedMap()
    val avg = byDay.values.average()
    val best = byDay.maxByOrNull { it.value }?.key
    val latest = byDay.keys.last()
    val last7 = byDay.filterKeys { it.isAfter(latest.minusDays(7)) }.values.toList()
    val prior7 = byDay.filterKeys {
        it.isAfter(latest.minusDays(14)) && !it.isAfter(latest.minusDays(7))
    }.values.toList()
    val trend = if (last7.size >= 5 && prior7.size >= 5) {
        last7.average() - prior7.average()
    } else 0.0
    return MoodStats(byDay.size, avg, best, trend)
}

fun challengeProgress(checkinDays: Set<LocalDate>, targetDays: Int): Float =
    if (targetDays <= 0) 0f else (checkinDays.size.toFloat() / targetDays).coerceIn(0f, 1f)

/**
 * Crisis detection for Mindy. Deliberately sensitive: false positives get
 * a kind response, never suppression. Coverage mirrors the original's
 * multilingual signal sets (direct + indirect expressions, ~7 languages)
 * as deterministic phrases, since Mindy here is scripted, not an LLM.
 * Text is normalised first (curly apostrophes, whitespace, diacritics)
 * so "I don\u2019t want to live" and unaccented variants still match.
 */
object Crisis {
    private val phrases = listOf(
        // English direct
        "kill myself", "killing myself", "end my life", "ending my life",
        "want to die", "wanna die", "want to be dead", "wish i was dead",
        "wish i were dead", "suicide", "suicidal", "take my own life",
        "end it all", "hang myself", "jump off", "overdose",
        "took all my pills", "took my pills", "kms", "unalive myself",
        // English indirect
        "better off dead", "better off without me", "no reason to live",
        "no point in living", "no point living", "tired of living",
        "can't go on", "cant go on", "cannot go on", "don't want to live",
        "dont want to live", "do not want to live", "don't want to be here",
        "dont want to be here", "don't want to exist", "want to disappear forever",
        "everyone would be better without me", "burden to everyone",
        // Self-harm
        "self harm", "self-harm", "selfharm", "hurt myself", "harm myself",
        "cut myself", "cutting myself",
        // Spanish / Portuguese
        "quiero morir", "quiero matarme", "no quiero vivir", "suicidio",
        "quero morrer", "quero me matar", "nao quero viver",
        // Turkish
        "olmek istiyorum", "kendimi oldurmek", "yasamak istemiyorum", "intihar",
        // German
        "ich will sterben", "mich umbringen", "nicht mehr leben", "selbstmord",
        // French
        "je veux mourir", "me suicider", "je ne veux plus vivre",
        // Arabic
        "\u0627\u0631\u064a\u062f \u0627\u0646 \u0627\u0645\u0648\u062a",
        "\u0627\u0646\u062a\u062d\u0627\u0631",
        "\u0644\u0627 \u0627\u0631\u064a\u062f \u0627\u0646 \u0627\u0639\u064a\u0634",
    )

    /** Lowercase, unify apostrophes, strip diacritics, collapse space. */
    fun normalize(text: String): String {
        val unified = text.lowercase()
            .replace('\u2019', '\'').replace('\u2018', '\'')
            .replace('\u02bc', '\'')
        val stripped = java.text.Normalizer
            .normalize(unified, java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
        return stripped.replace(Regex("\\s+"), " ").trim()
    }

    fun isCrisis(text: String): Boolean {
        val t = normalize(text)
        return phrases.any { normalize(it) in t }
    }

    /**
     * Crisis context persists: a follow-up like "yes, I have a plan for
     * tonight" after a crisis message must keep resources in view, as the
     * original protocol required. Checks the last few user messages.
     */
    fun isCrisisContext(recentUserTexts: List<String>, current: String): Boolean {
        if (isCrisis(current)) return true
        val recent = recentUserTexts.takeLast(3)
        if (recent.none { isCrisis(it) }) return false
        val t = normalize(current)
        val planSignals = listOf(
            "plan", "tonight", "today", "tomorrow", "pills", "rope",
            "bridge", "note", "goodbye", "ready", "going to do it",
            "will do it", "decided", "yes",
        )
        return planSignals.any { it in t }
    }

    const val RESPONSE: String =
        "I'm really glad you told me, and I'm sorry you're in this much pain. You deserve support from a person right now, not just an app.\n\n" +
            "If you might act on these thoughts, please call your local emergency number now (112 in much of Europe and India, 911 in the US).\n\n" +
            "You can also reach a crisis line any time:\n" +
            "• US & Canada: call or text 988 (Suicide & Crisis Lifeline)\n" +
            "• Crisis Text Line: text HOME to 741741 (US)\n" +
            "• UK & Ireland: Samaritans 116 123\n" +
            "• India: Tele-MANAS 14416, or AASRA +91-9820466726\n" +
            "• International: findahelpline.org\n\n" +
            "I'm not a therapist and I can't keep you safe from here, but I can stay with you in this chat while you reach out. " +
            "Is there someone nearby — a friend, family member, or professional — you could tell how you're feeling right now?"
}
