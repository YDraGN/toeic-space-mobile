package com.toeicspace.android.feature.studytools.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.toeicspace.android.core.di.ApplicationScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

/** Android gives a receiver about ten seconds before it counts as stuck. */
private val ReceiverTimeLimit = 8.seconds

private fun BroadcastReceiver.launchInReceiver(
    scope: CoroutineScope,
    block: suspend () -> Unit,
) {
    val pending = goAsync()
    scope.launch {
        try {
            withTimeoutOrNull(ReceiverTimeLimit) { block() }
        } finally {
            pending.finish()
        }
    }
}

/**
 * The alarms, and everything that makes Android drop alarms or changes when they should come:
 * a restart, an app update, a new clock or time zone, the exact-alarm setting. All of them only
 * ask to look at the saved reminders and timer again.
 */
@AndroidEntryPoint
class StudyAlarmReceiver : BroadcastReceiver() {
    @Inject lateinit var reminderManager: ReminderManager

    @Inject lateinit var timer: StudyTimerController

    @Inject
    @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val action = intent.action
        launchInReceiver(scope) {
            if (action != ACTION_REMINDERS) timer.sync()
            if (action != ACTION_TIMER) reminderManager.sync()
        }
    }

    companion object {
        const val ACTION_REMINDERS = "com.toeicspace.android.action.STUDY_REMINDERS"
        const val ACTION_TIMER = "com.toeicspace.android.action.STUDY_TIMER"
    }
}

/** The buttons on the notifications of the study tools. */
@AndroidEntryPoint
class StudyActionReceiver : BroadcastReceiver() {
    @Inject lateinit var reminderManager: ReminderManager

    @Inject lateinit var timer: StudyTimerController

    @Inject
    @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val action = StudyAction.entries.firstOrNull { it.intentAction == intent.action } ?: return
        launchInReceiver(scope) {
            when (action) {
                StudyAction.PAUSE -> timer.pause()
                StudyAction.RESUME -> timer.resume()
                StudyAction.ADD_TIME -> timer.addTime()
                StudyAction.SILENCE -> timer.end()
                StudyAction.STUDY_MORE -> timer.studyMore()
                StudyAction.TAKE_BREAK -> timer.takeBreak()
                StudyAction.RING_GONE -> onRingGone(intent)
                StudyAction.SNOOZE -> snooze(intent)
            }
        }
    }

    /** Swiped away needs nothing more; gone by itself after a minute leaves a quiet one. */
    private suspend fun onRingGone(intent: Intent) {
        val rungFor = SystemClock.elapsedRealtime() - intent.getLongExtra(EXTRA_RUNG_AT, 0)
        if (rungFor >= RingLimitMillis - RING_TOLERANCE_MILLIS) timer.onRingTimeout()
    }

    private suspend fun snooze(intent: Intent) {
        val id = intent.getStringExtra(EXTRA_REMINDER_ID) ?: return
        reminderManager.snooze(id, Instant.ofEpochMilli(intent.getLongExtra(EXTRA_STUDY_AT, 0)))
    }

    companion object {
        const val EXTRA_REMINDER_ID = "reminderId"
        const val EXTRA_STUDY_AT = "studyAt"
        const val EXTRA_RUNG_AT = "rungAt"
        private const val RING_TOLERANCE_MILLIS = 2_000
    }
}

enum class StudyAction {
    PAUSE,
    RESUME,
    ADD_TIME,
    SILENCE,
    STUDY_MORE,
    TAKE_BREAK,
    RING_GONE,
    SNOOZE,
    ;

    val intentAction: String get() = "com.toeicspace.android.action.STUDY_$name"
}
