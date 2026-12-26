package com.toeicspace.android.feature.classes.domain

/** Recorded sessions of one or more classes, by status, and how many of them the student attended. */
data class AttendanceSummary(
    val present: Int = 0,
    val late: Int = 0,
    val absent: Int = 0,
    val excused: Int = 0,
) {
    val recorded: Int get() = present + late + absent + excused

    /** Present or late out of all recorded sessions, 0..100; null before anything is recorded. */
    val attendedPercent: Int?
        get() = if (recorded == 0) null else (present + late) * PERCENT / recorded

    private companion object {
        const val PERCENT = 100
    }
}
