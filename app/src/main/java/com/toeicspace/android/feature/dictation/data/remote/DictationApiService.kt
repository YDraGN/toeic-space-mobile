package com.toeicspace.android.feature.dictation.data.remote

import com.toeicspace.android.core.network.PublicEndpoint
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Content service dictation endpoints. All but `me/...` are anonymous. Only those whose answer
 * never depends on the learner are marked [PublicEndpoint]: on the rest a token makes the server
 * add and save the learner's progress, and the auth interceptor sends none for a guest.
 */
interface DictationApiService {
    @PublicEndpoint
    @GET("content/api/v1/dictation/config")
    suspend fun getConfig(): DictationConfigDto

    @GET("content/api/v1/dictation/roadmap")
    suspend fun getRoadmap(): DictationRoadmapDto

    @GET("content/api/v1/dictation/exercises")
    suspend fun getExercises(
        @Query("level") level: Int,
        @Query("course") course: Int,
    ): DictationExercisesDto

    @PublicEndpoint
    @GET("content/api/v1/dictation/courses/{courseId}/vocab")
    suspend fun getCourseVocab(
        @Path("courseId") courseId: Int,
    ): CourseVocabDto

    @PublicEndpoint
    @GET("content/api/v1/dictation/exercises/{itemId}/skeleton")
    suspend fun getSkeleton(
        @Path("itemId") itemId: Int,
        @Query("voice") voice: String?,
        @Query("next") next: String?,
    ): DictationSkeletonDto

    @PublicEndpoint
    @POST("content/api/v1/dictation/hint")
    suspend fun hint(
        @Body body: DictationHintRequest,
    ): DictationHintDto

    /** A token saves the attempt and unlocks the next sentence on the server. */
    @POST("content/api/v1/dictation/check")
    suspend fun check(
        @Body body: DictationCheckRequest,
    ): DictationCheckDto

    @GET("content/api/v1/dictation/me/state")
    suspend fun getLearnerState(): DictationLearnerStateDto

    @PUT("content/api/v1/dictation/me/state")
    suspend fun putLearnerState(
        @Body body: DictationLearnerStatePatch,
    ): DictationLearnerStateDto
}
