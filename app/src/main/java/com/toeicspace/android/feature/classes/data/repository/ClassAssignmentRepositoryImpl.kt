package com.toeicspace.android.feature.classes.data.repository

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.map
import com.toeicspace.android.core.network.safeApiCall
import com.toeicspace.android.feature.classes.data.AssignmentFileReader
import com.toeicspace.android.feature.classes.data.remote.AssignmentApiService
import com.toeicspace.android.feature.classes.data.remote.AssignmentUploadApiService
import com.toeicspace.android.feature.classes.data.remote.SubmitFilesRequestDto
import com.toeicspace.android.feature.classes.data.remote.toDomain
import com.toeicspace.android.feature.classes.domain.AssignmentAttempts
import com.toeicspace.android.feature.classes.domain.AssignmentFeedback
import com.toeicspace.android.feature.classes.domain.AssignmentFile
import com.toeicspace.android.feature.classes.domain.ClassAssignment
import com.toeicspace.android.feature.classes.domain.ClassAssignmentRepository
import com.toeicspace.android.feature.classes.domain.PickedFile
import com.toeicspace.android.feature.classes.domain.SubmissionHistory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okio.Buffer
import okio.BufferedSink
import okio.source
import retrofit2.HttpException
import javax.inject.Inject

private const val HTTP_NOT_FOUND = 404
private const val CHUNK_BYTES = 64L * 1024
private const val PERCENT = 100

/** Streams the picked file, so its size does not matter to memory; can be sent again on a 401. */
private class PickedFileBody(
    private val file: PickedFile,
    private val reader: AssignmentFileReader,
    private val onProgress: (Float) -> Unit,
) : RequestBody() {
    // The server settles the type from the file extension.
    override fun contentType(): MediaType = "application/octet-stream".toMediaType()

    override fun contentLength(): Long = file.sizeBytes

    override fun writeTo(sink: BufferedSink) {
        reader.open(file.uri).source().use { source ->
            val chunk = Buffer()
            var sent = 0L
            var reported = -1L
            var read = source.read(chunk, CHUNK_BYTES)
            while (read != -1L) {
                sink.write(chunk, read)
                sent += read
                val percent = sent * PERCENT / file.sizeBytes
                if (percent != reported) {
                    reported = percent
                    onProgress(percent / PERCENT.toFloat())
                }
                read = source.read(chunk, CHUNK_BYTES)
            }
        }
    }
}

internal class ClassAssignmentRepositoryImpl
    @Inject
    constructor(
        private val api: AssignmentApiService,
        private val uploadApi: AssignmentUploadApiService,
        private val fileReader: AssignmentFileReader,
        private val json: Json,
    ) : ClassAssignmentRepository {
        override suspend fun getAssignments(classId: String): AppResult<List<ClassAssignment>> =
            load { api.getAssignments(classId) }.map { list -> list.mapNotNull { it.toDomain() } }

        // The student API has no single assignment, only the list of a class.
        override suspend fun getAssignment(
            classId: String,
            assignmentId: String,
        ): AppResult<ClassAssignment> =
            when (val result = getAssignments(classId)) {
                is AppResult.Failure -> result
                is AppResult.Success ->
                    result.data
                        .firstOrNull { it.id == assignmentId }
                        ?.let { AppResult.Success(it) }
                        ?: AppResult.Failure(
                            AppError.Server("ASSIGNMENT_NOT_FOUND", HTTP_NOT_FOUND),
                        )
            }

        override suspend fun getAttachments(
            classId: String,
            assignmentId: String,
        ): AppResult<List<AssignmentFile>> =
            load { api.getAttachments(classId, assignmentId) }
                .map { files -> files.map { it.toDomain() } }

        override suspend fun getAttempts(
            classId: String,
            assignmentId: String,
        ): AppResult<AssignmentAttempts> =
            load { api.getAttemptStatus(classId, assignmentId) }.map { it.toDomain() }

        override suspend fun startAttempt(
            classId: String,
            assignmentId: String,
        ): AppResult<String> =
            safeApiCall(json) { api.startAttempt(classId, assignmentId).attemptId }

        override suspend fun getFeedback(
            classId: String,
            assignmentId: String,
        ): AppResult<AssignmentFeedback?> =
            load {
                val response = api.getFeedback(classId, assignmentId)
                if (!response.isSuccessful) throw HttpException(response)
                response.body()?.toDomain()
            }

        override suspend fun getSubmissions(
            classId: String,
            assignmentId: String,
        ): AppResult<SubmissionHistory> =
            load { api.getSubmissions(classId, assignmentId) }.map { it.toDomain() }

        override suspend fun describeFile(uri: String): PickedFile? =
            withContext(Dispatchers.IO) { fileReader.describe(uri) }

        override suspend fun uploadFile(
            classId: String,
            assignmentId: String,
            file: PickedFile,
            onProgress: (Float) -> Unit,
        ): AppResult<Unit> {
            val body = PickedFileBody(file, fileReader, onProgress)
            val part = MultipartBody.Part.createFormData("file", file.name, body)
            return safeApiCall(json) { uploadApi.uploadFile(classId, assignmentId, part) }.map { }
        }

        override suspend fun removeFile(
            classId: String,
            assignmentId: String,
            fileId: String,
        ): AppResult<Unit> = safeApiCall(json) { api.removeFile(classId, assignmentId, fileId) }

        override suspend fun submit(
            classId: String,
            assignmentId: String,
            requestId: String,
            fileIds: List<String>,
        ): AppResult<Unit> =
            safeApiCall(json) {
                api.submit(classId, assignmentId, SubmitFilesRequestDto(requestId, fileIds))
            }.map { }

        override suspend fun getDownloadUrl(
            classId: String,
            assignmentId: String,
            fileId: String,
        ): AppResult<String> =
            safeApiCall(json) { api.getDownloadUrl(classId, assignmentId, fileId).url }

        private suspend fun <T> load(call: suspend () -> T): AppResult<T> =
            withLoadTimeout(CLASS_LOAD_TIMEOUT) { safeApiCall(json, call) }
    }
