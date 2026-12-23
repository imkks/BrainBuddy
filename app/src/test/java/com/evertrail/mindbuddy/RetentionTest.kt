package com.evertrail.mindbuddy

import com.evertrail.mindbuddy.domain.ComebackState
import com.evertrail.mindbuddy.domain.FREEZE_MAX_HELD
import com.evertrail.mindbuddy.domain.LEVELS
import com.evertrail.mindbuddy.domain.MoodPoint
import com.evertrail.mindbuddy.domain.canPlanRestDay
import com.evertrail.mindbuddy.domain.energyMood
import com.evertrail.mindbuddy.domain.levelProgress
import com.evertrail.mindbuddy.domain.levelToCelebrate
import com.evertrail.mindbuddy.domain.practiceEffect
import com.evertrail.mindbuddy.domain.retentionStatus
import com.evertrail.mindbuddy.domain.sleepMoodFromTags
import com.evertrail.mindbuddy.domain.tagStats
import com.evertrail.mindbuddy.domain.weeklyReview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RetentionTest {
    private val today = LocalDate.of(2026, 12, 23)

    private fun activeDays(vararg offsets: Int): Set<LocalDate> =
        offsets.map { today.minusDays(it.toLong()) }.toSet()

    private fun consecutive(count: Int, endingOffset: Int = 0): Set<LocalDate> =
        (0 until count).map { today.minusDays((endingOffset + it).toLong()) }.toSet()

    // -------------------------------------------------------------- freezes

    @Test
    fun freezeEarnedEverySevenActiveDays() {
        val six = retentionStatus(consecutive(6), emptySet(), today)
        assertEquals(0, six.freezesHeld)
        assertEquals(1, six.activeDaysToNextFreeze)

        val seven = retentionStatus(consecutive(7), emptySet(), today)
        assertEquals(1, seven.freezesHeld)
        assertEquals(1, seven.freezesEarned)
        assertEquals(7, seven.activeDaysToNextFreeze)
        assertEquals(7, seven.streak)
    }

    @Test
    fun freezeHeldIsCappedAtTwo() {
        // 28 active days would earn 4; only 2 can be held.
        val status = retentionStatus(consecutive(28), emptySet(), today)
        assertEquals(FREEZE_MAX_HELD, status.freezesHeld)
        assertEquals(7, status.activeDaysToNextFreeze) // pending banking continues
    }

    @Test
    fun freezeAutoAppliesOnMissedDayAndKeepsStreak() {
        // 7 active days earn a freeze, yesterday missed, today active.
        val active = consecutive(7, endingOffset = 2) + today
        val status = retentionStatus(active, emptySet(), today)
        assertEquals(setOf(today.minusDays(1)), status.frozenDays)
        assertEquals(0, status.freezesHeld)
        assertEquals(9, status.streak) // 7 active + frozen + today
        assertEquals(ComebackState.FROZEN_YESTERDAY, status.comeback)
    }

    @Test
    fun freezeNotWastedWhenStreakAlreadyBroken() {
        // Earn a freeze, miss two days (one frozen, one breaks), stay away:
        // the second freeze earned later must not be spent on the old gap.
        val active = consecutive(7, endingOffset = 10) + // earns 1, then gap
            consecutive(7, endingOffset = 0) // earns another, current streak
        val status = retentionStatus(active, emptySet(), today)
        // First gap: one day frozen, the rest uncovered. Second run earns
        // its own freeze which is still held.
        assertEquals(1, status.frozenDays.size)
        assertEquals(1, status.freezesHeld)
        assertEquals(7, status.streak)
    }

    @Test
    fun noFreezeBeforeFirstActiveDayOrForToday() {
        // Today not yet active is never "missed"; freeze stays held.
        val status = retentionStatus(consecutive(7, endingOffset = 1), emptySet(), today)
        assertTrue(status.frozenDays.isEmpty())
        assertEquals(1, status.freezesHeld)
        assertEquals(7, status.streak) // yesterday still anchors the streak
        assertEquals(ComebackState.NONE, status.comeback)

        val empty = retentionStatus(emptySet(), emptySet(), today)
        assertEquals(0, empty.streak)
        assertEquals(ComebackState.NONE, empty.comeback)
    }

    @Test
    fun reconcileIsIdempotent() {
        val active = consecutive(7, endingOffset = 2) + today
        val first = retentionStatus(active, emptySet(), today)
        val second = retentionStatus(active, emptySet(), today)
        assertEquals(first, second)
    }

    // ------------------------------------------------------------ rest days

    @Test
    fun plannedRestDayPreservesStreakWithoutSpendingFreeze() {
        val active = consecutive(7, endingOffset = 2) + today
        val rest = setOf(today.minusDays(1))
        val status = retentionStatus(active, rest, today)
        assertEquals(9, status.streak)
        assertTrue(status.frozenDays.isEmpty())
        assertEquals(1, status.freezesHeld)
        assertEquals(ComebackState.RESTED_YESTERDAY, status.comeback)
    }

    @Test
    fun restDayPlanningRules() {
        val active = setOf(today)
        assertTrue(canPlanRestDay(today.plusDays(1), today, active, emptySet()))
        assertFalse(canPlanRestDay(today, today, active, emptySet())) // already active
        assertFalse(canPlanRestDay(today.minusDays(1), today, emptySet(), emptySet()))
        assertFalse(canPlanRestDay(today.plusDays(2), today, emptySet(), emptySet()))
        // Two rest days already in the rolling window: a third is refused.
        val rest = setOf(today.minusDays(3), today.minusDays(1))
        assertFalse(canPlanRestDay(today, today, emptySet(), rest))
        assertTrue(canPlanRestDay(today, today, emptySet(), setOf(today.minusDays(1))))
    }

    @Test
    fun restTodayCoversStreak() {
        val status = retentionStatus(
            consecutive(3, endingOffset = 1),
            setOf(today),
            today,
        )
        assertTrue(status.todayIsRest)
        assertTrue(status.todayCovered)
        assertEquals(4, status.streak)
    }

    // ------------------------------------------------------------- comeback

    @Test
    fun missedYesterdayIsNeverMissTwice() {
        val status = retentionStatus(consecutive(3, endingOffset = 2), emptySet(), today)
        assertEquals(ComebackState.MISSED_YESTERDAY, status.comeback)
        assertEquals(0, status.streak)
    }

    @Test
    fun longerGapIsFreshStart() {
        val status = retentionStatus(consecutive(3, endingOffset = 5), emptySet(), today)
        assertEquals(ComebackState.LONGER_GAP, status.comeback)
    }

    @Test
    fun brandNewUserHasNoComeback() {
        val status = retentionStatus(setOf(today), emptySet(), today)
        assertEquals(ComebackState.NONE, status.comeback)
        assertEquals(1, status.streak)
    }

    // ------------------------------------------------------ level celebrate

    @Test
    fun levelCelebrationOnlyOnRealCrossing() {
        val first = LEVELS[0].threshold
        val second = LEVELS[1].threshold
        // Never recorded: no retroactive celebration.
        assertNull(levelToCelebrate(second + 10, null))
        // Crossed into the next level.
        assertEquals(LEVELS[1], levelToCelebrate(second, first))
        // Same level as last celebrated: not repeated.
        assertNull(levelToCelebrate(second + 5, second))
        // Points went backwards (wipe): nothing to celebrate.
        assertNull(levelToCelebrate(first, second))
        // Multi-level jump celebrates only the highest.
        assertEquals(LEVELS[3], levelToCelebrate(LEVELS[3].threshold, first))
    }

    @Test
    fun levelProgressWithinBand() {
        val lo = LEVELS[1].threshold
        val hi = LEVELS[2].threshold
        assertEquals(0f, levelProgress(lo), 0.001f)
        assertEquals(0.5f, levelProgress((lo + hi) / 2), 0.05f)
        assertEquals(1f, levelProgress(LEVELS.last().threshold + 500), 0.001f)
    }

    // ------------------------------------------------------- weekly review

    private fun mood(offset: Int, score: Int, energy: Int = 5, tags: List<String> = emptyList()) =
        MoodPoint(today.minusDays(offset.toLong()), score, energy, tags)

    @Test
    fun weeklyReviewUsesRealDataOnly() {
        val moods = listOf(
            mood(0, 4, tags = listOf("Calm")),
            mood(1, 2, tags = listOf("Anxious")),
            mood(3, 3, tags = listOf("Anxious")),
            mood(8, 2), // previous week
            mood(9, 2),
        )
        val retention = retentionStatus(activeDays(0, 1, 3), emptySet(), today)
        val review = weeklyReview(
            moods = moods,
            worksheetCompletedDays = listOf(today.minusDays(1), today.minusDays(20)),
            pointsByDay = mapOf(today to 5, today.minusDays(2) to 15, today.minusDays(30) to 99),
            retention = retention,
            today = today,
        )
        assertEquals(3, review.checkinCount)
        assertEquals(3, review.checkinDays)
        assertEquals(3.0, review.moodAverage!!, 0.001)
        assertEquals(2.0, review.previousMoodAverage!!, 0.001)
        assertNull(review.moodTrend) // gated: <3 distinct days a side
        assertEquals("Anxious", review.topTag!!.tag)
        assertEquals(1, review.worksheetsCompleted)
        assertEquals(20, review.pointsEarned)
        assertEquals(3, review.activeDays)
        assertTrue(review.suggestion.isNotBlank())
    }

    @Test
    fun weeklyReviewHonestWhenEmpty() {
        val review = weeklyReview(
            moods = emptyList(),
            worksheetCompletedDays = emptyList(),
            pointsByDay = emptyMap(),
            retention = retentionStatus(emptySet(), emptySet(), today),
            today = today,
        )
        assertNull(review.moodAverage)
        assertNull(review.moodTrend)
        assertNull(review.topTag)
        assertNull(review.energyNote)
        assertEquals(0, review.pointsEarned)
        assertTrue(review.suggestion.contains("60-second"))
    }

    // --------------------------------------------------------- correlations

    @Test
    fun energyMoodBucketsAndCorrelation() {
        // 18 distinct days, energy tracking mood.
        val points = (0..17).map { i ->
            val energy = 1 + (i % 9)
            mood(i, score = 1 + energy / 3, energy = energy)
        }
        val result = energyMood(points)
        assertEquals(18, result.sampleSize)
        assertTrue(result.correlation!! > 0.8)
        // Below 14 distinct days: no correlation claim, however clean.
        assertNull(energyMood(points.take(6)).correlation)
        // Same-day check-ins collapse to one observation.
        assertEquals(1, energyMood((0..9).map { mood(0, 3, energy = it) }).sampleSize)
        // No variation: no correlation claim.
        assertNull(energyMood((0..17).map { mood(it, 3, energy = 5) }).correlation)
    }

    @Test
    fun tagStatsFrequencyAndAverage() {
        val points = listOf(
            mood(0, 2, tags = listOf("Work", "Anxious")),
            mood(1, 2, tags = listOf("Work")),
            mood(2, 5, tags = listOf("Calm")),
            mood(3, 3, tags = listOf("Work", "Work")), // duplicate in one check-in counts once
        )
        val stats = tagStats(points)
        assertEquals("Work", stats.first().tag)
        assertEquals(3, stats.first().count)
        assertEquals(7.0 / 3, stats.first().moodAverage, 0.001)
    }

    @Test
    fun practiceEffectNeedsBothSides() {
        val points = (0..7).map { mood(it, if (it < 4) 4 else 2) }
        val practiceDays = (0..3).map { today.minusDays(it.toLong()) }.toSet()
        val effect = practiceEffect(points, practiceDays)!!
        assertEquals(4, effect.withCount)
        assertEquals(2.0, effect.difference, 0.001)
        // Only two practice days: not enough data, honestly null.
        assertNull(practiceEffect(points, practiceDays.take(2).toSet()))
    }

    @Test
    fun sleepReadDefensivelyFromTags() {
        assertNull(sleepMoodFromTags(listOf(mood(0, 3, tags = listOf("Calm")))))
        // "Okay" is neither poor nor good; buckets need 3 distinct days.
        val thin = sleepMoodFromTags(
            listOf(
                mood(0, 2, tags = listOf("sleep:poor")),
                mood(1, 5, tags = listOf("sleep:okay")),
                mood(2, 5, tags = listOf("sleep:good")),
            ),
        )!!
        assertEquals(1, thin.poorCount)
        assertNull(thin.poorAverage)
        assertEquals(1, thin.goodCount)
        assertNull(thin.goodAverage)
        val enough = sleepMoodFromTags(
            (0..2).map { mood(it, 2, tags = listOf("sleep:poor")) } +
                (3..5).map { mood(it, 5, tags = listOf("sleep:awesome")) },
        )!!
        assertEquals(2.0, enough.poorAverage!!, 0.001)
        assertEquals(5.0, enough.goodAverage!!, 0.001)
    }
}
