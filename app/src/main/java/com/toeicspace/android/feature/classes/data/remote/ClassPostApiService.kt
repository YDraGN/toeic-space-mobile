package com.toeicspace.android.feature.classes.data.remote

import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

private const val BASE = "classroom/api/v1/classes/{classId}/posts"

internal interface ClassPostApiService {
    @GET(BASE)
    suspend fun getPosts(
        @Path("classId") classId: String,
        @Query("page") page: Int,
        @Query("pageSize") pageSize: Int,
    ): ClassPostPageDto

    @GET("$BASE/{id}")
    suspend fun getPost(
        @Path("classId") classId: String,
        @Path("id") postId: String,
    ): ClassPostDto

    @POST(BASE)
    suspend fun createPost(
        @Path("classId") classId: String,
        @Body request: CreatePostRequestDto,
    ): CreatedPostDto

    @PUT("$BASE/{id}")
    suspend fun updatePost(
        @Path("classId") classId: String,
        @Path("id") postId: String,
        @Body request: UpdatePostRequestDto,
    )

    @DELETE("$BASE/{id}")
    suspend fun deletePost(
        @Path("classId") classId: String,
        @Path("id") postId: String,
    )

    @PUT("$BASE/{id}/heart")
    suspend fun addHeart(
        @Path("classId") classId: String,
        @Path("id") postId: String,
    ): PostHeartDto

    @DELETE("$BASE/{id}/heart")
    suspend fun removeHeart(
        @Path("classId") classId: String,
        @Path("id") postId: String,
    ): PostHeartDto

    @GET("$BASE/{id}/replies")
    suspend fun getReplies(
        @Path("classId") classId: String,
        @Path("id") postId: String,
        @Query("page") page: Int,
        @Query("pageSize") pageSize: Int,
    ): PostReplyPageDto

    @POST("$BASE/{id}/replies")
    suspend fun addReply(
        @Path("classId") classId: String,
        @Path("id") postId: String,
        @Body request: PostReplyRequestDto,
    ): CreatedPostDto

    @PUT("$BASE/{id}/replies/{replyId}")
    suspend fun updateReply(
        @Path("classId") classId: String,
        @Path("id") postId: String,
        @Path("replyId") replyId: String,
        @Body request: PostReplyRequestDto,
    )

    @DELETE("$BASE/{id}/replies/{replyId}")
    suspend fun deleteReply(
        @Path("classId") classId: String,
        @Path("id") postId: String,
        @Path("replyId") replyId: String,
    )

    @DELETE("$BASE/uploads/{fileId}")
    suspend fun discardFile(
        @Path("classId") classId: String,
        @Path("fileId") fileId: String,
    )

    @GET("$BASE/{id}/attachments/{fileId}/download")
    suspend fun getDownloadUrl(
        @Path("classId") classId: String,
        @Path("id") postId: String,
        @Path("fileId") fileId: String,
    ): PostFileUrlDto
}

/** Apart from the rest because an upload waits longer for its answer. */
internal interface ClassPostUploadApiService {
    @Multipart
    @POST("$BASE/uploads")
    suspend fun uploadFile(
        @Path("classId") classId: String,
        @Part file: MultipartBody.Part,
    ): PostFileDto
}
