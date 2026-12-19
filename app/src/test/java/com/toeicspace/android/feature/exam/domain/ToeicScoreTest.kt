package com.toeicspace.android.feature.exam.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ToeicScoreTest {
    @Test
    fun `section conversion follows the server table`() {
        assertEquals(5, ToeicScoreConversion.section(0, 100))
        assertEquals(5, ToeicScoreConversion.section(5, 100))
        assertEquals(495, ToeicScoreConversion.section(96, 100))
        assertEquals(495, ToeicScoreConversion.section(100, 100))
        // (0.5 * 490 + 5) / 5 = 50 → 250
        assertEquals(250, ToeicScoreConversion.section(50, 100))
        // (0.75 * 490 + 5) / 5 = 74.5 → half to even 74 → 370
        assertEquals(370, ToeicScoreConversion.section(75, 100))
        // (0.85 * 490 + 5) / 5 = 84.3 → 84 → 420
        assertEquals(420, ToeicScoreConversion.section(85, 100))
        assertEquals(5, ToeicScoreConversion.section(3, 0))
    }

    @Test
    fun `CEFR bands use the server thresholds`() {
        assertEquals("C2", ToeicScoreConversion.cefr(905).level)
        assertEquals("C1", ToeicScoreConversion.cefr(904).level)
        assertEquals("B2", ToeicScoreConversion.cefr(605).level)
        assertEquals("B1", ToeicScoreConversion.cefr(405).level)
        assertEquals("A2", ToeicScoreConversion.cefr(255).level)
        assertEquals("A1", ToeicScoreConversion.cefr(10).level)
    }

    @Test
    fun `the server CEFR wins and a missing total has none`() {
        val scaled = score(totalScaled = 700, cefr = Cefr("B2", "Server"))
        assertEquals("Server", scaled.cefrOrFallback()?.title)
        assertEquals("B2", score(totalScaled = 700).cefrOrFallback()?.level)
        assertNull(score(totalScaled = null).cefrOrFallback())
    }

    @Test
    fun `score bands use the total, or the percentage for part practice`() {
        assertEquals(ScoreBand.EXCELLENT, scoreBandOf(score(totalScaled = 800)))
        assertEquals(ScoreBand.GOOD, scoreBandOf(score(totalScaled = 650)))
        assertEquals(ScoreBand.FAIR, scoreBandOf(score(totalScaled = 450)))
        assertEquals(ScoreBand.KEEP_GOING, scoreBandOf(score(totalScaled = 300)))
        assertEquals(
            ScoreBand.GOOD,
            scoreBandOf(score(totalScaled = null, correct = 14, count = 20)),
        )
        assertEquals(
            ScoreBand.KEEP_GOING,
            scoreBandOf(score(totalScaled = null, correct = 2, count = 20)),
        )
    }

    @Test
    fun `counts split wrong and skipped`() {
        val counts = score(totalScaled = null, correct = 10, answered = 15, count = 20).counts()
        assertEquals(ScoreCounts(correct = 10, wrong = 5, skipped = 5), counts)
    }

    @Test
    fun `clock shows hours only from one hour`() {
        assertEquals("00:00", formatClock(-5))
        assertEquals("04:05", formatClock(245))
        assertEquals("1:00:00", formatClock(3600))
        assertEquals("1:59:59", formatClock(7199))
    }

    @Test
    fun `remaining time uses the server clock offset`() {
        val attempt = attempt(deadlineMillis = 100_000, serverOffsetMillis = 10_000)
        // Device 40 s → server 50 s → 50 s left.
        assertEquals(50L, attempt.remainingSeconds(40_000))
        assertEquals(0L, attempt.remainingSeconds(200_000))
        assertNull(attempt(deadlineMillis = null).remainingSeconds(0))
    }

    @Test
    fun `percentages round and stay in range`() {
        assertEquals(0, percentOf(3, 0))
        assertEquals(67, percentOf(2, 3))
        assertEquals(100, percentOf(5, 5))
    }

    private fun score(
        totalScaled: Int?,
        cefr: Cefr? = null,
        correct: Int = 0,
        answered: Int = correct,
        count: Int = 200,
    ) = AttemptScore(
        questionCount = count,
        answered = answered,
        correct = correct,
        listeningCorrect = 0,
        listeningTotal = 0,
        readingCorrect = 0,
        readingTotal = 0,
        listeningScaled = null,
        readingScaled = null,
        totalScaled = totalScaled,
        cefr = cefr,
    )

    private fun attempt(
        deadlineMillis: Long?,
        serverOffsetMillis: Long = 0,
    ) = testAttempt().copy(deadlineMillis = deadlineMillis, serverOffsetMillis = serverOffsetMillis)
}
