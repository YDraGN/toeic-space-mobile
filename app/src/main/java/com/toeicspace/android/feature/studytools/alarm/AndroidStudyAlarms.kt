package com.toeicspace.android.feature.studytools.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject

/** Whether alarms may ring to the minute. Android 12+ can take this away, and 14+ starts without. */
internal fun Context.canUseExactAlarms(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true

internal class AndroidStudyAlarms
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : StudyAlarms {
        private val alarmManager get() = context.getSystemService(AlarmManager::class.java)

        override fun setReminderCheck(at: Instant?) =
            set(
                type = AlarmManager.RTC_WAKEUP,
                at = at?.toEpochMilli(),
                action = StudyAlarmReceiver.ACTION_REMINDERS,
            )

        override fun setTimerEnd(atElapsedMillis: Long?) =
            set(
                type = AlarmManager.ELAPSED_REALTIME_WAKEUP,
                at = atElapsedMillis,
                action = StudyAlarmReceiver.ACTION_TIMER,
            )

        private fun set(
            type: Int,
            at: Long?,
            action: String,
        ) {
            val manager = alarmManager ?: return
            val alarm =
                PendingIntent.getBroadcast(
                    context,
                    0,
                    Intent(context, StudyAlarmReceiver::class.java).setAction(action),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            if (at == null) {
                manager.cancel(alarm)
                return
            }
            if (context.canUseExactAlarms()) {
                try {
                    manager.setExactAndAllowWhileIdle(type, at, alarm)
                    return
                } catch (_: SecurityException) {
                    // Taken away since the check; the inexact one below needs nothing.
                }
            }
            manager.setAndAllowWhileIdle(type, at, alarm)
        }
    }
