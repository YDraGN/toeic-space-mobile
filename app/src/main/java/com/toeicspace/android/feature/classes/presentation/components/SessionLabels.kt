package com.toeicspace.android.feature.classes.presentation.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.feature.classes.domain.AttendanceStatus
import com.toeicspace.android.feature.classes.domain.ClassSession
import com.toeicspace.android.feature.classes.domain.SessionMode
import com.toeicspace.android.feature.classes.domain.SessionStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Vietnamese: Locale = Locale.forLanguageTag("vi-VN")

/** "Thứ Hai, 07/12/2026", as the web session list writes the day. */
private val SessionDayFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy", Vietnamese)

private val SessionShortDayFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

private val SessionTimeFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@get:StringRes
internal val SessionStatus.labelRes: Int
    get() =
        when (this) {
            SessionStatus.SCHEDULED -> R.string.sessions_status_scheduled
            SessionStatus.COMPLETED -> R.string.sessions_status_completed
            SessionStatus.CANCELLED -> R.string.sessions_status_cancelled
        }

/** Sky while planned, mint once done, blush when cancelled. */
internal val SessionStatus.tone: TagTone
    @Composable @ReadOnlyComposable
    get() =
        when (this) {
            SessionStatus.SCHEDULED -> SkyTone
            SessionStatus.COMPLETED -> MintTone
            SessionStatus.CANCELLED -> BlushTone
        }

@get:StringRes
internal val AttendanceStatus?.labelRes: Int
    get() =
        when (this) {
            AttendanceStatus.PRESENT -> R.string.sessions_attendance_present
            AttendanceStatus.LATE -> R.string.sessions_attendance_late
            AttendanceStatus.ABSENT -> R.string.sessions_attendance_absent
            AttendanceStatus.EXCUSED -> R.string.sessions_attendance_excused
            null -> R.string.sessions_attendance_not_recorded
        }

/** Mint present, peach late, blush absent, lilac excused, sky not recorded yet. */
internal val AttendanceStatus?.tone: TagTone
    @Composable @ReadOnlyComposable
    get() =
        when (this) {
            AttendanceStatus.PRESENT -> MintTone
            AttendanceStatus.LATE -> PeachTone
            AttendanceStatus.ABSENT -> BlushTone
            AttendanceStatus.EXCUSED -> LilacTone
            null -> SkyTone
        }

internal fun Instant.sessionDayText(zone: ZoneId = ZoneId.systemDefault()): String =
    atZone(zone).format(SessionDayFormat).replaceFirstChar { it.titlecase(Vietnamese) }

internal fun Instant.sessionShortDayText(zone: ZoneId = ZoneId.systemDefault()): String =
    atZone(zone).format(SessionShortDayFormat)

internal fun Instant.sessionTimeText(zone: ZoneId = ZoneId.systemDefault()): String =
    atZone(zone).format(SessionTimeFormat)

@Composable
internal fun ClassSession.timeRangeText(zone: ZoneId = ZoneId.systemDefault()): String =
    stringResource(
        R.string.sessions_value_time_range,
        startAt.sessionTimeText(zone),
        endAt.sessionTimeText(zone),
    )

@Composable
internal fun ClassSession.titleText(): String =
    title.ifBlank { stringResource(R.string.sessions_label_untitled) }

/** "Trực tuyến · Google Meet", or "Trực tiếp · P.201 · Cơ sở Quận 1". */
@Composable
internal fun ClassSession.placeText(): String {
    val place =
        if (mode == SessionMode.ONLINE) {
            stringResource(R.string.sessions_value_online)
        } else {
            stringResource(
                R.string.sessions_value_offline_room,
                roomName ?: stringResource(R.string.sessions_value_default_room),
            )
        }
    return centerName?.let { stringResource(R.string.sessions_value_with_center, place, it) }
        ?: place
}

/** Same wording as the class page errors, with a session-specific fallback. */
@StringRes
internal fun AppError.sessionMessageRes(): Int =
    when (this) {
        is AppError.Server, is AppError.Validation, AppError.Unknown ->
            if (isNotFound || (this as? AppError.Server)?.status == HTTP_FORBIDDEN_STATUS) {
                classMessageRes()
            } else {
                R.string.sessions_error_load
            }
        else -> classMessageRes()
    }

private const val HTTP_FORBIDDEN_STATUS = 403
