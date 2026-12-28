package com.toeicspace.android.feature.classes.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Classroom rejects a session range longer than 366 days; one day less keeps a range that crosses a
 * daylight-saving change inside the limit.
 */
const val MAX_SESSION_RANGE_DAYS = 365L

private const val DAYS_BEFORE_WITHOUT_START = 90L
private const val DAYS_AFTER_WITHOUT_END = 180L
private const val HALF_RANGE_DAYS = MAX_SESSION_RANGE_DAYS / 2

data class SessionWindow(
    val from: Instant,
    val to: Instant,
)

/**
 * The range of sessions to read for a class: its whole run from the start date to the end of the
 * end date. A date not set yet is replaced by 90 days back or 180 days ahead of [today]. A run longer
 * than Classroom allows is cut to [MAX_SESSION_RANGE_DAYS] days around [today] (or its last part
 * once it is over).
 */
fun sessionWindow(
    startDate: LocalDate?,
    endDate: LocalDate?,
    today: LocalDate,
    zone: ZoneId,
): SessionWindow {
    var from = startDate ?: today.minusDays(DAYS_BEFORE_WITHOUT_START)
    var to = (endDate ?: today.plusDays(DAYS_AFTER_WITHOUT_END)).plusDays(1)
    if (!to.isAfter(from)) to = from.plusDays(1)
    if (from.plusDays(MAX_SESSION_RANGE_DAYS).isBefore(to)) {
        val anchor = minOf(maxOf(today, from), to)
        from = maxOf(from, anchor.minusDays(HALF_RANGE_DAYS))
        to = minOf(to, from.plusDays(MAX_SESSION_RANGE_DAYS))
    }
    return SessionWindow(
        from = from.atStartOfDay(zone).toInstant(),
        to = to.atStartOfDay(zone).toInstant(),
    )
}
