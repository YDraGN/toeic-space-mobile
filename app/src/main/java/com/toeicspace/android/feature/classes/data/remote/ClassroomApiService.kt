package com.toeicspace.android.feature.classes.data.remote

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/** Classroom service, student side (role User): the classes the caller is enrolled in. */
interface ClassroomApiService {
    @GET("classroom/api/v1/classes/me/enrolled")
    suspend fun getMyClasses(
        @Query("page") page: Int,
        @Query("pageSize") pageSize: Int,
    ): StudentClassPageDto

    @GET("classroom/api/v1/classes/me/enrolled/{id}")
    suspend fun getMyClass(
        @Path("id") id: String,
    ): StudentClassDetailDto

    // region Class sessions (SESSIONS)

    /** A student only gets sessions of classes they are actively enrolled in. Times are UTC ISO. */
    @GET("classroom/api/v1/class-sessions")
    suspend fun getSessions(
        @Query("classId") classId: String,
        @Query("from") from: String,
        @Query("to") to: String,
        @Query("page") page: Int,
        @Query("pageSize") pageSize: Int,
    ): ClassSessionPageDto

    @GET("classroom/api/v1/class-sessions/{id}/meet/status")
    suspend fun getMeetStatus(
        @Path("id") sessionId: String,
    ): MeetStatusDto

    @GET("classroom/api/v1/class-sessions/{id}/meet/link")
    suspend fun getMeetLink(
        @Path("id") sessionId: String,
    ): MeetLinkDto

    /** 204 without a body when no meeting is open; 404 when the caller is not enrolled. */
    @GET("classroom/api/v1/classes/{classId}/meetings/instant/active")
    suspend fun getActiveInstantMeeting(
        @Path("classId") classId: String,
    ): Response<InstantMeetingDto>

    @GET("classroom/api/v1/students/me/attendance")
    suspend fun getMyAttendance(): List<AttendanceRecordDto>

    @GET("classroom/api/v1/students/me/schedule-conflicts")
    suspend fun getMyScheduleConflicts(
        @Query("from") from: String,
        @Query("to") to: String,
        @Query("detailsPage") detailsPage: Int,
        @Query("detailsPageSize") detailsPageSize: Int,
    ): StudentConflictPreviewDto

    // endregion
}
