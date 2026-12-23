package com.evertrail.mindbuddy

import com.evertrail.mindbuddy.data.QUIZ_QUESTIONS_V2
import com.evertrail.mindbuddy.data.QuizDimension
import com.evertrail.mindbuddy.data.QuizQuestionType
import com.evertrail.mindbuddy.data.quizQuestionsFor
import com.evertrail.mindbuddy.domain.OverallBand
import com.evertrail.mindbuddy.domain.QuizAnswer
import com.evertrail.mindbuddy.domain.Route
import com.evertrail.mindbuddy.domain.SelfTherapyBand
import com.evertrail.mindbuddy.domain.ThoughtBand
import com.evertrail.mindbuddy.domain.normalizedContribution
import com.evertrail.mindbuddy.domain.overallBand
import com.evertrail.mindbuddy.domain.quizReflectionSummary
import com.evertrail.mindbuddy.domain.rateAnswerKey
import com.evertrail.mindbuddy.domain.scoreQuizV2
import com.evertrail.mindbuddy.domain.selfTherapyBand
import com.evertrail.mindbuddy.domain.thoughtBand
import com.evertrail.mindbuddy.domain.toggleMultiSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizScoringTest {

    private fun answerAll(route: Route, pick: (Int) -> Set<Int>): Map<String, QuizAnswer> =
        quizQuestionsFor(route).associate { q ->
            q.id to QuizAnswer(q.id, pick(q.options.size))
        }

    @Test
    fun everyRouteHasCuratedMixedQuiz() {
        Route.entries.forEach { route ->
            val questions = quizQuestionsFor(route)
            assertTrue("$route count", questions.size in 12..15)
            val types = questions.map { it.type }.toSet()
            assertTrue("$route single", QuizQuestionType.SINGLE in types)
            assertTrue("$route multi", QuizQuestionType.MULTI in types)
            assertTrue("$route rate", QuizQuestionType.RATE in types)
            assertTrue("$route yes-no", QuizQuestionType.YES_NO in types)
            // Every dimension is fed, so all three scores can be shown.
            QuizDimension.entries.forEach { dimension ->
                assertTrue(
                    "$route $dimension",
                    questions.any { it.dimension == dimension },
                )
            }
            // Ids unique within a route; multi questions carry an exclusive
            // "none"-style option so "none disables others" always applies.
            assertEquals(questions.size, questions.map { it.id }.toSet().size)
            questions.filter { it.type == QuizQuestionType.MULTI }.forEach { q ->
                assertTrue("${q.id} exclusive", q.options.any { it.exclusive })
            }
        }
        assertEquals(Route.entries.size, QUIZ_QUESTIONS_V2.size)
    }

    @Test
    fun rateScaleIsReverseKeyedAsProven() {
        // Strongly disagree = key 5 … strongly agree = key 1.
        assertEquals(5, rateAnswerKey(0))
        assertEquals(3, rateAnswerKey(2))
        assertEquals(1, rateAnswerKey(4))
    }

    @Test
    fun agreeingWithBurdenStatementLowersThoughtManagement() {
        val worry = quizQuestionsFor(Route.ANXIETY).first { it.id == "qa6" }
        // "I find it hard to control my worry": agree (3) vs disagree (1).
        val agree = normalizedContribution(worry, QuizAnswer("qa6", setOf(3)))!!
        val disagree = normalizedContribution(worry, QuizAnswer("qa6", setOf(1)))!!
        assertEquals(0.25, agree, 0.001)
        assertEquals(0.75, disagree, 0.001)
        assertTrue(agree < disagree)
    }

    @Test
    fun agreeingWithStrengthStatementRaisesScore() {
        val confidence = quizQuestionsFor(Route.GROWTH).first { it.id == "qpg6" }
        assertEquals(
            1.0,
            normalizedContribution(confidence, QuizAnswer("qpg6", setOf(4)))!!,
            0.001,
        )
        assertEquals(
            0.0,
            normalizedContribution(confidence, QuizAnswer("qpg6", setOf(0)))!!,
            0.001,
        )
    }

    @Test
    fun multiBreadthSaturatesAndNoneScoresZero() {
        val symptoms = quizQuestionsFor(Route.ANXIETY).first { it.id == "qa3" }
        val noneIndex = symptoms.options.indexOfFirst { it.exclusive }
        assertEquals(
            0.0,
            normalizedContribution(symptoms, QuizAnswer("qa3", setOf(noneIndex)))!!,
            0.001,
        )
        assertEquals(
            0.25,
            normalizedContribution(symptoms, QuizAnswer("qa3", setOf(0)))!!,
            0.001,
        )
        // Cap is 4: four or more symptoms saturate at 1.
        assertEquals(
            1.0,
            normalizedContribution(symptoms, QuizAnswer("qa3", setOf(0, 1, 2, 3)))!!,
            0.001,
        )
        assertEquals(
            1.0,
            normalizedContribution(symptoms, QuizAnswer("qa3", setOf(0, 1, 2, 3, 4, 5)))!!,
            0.001,
        )
    }

    @Test
    fun multiAverageMixesHelpfulAndUnhelpfulCoping() {
        val coping = quizQuestionsFor(Route.ANXIETY).first { it.id == "qa10" }
        val exercise = coping.options.indexOfFirst { it.label == "Exercise" }
        val avoid = coping.options.indexOfFirst { it.label == "Avoid the situation" }
        assertEquals(
            1.0,
            normalizedContribution(coping, QuizAnswer("qa10", setOf(exercise)))!!,
            0.001,
        )
        // Noisy-or: adding an honest low-value option never lowers it.
        assertEquals(
            1.0,
            normalizedContribution(coping, QuizAnswer("qa10", setOf(exercise, avoid)))!!,
            0.001,
        )
    }

    @Test
    fun invertedChecklistFeedsSkillDimension() {
        val thoughts = quizQuestionsFor(Route.ANXIETY).first { it.id == "qa9" }
        val noneIndex = thoughts.options.indexOfFirst { it.exclusive }
        // No anxious thoughts selected -> thought management contribution 1.
        assertEquals(
            1.0,
            normalizedContribution(thoughts, QuizAnswer("qa9", setOf(noneIndex)))!!,
            0.001,
        )
        // Three or more (cap) -> contribution 0.
        assertEquals(
            0.0,
            normalizedContribution(thoughts, QuizAnswer("qa9", setOf(0, 1, 2)))!!,
            0.001,
        )
    }

    @Test
    fun noneDisablesOthersAndViceVersa() {
        val symptoms = quizQuestionsFor(Route.ANXIETY).first { it.id == "qa3" }
        val noneIndex = symptoms.options.indexOfFirst { it.exclusive }
        assertEquals(
            setOf(noneIndex),
            toggleMultiSelection(symptoms, setOf(0, 1), noneIndex),
        )
        assertEquals(
            setOf(0),
            toggleMultiSelection(symptoms, setOf(noneIndex), 0),
        )
        assertEquals(
            setOf(1),
            toggleMultiSelection(symptoms, setOf(0, 1), 0),
        )
    }

    @Test
    fun bandsFollowOriginalTagsAndThresholds() {
        assertEquals(OverallBand.LIGHTER, overallBand(0))
        assertEquals(OverallBand.LIGHTER, overallBand(39))
        assertEquals(OverallBand.MODERATE, overallBand(40))
        assertEquals(OverallBand.MODERATE, overallBand(69))
        assertEquals(OverallBand.HEAVIER, overallBand(70))
        assertEquals(OverallBand.HEAVIER, overallBand(100))

        assertEquals(ThoughtBand.WEAK, thoughtBand(39))
        assertEquals(ThoughtBand.MODERATE, thoughtBand(40))
        assertEquals(ThoughtBand.STRONG, thoughtBand(70))

        assertEquals(SelfTherapyBand.LOW, selfTherapyBand(39))
        assertEquals(SelfTherapyBand.MODERATE, selfTherapyBand(69))
        assertEquals(SelfTherapyBand.STRONG, selfTherapyBand(70))
    }

    @Test
    fun extremeAnswersScoreAtTheEnds() {
        // Heaviest possible: first option everywhere except rate/yes-no
        // handled by dimension direction is complex; instead answer each
        // question with its maximum-contribution selection.
        val questions = quizQuestionsFor(Route.ANXIETY)
        val maxAnswers = questions.associate { q ->
            val best = q.options.indices.maxByOrNull { index ->
                normalizedContribution(q, QuizAnswer(q.id, setOf(index))) ?: 0.0
            } ?: 0
            // For breadth checklists a single pick is not the max; select all
            // non-exclusive options there.
            val selected = if (q.type == QuizQuestionType.MULTI) {
                val all = q.options.indices
                    .filterNot { q.options[it].exclusive }.toSet()
                val allValue = normalizedContribution(q, QuizAnswer(q.id, all)) ?: 0.0
                val bestValue = normalizedContribution(q, QuizAnswer(q.id, setOf(best))) ?: 0.0
                if (allValue >= bestValue) all else setOf(best)
            } else {
                setOf(best)
            }
            q.id to QuizAnswer(q.id, selected)
        }
        val scores = scoreQuizV2(questions, maxAnswers)
        assertEquals(100, scores.overall)
        assertEquals(100, scores.thoughtManagement)
        assertEquals(100, scores.selfTherapy)
        assertEquals(questions.size, scores.answeredCount)
    }

    @Test
    fun skippedQuizYieldsNullScoresNotFabricatedOnes() {
        val questions = quizQuestionsFor(Route.DEPRESSION)
        val empty = scoreQuizV2(questions, emptyMap())
        assertNull(empty.overall)
        assertNull(empty.selfTherapy)
        assertNull(empty.thoughtManagement)
        assertEquals(0, empty.answeredCount)

        // Partial answers below half coverage score nothing: one answer
        // must not wear the authority of a full dimension.
        val first = questions.first()
        val partial = scoreQuizV2(
            questions,
            mapOf(first.id to QuizAnswer(first.id, setOf(0))),
        )
        assertNull(partial.overall)
        assertNull(partial.selfTherapy)
        assertEquals(1, partial.answeredCount)
    }

    @Test
    fun summaryIsReflectionNotDiagnosis() {
        val heavy = scoreQuizV2(
            quizQuestionsFor(Route.ANXIETY),
            answerAll(Route.ANXIETY) { setOf(0) },
        )
        val summary = quizReflectionSummary(Route.ANXIETY, heavy)
        assertTrue(summary.contains("plan focuses on"))
        assertTrue(!summary.contains("diagnos", ignoreCase = true) ||
            summary.contains("not a diagnosis", ignoreCase = true))
    }
}
