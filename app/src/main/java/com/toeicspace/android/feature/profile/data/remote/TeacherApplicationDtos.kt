package com.toeicspace.android.feature.profile.data.remote

import com.toeicspace.android.feature.classes.data.remote.toInstantOrNull
import com.toeicspace.android.feature.profile.domain.TeacherApplication
import com.toeicspace.android.feature.profile.domain.TeacherApplicationStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `MyTeacherApplicationDto`. */
@Serializable
data class MyTeacherApplicationDto(
    val open: Boolean,
    val isTeacher: Boolean,
    val instructions: String? = null,
    val status: TeacherApplicationStatusDto? = null,
    val reviewNote: String? = null,
    val submittedAt: String? = null,
)

/** An unknown status fails the call: reading it as "never applied" would offer the form again. */
@Serializable
enum class TeacherApplicationStatusDto(
    val domain: TeacherApplicationStatus,
) {
    @SerialName("Pending")
    PENDING(TeacherApplicationStatus.PENDING),

    @SerialName("Approved")
    APPROVED(TeacherApplicationStatus.APPROVED),

    @SerialName("Rejected")
    REJECTED(TeacherApplicationStatus.REJECTED),
}

/** `ApplyForTeachingRequest`. */
@Serializable
data class ApplyForTeachingRequestDto(
    val statement: String,
)

internal fun MyTeacherApplicationDto.toDomain() =
    TeacherApplication(
        isOpen = open,
        isTeacher = isTeacher,
        instructions = instructions?.trim()?.ifEmpty { null },
        status = status?.domain,
        reviewNote = reviewNote?.trim()?.ifEmpty { null },
        submittedAt = submittedAt.toInstantOrNull(),
    )
