package com.toeicspace.android.feature.classes.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

private const val MATERIALS = "classroom/api/v1/classes/{classId}/materials"

/** What a class gives back to its students: shared materials, their own results and an overview. */
internal interface ClassLearningApiService {
    @GET(MATERIALS)
    suspend fun getMaterials(
        @Path("classId") classId: String,
    ): List<ClassMaterialDto>

    @GET("$MATERIALS/{id}")
    suspend fun getMaterial(
        @Path("classId") classId: String,
        @Path("id") materialId: String,
    ): ClassMaterialDto

    @GET("$MATERIALS/{id}/download-url")
    suspend fun getDownloadUrl(
        @Path("classId") classId: String,
        @Path("id") materialId: String,
    ): MaterialDownloadDto

    @GET("classroom/api/v1/students/me/classes/{classId}/results")
    suspend fun getResults(
        @Path("classId") classId: String,
    ): ClassResultsDto

    @GET("classroom/api/v1/students/me/workspace")
    suspend fun getOverview(
        @Query("daysAhead") daysAhead: Int,
    ): StudyOverviewDto
}
