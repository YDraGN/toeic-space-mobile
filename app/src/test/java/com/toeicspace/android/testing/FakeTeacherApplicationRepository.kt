package com.toeicspace.android.testing

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.profile.domain.TeacherApplication
import com.toeicspace.android.feature.profile.domain.TeacherApplicationRepository
import kotlinx.coroutines.CompletableDeferred

class FakeTeacherApplicationRepository(
    var application: TeacherApplication = TeacherApplication(isOpen = true, isTeacher = false),
) : TeacherApplicationRepository {
    var loadError: AppError? = null
    var applyError: AppError? = null

    /** When set, the next calls wait for it. */
    var loadGate: CompletableDeferred<Unit>? = null
    var applyGate: CompletableDeferred<Unit>? = null

    var loadCount = 0
        private set
    val statements = mutableListOf<String>()

    override suspend fun getMyApplication(): AppResult<TeacherApplication> {
        loadCount++
        val answer = loadError?.let { AppResult.Failure(it) } ?: AppResult.Success(application)
        loadGate?.await()
        return answer
    }

    override suspend fun apply(statement: String): AppResult<Unit> {
        statements += statement
        applyGate?.await()
        return applyError?.let { AppResult.Failure(it) } ?: AppResult.Success(Unit)
    }
}
