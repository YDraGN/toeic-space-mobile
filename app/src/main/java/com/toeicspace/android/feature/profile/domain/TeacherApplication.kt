package com.toeicspace.android.feature.profile.domain

import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.auth.domain.FieldError
import java.time.Instant

enum class TeacherApplicationStatus {
    PENDING,
    APPROVED,
    REJECTED,
}

/** Whether the account may become a teacher, and how its latest application is doing. */
data class TeacherApplication(
    /** An administrator can stop taking new applications. */
    val isOpen: Boolean,
    /** The account's role right now, which may be newer than the one in the session. */
    val isTeacher: Boolean,
    /** What the administrators ask applicants to write, when they set it. */
    val instructions: String? = null,
    /** Null when the account never applied. */
    val status: TeacherApplicationStatus? = null,
    /** Always given with a rejection, optional with an approval. */
    val reviewNote: String? = null,
    val submittedAt: Instant? = null,
)

/** Client-side copy of the Identity `ApplyForTeachingValidator`. */
object TeacherStatementValidator {
    const val MAX_LENGTH = 1500

    fun validate(statement: String): FieldError? =
        when {
            statement.isBlank() -> FieldError.Required
            statement.trim().length > MAX_LENGTH -> FieldError.TooLong
            else -> null
        }
}

interface TeacherApplicationRepository {
    suspend fun getMyApplication(): AppResult<TeacherApplication>

    /** One application can wait at a time; a rejected applicant may send a new one. */
    suspend fun apply(statement: String): AppResult<Unit>
}
