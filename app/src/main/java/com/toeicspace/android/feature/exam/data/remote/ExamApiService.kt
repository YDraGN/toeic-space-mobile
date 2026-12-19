package com.toeicspace.android.feature.exam.data.remote

import com.toeicspace.android.core.network.PublicEndpoint
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

private const val BASE = "assessment/api/v1"

/**
 * Assessment endpoints of the practice and mock exam flow (`docs/practice-exam-flow.md`). The
 * catalogue is public; attempts and progress need a signed-in learner (role User).
 */
interface ExamApiService {
    @PublicEndpoint
    @GET("$BASE/tests")
    suspend fun getTests(
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = PAGE_SIZE_ALL,
    ): PageDto<TestDto>

    @PublicEndpoint
    @GET("$BASE/tests/{id}")
    suspend fun getTest(
        @Path("id") testId: String,
    ): TestDetailDto

    /** `part` is "Part1".."Part7". */
    @PublicEndpoint
    @GET("$BASE/practice-sets")
    suspend fun getPracticeSets(
        @Query("part") part: String? = null,
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = PAGE_SIZE_ALL,
    ): PageDto<PracticeSetDto>

    @PublicEndpoint
    @GET("$BASE/practice-sets/{id}")
    suspend fun getPracticeSet(
        @Path("id") setId: String,
    ): PracticeSetDto

    @GET("$BASE/me/practice/tests-progress")
    suspend fun getTestsProgress(): List<TestProgressDto>

    @GET("$BASE/me/practice/sets-progress")
    suspend fun getSetsProgress(
        @Query("part") part: Int? = null,
    ): List<SetProgressDto>

    @GET("$BASE/me/practice/stats")
    suspend fun getStats(): PracticeStatsDto

    @GET("$BASE/tests/{id}/attempts/active")
    suspend fun getActiveTestAttempt(
        @Path("id") testId: String,
    ): ActiveTestAttemptDto

    @GET("$BASE/practice-sets/{id}/attempts/active")
    suspend fun getActiveSetAttempt(
        @Path("id") setId: String,
    ): ActiveSetAttemptDto

    @POST("$BASE/tests/{id}/attempts")
    suspend fun startTestAttempt(
        @Path("id") testId: String,
        @Body body: StartTestAttemptRequest,
    ): AttemptDto

    @POST("$BASE/practice-sets/{id}/attempts")
    suspend fun startSetAttempt(
        @Path("id") setId: String,
        @Body body: StartSetAttemptRequest,
    ): AttemptDto

    @GET("$BASE/attempts/{id}")
    suspend fun getAttempt(
        @Path("id") attemptId: String,
    ): AttemptDto

    @POST("$BASE/attempts/{id}/resume")
    suspend fun resumeAttempt(
        @Path("id") attemptId: String,
    ): AttemptDto

    @PUT("$BASE/attempts/{id}/answers/{questionId}")
    suspend fun saveAnswer(
        @Path("id") attemptId: String,
        @Path("questionId") questionId: String,
        @Body body: SaveAnswerRequest,
    ): SavedAnswerDto

    @PUT("$BASE/attempts/{id}/flags/{questionId}")
    suspend fun setFlag(
        @Path("id") attemptId: String,
        @Path("questionId") questionId: String,
        @Body body: SetFlagRequest,
    ): QuestionFlagDto

    @POST("$BASE/attempts/{id}/check")
    suspend fun checkAnswers(
        @Path("id") attemptId: String,
        @Body body: CheckAnswersRequest,
    ): RevealDto

    @POST("$BASE/attempts/{id}/submit")
    suspend fun submitAttempt(
        @Path("id") attemptId: String,
    ): AttemptResultDto

    @GET("$BASE/attempts/{id}/result")
    suspend fun getResult(
        @Path("id") attemptId: String,
    ): AttemptResultDto

    @GET("$BASE/attempts/{id}/review")
    suspend fun getReview(
        @Path("id") attemptId: String,
    ): AttemptDto

    @POST("$BASE/attempts/{id}/retake")
    suspend fun retakeAttempt(
        @Path("id") attemptId: String,
        @Body body: RetakeRequest,
    ): AttemptDto

    @GET("$BASE/attempts")
    suspend fun getHistory(
        @Query("page") page: Int,
        @Query("pageSize") pageSize: Int,
        @Query("mode") mode: String? = null,
        @Query("status") status: String? = null,
    ): PageDto<AttemptSummaryDto>

    companion object {
        /** The catalogue is small (tens of tests and sets), so one page holds it all. */
        const val PAGE_SIZE_ALL = 100
        const val HISTORY_PAGE_SIZE = 20
    }
}
