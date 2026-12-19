package com.toeicspace.android.feature.classes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class SessionWindowTest {
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    private val today = LocalDate.of(2026, 12, 7)

    private fun LocalDate.atMidnight(): Instant = atStartOfDay(zone).toInstant()

    @Test
    fun `covers the whole run of the class, end date included`() {
        val window =
            sessionWindow(LocalDate.of(2026, 9, 7), LocalDate.of(2026, 12, 20), today, zone)

        assertEquals(LocalDate.of(2026, 9, 7).atMidnight(), window.from)
        assertEquals(LocalDate.of(2026, 12, 21).atMidnight(), window.to)
    }

    @Test
    fun `dates not set yet fall back around today`() {
        val window = sessionWindow(null, null, today, zone)

        assertEquals(today.minusDays(90).atMidnight(), window.from)
        assertEquals(today.plusDays(181).atMidnight(), window.to)
    }

    @Test
    fun `a run longer than Classroom allows is cut around today`() {
        val window = sessionWindow(LocalDate.of(2025, 1, 1), LocalDate.of(2028, 1, 1), today, zone)

        assertEquals(today.minusDays(182).atMidnight(), window.from)
        assertEquals(
            Duration.ofDays(MAX_SESSION_RANGE_DAYS),
            Duration.between(window.from, window.to),
        )
    }

    @Test
    fun `a long class that is over keeps its last part`() {
        val end = LocalDate.of(2026, 6, 30)
        val window = sessionWindow(LocalDate.of(2024, 1, 1), end, today, zone)

        assertEquals(end.plusDays(1).atMidnight(), window.to)
        assertTrue(Duration.between(window.from, window.to).toDays() <= MAX_SESSION_RANGE_DAYS)
    }

    @Test
    fun `an end before the start still gives a valid range`() {
        val window = sessionWindow(LocalDate.of(2026, 9, 7), LocalDate.of(2026, 9, 1), today, zone)

        assertTrue(window.to.isAfter(window.from))
    }
}
