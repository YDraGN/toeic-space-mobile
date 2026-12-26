package com.toeicspace.android.feature.profile.data.repository

import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.map
import com.toeicspace.android.core.network.safeApiCall
import com.toeicspace.android.feature.profile.data.remote.ApplyForTeachingRequestDto
import com.toeicspace.android.feature.profile.data.remote.TeacherApplicationApiService
import com.toeicspace.android.feature.profile.data.remote.toDomain
import com.toeicspace.android.feature.profile.domain.TeacherApplication
import com.toeicspace.android.feature.profile.domain.TeacherApplicationRepository
import kotlinx.serialization.json.Json
import javax.inject.Inject

/** Never cached: the answer changes when an administrator reviews the application. */
internal class TeacherApplicationRepositoryImpl
    @Inject
    constructor(
        private val api: TeacherApplicationApiService,
        private val json: Json,
    ) : TeacherApplicationRepository {
        override suspend fun getMyApplication(): AppResult<TeacherApplication> =
            safeApiCall(json) { api.getMyApplication() }.map { it.toDomain() }

        // The length limit is checked before the server trims, so spaces must not count.
        override suspend fun apply(statement: String): AppResult<Unit> =
            safeApiCall(json) { api.apply(ApplyForTeachingRequestDto(statement.trim())) }
    }
