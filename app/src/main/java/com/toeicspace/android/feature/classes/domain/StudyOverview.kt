package com.toeicspace.android.feature.classes.domain

import com.toeicspace.android.core.common.AppResult

/** How far ahead the overview looks, same as the web. */
const val OVERVIEW_DAYS_AHEAD = 14

/** The student's classes taken together. */
data class StudyOverview(
    val classes: List<StudentClass>,
    /** Sessions of the next [OVERVIEW_DAYS_AHEAD] days, soonest first; cancelled ones are left out. */
    val sessions: List<ClassSession>,
    val attendance: AttendanceSummary,
) {
    val nextSessionByClass: Map<String, ClassSession>
        get() = sessions.groupBy { it.classId }.mapValues { (_, sessions) -> sessions.first() }
}

interface StudyOverviewRepository {
    suspend fun getOverview(): AppResult<StudyOverview>
}
