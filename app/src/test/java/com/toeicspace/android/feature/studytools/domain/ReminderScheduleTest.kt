package com.toeicspace.android.feature.studytools.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

private val Hanoi: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
private val NewYork: ZoneId = ZoneId.of("America/New_York")
private val Weekdays = DayOfWeek.entries.filter { it <= FRIDAY }.toSet()

/** Monday 28 December 2026. */
private const val MONDAY_28 = "2026-12-28"

class ReminderScheduleTest {
    private fun at(
        text: String,
        zone: ZoneId = Hanoi,
    ): Instant = LocalDateTime.parse(text).atZone(zone).toInstant()

    private fun reminder(
        startDate: String = MONDAY_28,
        hour: Int = 20,
        minute: Int = 0,
        days: Set<DayOfWeek> = emptySet(),
        before: RemindBefore = RemindBefore.ON_TIME,
        armedFrom: Long = 0,
        isEnabled: Boolean = true,
        id: String = "r1",
    ) = Reminder(
        id = id,
        content = null,
        startDate = startDate,
        hour = hour,
        minute = minute,
        repeatDays = days,
        before = before,
        armedFrom = armedFrom,
        isEnabled = isEnabled,
    )

    private fun nextRing(
        reminder: Reminder,
        after: String,
        zone: ZoneId = Hanoi,
    ): Instant? = ReminderSchedule.next(reminder, at(after, zone), zone)?.ringAt

    @Test
    fun `rings today when the time is still ahead`() {
        assertEquals(
            at("2026-12-28T20:00"),
            nextRing(reminder(days = Weekdays), "2026-12-28T19:59"),
        )
    }

    @Test
    fun `an occurrence exactly now is over`() {
        assertEquals(
            at("2026-12-29T20:00"),
            nextRing(reminder(days = Weekdays), "2026-12-28T20:00"),
        )
    }

    @Test
    fun `skips the weekend`() {
        val friday = "2027-01-01T20:30"
        assertEquals(at("2027-01-04T20:00"), nextRing(reminder(days = Weekdays), friday))
    }

    @Test
    fun `waits a whole week for the same weekday`() {
        val mondays = reminder(days = setOf(MONDAY))
        assertEquals(at("2027-01-04T20:00"), nextRing(mondays, "2026-12-28T20:01"))
    }

    @Test
    fun `starts on the first chosen weekday from the start date`() {
        val wednesdays = reminder(startDate = "2027-02-01", days = setOf(WEDNESDAY))
        assertEquals(at("2027-02-03T20:00"), nextRing(wednesdays, "2026-12-28T08:00"))
    }

    @Test
    fun `thirty minutes before midnight study rings the evening before`() {
        val early =
            reminder(hour = 0, minute = 10, days = setOf(MONDAY), before = RemindBefore.MINUTES_30)
        assertEquals(at("2027-01-03T23:40"), nextRing(early, "2026-12-28T00:00"))
    }

    @Test
    fun `days before crosses into the week before`() {
        val twoDays = reminder(days = setOf(MONDAY), before = RemindBefore.DAYS_2)
        assertEquals(at("2027-01-02T20:00"), nextRing(twoDays, "2026-12-28T21:00"))
        // Between the ring on Saturday and the study on Monday, the next one is a week on.
        assertEquals(at("2027-01-09T20:00"), nextRing(twoDays, "2027-01-02T20:00"))
    }

    @Test
    fun `a day before is the same wall clock time across daylight saving`() {
        // The clocks go forward in New York at 02:00 on Sunday 14 March 2027.
        val sunday =
            reminder(startDate = "2027-03-14", days = setOf(SUNDAY), before = RemindBefore.DAY_1)
        assertEquals(
            at("2027-03-13T20:00", NewYork),
            nextRing(sunday, "2027-03-10T00:00", NewYork),
        )
    }

    @Test
    fun `a time that daylight saving skips moves forward`() {
        val skipped = reminder(startDate = "2027-03-14", hour = 2, minute = 30)
        assertEquals(
            at("2027-03-14T03:30", NewYork),
            nextRing(skipped, "2027-03-14T00:00", NewYork),
        )
    }

    @Test
    fun `half an hour before counts real minutes across daylight saving`() {
        val justAfter =
            reminder(startDate = "2027-03-14", hour = 3, before = RemindBefore.MINUTES_30)
        assertEquals(
            at("2027-03-14T01:30", NewYork),
            nextRing(justAfter, "2027-03-14T00:00", NewYork),
        )
    }

    @Test
    fun `keeps the wall clock time in another time zone`() {
        val now = at("2026-12-28T08:00")
        val daily = reminder(days = DayOfWeek.entries.toSet())
        assertEquals(at("2026-12-28T20:00"), ReminderSchedule.next(daily, now, Hanoi)?.ringAt)
        assertEquals(
            at("2026-12-28T20:00", NewYork),
            ReminderSchedule.next(daily, now, NewYork)?.ringAt,
        )
    }

    @Test
    fun `a one-off in the past never rings again`() {
        assertNull(nextRing(reminder(), "2026-12-28T20:00"))
        assertNull(nextRing(reminder(before = RemindBefore.DAY_1), "2026-12-28T08:00"))
    }

    @Test
    fun `is due until long after the study time and only once`() {
        val armed = reminder(before = RemindBefore.MINUTES_30, armedFrom = 1)
        assertNull(ReminderSchedule.due(armed, at("2026-12-28T19:29"), Hanoi))
        assertNotNull(ReminderSchedule.due(armed, at("2026-12-28T19:30"), Hanoi))
        assertNotNull(ReminderSchedule.due(armed, at("2026-12-28T21:30"), Hanoi))
        assertNull(ReminderSchedule.due(armed, at("2026-12-28T21:31"), Hanoi))
        val rung = armed.copy(armedFrom = at("2026-12-28T19:30").toEpochMilli())
        assertNull(ReminderSchedule.due(rung, at("2026-12-28T19:31"), Hanoi))
    }

    @Test
    fun `saving after the ring time does not ring for it`() {
        val savedLate =
            reminder(
                days = Weekdays,
                before = RemindBefore.MINUTES_30,
                armedFrom = at("2026-12-28T19:45").toEpochMilli(),
            )
        assertNull(ReminderSchedule.due(savedLate, at("2026-12-28T19:46"), Hanoi))
    }

    @Test
    fun `turning on an old one-off moves it to the next day it can ring`() {
        val old = reminder(startDate = "2026-12-01", isEnabled = false)
        val morning = ReminderSchedule.turnedOn(old, at("2026-12-28T08:00"), Hanoi)
        assertEquals("2026-12-28", morning.startDate)
        assertTrue(morning.isEnabled)
        val evening = ReminderSchedule.turnedOn(old, at("2026-12-28T20:30"), Hanoi)
        assertEquals("2026-12-29", evening.startDate)
        val twoDays = old.copy(before = RemindBefore.DAYS_2)
        assertEquals(
            "2026-12-31",
            ReminderSchedule.turnedOn(twoDays, at("2026-12-28T20:30"), Hanoi).startDate,
        )
    }

    @Test
    fun `turning on a repeating one keeps its start date`() {
        val old = reminder(startDate = "2026-12-01", days = Weekdays, isEnabled = false)
        assertEquals(
            "2026-12-01",
            ReminderSchedule.turnedOn(old, at("2026-12-28T08:00"), Hanoi).startDate,
        )
    }

    @Test
    fun `a check rings, turns a finished one-off off and finds the next ring`() {
        val now = at("2026-12-28T20:00")
        val once = reminder(id = "once", armedFrom = 1)
        val daily = reminder(id = "daily", hour = 21, days = Weekdays, armedFrom = 1)
        val off = reminder(id = "off", hour = 20, minute = 30, days = Weekdays, isEnabled = false)
        // Yesterday's ring of "daily" has a Sunday before it, so only the one-off is due.
        val check = checkReminders(listOf(once, daily, off), now, Hanoi)
        assertEquals(listOf("once"), check.due.map { it.first.id })
        assertFalse(check.reminders.first { it.id == "once" }.isEnabled)
        assertEquals(at("2026-12-28T21:00"), check.nextRing)

        val again = checkReminders(check.reminders, now, Hanoi)
        assertTrue(again.due.isEmpty())
        assertEquals(check.nextRing, again.nextRing)
    }

    @Test
    fun `nothing to ring means no alarm`() {
        assertNull(checkReminders(emptyList(), at("2026-12-28T20:00"), Hanoi).nextRing)
    }

    @Test
    fun `setting the clock back lets the time ring again`() {
        val rung =
            reminder(days = Weekdays, armedFrom = at("2026-12-30T20:00").toEpochMilli())
        val back = checkReminders(listOf(rung), at("2026-12-29T10:00"), Hanoi)
        val later = checkReminders(back.reminders, at("2026-12-29T20:00"), Hanoi)
        assertEquals(1, later.due.size)
    }

    @Test
    fun `a snooze rings once, even for a finished one-off`() {
        val studyAt = at("2026-12-28T20:00")
        val rungAt = at("2026-12-28T19:30")
        val snoozed =
            ReminderSchedule.snoozed(
                reminder(isEnabled = false, armedFrom = rungAt.toEpochMilli()),
                studyAt,
                rungAt,
            )
        val waiting = checkReminders(listOf(snoozed), at("2026-12-28T19:35"), Hanoi)
        assertTrue(waiting.due.isEmpty())
        assertEquals(at("2026-12-28T19:40"), waiting.nextRing)

        val over = checkReminders(waiting.reminders, at("2026-12-28T19:40"), Hanoi)
        assertEquals(
            studyAt,
            over.due
                .single()
                .second.studyAt,
        )
        assertNull(over.reminders.single().snooze)
        assertNull(over.nextRing)
    }

    @Test
    fun `the soonest of several is the next one`() {
        val list =
            listOf(
                reminder(id = "evening", days = Weekdays),
                reminder(id = "morning", hour = 7, days = Weekdays),
                reminder(id = "off", hour = 21, days = Weekdays, isEnabled = false),
            )
        assertEquals("evening", list.nextToRing(at("2026-12-28T12:00"), Hanoi)?.first?.id)
        assertEquals("morning", list.nextToRing(at("2026-12-28T20:30"), Hanoi)?.first?.id)
        assertNull(emptyList<Reminder>().nextToRing(at("2026-12-28T12:00"), Hanoi))
    }

    @Test
    fun `the title counts what is really left`() {
        val studyAt = at("2026-12-28T20:00")

        fun left(from: String) = timeUntilStudy(studyAt, at(from))
        assertEquals(TimeUntilStudy(minutes = 30), left("2026-12-28T19:30:05"))
        assertEquals(TimeUntilStudy(hours = 1), left("2026-12-28T19:00"))
        assertEquals(TimeUntilStudy(days = 1), left("2026-12-27T20:00"))
        assertEquals(TimeUntilStudy(days = 1), left("2026-12-27T20:40"))
        assertEquals(TimeUntilStudy(days = 2), left("2026-12-26T20:00:03"))
        assertTrue(left("2026-12-28T20:00").isNow)
        assertTrue(left("2026-12-28T20:30").isNow)
    }
}
