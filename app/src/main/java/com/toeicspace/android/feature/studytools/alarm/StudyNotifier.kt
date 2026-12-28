package com.toeicspace.android.feature.studytools.alarm

import com.toeicspace.android.feature.studytools.domain.Reminder
import com.toeicspace.android.feature.studytools.domain.StudyTimer
import java.time.Instant

/** What the study tools show outside the app. Everything here does nothing without permission. */
interface StudyNotifier {
    fun showReminder(
        reminder: Reminder,
        studyAt: Instant,
        now: Instant,
    )

    fun dismissReminder(reminderId: String)

    /** The countdown, or the timer as it is paused. */
    fun showTimer(timer: StudyTimer)

    /** "Hết 25 phút rồi!"; [isLoud] rings and vibrates for up to a minute. */
    fun showTimerEnd(
        timer: StudyTimer,
        isLoud: Boolean,
    )

    fun dismissTimer()
}
