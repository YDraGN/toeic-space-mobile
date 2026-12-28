package com.toeicspace.android.feature.studytools.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** One time a reminder rings: the notification at [ringAt] for studying at [studyAt]. */
data class ReminderOccurrence(
    val ringAt: Instant,
    val studyAt: Instant,
)

/**
 * When reminders ring. Pure: the clock and the zone come in as arguments, and nothing is kept, so
 * asking again after a reboot, a clock change or a flight gives the right answer.
 *
 * A study time that daylight saving skips moves forward by the length of the gap, and one that
 * comes twice is the first of the two ([ZonedDateTime.of]).
 */
object ReminderSchedule {
    private const val DAYS_IN_WEEK = 7L

    /** The longest "remind before", plus a day either side for time zones. */
    private const val MARGIN_DAYS = 3L

    /** "Nhắc lại sau 10 phút". */
    val SnoozeTime: Duration = Duration.ofMinutes(10)

    /**
     * How late a notification is still worth showing: Android may delay an inexact alarm by an
     * hour, and the phone may have been off.
     */
    private val UsefulAfterStudyTime: Duration = Duration.ofMinutes(90)

    /** The first time [reminder] rings strictly after [after]; null when it never will again. */
    fun next(
        reminder: Reminder,
        after: Instant,
        zone: ZoneId,
    ): ReminderOccurrence? {
        val from = maxOf(reminder.firstDay, after.atZone(zone).toLocalDate().minusDays(1))
        val last = if (reminder.isRepeating) DAYS_IN_WEEK + MARGIN_DAYS else 0L
        val days =
            if (reminder.isRepeating) {
                (0..last).asSequence().map(from::plusDays)
            } else {
                sequenceOf(reminder.firstDay)
            }
        return days
            .filter { reminder.isStudyDay(it) }
            .map { reminder.occurrenceOn(it, zone) }
            .firstOrNull { it.ringAt > after }
    }

    /** The last time [reminder] should have rung, up to and including [now]. */
    private fun previous(
        reminder: Reminder,
        now: Instant,
        zone: ZoneId,
    ): ReminderOccurrence? {
        val latest = now.atZone(zone).toLocalDate().plusDays(MARGIN_DAYS)
        val days =
            if (reminder.isRepeating) {
                (0..DAYS_IN_WEEK + MARGIN_DAYS).asSequence().map(latest::minusDays)
            } else {
                sequenceOf(reminder.firstDay)
            }
        return days
            .filter { reminder.isStudyDay(it) }
            .map { reminder.occurrenceOn(it, zone) }
            .firstOrNull { it.ringAt <= now }
    }

    /**
     * What [reminder] has to ring for right now: the last occurrence, if it has not been settled
     * ([Reminder.armedFrom]) and the study time is not long gone.
     */
    fun due(
        reminder: Reminder,
        now: Instant,
        zone: ZoneId,
    ): ReminderOccurrence? {
        if (!reminder.isEnabled) return null
        val last = previous(reminder, now, zone) ?: return null
        val isNew = last.ringAt.toEpochMilli() > reminder.armedFrom
        val isUseful = now <= last.studyAt + UsefulAfterStudyTime
        return last.takeIf { isNew && isUseful }
    }

    /** The snooze of [reminder] that is over; one the phone slept through for too long is not. */
    fun snoozeDue(
        reminder: Reminder,
        now: Instant,
    ): ReminderOccurrence? {
        val snooze = reminder.snooze ?: return null
        val until = Instant.ofEpochMilli(snooze.until)
        if (until > now || now > until + UsefulAfterStudyTime) return null
        return ReminderOccurrence(until, Instant.ofEpochMilli(snooze.studyAt))
    }

    /** [reminder] put off at [now], when it rang for [studyAt]. */
    fun snoozed(
        reminder: Reminder,
        studyAt: Instant,
        now: Instant,
    ): Reminder =
        reminder.copy(
            snooze =
                ReminderSnooze(
                    until = (now + SnoozeTime).toEpochMilli(),
                    studyAt = studyAt.toEpochMilli(),
                ),
        )

    /**
     * [reminder] turned on at [now]. A one-off whose time has passed moves to the next day its
     * time still lies ahead, as an alarm clock does.
     */
    fun turnedOn(
        reminder: Reminder,
        now: Instant,
        zone: ZoneId,
    ): Reminder {
        val on = reminder.copy(isEnabled = true, armedFrom = now.toEpochMilli())
        if (next(on, now, zone) != null) return on
        val today = now.atZone(zone).toLocalDate()
        return (0..MARGIN_DAYS)
            .map { on.copy(startDate = today.plusDays(it).toString()) }
            .firstOrNull { next(it, now, zone) != null }
            ?: on
    }

    private fun Reminder.isStudyDay(date: LocalDate): Boolean =
        date >= firstDay && (!isRepeating || date.dayOfWeek in repeatDays)

    private fun Reminder.occurrenceOn(
        date: LocalDate,
        zone: ZoneId,
    ): ReminderOccurrence {
        val studyAt = ZonedDateTime.of(date, time, zone)
        val ringAt =
            ZonedDateTime
                .of(date.minusDays(before.days), time, zone)
                .toInstant()
                .minus(Duration.ofMinutes(before.minutes))
        return ReminderOccurrence(ringAt = ringAt, studyAt = studyAt.toInstant())
    }
}

/** What one look at the clock leads to. */
data class ReminderCheck(
    /** The list to save: rung ones settled, finished one-offs turned off. */
    val reminders: List<Reminder>,
    /** To show now. */
    val due: List<Pair<Reminder, ReminderOccurrence>>,
    /** When to look again; null when nothing is left to ring. */
    val nextRing: Instant?,
)

/**
 * Settles [reminders] at [now]. Safe to call at any time and any number of times: the alarm, the
 * boot, a clock change and the app starting all come here.
 */
fun checkReminders(
    reminders: List<Reminder>,
    now: Instant,
    zone: ZoneId,
): ReminderCheck {
    val nowMillis = now.toEpochMilli()
    val due =
        reminders.mapNotNull { reminder ->
            val occurrence =
                ReminderSchedule.due(reminder, now, zone)
                    ?: ReminderSchedule.snoozeDue(reminder, now)
            occurrence?.let { reminder to it }
        }
    val dueIds = due.map { it.first.id }.toSet()
    val settled =
        reminders.map { reminder ->
            val armedFrom =
                when {
                    reminder.id in dueIds -> nowMillis
                    // The clock was set back: times that come again may ring again.
                    reminder.armedFrom > nowMillis -> nowMillis
                    else -> reminder.armedFrom
                }
            // A snooze further away than it can be was set before the clock went back.
            val latestSnooze = (now + ReminderSchedule.SnoozeTime).toEpochMilli()
            reminder.copy(
                armedFrom = armedFrom,
                snooze =
                    reminder.snooze
                        ?.takeIf { it.until > nowMillis }
                        ?.let { it.copy(until = minOf(it.until, latestSnooze)) },
                isEnabled =
                    reminder.isEnabled && ReminderSchedule.next(reminder, now, zone) != null,
            )
        }
    return ReminderCheck(
        reminders = settled,
        due = due,
        nextRing =
            settled
                .flatMap { reminder ->
                    listOfNotNull(
                        reminder.snooze?.let { Instant.ofEpochMilli(it.until) },
                        reminder
                            .takeIf { it.isEnabled }
                            ?.let { ReminderSchedule.next(it, now, zone)?.ringAt },
                    )
                }.minOrNull(),
    )
}

/** The one of [this] that rings first, for "Lần nhắc tới". */
fun List<Reminder>.nextToRing(
    now: Instant,
    zone: ZoneId,
): Pair<Reminder, ReminderOccurrence>? =
    filter { it.isEnabled }
        .mapNotNull { reminder ->
            ReminderSchedule.next(reminder, now, zone)?.let { reminder to it }
        }.minByOrNull { (_, occurrence) -> occurrence.ringAt }

/** How far away the study time is, in the one or two units a notification title has room for. */
data class TimeUntilStudy(
    val days: Int = 0,
    val hours: Int = 0,
    val minutes: Int = 0,
) {
    /** "Đến giờ học rồi". */
    val isNow: Boolean get() = days == 0 && hours == 0 && minutes == 0
}

/** Worked out when the notification shows, since it may come late or after a snooze. */
fun timeUntilStudy(
    studyAt: Instant,
    now: Instant,
): TimeUntilStudy {
    val seconds = Duration.between(now, studyAt).seconds
    if (seconds <= 0) return TimeUntilStudy()
    // To the nearest minute: the alarm comes a few seconds after the full one.
    val minutes = ((seconds + SECONDS_PER_MINUTE / 2) / SECONDS_PER_MINUTE).toInt()
    val days = (minutes + ALMOST_A_DAY_MINUTES) / MINUTES_PER_DAY
    return if (days > 0) {
        TimeUntilStudy(days = days)
    } else {
        TimeUntilStudy(hours = minutes / MINUTES_PER_HOUR, minutes = minutes % MINUTES_PER_HOUR)
    }
}

private const val SECONDS_PER_MINUTE = 60
private const val MINUTES_PER_HOUR = 60
private const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR

/** Daylight saving and late alarms: 23 hours or more read as "1 ngày". */
private const val ALMOST_A_DAY_MINUTES = MINUTES_PER_HOUR
