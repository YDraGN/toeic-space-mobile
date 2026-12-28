package com.toeicspace.android.feature.classes.data.remote

import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

private const val BASE = "classroom/api/v1/classes/me/enrolled/{classId}/assignments"

/** Classroom service: published assignments of a class the caller is enrolled in. */
interface AssignmentApiService {
    @GET(BASE)
    suspend fun getAssignments(
        @Path("classId") classId: String,
    ): List<StudentAssignmentDto>

    @GET("$BASE/{id}/attachments")
    suspend fun getAttachments(
        @Path("classId") classId: String,
        @Path("id") assignmentId: String,
    ): List<AssignmentFileDto>

    @GET("$BASE/{id}/attempts/status")
    suspend fun getAttemptStatus(
        @Path("classId") classId: String,
        @Path("id") assignmentId: String,
    ): AssignmentAttemptStatusDto

    @POST("$BASE/{id}/attempts")
    suspend fun startAttempt(
        @Path("classId") classId: String,
        @Path("id") assignmentId: String,
    ): StartAssignmentAttemptDto

    /** 204 without a body when the teacher left no comment. */
    @GET("$BASE/{id}/feedback")
    suspend fun getFeedback(
        @Path("classId") classId: String,
        @Path("id") assignmentId: String,
    ): Response<AssignmentFeedbackDto>

    @GET("$BASE/{id}/submissions")
    suspend fun getSubmissions(
        @Path("classId") classId: String,
        @Path("id") assignmentId: String,
    ): SubmissionHistoryDto

    @POST("$BASE/{id}/submissions")
    suspend fun submit(
        @Path("classId") classId: String,
        @Path("id") assignmentId: String,
        @Body body: SubmitFilesRequestDto,
    ): SubmissionDto

    @DELETE("$BASE/{id}/submission-files/{fileId}")
    suspend fun removeFile(
        @Path("classId") classId: String,
        @Path("id") assignmentId: String,
        @Path("fileId") fileId: String,
    )

    @GET("$BASE/{id}/files/{fileId}/download")
    suspend fun getDownloadUrl(
        @Path("classId") classId: String,
        @Path("id") assignmentId: String,
        @Path("fileId") fileId: String,
    ): AssignmentDownloadDto
}

/** On its own because uploads need a client that waits far longer for the answer. */
interface AssignmentUploadApiService {
    @Multipart
    @POST("$BASE/{id}/submission-files")
    suspend fun uploadFile(
        @Path("classId") classId: String,
        @Path("id") assignmentId: String,
        @Part file: MultipartBody.Part,
    ): AssignmentFileDto
}
