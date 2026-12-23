package com.evertrail.mindbuddy

import com.evertrail.mindbuddy.data.CrisisData
import com.evertrail.mindbuddy.data.quizQuestionsFor
import com.evertrail.mindbuddy.domain.Crisis
import com.evertrail.mindbuddy.domain.QuizAnswer
import com.evertrail.mindbuddy.domain.ReminderSchedule
import com.evertrail.mindbuddy.domain.Route
import com.evertrail.mindbuddy.domain.dailyPick
import com.evertrail.mindbuddy.domain.moodStats
import com.evertrail.mindbuddy.domain.planDayFor
import com.evertrail.mindbuddy.domain.retentionStatus
import com.evertrail.mindbuddy.domain.scoreQuizV2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

/** Regression tests for the 2026-12-23 algorithm audit fixes. */
class AlgorithmAuditTest {
    private val today = LocalDate.of(2026, 12, 23)

    @Test
    fun quizDimensionNeedsHalfCoverage() {
        val questions = quizQuestionsFor(Route.ANXIETY)
        val first = questions.first()
        val scores = scoreQuizV2(
            questions,
            mapOf(first.id to QuizAnswer(first.id, setOf(0))),
        )
        // One answer must not produce an authoritative-looking gauge.
        assertNull(scores.overall)
        assertNull(scores.selfTherapy)
        assertNull(scores.thoughtManagement)
    }

    @Test
    fun planWeekTwoRotatesAndCountsHonestly() {
        val day8 = planDayFor(Route.ANXIETY, today, today.plusDays(7))
        assertEquals(7, day8.dayOffset)
        assertTrue(day8.title.startsWith("Day 8"))
        val day1 = planDayFor(Route.ANXIETY, today, today)
        assertTrue(day8.worksheetTypeId != day1.worksheetTypeId)
    }

    @Test
    fun restDayNeverCreatesStreak() {
        assertEquals(0, retentionStatus(emptySet(), setOf(today), today).streak)
        // Rest after a long gap does not resurrect a streak.
        val gap = retentionStatus(
            setOf(today.minusDays(10)), setOf(today), today,
        )
        assertEquals(0, gap.streak)
        // Rest preserving a live streak still works.
        val kept = retentionStatus(
            setOf(today.minusDays(1)), setOf(today), today,
        )
        assertEquals(2, kept.streak)
    }

    @Test
    fun freezeCreditsBankAtCap() {
        // 28 consecutive active days earn 4 freezes; 2 held + 2 pending,
        // so two missed days are both covered and held refills.
        val active = (0..27).map { today.minusDays(30L - it) }.toSet()
        val status = retentionStatus(active, emptySet(), today)
        assertEquals(4, status.freezesEarned)
        assertEquals(2, status.frozenDays.size)
        assertEquals(30, status.streak)
    }

    @Test
    fun dailyPickPermutesWithoutRepeatOrFixedPairing() {
        val items = (1..30).map { "item$it" }
        val cycleStart = LocalDate.ofEpochDay(
            Math.floorDiv(today.toEpochDay(), 30L) * 30L,
        )
        val cycle = (0..29).map { dailyPick(items, cycleStart.plusDays(it.toLong())) }
        assertEquals(30, cycle.distinct().size)
        // Different salt is not a constant offset of the first list.
        val other = (0..29).map { dailyPick(items, cycleStart.plusDays(it.toLong()), salt = 7) }
        val offsets = cycle.zip(other).map {
            (items.indexOf(it.second) - items.indexOf(it.first) + 30) % 30
        }
        assertTrue(offsets.distinct().size > 1)
    }

    @Test
    fun moodStatsPerDayAndTrendGated() {
        // Three check-ins on one day count once.
        val entries = listOf(today to 5, today to 5, today to 5, today.minusDays(1) to 1)
        val stats = moodStats(entries)
        assertEquals(2, stats.count)
        assertEquals(3.0, stats.average, 0.001)
        assertEquals(0.0, stats.trend, 0.001)
    }

    @Test
    fun crisisNormalisationAndBreadth() {
        assertTrue(Crisis.isCrisis("I don\u2019t want to live"))
        assertTrue(Crisis.isCrisis("I  want   to be dead"))
        assertTrue(Crisis.isCrisis("everyone would be better off without me"))
        assertTrue(Crisis.isCrisis("I can't go on like this"))
        assertTrue(Crisis.isCrisis("quiero morir"))
        assertTrue(Crisis.isCrisis("ölmek istiyorum"))
        assertTrue(Crisis.isCrisis("ich will sterben"))
        assertFalse(Crisis.isCrisis("I had a good day and feel hopeful"))
    }

    @Test
    fun crisisContextPersists() {
        assertTrue(
            Crisis.isCrisisContext(
                listOf("I want to die"), "yes, I have a plan for tonight",
            ),
        )
        assertFalse(
            Crisis.isCrisisContext(
                listOf("I feel anxious"), "yes, tea sounds nice",
            ),
        )
    }

    @Test
    fun crisisLocaleUnknownCountryFallsToInternational() {
        assertEquals(
            "INTL",
            CrisisData.forLocale(Locale.Builder().setLanguage("es").setRegion("AR").build()).code,
        )
        assertEquals(
            "GB",
            CrisisData.forLocale(Locale.Builder().setLanguage("en").setRegion("UK").build()).code,
        )
        assertEquals(
            "TR",
            CrisisData.forLocale(Locale.Builder().setLanguage("tr").build()).code,
        )
    }

    @Test
    fun reminderEmptyDaysDistinctFromLegacy() {
        assertTrue(ReminderSchedule.parse("09:00", "").days.isEmpty())
        assertEquals(7, ReminderSchedule.parse("09:00", null).days.size)
    }
}
