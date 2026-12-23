package com.evertrail.mindbuddy.domain

import java.time.LocalDate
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

data class QuizResult(val scorePercent: Int, val level: String, val summary: String)

/** answers are Likert values 0..3. Score is self-reflection, not a clinical assessment. */
fun scoreQuiz(route: Route, answers: List<Int>): QuizResult {
    if (answers.isEmpty()) return QuizResult(0, "Not started", "Answer the questions to see your reflection score.")
    val max = answers.size * 3
    val pct = (answers.sum().coerceIn(0, max) * 100.0 / max).roundToInt()
    val (level, summary) = when {
        pct < 34 -> "Mild" to "This area seems to affect you lightly right now. Small daily practices can keep it that way and build resilience."
        pct < 67 -> "Moderate" to "This area shows up often enough to deserve a plan. Short, consistent CBT practices tend to help more than occasional big efforts."
        else -> "High" to "This area is weighing on you a lot at the moment. Be kind to yourself, take the plan one small step at a time, and consider talking to a professional as well."
    }
    val focus = when (route) {
        Route.ANXIETY -> "calming anxious thoughts and reducing avoidance"
        Route.DEPRESSION -> "lifting mood through small, rewarding actions"
        Route.OVERTHINKING -> "noticing rumination early and returning to the present"
        Route.PROCRASTINATION -> "starting small and making tasks feel doable"
        Route.ADHD -> "external structure, short focus sprints and planning"
        Route.GROWTH -> "building habits, confidence and self-compassion"
    }
    return QuizResult(pct, level, "$summary Your plan focuses on $focus.")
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
    return generatePlan(route)[offset % 7]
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

val LEVELS = listOf(
    Level("Beginner L1", 0, "badge_beginner_l1"),
    Level("Beginner L2", 50, "badge_beginner_l2"),
    Level("Beginner L3", 120, "badge_beginner_l3"),
    Level("Explorer L1", 220, "badge_explorer_l1"),
    Level("Explorer L2", 350, "badge_explorer_l2"),
    Level("Explorer L3", 520, "badge_explorer_l3"),
    Level("Mind Master L1", 750, "badge_mind_master_l1"),
    Level("Mind Master L2", 1050, "badge_mind_master_l2"),
    Level("Mind Master L3", 1450, "badge_mind_master_l3"),
    Level("Mind Champion", 2000, "badge_mind_champion"),
)

fun levelFor(points: Int): Level = LEVELS.lastOrNull { points >= it.threshold } ?: LEVELS.first()

fun pointsToNextLevel(points: Int): Int? =
    LEVELS.firstOrNull { it.threshold > points }?.let { it.threshold - points }

/** MindPoint awards (authored; original amounts were server-set except 7-day streak = 10). */
object Points {
    const val MOOD = 5
    const val WORKSHEET = 15
    const val MINDY_CHAT = 5
    const val COURSE_LESSON = 10
    const val KNOWLEDGE_TEST = 20
    const val CHALLENGE_DAY = 5
    const val CHALLENGE_COMPLETE = 30
    const val BEHAVIORAL = 15
    const val AFFIRMATION = 2
    const val STREAK_7 = 10
}

/** Date-deterministic rotation so everyone sees the same affirmation on a given day. */
fun <T> dailyPick(items: List<T>, date: LocalDate, salt: Int = 0): T {
    require(items.isNotEmpty())
    val idx = ((date.toEpochDay() + salt) % items.size).toInt().let { if (it < 0) it + items.size else it }
    return items[idx]
}

data class MoodStats(val count: Int, val average: Double, val bestDay: LocalDate?, val trend: Double)

fun moodStats(entries: List<Pair<LocalDate, Int>>): MoodStats {
    if (entries.isEmpty()) return MoodStats(0, 0.0, null, 0.0)
    val sorted = entries.sortedBy { it.first }
    val avg = sorted.map { it.second }.average()
    val best = sorted.maxByOrNull { it.second }?.first
    val half = sorted.size / 2
    val trend = if (half == 0) 0.0 else {
        val first = sorted.take(half).map { it.second }.average()
        val second = sorted.drop(half).map { it.second }.average()
        second - first
    }
    return MoodStats(sorted.size, avg, best, trend)
}

fun challengeProgress(checkinDays: Set<LocalDate>, targetDays: Int): Float =
    if (targetDays <= 0) 0f else (checkinDays.size.toFloat() / targetDays).coerceIn(0f, 1f)

/** Crisis detection for Mindy. Deliberately sensitive: false positives get a kind response. */
object Crisis {
    private val phrases = listOf(
        "kill myself", "end my life", "want to die", "wanna die", "suicide", "suicidal",
        "self harm", "self-harm", "hurt myself", "harm myself", "cut myself", "cutting myself",
        "no reason to live", "better off dead", "end it all", "take my own life",
        "don't want to live", "dont want to live", "do not want to live", "wish i was dead",
        "wish i were dead", "overdose", "jump off", "hang myself",
    )

    fun isCrisis(text: String): Boolean {
        val t = text.lowercase()
        return phrases.any { it in t }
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
