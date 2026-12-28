package com.toeicspace.android.feature.classes.domain

import com.toeicspace.android.core.common.AppResult
import java.time.Instant

/**
 * Sessions, Meet rooms, attendance and schedule conflicts of the signed-in student. The last
 * sessions and attendance loaded are kept in memory for the same account, so the class page can
 * show them at once and keep showing them offline.
 */
interface ClassSessionRepository {
    /** The class's sessions overlapping [from]..[to] (at most 366 days apart), earliest first. */
    suspend fun getSessions(
        classId: String,
        from: Instant,
        to: Instant,
    ): AppResult<List<ClassSession>>

    /** The sessions last loaded for [classId] on the current account, or null when there are none. */
    suspend fun cachedSessions(classId: String): List<ClassSession>?

    /** Every attendance record of the student, in all classes, most recently recorded first. */
    suspend fun getMyAttendance(): AppResult<List<AttendanceRecord>>

    suspend fun cachedAttendance(): List<AttendanceRecord>?

    suspend fun getMeetStatus(sessionId: String): AppResult<MeetStatus>

    /** Fails with a 403 server error when the room is not open for the student right now. */
    suspend fun getMeetLink(sessionId: String): AppResult<String>

    /** The meeting open in the class right now; success with null when there is none. */
    suspend fun getActiveInstantMeeting(classId: String): AppResult<InstantMeeting?>

    /** Overlapping sessions of the student between [from] and [to], in any classes. */
    suspend fun getScheduleConflicts(
        from: Instant,
        to: Instant,
    ): AppResult<List<ScheduleConflict>>
}
