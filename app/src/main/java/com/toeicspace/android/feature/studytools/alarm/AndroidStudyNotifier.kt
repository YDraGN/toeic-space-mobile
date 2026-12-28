package com.toeicspace.android.feature.studytools.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.toeicspace.android.R
import com.toeicspace.android.core.notifications.AppNotifications
import com.toeicspace.android.feature.studytools.domain.Reminder
import com.toeicspace.android.feature.studytools.domain.StudyTimer
import com.toeicspace.android.feature.studytools.domain.TimerPhase
import com.toeicspace.android.feature.studytools.domain.timeUntilStudy
import com.toeicspace.android.feature.studytools.presentation.clockText
import com.toeicspace.android.feature.studytools.presentation.countdownText
import com.toeicspace.android.feature.studytools.presentation.studyContentTitle
import com.toeicspace.android.feature.studytools.presentation.timerEndBody
import com.toeicspace.android.feature.studytools.presentation.timerEndTitle
import com.toeicspace.android.feature.studytools.presentation.untilStudyTitle
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

internal object StudyChannels {
    const val REMINDERS = "study_reminders"

    /** The countdown: shown without a sound. */
    const val TIMER = "study_timer"

    /** "Hết giờ": its own channel, so the ring can be changed or turned off by itself. */
    const val TIMER_END = "study_timer_end"
}

/** The timer rings for this long at most; then a quiet notification takes its place. */
internal val RingLimitMillis = 1.minutes.inWholeMilliseconds

private val RingVibration = longArrayOf(0, 500, 500, 500, 1_000)

/** What a tap on a notification of the study tools carries into the app. */
internal object StudyTapExtras {
    const val REMINDER_ID = "studyReminderId"
    const val TIMER = "studyTimer"
}

@Singleton
internal class AndroidStudyNotifier
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : StudyNotifier {
        private val manager = NotificationManagerCompat.from(context)

        init {
            createChannels()
        }

        override fun showReminder(
            reminder: Reminder,
            studyAt: Instant,
            now: Instant,
        ) {
            val resources = context.resources
            val body =
                listOfNotNull(
                    reminder.content?.let { studyContentTitle(resources, it) },
                    reminder.message.trim().takeIf { it.isNotEmpty() },
                ).joinToString("\n")
            val openLesson =
                AppNotifications.openAppIntent(
                    context = context,
                    requestCode = reminder.id.hashCode(),
                    data = mapOf(StudyTapExtras.REMINDER_ID to reminder.id),
                    action = "$ACTION_OPEN_REMINDER.${reminder.id}",
                )
            val snooze =
                action(StudyAction.SNOOZE, requestCode = reminder.id.hashCode()) {
                    putExtra(StudyActionReceiver.EXTRA_REMINDER_ID, reminder.id)
                    putExtra(StudyActionReceiver.EXTRA_STUDY_AT, studyAt.toEpochMilli())
                }
            val notification =
                builder(StudyChannels.REMINDERS)
                    .setContentTitle(untilStudyTitle(resources, timeUntilStudy(studyAt, now)))
                    .setContentText(body.replace("\n", ". ").ifEmpty { null })
                    .setStyle(NotificationCompat.BigTextStyle().bigText(body.ifEmpty { null }))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .setAutoCancel(true)
                    .setContentIntent(openLesson)
                    .addAction(
                        R.drawable.ic_play,
                        text(R.string.reminder_action_study_now),
                        openLesson,
                    ).addAction(
                        R.drawable.ic_clock,
                        text(R.string.notification_action_snooze),
                        snooze,
                    ).build()
            post(REMINDER_TAG, reminder.id.hashCode(), notification)
        }

        override fun dismissReminder(reminderId: String) =
            manager.cancel(REMINDER_TAG, reminderId.hashCode())

        override fun showTimer(timer: StudyTimer) {
            val isPaused = timer.phase == TimerPhase.PAUSED
            val builder =
                builder(StudyChannels.TIMER)
                    .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
                    .setPriority(NotificationCompat.PRIORITY_LOW)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setContentIntent(openTimer())
            if (isPaused) {
                builder
                    .setShowWhen(false)
                    .setContentTitle(
                        context.getString(
                            R.string.timer_notification_paused,
                            countdownText(timer.pausedLeftMillis.milliseconds),
                        ),
                    ).setContentText(
                        timer.content?.let { studyContentTitle(context.resources, it) },
                    ).addAction(
                        R.drawable.ic_play,
                        text(R.string.timer_action_resume),
                        action(StudyAction.RESUME),
                    )
            } else {
                // The system counts down by itself, so nothing here has to run every second.
                builder
                    .setWhen(timer.endsAt)
                    .setShowWhen(true)
                    .setUsesChronometer(true)
                    .setChronometerCountDown(true)
                    .setContentTitle(
                        text(
                            if (timer.isBreak) {
                                R.string.timer_notification_break
                            } else {
                                R.string.timer_notification_study
                            },
                        ),
                    ).setContentText(
                        context.getString(
                            R.string.timer_notification_times,
                            clockText(timer.startedAt),
                            clockText(timer.endsAt),
                        ),
                    ).addAction(
                        R.drawable.ic_pause,
                        text(R.string.timer_action_pause),
                        action(StudyAction.PAUSE),
                    )
            }
            builder.addAction(
                R.drawable.ic_plus,
                text(R.string.timer_action_add_time),
                action(StudyAction.ADD_TIME),
            )
            post(TIMER_TAG, TIMER_ID, builder.build())
        }

        override fun showTimerEnd(
            timer: StudyTimer,
            isLoud: Boolean,
        ) {
            val body = timerEndBody(context.resources, timer)
            val builder =
                builder(StudyChannels.TIMER_END)
                    .setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setContentTitle(timerEndTitle(context.resources, timer))
                    .setContentText(body)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                    .setContentIntent(openTimer())
                    .setSilent(!isLoud)
            if (isLoud) {
                builder
                    .setTimeoutAfter(RingLimitMillis)
                    .setDeleteIntent(
                        action(StudyAction.RING_GONE) {
                            putExtra(
                                StudyActionReceiver.EXTRA_RUNG_AT,
                                SystemClock.elapsedRealtime(),
                            )
                        },
                    ).addAction(
                        R.drawable.ic_bell,
                        text(R.string.timer_action_silence),
                        action(StudyAction.SILENCE),
                    )
            } else {
                builder.setAutoCancel(true)
            }
            builder.addAction(
                R.drawable.ic_plus,
                text(R.string.timer_action_study_more),
                action(StudyAction.STUDY_MORE),
            )
            if (!timer.isBreak) {
                builder.addAction(
                    R.drawable.ic_clock,
                    text(R.string.timer_action_break),
                    action(StudyAction.TAKE_BREAK),
                )
            }
            val notification = builder.build()
            // Repeats the ring until it is answered or the minute is over.
            if (isLoud) notification.flags = notification.flags or Notification.FLAG_INSISTENT
            // A new notification, not an update of the quiet countdown, or it may not ring.
            dismissTimer()
            post(TIMER_TAG, TIMER_END_ID, notification)
        }

        override fun dismissTimer() {
            manager.cancel(TIMER_TAG, TIMER_ID)
            manager.cancel(TIMER_TAG, TIMER_END_ID)
        }

        private fun builder(channelId: String) =
            NotificationCompat
                .Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_bell)
                .setColor(ContextCompat.getColor(context, R.color.notification_accent))

        private fun openTimer(): PendingIntent =
            AppNotifications.openAppIntent(
                context = context,
                requestCode = TIMER_ID,
                data = mapOf(StudyTapExtras.TIMER to "true"),
                action = ACTION_OPEN_TIMER,
            )

        private fun action(
            action: StudyAction,
            requestCode: Int = 0,
            extras: Intent.() -> Unit = {},
        ): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                requestCode,
                Intent(context, StudyActionReceiver::class.java)
                    .setAction(action.intentAction)
                    .apply(extras),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )

        private fun post(
            tag: String,
            id: Int,
            notification: Notification,
        ) {
            if (!AppNotifications.canPost(context)) return
            try {
                manager.notify(tag, id, notification)
            } catch (_: SecurityException) {
                // The permission was revoked between the check and the post.
            }
        }

        private fun createChannels() {
            val reminders =
                channel(
                    StudyChannels.REMINDERS,
                    R.string.reminder_channel_name,
                    R.string.reminder_channel_body,
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply { enableVibration(true) }
            val timer =
                channel(
                    StudyChannels.TIMER,
                    R.string.timer_channel_name,
                    R.string.timer_channel_body,
                    NotificationManager.IMPORTANCE_LOW,
                )
            val timerEnd =
                channel(
                    StudyChannels.TIMER_END,
                    R.string.timer_channel_end_name,
                    R.string.timer_channel_end_body,
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    // The sound of an alarm played as a notification: silent and do-not-disturb
                    // modes keep it quiet, which they would not do for an alarm.
                    setSound(
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                        AudioAttributes
                            .Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    enableVibration(true)
                    vibrationPattern = RingVibration
                }
            manager.createNotificationChannels(listOf(reminders, timer, timerEnd))
        }

        private fun channel(
            id: String,
            @StringRes name: Int,
            @StringRes body: Int,
            importance: Int,
        ) = NotificationChannel(id, text(name), importance).apply { description = text(body) }

        private fun text(
            @StringRes id: Int,
        ): String = context.getString(id)

        private companion object {
            const val REMINDER_TAG = "study_reminder"
            const val TIMER_TAG = "study_timer"
            const val TIMER_ID = 1
            const val TIMER_END_ID = 2
            const val ACTION_OPEN_REMINDER = "com.toeicspace.android.action.OPEN_REMINDER"
            const val ACTION_OPEN_TIMER = "com.toeicspace.android.action.OPEN_TIMER"
        }
    }
