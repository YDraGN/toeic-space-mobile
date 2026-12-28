package com.toeicspace.android.feature.classes.data.remote

import com.toeicspace.android.feature.classes.domain.AssignmentKind
import com.toeicspace.android.feature.classes.domain.AssignmentResult
import com.toeicspace.android.feature.classes.domain.AttemptRecord
import com.toeicspace.android.feature.classes.domain.ClassResults
import com.toeicspace.android.feature.classes.domain.ResultScore
import com.toeicspace.android.feature.classes.domain.ResultStatus
import com.toeicspace.android.feature.classes.domain.ScorePoint
import kotlinx.serialization.Serializable
import java.time.Instant

/** `StudentProgressDto`; scores the teacher has not published are left out by the server. */
@Serializable
internal data class ClassResultsDto(
    val summary: ResultSummaryDto,
    val assignments: List<ResultAssignmentDto> = emptyList(),
    val history: List<ResultAttemptDto> = emptyList(),
    val trend: List<ResultTrendDto> = emptyList(),
    val attendance: ResultAttendanceDto? = null,
)

@Serializable
internal data class ResultSummaryDto(
    val assigned: Int = 0,
    val completed: Int = 0,
    val overdue: Int = 0,
    val averagePercent: Double? = null,
    val cells: List<ResultCellDto> = emptyList(),
)

@Serializable
internal data class ResultCellDto(
    val assignmentId: String,
    val status: String,
    val scorePercent: Double? = null,
    val rawScore: Int? = null,
    val correct: Int? = null,
    val total: Int? = null,
    val submittedAt: String? = null,
    val attemptCount: Int = 0,
    val manualScore: Double? = null,
    val maxScore: Double? = null,
    val submissionCount: Int? = null,
)

@Serializable
internal data class ResultAssignmentDto(
    val id: String,
    val title: String,
    val kind: String,
    val dueAt: String? = null,
)

@Serializable
internal data class ResultAttemptDto(
    val attemptId: String,
    val assignmentId: String,
    val assignmentTitle: String,
    val submittedAt: String,
    val isLate: Boolean = false,
    val scoreVisible: Boolean = false,
    val scorePercent: Double? = null,
    val rawScore: Int? = null,
    val correct: Int? = null,
    val total: Int? = null,
    val durationSeconds: Int = 0,
)

@Serializable
internal data class ResultTrendDto(
    val at: String,
    val scorePercent: Double,
)

@Serializable
internal data class ResultAttendanceDto(
    val rate: Double? = null,
)

internal fun ClassResultsDto.toDomain(): ClassResults {
    val cells = summary.cells.associateBy { it.assignmentId }
    return ClassResults(
        averagePercent = summary.averagePercent,
        assigned = summary.assigned,
        completed = summary.completed,
        overdue = summary.overdue,
        attendancePercent = attendance?.rate,
        assignments = assignments.map { it.toDomain(cells[it.id]) },
        history = history.map { it.toDomain() },
        trend =
            trend.mapNotNull { point ->
                point.at.toInstantOrNull()?.let { ScorePoint(it, point.scorePercent) }
            },
    )
}

private fun ResultAssignmentDto.toDomain(cell: ResultCellDto?) =
    AssignmentResult(
        assignmentId = id,
        title = title,
        kind =
            when (kind) {
                "Test" -> AssignmentKind.TEST
                "PracticeSet" -> AssignmentKind.PRACTICE_SET
                "FileAssignment" -> AssignmentKind.FILE
                else -> null
            },
        dueAt = dueAt.toInstantOrNull(),
        status =
            when (cell?.status) {
                "Completed" -> ResultStatus.COMPLETED
                "Late" -> ResultStatus.LATE
                "Overdue" -> ResultStatus.OVERDUE
                "Pending" -> ResultStatus.PENDING
                "Submitted" -> ResultStatus.SUBMITTED
                else -> ResultStatus.NOT_STARTED
            },
        score =
            cell?.scorePercent?.let { percent ->
                ResultScore(
                    percent = percent,
                    points = cell.manualScore,
                    maxPoints = cell.maxScore,
                    toeicScore = cell.rawScore,
                    correct = cell.correct,
                    total = cell.total,
                )
            },
        submittedAt = cell?.submittedAt.toInstantOrNull(),
        turnCount = cell?.submissionCount ?: cell?.attemptCount ?: 0,
    )

private fun ResultAttemptDto.toDomain() =
    AttemptRecord(
        attemptId = attemptId,
        assignmentId = assignmentId,
        title = assignmentTitle,
        submittedAt = submittedAt.toInstantOrNull() ?: Instant.EPOCH,
        isLate = isLate,
        score =
            scorePercent?.takeIf { scoreVisible }?.let {
                ResultScore(percent = it, toeicScore = rawScore, correct = correct, total = total)
            },
        durationSeconds = durationSeconds,
    )
