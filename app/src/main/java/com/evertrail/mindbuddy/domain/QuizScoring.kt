package com.evertrail.mindbuddy.domain

import com.evertrail.mindbuddy.data.MultiScoring
import com.evertrail.mindbuddy.data.QuizDimension
import com.evertrail.mindbuddy.data.QuizQuestion
import com.evertrail.mindbuddy.data.QuizQuestionType
import kotlin.math.roundToInt

/**
 * Onboarding self-check scoring (UI3 Lane B). Pure logic, unit-tested in
 * QuizScoringTest.
 *
 * The original app scored server-side (`overall_score`,
 * `self_therapy_score`, `thought_management_score` with weak/moderate/strong
 * and low/moderate/strong tags; formula unknown). Ours is computed on-device
 * and deliberately simple enough to explain on the result screen:
 *
 * 1. Every question feeds exactly one dimension and yields a normalised
 *    contribution in 0..1 toward that dimension's high end:
 *    - SINGLE / YES_NO: the chosen option's authored value.
 *    - RATE (5-point, reverse-keyed as proven: strongly disagree = key 5 …
 *      strongly agree = key 1): position p in 0..4 (strongly disagree …
 *      strongly agree) gives p/4 when agreeing means "more of the high end"
 *      ([QuizQuestion.agreeIsHigh]), else (4-p)/4. So agreeing with
 *      "I find it hard to control my worry" lowers thought management.
 *    - MULTI breadth: min(1, selectedNonExclusive / breadthCap) — how widely
 *      it shows up, saturating so long checklists can't dominate.
 *    - MULTI average: mean of the selected options' values, for sets mixing
 *      helpful and unhelpful choices (coping methods, strategies tried).
 *    - [QuizQuestion.invert] flips the contribution (a burden checklist
 *      feeding a skill dimension).
 * 2. A dimension score is round(100 × mean of its answered questions).
 *    Unanswered questions (skipped quiz) are excluded; a dimension with no
 *    answers is null rather than a fabricated number.
 * 3. Bands: <40 low/weak, 40–69 moderate, ≥70 strong (overall reads
 *    lighter / moderate / heavier, since high overall = weighing more).
 *
 * This is a reflection aid for shaping a starter plan — not a diagnosis,
 * not a clinical measure, and the UI must say so wherever scores appear.
 */

/** One answered question: selected option indices (RATE: 0..4, SD…SA). */
data class QuizAnswer(val questionId: String, val selected: Set<Int>)

data class QuizScores(
    /** How heavily this area is weighing right now, 0..100 (high = heavier). */
    val overall: Int?,
    /** Readiness/resources for self-guided practice, 0..100 (high = stronger). */
    val selfTherapy: Int?,
    /** How much thoughts are managed vs running the show, 0..100 (high = stronger). */
    val thoughtManagement: Int?,
    val answeredCount: Int,
    val totalCount: Int,
) {
    val hasAnyScore: Boolean
        get() = overall != null || selfTherapy != null || thoughtManagement != null
}

enum class OverallBand(val label: String) {
    LIGHTER("Lighter right now"),
    MODERATE("Moderate"),
    HEAVIER("Heavier right now"),
}

/** Thought-management band, using the original's weak/moderate/strong tags. */
enum class ThoughtBand(val label: String) {
    WEAK("Weak"),
    MODERATE("Moderate"),
    STRONG("Strong"),
}

/** Self-therapy band, using the original's low/moderate/strong tags. */
enum class SelfTherapyBand(val label: String) {
    LOW("Low"),
    MODERATE("Moderate"),
    STRONG("Strong"),
}

fun overallBand(score: Int): OverallBand = when {
    score < 40 -> OverallBand.LIGHTER
    score < 70 -> OverallBand.MODERATE
    else -> OverallBand.HEAVIER
}

fun thoughtBand(score: Int): ThoughtBand = when {
    score < 40 -> ThoughtBand.WEAK
    score < 70 -> ThoughtBand.MODERATE
    else -> ThoughtBand.STRONG
}

fun selfTherapyBand(score: Int): SelfTherapyBand = when {
    score < 40 -> SelfTherapyBand.LOW
    score < 70 -> SelfTherapyBand.MODERATE
    else -> SelfTherapyBand.STRONG
}

/** Original reverse key for a rate position: strongly disagree (0) = 5 … strongly agree (4) = 1. */
fun rateAnswerKey(position: Int): Int = 5 - position.coerceIn(0, 4)

/**
 * Checkbox toggle with exclusive-option semantics ("None of these" clears
 * the rest; choosing anything else clears the exclusive option).
 */
fun toggleMultiSelection(
    question: QuizQuestion,
    current: Set<Int>,
    index: Int,
): Set<Int> {
    if (index !in question.options.indices) return current
    if (index in current) return current - index
    return if (question.options[index].exclusive) {
        setOf(index)
    } else {
        current.filterNot { question.options[it].exclusive }.toSet() + index
    }
}

/** Normalised 0..1 contribution of one answer, or null if unanswered/invalid. */
fun normalizedContribution(question: QuizQuestion, answer: QuizAnswer?): Double? {
    if (answer == null || answer.selected.isEmpty()) return null
    val valid = answer.selected.filter { it in question.options.indices }
    if (valid.isEmpty()) return null
    val raw = when (question.type) {
        QuizQuestionType.SINGLE, QuizQuestionType.YES_NO ->
            question.options[valid.min()].value
        QuizQuestionType.RATE -> {
            val position = valid.min().coerceIn(0, 4)
            if (question.agreeIsHigh) position / 4.0 else (4 - position) / 4.0
        }
        QuizQuestionType.MULTI -> when (question.multiScoring) {
            MultiScoring.BREADTH -> {
                val count = valid.count { !question.options[it].exclusive }
                (count.toDouble() / question.breadthCap.coerceAtLeast(1)).coerceIn(0.0, 1.0)
            }
            MultiScoring.AVERAGE -> {
                // Noisy-or, not mean: adding an honest low-value option must
                // never lower the score (mean punished honesty: Exercise
                // alone 1.0, Exercise+Avoid 0.5). Exclusive "none" excluded.
                val chosen = valid.filter { !question.options[it].exclusive }
                if (chosen.isEmpty()) 0.0
                else 1.0 - chosen.fold(1.0) { acc, i ->
                    acc * (1.0 - question.options[i].value.coerceIn(0.0, 1.0))
                }
            }
        }
    }
    val clamped = raw.coerceIn(0.0, 1.0)
    return if (question.invert) 1.0 - clamped else clamped
}

fun scoreQuizV2(
    questions: List<QuizQuestion>,
    answers: Map<String, QuizAnswer>,
): QuizScores {
    fun dimensionScore(dimension: QuizDimension): Int? {
        val inDimension = questions.filter { it.dimension == dimension }
        val contributions = inDimension
            .mapNotNull { normalizedContribution(it, answers[it.id]) }
        // Minimum coverage: a score from 1 of 6 answers must not wear the
        // same authority as a full dimension. Below half answered -> null
        // (UI shows no gauge rather than a fabricated one).
        if (contributions.isEmpty() ||
            contributions.size * 2 < inDimension.size
        ) return null
        return (contributions.average() * 100.0).roundToInt().coerceIn(0, 100)
    }
    return QuizScores(
        overall = dimensionScore(QuizDimension.OVERALL),
        selfTherapy = dimensionScore(QuizDimension.SELF_THERAPY),
        thoughtManagement = dimensionScore(QuizDimension.THOUGHT_MANAGEMENT),
        answeredCount = questions.count { normalizedContribution(it, answers[it.id]) != null },
        totalCount = questions.size,
    )
}

/**
 * Plain-language reflection under the gauges. Framed as self-check, never
 * diagnosis; heavier overall scores gently point at professional support.
 */
fun quizReflectionSummary(route: Route, scores: QuizScores): String {
    val focus = when (route) {
        Route.ANXIETY -> "calming anxious thoughts and reducing avoidance"
        Route.DEPRESSION -> "lifting mood through small, rewarding actions"
        Route.OVERTHINKING -> "noticing rumination early and returning to the present"
        Route.PROCRASTINATION -> "starting small and making tasks feel doable"
        Route.ADHD -> "external structure, short focus sprints and planning"
        Route.GROWTH -> "building habits, confidence and self-compassion"
    }
    val overall = scores.overall
    val lead = when {
        overall == null ->
            "A gentle starter plan, shaped by the focus you picked."
        overall < 40 ->
            "This area seems to be weighing on you lightly right now. " +
                "Small daily practices can keep it that way and build resilience."
        overall < 70 ->
            "This area shows up often enough to deserve a plan. Short, " +
                "consistent practices tend to help more than occasional big efforts."
        else ->
            "This area is weighing on you a lot at the moment. Be kind to " +
                "yourself, take the plan one small step at a time, and consider " +
                "talking to a professional as well — this app can sit alongside " +
                "that support, not replace it."
    }
    val skill = when (scores.thoughtManagement?.let { thoughtBand(it) }) {
        ThoughtBand.WEAK ->
            " Thoughts seem to be running the show a fair amount, so the plan " +
                "starts with noticing them before trying to change them."
        ThoughtBand.MODERATE ->
            " You already catch some thoughts as they happen; the plan builds on that."
        ThoughtBand.STRONG ->
            " You already manage your thoughts well; the plan helps you keep that edge."
        null -> ""
    }
    return "$lead$skill Your plan focuses on $focus."
}
