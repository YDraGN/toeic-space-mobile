package com.toeicspace.android.feature.studytools.presentation

import android.content.res.Resources
import androidx.annotation.StringRes
import com.toeicspace.android.R
import com.toeicspace.android.feature.studytools.domain.RemindBefore
import com.toeicspace.android.feature.studytools.domain.Reminder
import com.toeicspace.android.feature.studytools.domain.StudyContent
import com.toeicspace.android.feature.studytools.domain.StudyKind
import com.toeicspace.android.feature.studytools.domain.StudyTimer
import com.toeicspace.android.feature.studytools.domain.TimeUntilStudy
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.time.Duration

/*
 * The words the pages and the notifications share. They take Resources, not a composition, because
 * notifications are written by a receiver.
 */

private const val MILLIS_PER_SECOND = 1_000
private const val SECONDS_PER_MINUTE = 60
private const val SECONDS_PER_HOUR = 3_600

private val HourMinute: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
private val HourMinuteSecond: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ROOT)
private val DayMonth: DateTimeFormatter = DateTimeFormatter.ofPattern("d/M", Locale.ROOT)

@get:StringRes
internal val StudyKind.nameRes: Int
    get() =
        when (this) {
            StudyKind.DICTATION -> R.string.study_kind_dictation
            StudyKind.NEWS -> R.string.study_kind_news
            StudyKind.GRAMMAR -> R.string.study_kind_grammar
            StudyKind.VOCABULARY -> R.string.study_kind_vocabulary
            StudyKind.VIDEO -> R.string.study_kind_video
            StudyKind.PART -> R.string.study_kind_part
            StudyKind.EXAM -> R.string.study_kind_exam
            StudyKind.COURSE -> R.string.study_kind_course
        }

/** "Nghe chép", "Luyện Part 5". */
internal fun studyKindName(
    resources: Resources,
    kind: StudyKind,
    group: String = "",
): String =
    if (kind == StudyKind.PART && group.isNotEmpty()) {
        resources.getString(R.string.study_kind_part_number, group)
    } else {
        resources.getString(kind.nameRes)
    }

/** The lesson alone: "Màn 4", "Bài tiếp theo của mình". */
internal fun studyLessonName(
    resources: Resources,
    content: StudyContent,
): String =
    when {
        content.isNext -> resources.getString(R.string.study_label_next)
        content.isDueWords -> resources.getString(R.string.study_label_due_words)
        content.kind == StudyKind.DICTATION ->
            resources.getString(R.string.study_label_stage, content.order)
        else -> content.title
    }

/** "Nghe chép · Màn 4". */
internal fun studyContentTitle(
    resources: Resources,
    content: StudyContent,
): String =
    resources.getString(
        R.string.study_label_content,
        studyKindName(resources, content.kind, content.group),
        studyLessonName(resources, content),
    )

/** "25 phút", "1 giờ 30 phút", "45 giây". */
internal fun durationText(
    resources: Resources,
    duration: Duration,
): String {
    val seconds = duration.inWholeSeconds.toInt()
    return listOf(
        R.string.study_value_hours to seconds / SECONDS_PER_HOUR,
        R.string.study_value_minutes to seconds % SECONDS_PER_HOUR / SECONDS_PER_MINUTE,
        R.string.study_value_seconds to seconds % SECONDS_PER_MINUTE,
    ).filter { (_, value) -> value > 0 }
        .joinToString(" ") { (unit, value) -> resources.getString(unit, value) }
        .ifEmpty { resources.getString(R.string.study_value_seconds, 0) }
}

/** "18:42", "1:18:42"; [isFull] always has the hours. A started second counts as whole. */
internal fun countdownText(
    left: Duration,
    isFull: Boolean = false,
): String {
    val seconds = (left.inWholeMilliseconds + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND
    val hours = seconds / SECONDS_PER_HOUR
    val minutes = seconds % SECONDS_PER_HOUR / SECONDS_PER_MINUTE
    val rest = seconds % SECONDS_PER_MINUTE
    return when {
        isFull -> String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, rest)
        hours > 0 -> String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, rest)
        else -> String.format(Locale.ROOT, "%02d:%02d", minutes, rest)
    }
}

/** "19:32", or "19:32:05" with [withSeconds]. */
internal fun clockText(
    epochMillis: Long,
    withSeconds: Boolean = false,
    zone: ZoneId = ZoneId.systemDefault(),
): String =
    Instant
        .ofEpochMilli(epochMillis)
        .atZone(zone)
        .format(if (withSeconds) HourMinuteSecond else HourMinute)

/** "Hết 25 phút rồi!", in the notification and on the page alike. */
internal fun timerEndTitle(
    resources: Resources,
    timer: StudyTimer,
): String =
    if (timer.isBreak) {
        resources.getString(R.string.timer_title_break_done)
    } else {
        resources.getString(R.string.timer_title_done, durationText(resources, timer.total))
    }

internal fun timerEndBody(
    resources: Resources,
    timer: StudyTimer,
): String =
    if (timer.isBreak) {
        resources.getString(R.string.timer_body_break_done)
    } else {
        resources.getString(
            R.string.timer_body_done,
            clockText(timer.startedAt),
            clockText(timer.endsAt),
        )
    }

internal fun LocalTime.clockText(): String = format(HourMinute)

/** "30 phút nữa đến giờ học". */
internal fun untilStudyTitle(
    resources: Resources,
    left: TimeUntilStudy,
): String {
    if (left.isNow) return resources.getString(R.string.reminder_notification_now)
    val text =
        listOf(
            R.string.study_value_days to left.days,
            R.string.study_value_hours to left.hours,
            R.string.study_value_minutes to left.minutes,
        ).filter { (_, value) -> value > 0 }
            .joinToString(" ") { (unit, value) -> resources.getString(unit, value) }
    return resources.getString(R.string.reminder_notification_soon, text)
}

@get:StringRes
internal val DayOfWeek.shortNameRes: Int
    get() =
        when (this) {
            DayOfWeek.MONDAY -> R.string.study_day_monday
            DayOfWeek.TUESDAY -> R.string.study_day_tuesday
            DayOfWeek.WEDNESDAY -> R.string.study_day_wednesday
            DayOfWeek.THURSDAY -> R.string.study_day_thursday
            DayOfWeek.FRIDAY -> R.string.study_day_friday
            DayOfWeek.SATURDAY -> R.string.study_day_saturday
            DayOfWeek.SUNDAY -> R.string.study_day_sunday
        }

/** For screen readers and the date button: "thứ Hai". */
@get:StringRes
internal val DayOfWeek.fullNameRes: Int
    get() =
        when (this) {
            DayOfWeek.MONDAY -> R.string.study_day_full_monday
            DayOfWeek.TUESDAY -> R.string.study_day_full_tuesday
            DayOfWeek.WEDNESDAY -> R.string.study_day_full_wednesday
            DayOfWeek.THURSDAY -> R.string.study_day_full_thursday
            DayOfWeek.FRIDAY -> R.string.study_day_full_friday
            DayOfWeek.SATURDAY -> R.string.study_day_full_saturday
            DayOfWeek.SUNDAY -> R.string.study_day_full_sunday
        }

/** "T2, 28/12". */
internal fun dateText(
    resources: Resources,
    date: LocalDate,
): String =
    resources.getString(
        R.string.study_label_date,
        resources.getString(date.dayOfWeek.shortNameRes),
        date.format(DayMonth),
    )

/** Three days or more without a gap, which are said as "T2 đến T6". */
internal fun isDayRun(days: Set<DayOfWeek>): Boolean =
    days.size > 2 && days.max().value - days.min().value == days.size - 1

/** "Hằng ngày", "T2 đến T6", "T2, T4, T6"; an empty set has nothing to say. */
internal fun daysText(
    resources: Resources,
    days: Set<DayOfWeek>,
): String {
    val sorted = days.sorted()
    val names = sorted.map { resources.getString(it.shortNameRes) }
    return when {
        sorted.size == DayOfWeek.entries.size -> resources.getString(R.string.reminder_label_daily)
        isDayRun(days) ->
            resources.getString(R.string.reminder_label_day_range, names.first(), names.last())
        else -> names.joinToString(", ")
    }
}

/** When [reminder] repeats, or the day of a one-off. */
internal fun repeatText(
    resources: Resources,
    reminder: Reminder,
): String =
    if (reminder.isRepeating) {
        daysText(resources, reminder.repeatDays)
    } else {
        dateText(resources, reminder.firstDay)
    }

@get:StringRes
internal val RemindBefore.optionRes: Int
    get() =
        when (this) {
            RemindBefore.ON_TIME -> R.string.reminder_before_on_time
            RemindBefore.MINUTES_15 -> R.string.reminder_before_15
            RemindBefore.MINUTES_30 -> R.string.reminder_before_30
            RemindBefore.HOUR_1 -> R.string.reminder_before_hour
            RemindBefore.DAY_1 -> R.string.reminder_before_day
            RemindBefore.DAYS_2 -> R.string.reminder_before_2_days
        }

/** "Nhắc đúng giờ", "Nhắc trước 30 phút". */
internal fun beforeText(
    resources: Resources,
    before: RemindBefore,
): String =
    if (before == RemindBefore.ON_TIME) {
        resources.getString(R.string.reminder_label_on_time)
    } else {
        resources.getString(R.string.reminder_label_before, resources.getString(before.optionRes))
    }

/** "19:30", "20:00 hôm trước": when the notification comes for studying at [time]. */
internal fun ringTimeText(
    resources: Resources,
    time: LocalTime,
    before: RemindBefore,
): String {
    val ring = time.minusMinutes(before.minutes)
    val daysEarlier = before.days + if (ring > time) 1 else 0
    return when (daysEarlier) {
        0L -> ring.clockText()
        1L -> resources.getString(R.string.reminder_value_day_before, ring.clockText())
        else -> resources.getString(R.string.reminder_value_2_days_before, ring.clockText())
    }
}

/** "07:15 ngày mai", "20:00 hôm nay", "20:00 T2, 4/1". */
internal fun momentText(
    resources: Resources,
    moment: Instant,
    now: Instant,
    zone: ZoneId,
): String {
    val at = moment.atZone(zone)
    val time = at.toLocalTime().clockText()
    return when (ChronoUnit.DAYS.between(now.atZone(zone).toLocalDate(), at.toLocalDate())) {
        0L -> resources.getString(R.string.reminder_value_today, time)
        1L -> resources.getString(R.string.reminder_value_tomorrow, time)
        else ->
            resources.getString(
                R.string.reminder_value_on_date,
                time,
                dateText(resources, at.toLocalDate()),
            )
    }
}
