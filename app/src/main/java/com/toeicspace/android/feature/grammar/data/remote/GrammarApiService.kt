package com.toeicspace.android.feature.grammar.data.remote

import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

private const val BASE = "content/api/v1/grammar"
private const val ME = "$BASE/me"

/**
 * Grammar roadmap of the Content service. Content and attempts are anonymous but not marked
 * public: a signed-in learner's token makes the server store the attempt, and the auth interceptor
 * simply sends none for a guest. `me/...` needs a signed-in learner.
 */
interface GrammarApiService {
    @GET("$BASE/topics/{topic}")
    suspend fun getTopic(
        @Path("topic") topic: String,
    ): TopicPayloadDto

    @GET("$BASE/stages/{stage}/test")
    suspend fun getStageTest(
        @Path("stage") stage: String,
    ): StageTestDto

    @POST("$BASE/topics/{topic}/attempts")
    suspend fun submitTopic(
        @Path("topic") topic: String,
        @Body body: SubmitTopicRequest,
    ): AttemptResultDto

    @POST("$BASE/stages/{stage}/attempts")
    suspend fun submitStage(
        @Path("stage") stage: String,
        @Body body: SubmitStageRequest,
    ): AttemptResultDto

    @POST("$BASE/attempts/{attemptId}/retry")
    suspend fun retryAnswer(
        @Path("attemptId") attemptId: String,
        @Body body: RetryRequest,
    ): AnswerResultDto

    @POST("$BASE/attempts/{attemptId}/reveal")
    suspend fun revealInAttempt(
        @Path("attemptId") attemptId: String,
        @Body body: RevealRequest,
    ): RevealDto

    @POST("$BASE/questions/{questionId}/answer")
    suspend fun answerQuestion(
        @Path("questionId") questionId: String,
        @Body body: AnswerRequest,
    ): AnswerResultDto

    @POST("$BASE/questions/{questionId}/reveal")
    suspend fun revealQuestion(
        @Path("questionId") questionId: String,
        @Body body: JsonObject,
    ): RevealDto

    @GET("$ME/progress")
    suspend fun getProgress(): ProgressDto

    @POST("$ME/topics/{topic}/complete")
    suspend fun completePart(
        @Path("topic") topic: String,
        @Body body: CompletePartRequest,
    ): CompleteResultDto

    @PUT("$ME/position")
    suspend fun savePosition(
        @Body body: PositionRequest,
    )

    @GET("$ME/mistakes")
    suspend fun getMistakes(): List<MistakeGroupDto>

    @GET("$ME/traps")
    suspend fun getTraps(): List<TrapDto>

    @GET("$ME/known-words")
    suspend fun getKnownWords(
        @Query("topic") topic: String,
    ): List<String>

    @PUT("$ME/known-words")
    suspend fun setKnownWord(
        @Body body: KnownWordRequest,
    )
}
