package com.toeicspace.android.testing

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.classes.domain.AttendanceRecord
import com.toeicspace.android.feature.classes.domain.AttendanceStatus
import com.toeicspace.android.feature.classes.domain.ClassSession
import com.toeicspace.android.feature.classes.domain.ClassSessionRepository
import com.toeicspace.android.feature.classes.domain.InstantMeeting
import com.toeicspace.android.feature.classes.domain.MeetStatus
import com.toeicspace.android.feature.classes.domain.ScheduleConflict
import com.toeicspace.android.feature.classes.domain.SessionMode
import com.toeicspace.android.feature.classes.domain.SessionStatus
import java.time.Instant

class FakeClassSessionRepository : ClassSessionRepository {
    var sessions: AppResult<List<ClassSession>> = AppResult.Success(emptyList())
    var attendance: AppResult<List<AttendanceRecord>> = AppResult.Success(emptyList())
    var meetStatus: AppResult<MeetStatus> = AppResult.Failure(AppError.Unknown)
    var meetLink: AppResult<String> = AppResult.Failure(AppError.Unknown)
    var conflicts: AppResult<List<ScheduleConflict>> = AppResult.Success(emptyList())
    var instantMeeting: AppResult<InstantMeeting?> = AppResult.Success(null)
    var cachedSessionList: List<ClassSession>? = null
    var cachedAttendanceList: List<AttendanceRecord>? = null

    var sessionCalls = 0
        private set
    var meetStatusCalls = 0
        private set
    var meetLinkCalls = 0
        private set
    var instantMeetingCalls = 0
        private set
    var lastMeetSessionId: String? = null
        private set
    var lastRange: Pair<Instant, Instant>? = null
        private set
    var lastConflictRange: Pair<Instant, Instant>? = null
        private set

    override suspend fun getSessions(
        classId: String,
        from: Instant,
        to: Instant,
    ): AppResult<List<ClassSession>> {
        sessionCalls++
        lastRange = from to to
        return sessions
    }

    override suspend fun cachedSessions(classId: String): List<ClassSession>? = cachedSessionList

    override suspend fun getMyAttendance(): AppResult<List<AttendanceRecord>> = attendance

    override suspend fun cachedAttendance(): List<AttendanceRecord>? = cachedAttendanceList

    override suspend fun getMeetStatus(sessionId: String): AppResult<MeetStatus> {
        meetStatusCalls++
        lastMeetSessionId = sessionId
        return meetStatus
    }

    override suspend fun getMeetLink(sessionId: String): AppResult<String> {
        meetLinkCalls++
        lastMeetSessionId = sessionId
        return meetLink
    }

    override suspend fun getActiveInstantMeeting(classId: String): AppResult<InstantMeeting?> {
        instantMeetingCalls++
        return instantMeeting
    }

    override suspend fun getScheduleConflicts(
        from: Instant,
        to: Instant,
    ): AppResult<List<ScheduleConflict>> {
        lastConflictRange = from to to
        return conflicts
    }
}

/** A 90-minute session starting [startAt]. */
fun testSession(
    id: String,
    startAt: Instant,
    mode: SessionMode = SessionMode.ONLINE,
    status: SessionStatus = SessionStatus.SCHEDULED,
    classId: String = "c1",
) = ClassSession(
    id = id,
    classId = classId,
    teacherId = "t1",
    title = "Session $id",
    description = null,
    isMakeup = false,
    startAt = startAt,
    endAt = startAt.plusSeconds(90 * 60),
    mode = mode,
    roomName = null,
    centerName = null,
    status = status,
    cancellationReason = null,
)

fun testRecord(
    sessionId: String,
    status: AttendanceStatus,
) = AttendanceRecord(
    id = "r-$sessionId",
    sessionId = sessionId,
    status = status,
    note = null,
    recordedAt = null,
)
