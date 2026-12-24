package com.evertrail.mindbuddy

import com.evertrail.mindbuddy.data.AFFIRMATIONS
import com.evertrail.mindbuddy.data.CrisisData
import com.evertrail.mindbuddy.data.QUIZ_QUESTIONS
import com.evertrail.mindbuddy.data.ScriptedMindyService
import com.evertrail.mindbuddy.data.MOOD_SECTIONS
import com.evertrail.mindbuddy.data.MoodSelection
import com.evertrail.mindbuddy.data.WORKSHEETS
import com.evertrail.mindbuddy.data.moodSection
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
import com.evertrail.mindbuddy.domain.LEVELS
import com.evertrail.mindbuddy.domain.Points
import com.evertrail.mindbuddy.domain.ReminderSchedule
import com.evertrail.mindbuddy.domain.TodaySection
import com.evertrail.mindbuddy.domain.isValidBehavioralPlan
import com.evertrail.mindbuddy.domain.isValidBehavioralRatings
import com.evertrail.mindbuddy.domain.isValidSelection
import com.evertrail.mindbuddy.domain.nextReminder
import com.evertrail.mindbuddy.domain.nextReminderOccurrence
import com.evertrail.mindbuddy.domain.orderToday
import com.evertrail.mindbuddy.domain.pointsForTaskKind
import com.evertrail.mindbuddy.domain.streakAwardDue
import com.evertrail.mindbuddy.domain.todaySections
import com.evertrail.mindbuddy.domain.toggleCapped
import com.evertrail.mindbuddy.domain.worksheetAnsweredCount
import com.evertrail.mindbuddy.domain.worksheetComplete
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class LogicTest {
    private val today = LocalDate.of(2026, 12, 23)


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
        assertEquals(7, planDayFor(Route.ANXIETY, start, today.plusDays(7)).dayOffset)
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
        assertEquals("Mind Champion L10", levelFor(5000).name)
        assertEquals(50, pointsToNextLevel(0))
        assertEquals(300, pointsToNextLevel(2000))
        assertEquals(null, pointsToNextLevel(3000))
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
        assertEquals(0.0, stats.trend, 0.001) // gated: <5 days per side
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
        // Pin the crisis country: the reply's helpline is locale-picked, so the
        // default (JVM locale) made this pass locally (en-US) and fail on CI.
        val mindy = ScriptedMindyService(crisisCountry = { CrisisData.forCountry("US") })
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
    @Test
    fun exactPointsAndLevelThresholds() {
        // Exact client constants from the original.
        assertEquals(2, Points.COURSE_LESSON)
        assertEquals(1, Points.KNOWLEDGE_TEST)
        assertEquals(1, Points.MOOD)
        assertEquals(1, Points.MINDY_CHAT)
        assertEquals(7, Points.STREAK_7)
        assertEquals(4, Points.WORKSHEET)
        assertEquals(0, Points.AFFIRMATION)
        assertEquals(
            listOf(0, 50, 150, 300, 500, 800, 1200, 1700, 2300, 3000),
            LEVELS.map { it.threshold },
        )
        assertEquals(
            listOf(
                "Beginner L1", "Beginner L2", "Beginner L3",
                "Explorer L4", "Explorer L5", "Explorer L6",
                "Mind Master L7", "Mind Master L8", "Mind Master L9",
                "Mind Champion L10",
            ),
            LEVELS.map { it.name },
        )
        // Boundary behaviour either side of a threshold.
        assertEquals("Beginner L2", levelFor(149).name)
        assertEquals("Beginner L3", levelFor(150).name)
        assertEquals("Mind Master L9", levelFor(2999).name)
        assertEquals("Mind Champion L10", levelFor(3000).name)
        // Canonical per-kind awards (stale task rows can't pay old amounts).
        assertEquals(1, pointsForTaskKind("mood"))
        assertEquals(4, pointsForTaskKind("worksheet"))
        assertEquals(2, pointsForTaskKind("course"))
        assertEquals(1, pointsForTaskKind("knowledge_test"))
        assertEquals(0, pointsForTaskKind("affirmation"))
        assertEquals(0, pointsForTaskKind("tip"))
    }

    @Test
    fun weeklyStreakAwardLogic() {
        assertFalse(streakAwardDue(0, alreadyAwardedToday = false))
        assertFalse(streakAwardDue(6, alreadyAwardedToday = false))
        assertTrue(streakAwardDue(7, alreadyAwardedToday = false))
        assertFalse(streakAwardDue(7, alreadyAwardedToday = true))
        assertFalse(streakAwardDue(8, alreadyAwardedToday = false))
        assertTrue(streakAwardDue(14, alreadyAwardedToday = false))
        // A real 7-day run ending today.
        val week = (0..6).map { today.minusDays(it.toLong()) }.toSet()
        assertEquals(7, currentStreak(week, today))
        assertTrue(streakAwardDue(currentStreak(week, today), alreadyAwardedToday = false))
    }

    @Test
    fun moodCatalogExactAndCaps() {
        assertEquals(
            listOf("emotions", "trigger", "sleep", "mindful_activity", "symptomps"),
            MOOD_SECTIONS.map { it.fieldKey },
        )
        assertEquals(listOf(22, 12, 4, 4, 17), MOOD_SECTIONS.map { it.options.size })
        assertEquals(listOf(3, 3, 1, 999, 2), MOOD_SECTIONS.map { it.maxSelection })
        // Keys unique per section.
        MOOD_SECTIONS.forEach { section ->
            assertEquals(section.options.size, section.keys.size)
        }
        // Toggle respects caps, deselect always allowed, uncapped never blocks.
        assertEquals(listOf("a"), toggleCapped(emptyList(), "a", 3))
        assertEquals(null, toggleCapped(listOf("a", "b", "c"), "d", 3))
        assertEquals(listOf("a", "c"), toggleCapped(listOf("a", "b", "c"), "b", 3))
        assertEquals(listOf("only"), toggleCapped(emptyList(), "only", 1))
        assertEquals(null, toggleCapped(listOf("only"), "other", 1))
        assertEquals(5, toggleCapped(listOf("a", "b", "c", "d"), "e", 999)!!.size)
        // Validation: unknown keys, duplicates and over-cap all rejected.
        val emotions = moodSection("emotions")
        assertTrue(isValidSelection(listOf("happy", "sad"), emotions.keys, 3))
        assertFalse(isValidSelection(listOf("happy", "sad", "angry", "tired"), emotions.keys, 3))
        assertFalse(isValidSelection(listOf("not_a_key"), emotions.keys, 3))
        assertFalse(isValidSelection(listOf("happy", "happy"), emotions.keys, 3))
        // Sanitizing drops unknowns and truncates to cap.
        val clean = MoodSelection(
            emotions = listOf("happy", "bogus", "sad", "angry", "tired"),
            sleep = listOf("poor", "good"),
        ).sanitized()
        assertEquals(listOf("happy", "sad", "angry"), clean.emotions)
        assertEquals(listOf("poor"), clean.sleep)
        assertTrue(clean.isValid())
    }

    @Test
    fun worksheetSchemasExactAndCompletionRule() {
        val byId = WORKSHEETS.associateBy { it.id }
        val expectedCounts = mapOf(
            "thought_record" to 6, "abc_model" to 5,
            "challenging_anxious_thoughts" to 3, "examining_evidence" to 4,
            "identify_triggers" to 3, "socratic_questions" to 11,
            "keeping_thought_as_thought" to 5, "distractions_cope" to 4,
            "behavioral_action" to 5, "challenge_avoidance" to 4,
            "manage_stress" to 6, "positive_reframing" to 4,
            "prepare_negative_emotions" to 3, "self_esteem" to 6,
            "sentence_completion" to 6, "adhd_planner" to 5,
        )
        expectedCounts.forEach { (id, count) ->
            assertEquals(id, count, byId[id]!!.prompts.size)
        }
        // Socratic element ids skip q6, exactly as embedded.
        val socratic = byId["socratic_questions"]!!
        assertEquals(
            listOf("q1", "q2", "q3", "q4", "q5", "q7", "q8", "q9", "q10", "q11", "q12"),
            socratic.prompts.indices.map { socratic.elementId(it) },
        )
        // All-fields-required to complete; drafts may be partial.
        assertTrue(worksheetComplete(listOf("a", "b", "c"), 3))
        assertFalse(worksheetComplete(listOf("a", "", "c"), 3))
        assertFalse(worksheetComplete(listOf("a", "  ", "c"), 3))
        assertFalse(worksheetComplete(listOf("a", "b"), 3))
        assertFalse(worksheetComplete(emptyList(), 0))
        assertEquals(2, worksheetAnsweredCount(listOf("a", "", "c", " ")))
    }

    @Test
    fun behavioralActivationValidation() {
        val activities = listOf("Walk", "Music", "Call a friend")
        val responsibilities = listOf("Email landlord", "Dishes", "Book dentist")
        assertTrue(isValidBehavioralPlan(activities, responsibilities))
        // Exactly 3 + 3.
        assertFalse(isValidBehavioralPlan(activities.drop(1), responsibilities))
        assertFalse(isValidBehavioralPlan(activities + "Extra", responsibilities))
        assertFalse(isValidBehavioralPlan(activities, responsibilities.drop(1)))
        // Trimmed length >= 2.
        assertFalse(isValidBehavioralPlan(listOf("Walk", "Music", " x "), responsibilities))
        assertFalse(isValidBehavioralPlan(listOf("Walk", "Music", "  "), responsibilities))
        assertTrue(isValidBehavioralPlan(listOf("Walk", "Music", " go "), responsibilities))
        // Discrete 0..8 ratings.
        assertTrue(isValidBehavioralRatings(0, 8, 4))
        assertFalse(isValidBehavioralRatings(-1, 4, 4))
        assertFalse(isValidBehavioralRatings(4, 9, 4))
    }

    @Test
    fun todayOrderIsProvenOrder() {
        val kinds = listOf("affirmation", "tip", "course", "knowledge_test", "mood", "worksheet")
        assertEquals(
            listOf("mood", "knowledge_test", "course", "tip", "affirmation", "worksheet"),
            orderToday(kinds) { it },
        )
        assertEquals(
            listOf(
                TodaySection.MOOD, TodaySection.KNOWLEDGE_TESTS, TodaySection.COURSES,
                TodaySection.TIPS, TodaySection.AFFIRMATIONS, TodaySection.EXTRAS,
            ),
            todaySections(kinds) { it }.map { it.first },
        )
        // Empty sections omitted.
        assertEquals(
            listOf(TodaySection.MOOD, TodaySection.AFFIRMATIONS),
            todaySections(listOf("affirmation", "mood")) { it }.map { it.first },
        )
    }

    @Test
    fun perWeekdayReminderSchedule() {
        // 2026-12-23 is a Wednesday (Mon-first index 2).
        val wedMorning = LocalDateTime.of(2026, 12, 23, 8, 0)
        assertEquals(
            LocalDateTime.of(2026, 12, 23, 9, 30),
            nextReminderOccurrence(2, 9, 30, wedMorning),
        )
        // Same weekday, time already passed -> next week.
        assertEquals(
            LocalDateTime.of(2026, 12, 30, 9, 30),
            nextReminderOccurrence(2, 9, 30, LocalDateTime.of(2026, 12, 23, 10, 0)),
        )
        // Monday (0) from Wednesday -> next Monday.
        assertEquals(
            LocalDateTime.of(2026, 12, 28, 9, 0),
            nextReminderOccurrence(0, 9, 0, wedMorning),
        )
        // Earliest across selected days; none selected -> null.
        val weekdays = ReminderSchedule(9, 0, setOf(0, 1, 2, 3, 4))
        assertEquals(LocalDateTime.of(2026, 12, 24, 9, 0), nextReminder(weekdays, LocalDateTime.of(2026, 12, 23, 10, 0)))
        assertEquals(null, nextReminder(ReminderSchedule(9, 0, emptySet()), wedMorning))
        // Persisted shape round-trips; legacy hour migrates to all days.
        val parsed = ReminderSchedule.parse("07:45", "0,2,4", legacyHour = 9)
        assertEquals(7, parsed.hour)
        assertEquals(45, parsed.minute)
        assertEquals(setOf(0, 2, 4), parsed.days)
        assertEquals("07:45", parsed.timeString)
        assertEquals("0,2,4", parsed.daysCsv)
        val legacy = ReminderSchedule.parse(null, null, legacyHour = 18)
        assertEquals(18, legacy.hour)
        assertEquals((0..6).toSet(), legacy.days)
    }
}
