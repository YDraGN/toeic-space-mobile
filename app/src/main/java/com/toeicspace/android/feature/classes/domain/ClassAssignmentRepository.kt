package com.toeicspace.android.feature.classes.domain

import com.toeicspace.android.core.common.AppResult

/** The work given to the student's classes: tests and practice sets to take, files to hand in. */
interface ClassAssignmentRepository {
    suspend fun getAssignments(classId: String): AppResult<List<ClassAssignment>>

    /** Fails with a 404 server error when the class no longer lists the assignment. */
    suspend fun getAssignment(
        classId: String,
        assignmentId: String,
    ): AppResult<ClassAssignment>

    /** The teacher's instruction files. */
    suspend fun getAttachments(
        classId: String,
        assignmentId: String,
    ): AppResult<List<AssignmentFile>>

    // region Tests and practice sets

    suspend fun getAttempts(
        classId: String,
        assignmentId: String,
    ): AppResult<AssignmentAttempts>

    /** Starts a new attempt and returns its id, to open in the exam player. */
    suspend fun startAttempt(
        classId: String,
        assignmentId: String,
    ): AppResult<String>

    /** The teacher's comment, or null when there is none. */
    suspend fun getFeedback(
        classId: String,
        assignmentId: String,
    ): AppResult<AssignmentFeedback?>

    // endregion

    // region Files

    suspend fun getSubmissions(
        classId: String,
        assignmentId: String,
    ): AppResult<SubmissionHistory>

    /** Name and size of a chosen file, or null when it cannot be read. */
    suspend fun describeFile(uri: String): PickedFile?

    /** Uploads a file without handing it in. [onProgress] gets 0..1, from any thread. */
    suspend fun uploadFile(
        classId: String,
        assignmentId: String,
        file: PickedFile,
        onProgress: (Float) -> Unit,
    ): AppResult<Unit>

    suspend fun removeFile(
        classId: String,
        assignmentId: String,
        fileId: String,
    ): AppResult<Unit>

    /** Hands in uploaded files. Repeating a [requestId] with the same files hands in only once. */
    suspend fun submit(
        classId: String,
        assignmentId: String,
        requestId: String,
        fileIds: List<String>,
    ): AppResult<Unit>

    /** A link to the file that works for a few minutes. */
    suspend fun getDownloadUrl(
        classId: String,
        assignmentId: String,
        fileId: String,
    ): AppResult<String>

    // endregion
}
