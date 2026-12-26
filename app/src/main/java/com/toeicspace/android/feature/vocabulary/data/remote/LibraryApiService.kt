package com.toeicspace.android.feature.vocabulary.data.remote

import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

private const val ME = "content/api/v1/vocabulary/me"

/** Content service library endpoints; all of them need a signed-in learner. */
interface LibraryApiService {
    @GET("$ME/library")
    suspend fun getLibrary(
        @Query("tzOffset") tzOffset: Int,
    ): LibraryDto

    @GET("$ME/words")
    suspend fun getWords(
        @Query("folderId") folderId: String?,
        @Query("unfiled") unfiled: Boolean?,
        @Query("search") search: String?,
        @Query("page") page: Int,
        @Query("pageSize") pageSize: Int,
        @Query("tzOffset") tzOffset: Int,
    ): SavedWordPageDto

    @GET("$ME/mistakes")
    suspend fun getMistakes(
        @Query("page") page: Int,
        @Query("pageSize") pageSize: Int,
        @Query("tzOffset") tzOffset: Int,
    ): MistakePageDto

    /** Every word of the lesson, each with its `savedWordId` when it is in the library. */
    @GET("$ME/study-queue")
    suspend fun getSetQueue(
        @Query("setId") setId: String,
        @Query("tzOffset") tzOffset: Int,
    ): List<SavedStateDto>

    @POST("$ME/folders")
    suspend fun createFolder(
        @Body body: FolderNameRequest,
    ): FolderDto

    @PUT("$ME/folders/{id}")
    suspend fun renameFolder(
        @Path("id") folderId: String,
        @Body body: FolderNameRequest,
    ): FolderDto

    @DELETE("$ME/folders/{id}")
    suspend fun deleteFolder(
        @Path("id") folderId: String,
    )

    @POST("$ME/words")
    suspend fun saveWord(
        @Body body: SaveWordRequest,
    ): SavedWordDto

    @POST("$ME/words/custom")
    suspend fun createCustomWord(
        @Body body: CustomWordRequest,
    ): SavedWordDto

    /**
     * Only the fields present change, and `"folderId": null` means unfiled. The app's Json drops
     * nulls from classes, so the body is a [JsonObject], which keeps them.
     */
    @PUT("$ME/words/{id}")
    suspend fun updateWord(
        @Path("id") savedWordId: String,
        @Body body: JsonObject,
    ): SavedWordDto

    @DELETE("$ME/words/{id}")
    suspend fun removeWord(
        @Path("id") savedWordId: String,
    )

    /** Fills only the blank fields of a private word, so asking again is harmless. */
    @POST("$ME/words/{id}/ai-fill")
    suspend fun aiFill(
        @Path("id") savedWordId: String,
        @Query("tzOffset") tzOffset: Int,
    ): AiFillResultDto

    @POST("content/api/v1/vocabulary/lookup")
    suspend fun lookup(
        @Body body: LookupRequest,
    ): WordLookupDto
}
