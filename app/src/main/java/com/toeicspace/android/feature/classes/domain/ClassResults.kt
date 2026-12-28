package com.toeicspace.android.feature.classes.domain

import com.toeicspace.android.core.common.AppResult
import java.time.Instant

enum class ResultStatus {
    NOT_STARTED,
    COMPLETED,
    LATE,
    OVERDUE,

    /** Done, but the teacher has not published the score. */
    PENDING,

    /** Files handed in, not graded yet or not published. */
    SUBMITTED,
}

/** A score as the student reads it: the percentage, and what it stands for. */
data class ResultScore(
    val percent: Double,
    /** Set for files graded by the teacher. */
    val points: Double? = null,
    val maxPoints: Double? = null,
    /** Set for a full test, out of 990. */
    val toeicScore: Int? = null,
    val correct: Int? = null,
    val total: Int? = null,
)

data class AssignmentResult(
    val assignmentId: String,
    val title: String,
    /** Null for a kind this version does not know. */
    val kind: AssignmentKind?,
    val dueAt: Instant?,
    val status: ResultStatus,
    val score: ResultScore?,
    val submittedAt: Instant?,
    val turnCount: Int,
)

data class AttemptRecord(
    val attemptId: String,
    val assignmentId: String,
    val title: String,
    val submittedAt: Instant,
    val isLate: Boolean,
    /** Null until the teacher publishes it. */
    val score: ResultScore?,
    val durationSeconds: Int,
)

data class ScorePoint(
    val at: Instant,
    val percent: Double,
)

data class ClassResults(
    /** Over published scores only; null before the first one. */
    val averagePercent: Double?,
    val assigned: Int,
    val completed: Int,
    val overdue: Int,
    /** Null before attendance is recorded. */
    val attendancePercent: Double?,
    val assignments: List<AssignmentResult>,
    /** Tests and practice sets, latest first. Files handed in are only in [assignments]. */
    val history: List<AttemptRecord>,
    /** Published scores, earliest first. */
    val trend: List<ScorePoint>,
) {
    val scoredCount: Int get() = assignments.count { it.score != null }
}

interface ClassResultsRepository {
    suspend fun getResults(classId: String): AppResult<ClassResults>
}
