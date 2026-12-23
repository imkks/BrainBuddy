package com.evertrail.mindbuddy

import com.evertrail.mindbuddy.data.AFFIRMATIONS
import com.evertrail.mindbuddy.data.QUIZ_QUESTIONS
import com.evertrail.mindbuddy.data.ScriptedMindyService
import com.evertrail.mindbuddy.data.WORKSHEETS
import com.evertrail.mindbuddy.domain.Crisis
import com.evertrail.mindbuddy.domain.Route
import com.evertrail.mindbuddy.domain.challengeProgress
import com.evertrail.mindbuddy.domain.currentStreak
import com.evertrail.mindbuddy.domain.dailyPick
import com.evertrail.mindbuddy.domain.generatePlan
import com.evertrail.mindbuddy.domain.levelFor
import com.evertrail.mindbuddy.domain.moodStats
import com.evertrail.mindbuddy.domain.planDayFor
import com.evertrail.mindbuddy.domain.pointsToNextLevel
import com.evertrail.mindbuddy.domain.scoreQuiz
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LogicTest {
    private val today = LocalDate.of(2026, 12, 23)

    @Test
    fun quizScoringBands() {
        assertEquals(0, scoreQuiz(Route.ANXIETY, listOf(0, 0, 0, 0)).scorePercent)
        assertEquals("Mild", scoreQuiz(Route.ANXIETY, listOf(0, 1, 0, 1)).level)
        assertEquals(100, scoreQuiz(Route.ANXIETY, listOf(3, 3, 3)).scorePercent)
        assertEquals("High", scoreQuiz(Route.DEPRESSION, listOf(3, 3, 2, 3)).level)
        assertTrue(scoreQuiz(Route.GROWTH, listOf(2, 2)).summary.contains("habits"))
    }

    @Test
    fun everyRouteHasQuestionsAndPlan() {
        Route.entries.forEach { route ->
            assertTrue(QUIZ_QUESTIONS[route]!!.size >= 8)
            val plan = generatePlan(route)
            assertEquals(7, plan.size)
            plan.forEach { day ->
                assertTrue(WORKSHEETS.any { it.id == day.worksheetTypeId })
            }
        }
    }

    @Test
    fun planRotatesWeekly() {
        val start = today
        assertEquals(0, planDayFor(Route.ANXIETY, start, today).dayOffset)
        assertEquals(6, planDayFor(Route.ANXIETY, start, today.plusDays(6)).dayOffset)
        assertEquals(0, planDayFor(Route.ANXIETY, start, today.plusDays(7)).dayOffset)
        assertEquals(0, planDayFor(Route.ANXIETY, start, today.minusDays(3)).dayOffset)
    }

    @Test
    fun streakCountsConsecutiveDays() {
        val days = setOf(today, today.minusDays(1), today.minusDays(2), today.minusDays(4))
        assertEquals(3, currentStreak(days, today))
        // Today not yet active: streak still alive from yesterday.
        assertEquals(2, currentStreak(setOf(today.minusDays(1), today.minusDays(2)), today))
        assertEquals(0, currentStreak(setOf(today.minusDays(2)), today))
        assertEquals(0, currentStreak(emptySet(), today))
    }

    @Test
    fun levelsAndPoints() {
        assertEquals("Beginner L1", levelFor(0).name)
        assertEquals("Beginner L2", levelFor(50).name)
        assertEquals("Mind Champion", levelFor(5000).name)
        assertEquals(50, pointsToNextLevel(0))
        assertEquals(null, pointsToNextLevel(2000))
    }

    @Test
    fun dailyPickIsDeterministic() {
        assertEquals(dailyPick(AFFIRMATIONS, today), dailyPick(AFFIRMATIONS, today))
        assertTrue(dailyPick(AFFIRMATIONS, today) in AFFIRMATIONS)
    }

    @Test
    fun moodAggregation() {
        val entries = listOf(
            today.minusDays(3) to 2,
            today.minusDays(2) to 3,
            today.minusDays(1) to 4,
            today to 5,
        )
        val stats = moodStats(entries)
        assertEquals(4, stats.count)
        assertEquals(3.5, stats.average, 0.001)
        assertEquals(today, stats.bestDay)
        assertTrue(stats.trend > 0)
        assertEquals(0, moodStats(emptyList()).count)
    }

    @Test
    fun challengeProgressClamps() {
        assertEquals(0f, challengeProgress(emptySet(), 7), 0.001f)
        assertEquals(0.5f, challengeProgress(setOf(today, today.minusDays(1), today.minusDays(2)), 6), 0.001f)
        assertEquals(1f, challengeProgress((0..9).map { today.minusDays(it.toLong()) }.toSet(), 7), 0.001f)
    }

    @Test
    fun crisisDetection() {
        assertTrue(Crisis.isCrisis("I want to die"))
        assertTrue(Crisis.isCrisis("sometimes I think about suicide"))
        assertTrue(Crisis.isCrisis("I feel like I might hurt myself"))
        assertFalse(Crisis.isCrisis("I had a stressful day at work"))
        assertFalse(Crisis.isCrisis("I'm feeling anxious about tomorrow"))
        assertTrue(Crisis.RESPONSE.contains("988"))
        assertTrue(Crisis.RESPONSE.contains("not a therapist"))
    }

    @Test
    fun mindyScriptedReplies() = runBlocking {
        val mindy = ScriptedMindyService()
        assertTrue(mindy.reply(emptyList(), "I want to kill myself").contains("988"))
        assertTrue(mindy.reply(emptyList(), "I feel anxious").contains("Thought Record"))
        assertTrue(mindy.reply(emptyList(), "I keep procrastinating").contains("small"))
        assertTrue(mindy.reply(emptyList(), "hello").contains("Mindy"))
    }

    @Test
    fun worksheetCatalogComplete() {
        // 14 schema types + sentence completion + ADHD planner.
        assertEquals(16, WORKSHEETS.size)
        val byId = WORKSHEETS.associateBy { it.id }
        assertEquals(11, byId["socratic_questions"]!!.prompts.size)
        assertEquals(6, byId["thought_record"]!!.prompts.size)
        assertEquals(5, byId["abc_model"]!!.prompts.size)
        assertEquals(6, byId["self_esteem"]!!.prompts.size)
        assertEquals(6, byId["manage_stress"]!!.prompts.size)
        WORKSHEETS.forEach { assertTrue(it.prompts.isNotEmpty()) }
    }
}
