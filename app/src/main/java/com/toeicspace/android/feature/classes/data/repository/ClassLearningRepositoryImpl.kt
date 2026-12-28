package com.toeicspace.android.feature.classes.data.repository

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.map
import com.toeicspace.android.core.network.safeApiCall
import com.toeicspace.android.feature.classes.data.remote.ClassLearningApiService
import com.toeicspace.android.feature.classes.data.remote.toDomain
import com.toeicspace.android.feature.classes.domain.ClassMaterial
import com.toeicspace.android.feature.classes.domain.ClassMaterialRepository
import com.toeicspace.android.feature.classes.domain.ClassResults
import com.toeicspace.android.feature.classes.domain.ClassResultsRepository
import com.toeicspace.android.feature.classes.domain.OVERVIEW_DAYS_AHEAD
import com.toeicspace.android.feature.classes.domain.StudyOverview
import com.toeicspace.android.feature.classes.domain.StudyOverviewRepository
import kotlinx.serialization.json.Json
import javax.inject.Inject

/** Classroom answers so for a class without the material, or one the student cannot see. */
private val NotInClass = setOf(403, 404)

internal class ClassLearningRepositoryImpl
    @Inject
    constructor(
        private val api: ClassLearningApiService,
        private val json: Json,
    ) : ClassMaterialRepository,
        ClassResultsRepository,
        StudyOverviewRepository {
        override suspend fun getMaterials(classId: String): AppResult<List<ClassMaterial>> =
            load { api.getMaterials(classId) }.map { list -> list.mapNotNull { it.toDomain() } }

        override suspend fun findClass(
            materialId: String,
            classIds: List<String>,
        ): AppResult<String?> {
            classIds.forEach { classId ->
                val result = load { api.getMaterial(classId, materialId) }
                if (result is AppResult.Success) return AppResult.Success(classId)
                val error = (result as AppResult.Failure).error
                if (error !is AppError.Server || error.status !in NotInClass) return result
            }
            return AppResult.Success(null)
        }

        override suspend fun getViewUrl(
            classId: String,
            materialId: String,
        ): AppResult<String> =
            when (val result = load { api.getMaterial(classId, materialId).accessUrl }) {
                is AppResult.Failure -> result
                is AppResult.Success ->
                    result.data?.let { AppResult.Success(it) }
                        ?: AppResult.Failure(AppError.Unknown)
            }

        override suspend fun getDownloadUrl(
            classId: String,
            materialId: String,
        ): AppResult<String> = load { api.getDownloadUrl(classId, materialId).downloadUrl }

        override suspend fun getResults(classId: String): AppResult<ClassResults> =
            load { api.getResults(classId) }.map { it.toDomain() }

        override suspend fun getOverview(): AppResult<StudyOverview> =
            load { api.getOverview(OVERVIEW_DAYS_AHEAD) }.map { it.toDomain() }

        private suspend fun <T> load(call: suspend () -> T): AppResult<T> =
            withLoadTimeout(CLASS_LOAD_TIMEOUT) { safeApiCall(json, call) }
    }
