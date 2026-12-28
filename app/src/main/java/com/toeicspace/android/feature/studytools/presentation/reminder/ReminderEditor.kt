package com.toeicspace.android.feature.studytools.presentation.reminder

import com.toeicspace.android.feature.studytools.domain.RemindBefore
import com.toeicspace.android.feature.studytools.domain.Reminder
import com.toeicspace.android.feature.studytools.domain.ReminderSchedule
import com.toeicspace.android.feature.studytools.domain.StudyContent
import com.toeicspace.android.feature.studytools.domain.StudyKind
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId

/** Long enough for a note to oneself, short enough to be read whole in a notification. */
internal const val MAX_MESSAGE_LENGTH = 100

/** The choices of the minute wheel. */
internal const val MINUTE_STEP = 5

private val Weekdays: Set<DayOfWeek> = DayOfWeek.entries.filter { it <= DayOfWeek.FRIDAY }.toSet()
internal val DefaultStudyTime: LocalTime = LocalTime.of(20, 0)

/** The form of one reminder; [id] is null for a new one. */
data class ReminderEditor(
    val id: String?,
    val content: StudyContent?,
    val date: LocalDate,
    val time: LocalTime,
    val days: Set<DayOfWeek>,
    val before: RemindBefore,
    val message: String,
    /** The time it was opened with, for "Sửa lịch 20:00". */
    val savedTime: LocalTime = time,
) {
    val isNew: Boolean get() = id == null

    fun toReminder(id: String): Reminder =
        Reminder(
            id = id,
            content = content,
            startDate = date.toString(),
            hour = time.hour,
            minute = time.minute,
            repeatDays = days,
            before = before,
            message = message.trim(),
        )

    /** When it would ring first; null when a one-off lies in the past. */
    fun firstRing(
        now: Instant,
        zone: ZoneId,
    ): Instant? = ReminderSchedule.next(toReminder(id.orEmpty()), now, zone)?.ringAt

    companion object {
        fun new(
            today: LocalDate,
            time: LocalTime = DefaultStudyTime,
        ) = ReminderEditor(
            id = null,
            content = StudyContent.next(StudyKind.DICTATION),
            date = today,
            time = time,
            days = Weekdays,
            before = RemindBefore.MINUTES_30,
            message = "",
        )

        fun of(reminder: Reminder) =
            ReminderEditor(
                id = reminder.id,
                content = reminder.content,
                date = reminder.firstDay,
                time = reminder.time,
                days = reminder.repeatDays,
                before = reminder.before,
                message = reminder.message,
            )
    }
}

/** Whole weeks from Monday that cover [month], the days around it included. */
internal fun monthCells(month: YearMonth): List<LocalDate> {
    val first = month.atDay(1)
    val start = first.minusDays((first.dayOfWeek.value - 1).toLong())
    val last = month.atEndOfMonth()
    val end = last.plusDays((DayOfWeek.SUNDAY.value - last.dayOfWeek.value).toLong())
    return generateSequence(start) { it.plusDays(1) }.takeWhile { it <= end }.toList()
}
