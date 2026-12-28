package com.toeicspace.android.feature.classes.data.remote

import com.toeicspace.android.feature.classes.domain.AttendanceRecord
import com.toeicspace.android.feature.classes.domain.AttendanceStatus
import com.toeicspace.android.feature.classes.domain.ClassSession
import com.toeicspace.android.feature.classes.domain.InstantMeeting
import com.toeicspace.android.feature.classes.domain.MeetState
import com.toeicspace.android.feature.classes.domain.MeetStatus
import com.toeicspace.android.feature.classes.domain.ScheduleConflict
import com.toeicspace.android.feature.classes.domain.SessionMode
import com.toeicspace.android.feature.classes.domain.SessionStatus
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

/*
 * Classroom stores session times in UTC and sends enums as their names ("Online", "Present").
 * A time without an offset is read as UTC, the way the service writes it.
 */

/** `PagedResult<SessionView>`. */
@Serializable
data class ClassSessionPageDto(
    val items: List<ClassSessionDto> = emptyList(),
    val page: Int,
    val pageSize: Int,
    val totalCount: Int,
)

/** `SessionView`; the audit and override fields are not needed by the student screens. */
@Serializable
data class ClassSessionDto(
    val id: String,
    val classId: String,
    val teacherId: String? = null,
    val title: String? = null,
    val description: String? = null,
    val sessionType: String? = null,
    val startAt: String,
    val endAt: String,
    val mode: String? = null,
    val roomName: String? = null,
    val centerName: String? = null,
    val status: String? = null,
    val cancellationReason: String? = null,
)

/** The `AttendanceRecord` entity, sent as is by `students/me/attendance`. */
@Serializable
data class AttendanceRecordDto(
    val id: String,
    val classSessionId: String,
    val status: String? = null,
    val note: String? = null,
    val recordedAt: String? = null,
)

/** `MeetStatus`. */
@Serializable
data class MeetStatusDto(
    val status: String? = null,
    val errorCode: String? = null,
    val canJoin: Boolean = false,
)

/** `MeetLink`. */
@Serializable
data class MeetLinkDto(
    val url: String? = null,
)

/** `InstantMeetingDto`; ending the meeting is for teachers, so those fields are not read. */
@Serializable
data class InstantMeetingDto(
    val id: String,
    val status: String? = null,
    val meetingUrl: String? = null,
    val createdAt: String? = null,
)

/** `StudentConflictPreview`, asked with its first details page. */
@Serializable
data class StudentConflictPreviewDto(
    val affectedStudentCount: Int = 0,
    val conflictCount: Int = 0,
    val details: StudentConflictDetailPageDto? = null,
)

@Serializable
data class StudentConflictDetailPageDto(
    val items: List<StudentConflictDetailDto> = emptyList(),
)

@Serializable
data class StudentConflictDetailDto(
    val first: StudentConflictSessionDto,
    val second: StudentConflictSessionDto,
    val overlapStart: String,
    val overlapEnd: String,
)

@Serializable
data class StudentConflictSessionDto(
    val sessionId: String,
    val classId: String,
)

internal fun String?.toInstantOrNull(): Instant? {
    if (this.isNullOrBlank()) return null
    return try {
        OffsetDateTime.parse(this).toInstant()
    } catch (_: DateTimeParseException) {
        try {
            LocalDateTime.parse(this).toInstant(ZoneOffset.UTC)
        } catch (_: DateTimeParseException) {
            null
        }
    }
}

private inline fun <reified E : Enum<E>> String?.toEnumOrNull(): E? =
    enumValues<E>().firstOrNull { it.name.replace("_", "").equals(this?.replace("_", ""), true) }

private fun String?.blankToNull(): String? = this?.trim()?.takeIf(String::isNotEmpty)

/** A session whose times cannot be read is dropped rather than shown at a wrong time. */
internal fun ClassSessionDto.toDomainOrNull(): ClassSession? {
    val start = startAt.toInstantOrNull() ?: return null
    val end = endAt.toInstantOrNull() ?: return null
    return ClassSession(
        id = id,
        classId = classId,
        teacherId = teacherId.blankToNull(),
        title = title.blankToNull().orEmpty(),
        description = description.blankToNull(),
        isMakeup = sessionType.equals("Makeup", ignoreCase = true),
        startAt = start,
        endAt = end,
        mode = mode.toEnumOrNull<SessionMode>(),
        roomName = roomName.blankToNull(),
        centerName = centerName.blankToNull(),
        status = status.toEnumOrNull<SessionStatus>(),
        cancellationReason = cancellationReason.blankToNull(),
    )
}

/** A record with a status this app version does not know is left out of the history. */
internal fun AttendanceRecordDto.toDomainOrNull(): AttendanceRecord? {
    val value = status.toEnumOrNull<AttendanceStatus>() ?: return null
    return AttendanceRecord(
        id = id,
        sessionId = classSessionId,
        status = value,
        note = note.blankToNull(),
        recordedAt = recordedAt.toInstantOrNull(),
    )
}

internal fun MeetStatusDto.toDomain(): MeetStatus {
    // "NeedsConnection" matches NEEDS_CONNECTION once underscores are ignored.
    val state = status.toEnumOrNull<MeetState>() ?: MeetState.UNKNOWN
    // The join window only matters for a room that is ready.
    return MeetStatus(state = state, canJoin = canJoin && state == MeetState.READY)
}

/** The same links the web accepts: a Google Meet room and nothing else. */
private val MeetRoomUrl =
    Regex(
        "^https://meet\\.google\\.com/[a-z]{3}-[a-z]{4}-[a-z]{3}/?([?#].*)?$",
        RegexOption.IGNORE_CASE,
    )

/** Null for a meeting that is already over ("Ended"). */
internal fun InstantMeetingDto.toDomainOrNull(): InstantMeeting? {
    if (!status.equals("Active", ignoreCase = true)) return null
    return InstantMeeting(
        id = id,
        startedAt = createdAt.toInstantOrNull(),
        joinUrl = meetingUrl?.trim()?.takeIf(MeetRoomUrl::matches),
    )
}

/** Both sides of a conflict, each seen from its own session. */
internal fun StudentConflictDetailDto.toDomain(): List<ScheduleConflict> {
    val start = overlapStart.toInstantOrNull() ?: return emptyList()
    val end = overlapEnd.toInstantOrNull() ?: return emptyList()
    return listOf(first to second, second to first).map { (own, other) ->
        ScheduleConflict(
            classId = own.classId,
            sessionId = own.sessionId,
            otherSessionId = other.sessionId,
            otherClassId = other.classId,
            overlapStart = start,
            overlapEnd = end,
        )
    }
}
