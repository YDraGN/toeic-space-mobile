package com.toeicspace.android.feature.studytools.domain

import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** How long before the study time the notification comes. */
enum class RemindBefore(
    val minutes: Long = 0,
    /** Whole calendar days: "20:00 hôm trước" stays 20:00 even when the clocks change that night. */
    val days: Long = 0,
) {
    ON_TIME,
    MINUTES_15(minutes = 15),
    MINUTES_30(minutes = 30),
    HOUR_1(minutes = 60),
    DAY_1(days = 1),
    DAYS_2(days = 2),
}

/**
 * One study reminder. Dates and times are the learner's wall clock, never an instant, so 20:00
 * stays 20:00 in another time zone. An empty [repeatDays] rings once, on [startDate].
 */
@Serializable
data class Reminder(
    val id: String,
    /** Null only reminds of the time. */
    val content: StudyContent?,
    /** ISO "2026-12-28". */
    val startDate: String,
    val hour: Int,
    val minute: Int,
    val repeatDays: Set<DayOfWeek>,
    val before: RemindBefore,
    val message: String = "",
    val isEnabled: Boolean = true,
    /**
     * Epoch millis from which this reminder may ring: when it was saved, turned on or last rang.
     * Anything it would have rung for before that is settled.
     */
    val armedFrom: Long = 0,
    /** "Nhắc lại sau 10 phút"; rings even when the reminder itself, a one-off, is done. */
    val snooze: ReminderSnooze? = null,
) {
    val firstDay: LocalDate get() = LocalDate.parse(startDate)
    val time: LocalTime get() = LocalTime.of(hour, minute)
    val isRepeating: Boolean get() = repeatDays.isNotEmpty()
}

/** Epoch millis: ring again at [until] for studying at [studyAt]. */
@Serializable
data class ReminderSnooze(
    val until: Long,
    val studyAt: Long,
)
