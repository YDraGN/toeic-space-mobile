package com.toeicspace.android.feature.profile.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** Identity endpoints for applying to become a teacher. Admins are refused with a 403. */
interface TeacherApplicationApiService {
    /** Answers 200 even when the account never applied: then the status is left out. */
    @GET("identity/api/v1/me/teacher-application")
    suspend fun getMyApplication(): MyTeacherApplicationDto

    /** Answers with the new application's id, which nothing in the app needs. */
    @POST("identity/api/v1/me/teacher-application")
    suspend fun apply(
        @Body body: ApplyForTeachingRequestDto,
    )
}
