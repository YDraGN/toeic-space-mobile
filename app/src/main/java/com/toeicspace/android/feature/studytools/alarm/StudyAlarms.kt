package com.toeicspace.android.feature.studytools.alarm

import java.time.Instant

/** The two alarms of the study tools: one for whatever reminder rings next, one for the timer. */
interface StudyAlarms {
    /** Replaces the last one; null cancels it. */
    fun setReminderCheck(at: Instant?)

    /** In the time since the phone was started, so that changing the clock does not move it. */
    fun setTimerEnd(atElapsedMillis: Long?)
}
