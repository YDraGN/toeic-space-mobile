package com.toeicspace.android.feature.classes.data.remote

import com.toeicspace.android.feature.classes.domain.AttendanceSummary
import com.toeicspace.android.feature.classes.domain.SessionStatus
import com.toeicspace.android.feature.classes.domain.StudyOverview
import kotlinx.serialization.Serializable

/** `StudentPortalOverviewDto`. */
@Serializable
internal data class StudyOverviewDto(
    val enrolledClasses: List<OverviewClassDto> = emptyList(),
    val upcomingSessions: List<OverviewSessionDto> = emptyList(),
    val attendanceSummary: OverviewAttendanceDto = OverviewAttendanceDto(),
)

@Serializable
internal data class OverviewClassDto(
    val classId: String,
    val code: String,
    val name: String,
    val status: String? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val teacherName: String? = null,
)

@Serializable
internal data class OverviewSessionDto(
    val sessionId: String,
    val classId: String,
    val title: String? = null,
    val startAt: String,
    val endAt: String,
    val mode: String? = null,
    val roomName: String? = null,
    val status: String? = null,
)

@Serializable
internal data class OverviewAttendanceDto(
    val presentCount: Int = 0,
    val lateCount: Int = 0,
    val absentCount: Int = 0,
    val excusedCount: Int = 0,
)

internal fun StudyOverviewDto.toDomain() =
    StudyOverview(
        classes = enrolledClasses.map { it.toDomain() },
        sessions =
            upcomingSessions
                .mapNotNull { it.toDomainOrNull() }
                .filter { it.status != SessionStatus.CANCELLED }
                .sortedBy { it.startAt },
        attendance =
            AttendanceSummary(
                present = attendanceSummary.presentCount,
                late = attendanceSummary.lateCount,
                absent = attendanceSummary.absentCount,
                excused = attendanceSummary.excusedCount,
            ),
    )

private fun OverviewClassDto.toDomain() =
    StudentClassDto(
        id = classId,
        code = code,
        name = name,
        status = status,
        startDate = startDate,
        endDate = endDate,
        teacherName = teacherName,
    ).toDomain()

private fun OverviewSessionDto.toDomainOrNull() =
    ClassSessionDto(
        id = sessionId,
        classId = classId,
        title = title,
        startAt = startAt,
        endAt = endAt,
        mode = mode,
        roomName = roomName,
        status = status,
    ).toDomainOrNull()
