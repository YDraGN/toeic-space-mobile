package com.toeicspace.android.feature.studytools.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class StudyTimerTest {
    private val start =
        DeviceTime(wallMillis = 1_000_000_000, elapsedMillis = 50_000, bootCount = 3)

    private fun DeviceTime.after(time: Duration) =
        copy(
            wallMillis = wallMillis + time.inWholeMilliseconds,
            elapsedMillis = elapsedMillis + time.inWholeMilliseconds,
        )

    /** The phone was off or restarted; the elapsed clock starts again. */
    private fun DeviceTime.restartedAfter(time: Duration) =
        DeviceTime(
            wallMillis = wallMillis + time.inWholeMilliseconds,
            elapsedMillis = 20_000,
            bootCount = bootCount + 1,
        )

    private val timer =
        StudyTimer.start(length = 25.minutes, now = start, content = null, hasAlert = true)

    @Test
    fun `counts down from the stored end`() {
        assertEquals(25.minutes, timer.remaining(start))
        assertEquals(15.minutes, timer.remaining(start.after(10.minutes)))
        assertEquals(Duration.ZERO, timer.remaining(start.after(40.minutes)))
    }

    @Test
    fun `changing the clock does not change the time left`() {
        val changed =
            start.after(5.minutes).let {
                it.copy(wallMillis = it.wallMillis + 3.hours.inWholeMilliseconds)
            }
        assertEquals(20.minutes, timer.remaining(changed))
        assertEquals(
            changed.wallMillis + 20.minutes.inWholeMilliseconds,
            timer.resynced(changed).endsAt,
        )
    }

    @Test
    fun `goes on after a restart`() {
        val rebooted = start.restartedAfter(10.minutes)
        assertEquals(15.minutes, timer.remaining(rebooted))
        val resynced = timer.resynced(rebooted)
        assertEquals(14.minutes, resynced.remaining(rebooted.after(1.minutes)))
    }

    @Test
    fun `a clock set back while the phone was off cannot make it longer`() {
        assertEquals(25.minutes, timer.remaining(start.restartedAfter(-(2.hours))))
    }

    @Test
    fun `pausing keeps the time left and moves the end when it goes on`() {
        val paused = timer.paused(start.after(5.minutes))
        assertEquals(20.minutes, paused.remaining(start.restartedAfter(9.hours)))
        val resumed = paused.resumed(start.after(30.minutes))
        assertEquals(20.minutes, resumed.remaining(start.after(30.minutes)))
        assertEquals(start.after(50.minutes).wallMillis, resumed.endsAt)
    }

    @Test
    fun `five more minutes while running and while paused`() {
        val now = start.after(5.minutes)
        val running = timer.extended(5.minutes, now)
        assertEquals(25.minutes, running.remaining(now))
        assertEquals(30.minutes, running.total)
        val paused = timer.paused(now).extended(5.minutes, now.after(2.minutes))
        assertEquals(25.minutes, paused.remaining(now))
    }

    @Test
    fun `a finished timer cannot be paused, resumed or extended`() {
        val done = timer.finished()
        val now = start.after(26.minutes)
        assertEquals(done, done.paused(now))
        assertEquals(done, done.resumed(now))
        assertEquals(done, done.extended(5.minutes, now))
        assertEquals(Duration.ZERO, done.remaining(now))
    }

    @Test
    fun `rings when late in the same boot but not long after a restart`() {
        assertTrue(timer.ringsAt(start.after(45.minutes)))
        assertTrue(timer.ringsAt(start.restartedAfter(28.minutes)))
        assertFalse(timer.ringsAt(start.restartedAfter(31.minutes)))
        assertFalse(timer.copy(hasAlert = false).ringsAt(start.after(25.minutes)))
    }

    @Test
    fun `is forgotten an hour after it ended`() {
        val done = timer.finished()
        assertFalse(done.isStale(start.after(80.minutes)))
        assertTrue(done.isStale(start.after(86.minutes)))
        assertFalse(timer.isStale(start.after(86.minutes)))
    }
}
