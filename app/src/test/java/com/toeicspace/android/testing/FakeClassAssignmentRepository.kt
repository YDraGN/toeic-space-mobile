package com.toeicspace.android.testing

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.classes.domain.AssignmentAttempts
import com.toeicspace.android.feature.classes.domain.AssignmentAvailability
import com.toeicspace.android.feature.classes.domain.AssignmentFeedback
import com.toeicspace.android.feature.classes.domain.AssignmentFile
import com.toeicspace.android.feature.classes.domain.AssignmentKind
import com.toeicspace.android.feature.classes.domain.ClassAssignment
import com.toeicspace.android.feature.classes.domain.ClassAssignmentRepository
import com.toeicspace.android.feature.classes.domain.PickedFile
import com.toeicspace.android.feature.classes.domain.SubmissionHistory
import com.toeicspace.android.feature.classes.domain.SubmissionStatus
import kotlinx.coroutines.CompletableDeferred
import java.time.Instant

/** Uploading adds a pending file and submitting empties them, as the server does. */
class FakeClassAssignmentRepository : ClassAssignmentRepository {
    var assignments: AppResult<List<ClassAssignment>> = AppResult.Success(emptyList())
    var attempts: AppResult<AssignmentAttempts> = AppResult.Failure(AppError.Unknown)
    var startResult: AppResult<String> = AppResult.Success("t-new")
    var feedback: AssignmentFeedback? = null
    var history = testHistory()
    var pickedFile: PickedFile? = PickedFile("content://f", "bai-lam.pdf", 100)
    var submitResult: AppResult<Unit> = AppResult.Success(Unit)

    /** Set it to keep an upload running until it completes. */
    var uploadGate: CompletableDeferred<Unit>? = null

    val uploads = mutableListOf<PickedFile>()
    val submits = mutableListOf<Pair<String, List<String>>>()
    var startCalls = 0
    var submissionCalls = 0

    /** Takes the place of [assignments] for the classes in it. */
    var assignmentsByClass: Map<String, AppResult<List<ClassAssignment>>> = emptyMap()

    override suspend fun getAssignments(classId: String) =
        assignmentsByClass[classId] ?: assignments

    override suspend fun getAssignment(
        classId: String,
        assignmentId: String,
    ): AppResult<ClassAssignment> =
        when (val result = assignments) {
            is AppResult.Failure -> result
            is AppResult.Success ->
                result.data.firstOrNull { it.id == assignmentId }?.let { AppResult.Success(it) }
                    ?: AppResult.Failure(AppError.Server("ASSIGNMENT_NOT_FOUND", status = 404))
        }

    override suspend fun getAttachments(
        classId: String,
        assignmentId: String,
    ) = AppResult.Success(emptyList<AssignmentFile>())

    override suspend fun getAttempts(
        classId: String,
        assignmentId: String,
    ) = attempts

    override suspend fun startAttempt(
        classId: String,
        assignmentId: String,
    ): AppResult<String> {
        startCalls++
        return startResult
    }

    override suspend fun getFeedback(
        classId: String,
        assignmentId: String,
    ) = AppResult.Success(feedback)

    override suspend fun getSubmissions(
        classId: String,
        assignmentId: String,
    ): AppResult<SubmissionHistory> {
        submissionCalls++
        return AppResult.Success(history)
    }

    override suspend fun describeFile(uri: String) = pickedFile

    override suspend fun uploadFile(
        classId: String,
        assignmentId: String,
        file: PickedFile,
        onProgress: (Float) -> Unit,
    ): AppResult<Unit> {
        onProgress(HALF)
        uploadGate?.await()
        uploads += file
        val added = AssignmentFile("p${uploads.size}", file.name, file.sizeBytes)
        history = history.copy(pendingFiles = history.pendingFiles + added)
        return AppResult.Success(Unit)
    }

    override suspend fun removeFile(
        classId: String,
        assignmentId: String,
        fileId: String,
    ): AppResult<Unit> {
        history = history.copy(pendingFiles = history.pendingFiles.filterNot { it.id == fileId })
        return AppResult.Success(Unit)
    }

    override suspend fun submit(
        classId: String,
        assignmentId: String,
        requestId: String,
        fileIds: List<String>,
    ): AppResult<Unit> {
        submits += requestId to fileIds
        if (submitResult is AppResult.Success) history = history.copy(pendingFiles = emptyList())
        return submitResult
    }

    override suspend fun getDownloadUrl(
        classId: String,
        assignmentId: String,
        fileId: String,
    ) = AppResult.Success("https://files.test/$fileId")

    private companion object {
        const val HALF = 0.5f
    }
}

fun testHistory() =
    SubmissionHistory(
        maxAttempts = null,
        used = 0,
        remaining = null,
        canSubmit = true,
        canUpload = true,
        status = SubmissionStatus.NOT_SUBMITTED,
        versions = emptyList(),
        pendingFiles = emptyList(),
        officialSubmissionId = null,
        maxScore = 100.0,
    )

fun testAssignment(
    id: String,
    kind: AssignmentKind = AssignmentKind.FILE,
    availability: AssignmentAvailability = AssignmentAvailability.OPEN,
    dueAt: String? = null,
    hasSubmitted: Boolean = false,
) = ClassAssignment(
    id = id,
    classId = "c1",
    title = "Assignment $id",
    instructions = null,
    kind = kind,
    questionCount = 30,
    durationMinutes = 25,
    availableFrom = Instant.parse("2026-12-01T00:00:00Z"),
    dueAt = dueAt?.let(Instant::parse),
    closeAt = null,
    availability = availability,
    maxAttempts = null,
    hasSubmitted = hasSubmitted,
    maxScore = null,
)
