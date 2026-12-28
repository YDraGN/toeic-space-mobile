package com.toeicspace.android.feature.video.data.remote

import com.toeicspace.android.core.network.PublicEndpoint
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Content service "Video song ngữ" endpoints (`toeic-space-be/docs/video.md`). The catalog and the word card are
 * anonymous; opening a video, its subtitles and the watch progress need an account.
 */
interface VideoApiService {
    @PublicEndpoint
    @GET("content/api/v1/videos/catalog")
    suspend fun getCatalog(): CatalogHomeDto

    @PublicEndpoint
    @GET("content/api/v1/videos/catalog/{slug}")
    suspend fun getCatalogTopic(
        @Path("slug") slug: String,
        @Query("offset") offset: Int,
        @Query("limit") limit: Int,
    ): CatalogTopicPageDto

    @POST("content/api/v1/videos/resolve")
    suspend fun resolve(
        @Body body: ResolveVideoRequestDto,
    ): VideoResolveDto

    /** 200 [VideoSubtitlesDto] or 202 [SubtitlesProcessingDto]; read as raw JSON to tell them apart. */
    @GET("content/api/v1/videos/{videoId}/subs")
    suspend fun getSubtitles(
        @Path("videoId") videoId: String,
        @Query("langs") languages: String,
    ): Response<JsonElement>

    @GET("content/api/v1/videos/me/progress")
    suspend fun getProgress(): WatchProgressListDto

    @PUT("content/api/v1/videos/me/progress/{videoId}")
    suspend fun saveProgress(
        @Path("videoId") videoId: String,
        @Body body: SaveProgressRequestDto,
    ): SaveProgressResultDto

    @PublicEndpoint
    @GET("content/api/v1/videos/word-info")
    suspend fun getWordInfo(
        @Query("w") word: String,
    ): WordInfoDto

    /** Anonymous too, but the AI level is only for a signed-in learner, so the token is sent. */
    @POST("content/api/v1/videos/gloss")
    suspend fun gloss(
        @Body body: GlossRequestDto,
    ): GlossResultDto

    @GET("content/api/v1/videos/me")
    suspend fun getMyVideos(): MyVideosDto

    @PATCH("content/api/v1/videos/me/{id}")
    suspend fun setPublic(
        @Path("id") id: String,
        @Body body: SetVideoPublicRequestDto,
    ): SetVideoPublicResultDto

    @DELETE("content/api/v1/videos/me/{id}")
    suspend fun removeMyVideo(
        @Path("id") id: String,
    )

    @PublicEndpoint
    @GET("content/api/v1/videos/path")
    suspend fun getPath(
        @Query("track") track: String,
    ): CatalogPathDto

    @GET("content/api/v1/videos/me/state")
    suspend fun getLearnerState(): VideoLearnerStateDto

    /** Partial: only the properties sent change. */
    @PUT("content/api/v1/videos/me/state")
    suspend fun updateLearnerState(
        @Body body: VideoLearnerStateDto,
    ): VideoLearnerStateDto

    @PublicEndpoint
    @POST("content/api/v1/videos/catalog/unplayable")
    suspend fun reportUnplayable(
        @Body body: ReportUnplayableRequestDto,
    ): UnplayableResultDto
}
