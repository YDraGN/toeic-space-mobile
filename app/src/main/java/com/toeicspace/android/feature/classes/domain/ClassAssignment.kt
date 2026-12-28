package com.toeicspace.android.feature.classes.domain

import java.time.Instant

/** A mock test or practice set taken in the app, or files handed in. */
enum class AssignmentKind {
    TEST,
    PRACTICE_SET,
    FILE,
}

enum class AssignmentAvailability {
    NOT_YET_OPEN,
    OPEN,
    CLOSED,
}

/** Published work of a class, as its student sees it. */
data class ClassAssignment(
    val id: String,
    val classId: String,
    val title: String,
    val instructions: String?,
    val kind: AssignmentKind,
    val questionCount: Int,
    val durationMinutes: Int,
    val availableFrom: Instant,
    /** Work handed in later than this is accepted, but marked late. */
    val dueAt: Instant?,
    /** Nothing is accepted after this. */
    val closeAt: Instant?,
    val availability: AssignmentAvailability,
    val maxAttempts: Int?,
    val hasSubmitted: Boolean,
    val maxScore: Double?,
) {
    fun isOverdue(now: Instant): Boolean =
        !hasSubmitted && availability == AssignmentAvailability.OPEN && dueAt?.isBefore(now) == true
}

/** What to do first: open work by deadline, then work to come, then what is handed in or closed. */
fun List<ClassAssignment>.sortedForStudent(): List<ClassAssignment> {
    val (todo, rest) =
        partition { !it.hasSubmitted && it.availability == AssignmentAvailability.OPEN }
    val (upcoming, finished) =
        rest.partition { it.availability == AssignmentAvailability.NOT_YET_OPEN }
    return todo.sortedBy { it.dueAt ?: Instant.MAX } +
        upcoming.sortedBy { it.availableFrom } +
        finished.sortedByDescending { it.dueAt ?: it.availableFrom }
}

data class AssignmentFile(
    val id: String,
    val name: String,
    val sizeBytes: Long,
)

data class AssignmentFeedback(
    val text: String,
    val updatedAt: Instant?,
)

/** The student's turns at a test or practice assignment. */
data class AssignmentAttempts(
    val maxAttempts: Int?,
    val used: Int,
    val remaining: Int?,
    val activeAttemptId: String?,
    val canResume: Boolean,
    val canStart: Boolean,
)

enum class SubmissionStatus {
    NOT_SUBMITTED,
    SUBMITTED,
    LATE,
    OVERDUE,
}

data class SubmissionGrade(
    val score: Double,
    val feedback: String?,
)

/** One version handed in. [grade] is only there for the official one, once published. */
data class Submission(
    val id: String,
    val version: Int,
    val submittedAt: Instant,
    val isLate: Boolean,
    val files: List<AssignmentFile>,
    val grade: SubmissionGrade?,
)

/** Everything handed in for a file assignment, and the files uploaded but not handed in yet. */
data class SubmissionHistory(
    val maxAttempts: Int?,
    val used: Int,
    val remaining: Int?,
    val canSubmit: Boolean,
    val canUpload: Boolean,
    val status: SubmissionStatus?,
    val versions: List<Submission>,
    val pendingFiles: List<AssignmentFile>,
    val officialSubmissionId: String?,
    val maxScore: Double,
) {
    /** The mark that counts; null until the teacher publishes one. */
    val officialGrade: SubmissionGrade?
        get() = versions.firstOrNull { it.id == officialSubmissionId }?.grade
}

/** A file the student chose on the device; [uri] is a content URI. */
data class PickedFile(
    val uri: String,
    val name: String,
    val sizeBytes: Long,
)

enum class FileProblem {
    UNSUPPORTED,
    EMPTY,
    TOO_LARGE,
}

/** The limits Classroom enforces on files handed in. */
object AssignmentLimits {
    const val MAX_FILE_BYTES = 500L * 1024 * 1024
    const val MAX_FILES = 10

    val MimeTypeByExtension =
        mapOf(
            "pdf" to "application/pdf",
            "doc" to "application/msword",
            "docx" to "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "xls" to "application/vnd.ms-excel",
            "xlsx" to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "ppt" to "application/vnd.ms-powerpoint",
            "pptx" to "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "jpg" to "image/jpeg",
            "jpeg" to "image/jpeg",
            "png" to "image/png",
            "webp" to "image/webp",
            "gif" to "image/gif",
            "mp3" to "audio/mpeg",
            "m4a" to "audio/mp4",
            "wav" to "audio/wav",
            "ogg" to "audio/ogg",
            "webm" to "audio/webm",
        )
}

/** Why Classroom would refuse the file, so it is not uploaded for nothing. */
fun PickedFile.problem(
    extensions: Set<String> = AssignmentLimits.MimeTypeByExtension.keys,
    maxBytes: Long = AssignmentLimits.MAX_FILE_BYTES,
): FileProblem? =
    when {
        name.substringAfterLast('.', "").lowercase() !in extensions -> FileProblem.UNSUPPORTED
        sizeBytes <= 0 -> FileProblem.EMPTY
        sizeBytes > maxBytes -> FileProblem.TOO_LARGE
        else -> null
    }
