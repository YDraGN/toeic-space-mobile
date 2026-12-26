package com.toeicspace.android.testing

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.classes.domain.StudyOverview
import com.toeicspace.android.feature.classes.domain.StudyOverviewRepository

class FakeStudyOverviewRepository(
    var overview: AppResult<StudyOverview> = AppResult.Failure(AppError.Unknown),
) : StudyOverviewRepository {
    override suspend fun getOverview(): AppResult<StudyOverview> = overview
}
