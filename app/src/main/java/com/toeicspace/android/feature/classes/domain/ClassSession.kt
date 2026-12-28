package com.toeicspace.android.feature.classes.domain

import java.time.Instant

/** Where a session stands in Classroom. Scheduled sessions can still be cancelled. */
enum class SessionStatus {
    SCHEDULED,
    COMPLETED,
    CANCELLED,
}

enum class SessionMode {
    ONLINE,
    OFFLINE,
}

/**
 * One session of a class (`SessionView` from Classroom), generated from the admin's schedule or
 * added by hand. Times are instants; the screens show them in the device's time zone, as the web
 * app shows them in the browser's.
 */
data class ClassSession(
    val id: String,
    val classId: String,
    val teacherId: String?,
    val title: String,
    val description: String?,
    /** A make-up session ("Học bù") rather than a regular one. */
    val isMakeup: Boolean,
    val startAt: Instant,
    val endAt: Instant,
    /** Null for a mode this app version does not know. */
    val mode: SessionMode?,
    val roomName: String?,
    val centerName: String?,
    /** Null for a status this app version does not know; such a session shows no tag. */
    val status: SessionStatus?,
    val cancellationReason: String?,
) {
    val isOnline: Boolean get() = mode == SessionMode.ONLINE

    /** Only a scheduled online session can have a Meet room a student may join. */
    val hasMeet: Boolean get() = isOnline && status == SessionStatus.SCHEDULED

    /** Not over yet at [now] (it may already be running). */
    fun isUpcoming(now: Instant): Boolean = endAt.isAfter(now)

    fun isRunning(now: Instant): Boolean = !startAt.isAfter(now) && endAt.isAfter(now)
}

/** What the teacher recorded for the student in one session. */
enum class AttendanceStatus {
    PRESENT,
    LATE,
    ABSENT,
    EXCUSED,
}

/** One attendance record of the signed-in student. Unrecorded sessions have no record at all. */
data class AttendanceRecord(
    val id: String,
    val sessionId: String,
    val status: AttendanceStatus,
    val note: String?,
    val recordedAt: Instant?,
)

/** The state of a session's Google Meet room, as Classroom reports it to a student. */
enum class MeetState {
    /** The room exists; [MeetStatus.canJoin] says whether it is open for the student right now. */
    READY,

    /** Waiting for the system to create the room. */
    PENDING,

    /** The room is being created at Google. */
    PROVISIONING,

    /** The teacher has not connected Google Meet yet. */
    NEEDS_CONNECTION,

    /** The room could not be created. */
    FAILED,

    /** Not an active online session any more (offline, cancelled or completed). */
    INACTIVE,

    /** A state this app version does not know. */
    UNKNOWN,
}

data class MeetStatus(
    val state: MeetState,
    /** True only inside the join window (shortly before the start until shortly after the end). */
    val canJoin: Boolean,
)

/** An online meeting the teacher opened outside the schedule and has not ended yet. */
data class InstantMeeting(
    val id: String,
    val startedAt: Instant?,
    /** Null when Classroom sent no valid Google Meet link, so there is nothing safe to open. */
    val joinUrl: String?,
)

/** Two of the student's sessions overlap: [sessionId] of [classId] and one of another class. */
data class ScheduleConflict(
    val classId: String,
    val sessionId: String,
    val otherSessionId: String,
    val otherClassId: String,
    val overlapStart: Instant,
    val overlapEnd: Instant,
)
