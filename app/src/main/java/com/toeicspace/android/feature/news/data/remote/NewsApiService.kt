package com.toeicspace.android.feature.news.data.remote

import com.toeicspace.android.core.network.PublicEndpoint
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Content service news endpoints (`toeic-space-be/docs/news.md`). The list is anonymous but a token
 * personalises it (done / reading time), so it is not a [PublicEndpoint]: the token is sent when the
 * learner has one. Detail and lookup never need one. Null query values are left out of the URL.
 */
interface NewsApiService {
    @GET("content/api/v1/news/articles")
    suspend fun getArticles(
        @Query("stage") stage: String?,
        @Query("topic") topic: String?,
        @Query("q") query: String?,
        @Query("page") page: Int,
        @Query("pageSize") pageSize: Int,
    ): NewsArticleListDto

    @PublicEndpoint
    @GET("content/api/v1/news/articles/{slug}")
    suspend fun getArticle(
        @Path("slug") slug: String,
    ): NewsArticleDetailDto

    @PublicEndpoint
    @POST("content/api/v1/news/lookup")
    suspend fun lookup(
        @Body body: NewsLookupRequestDto,
    ): WordLookupDto

    @POST("content/api/v1/news/articles/{slug}/open")
    suspend fun openArticle(
        @Path("slug") slug: String,
    ): NewsReadingStateDto

    @POST("content/api/v1/news/articles/{slug}/complete")
    suspend fun completeArticle(
        @Path("slug") slug: String,
    ): NewsReadingStateDto

    /** Open to guests; the token, when there is one, makes the server record the attempt. */
    @POST("content/api/v1/news/articles/{slug}/dictation")
    suspend fun checkDictation(
        @Path("slug") slug: String,
        @Body body: CheckDictationRequestDto,
    ): NewsDictationResultDto

    @PUT("content/api/v1/news/articles/{slug}/state")
    suspend fun updateState(
        @Path("slug") slug: String,
        @Body body: UpdateReadingStateRequestDto,
    ): NewsReadingStateDto

    @POST("content/api/v1/news/me/merge")
    suspend fun mergeGuestReadings(
        @Body body: NewsMergeRequestDto,
    ): NewsMergeResultDto
}
