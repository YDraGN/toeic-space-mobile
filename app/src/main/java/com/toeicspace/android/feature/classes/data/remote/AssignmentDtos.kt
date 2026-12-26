package com.toeicspace.android.feature.classes.data.remote

import com.toeicspace.android.feature.classes.domain.AssignmentAttempts
import com.toeicspace.android.feature.classes.domain.AssignmentAvailability
import com.toeicspace.android.feature.classes.domain.AssignmentFeedback
import com.toeicspace.android.feature.classes.domain.AssignmentFile
import com.toeicspace.android.feature.classes.domain.AssignmentKind
import com.toeicspace.android.feature.classes.domain.ClassAssignment
import com.toeicspace.android.feature.classes.domain.Submission
import com.toeicspace.android.feature.classes.domain.SubmissionGrade
import com.toeicspace.android.feature.classes.domain.SubmissionHistory
import com.toeicspace.android.feature.classes.domain.SubmissionStatus
import kotlinx.serialization.Serializable
import java.time.Instant

private const val DEFAULT_MAX_SCORE = 100.0

/** `StudentAssignmentDto`. */
@Serializable
data class StudentAssignmentDto(
    val id: String,
    val classId: String,
    val title: String,
    val instructions: String? = null,
    val kind: String,
    val questionCount: Int = 0,
    val durationMinutes: Int = 0,
    val availableFrom: String,
    val dueAt: String? = null,
    val closeAt: String? = null,
    val isOpen: Boolean = false,
    val maxAttempts: Int? = null,
    val hasSubmitted: Boolean = false,
    val maxScore: Double? = null,
    val availability: String? = null,
)

@Serializable
data class AssignmentFileDto(
    val id: String,
    val fileName: String,
    val sizeBytes: Long = 0,
)

@Serializable
data class AssignmentAttemptStatusDto(
    val maxAttempts: Int? = null,
    val usedAttempts: Int = 0,
    val remainingAttempts: Int? = null,
    val activeAttemptId: String? = null,
    val canResume: Boolean = false,
    val canStart: Boolean = false,
)

@Serializable
data class StartAssignmentAttemptDto(
    val attemptId: String,
)

@Serializable
data class AssignmentFeedbackDto(
    val text: String = "",
    val updatedAt: String? = null,
)

@Serializable
data class SubmissionGradeDto(
    val score: Double,
    val feedback: AssignmentFeedbackDto? = null,
)

@Serializable
data class SubmissionDto(
    val id: String,
    val version: Int,
    val submittedAt: String,
    val status: String? = null,
    val files: List<AssignmentFileDto> = emptyList(),
    val grade: SubmissionGradeDto? = null,
)

@Serializable
data class SubmissionHistoryDto(
    val maxAttempts: Int? = null,
    val usedAttempts: Int = 0,
    val remainingAttempts: Int? = null,
    val canSubmit: Boolean = false,
    val canUpload: Boolean = false,
    val status: String? = null,
    val versions: List<SubmissionDto> = emptyList(),
    val pendingFiles: List<AssignmentFileDto> = emptyList(),
    val isGradePublished: Boolean = false,
    val effectiveSubmissionId: String? = null,
    val maxScore: Double? = null,
)

@Serializable
data class SubmitFilesRequestDto(
    val requestId: String,
    val fileIds: List<String>,
)

@Serializable
data class AssignmentDownloadDto(
    val url: String,
)

/** Null for a kind this app version cannot open, so it is left out of the list. */
private fun String.toKind(): AssignmentKind? =
    when (lowercase()) {
        "test" -> AssignmentKind.TEST
        "practiceset" -> AssignmentKind.PRACTICE_SET
        "fileassignment" -> AssignmentKind.FILE
        else -> null
    }

private fun StudentAssignmentDto.toAvailability(): AssignmentAvailability =
    when (availability?.lowercase()) {
        "open" -> AssignmentAvailability.OPEN
        "notyetopen" -> AssignmentAvailability.NOT_YET_OPEN
        "closed" -> AssignmentAvailability.CLOSED
        else -> if (isOpen) AssignmentAvailability.OPEN else AssignmentAvailability.CLOSED
    }

private fun String?.toSubmissionStatus(): SubmissionStatus? =
    when (this?.lowercase()) {
        "notsubmitted" -> SubmissionStatus.NOT_SUBMITTED
        "submitted" -> SubmissionStatus.SUBMITTED
        "late" -> SubmissionStatus.LATE
        "overdue" -> SubmissionStatus.OVERDUE
        else -> null
    }

internal fun StudentAssignmentDto.toDomain(): ClassAssignment? {
    val kind = kind.toKind() ?: return null
    return ClassAssignment(
        id = id,
        classId = classId,
        title = title,
        instructions = instructions?.trim()?.takeIf(String::isNotEmpty),
        kind = kind,
        questionCount = questionCount,
        durationMinutes = durationMinutes,
        availableFrom = availableFrom.toInstantOrNull() ?: Instant.EPOCH,
        dueAt = dueAt?.toInstantOrNull(),
        closeAt = closeAt?.toInstantOrNull(),
        availability = toAvailability(),
        maxAttempts = maxAttempts,
        hasSubmitted = hasSubmitted,
        maxScore = maxScore,
    )
}

internal fun AssignmentFileDto.toDomain() = AssignmentFile(id, fileName, sizeBytes)

internal fun AssignmentAttemptStatusDto.toDomain() =
    AssignmentAttempts(
        maxAttempts = maxAttempts,
        used = usedAttempts,
        remaining = remainingAttempts,
        activeAttemptId = activeAttemptId,
        canResume = canResume && activeAttemptId != null,
        canStart = canStart,
    )

internal fun AssignmentFeedbackDto.toDomain(): AssignmentFeedback? =
    text.trim().takeIf(String::isNotEmpty)?.let {
        AssignmentFeedback(it, updatedAt?.toInstantOrNull())
    }

private fun SubmissionDto.toDomain(showGrade: Boolean) =
    Submission(
        id = id,
        version = version,
        submittedAt = submittedAt.toInstantOrNull() ?: Instant.EPOCH,
        isLate = status.toSubmissionStatus() == SubmissionStatus.LATE,
        files = files.map { it.toDomain() },
        grade =
            grade?.takeIf { showGrade }?.let {
                SubmissionGrade(it.score, it.feedback?.toDomain()?.text)
            },
    )

internal fun SubmissionHistoryDto.toDomain() =
    SubmissionHistory(
        maxAttempts = maxAttempts,
        used = usedAttempts,
        remaining = remainingAttempts,
        canSubmit = canSubmit,
        canUpload = canUpload,
        status = status.toSubmissionStatus(),
        versions = versions.map { it.toDomain(isGradePublished) }.sortedByDescending { it.version },
        pendingFiles = pendingFiles.map { it.toDomain() },
        officialSubmissionId = effectiveSubmissionId.takeIf { isGradePublished },
        maxScore = maxScore ?: DEFAULT_MAX_SCORE,
    )
