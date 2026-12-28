package com.toeicspace.android.feature.grammar.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

private const val BASE = "content/api/v1/grammar/comments"

/** The two reads are anonymous, but a token makes the server fill in `liked` and `mine`. */
internal interface GrammarCommentApiService {
    @GET(BASE)
    suspend fun getComments(
        @Query("target") target: String,
        @Query("before") before: Long?,
    ): CommentPageDto

    @GET("$BASE/{id}/replies")
    suspend fun getReplies(
        @Path("id") commentId: Long,
    ): List<CommentDto>

    @POST(BASE)
    suspend fun addComment(
        @Body request: CreateCommentRequest,
    ): CommentDto

    @DELETE("$BASE/{id}")
    suspend fun deleteComment(
        @Path("id") commentId: Long,
    )

    @POST("$BASE/{id}/like")
    suspend fun setLike(
        @Path("id") commentId: Long,
        @Body request: LikeCommentRequest,
    ): CommentLikeDto
}
