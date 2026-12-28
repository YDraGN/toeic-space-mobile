package com.toeicspace.android.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.app.NotificationManagerCompat
import kotlin.time.Duration.Companion.minutes

/**
 * "Nhắc lại sau 10 phút" on a notification: takes it away and shows it again later. The alarm is
 * an inexact one, which needs no permission; Android may deliver it a little late.
 */
class SnoozeReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val id = intent.getIntExtra(EXTRA_ID, 0)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: return
        val body = intent.getStringExtra(EXTRA_BODY)
        val data = intent.getBundleExtra(EXTRA_DATA)?.toStringMap().orEmpty()
        when (intent.action) {
            ACTION_SNOOZE -> {
                NotificationManagerCompat.from(context).cancel(id)
                context.getSystemService(AlarmManager::class.java)?.set(
                    AlarmManager.RTC_WAKEUP,
                    System.currentTimeMillis() + SnoozeTime.inWholeMilliseconds,
                    pendingIntent(context, ACTION_SHOW, id, title, body, data),
                )
            }
            ACTION_SHOW -> AppNotifications.show(context, id, title, body, data)
        }
    }

    companion object {
        private const val ACTION_SNOOZE = "com.toeicspace.android.action.SNOOZE"
        private const val ACTION_SHOW = "com.toeicspace.android.action.SHOW_SNOOZED"
        private const val EXTRA_ID = "id"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_BODY = "body"
        private const val EXTRA_DATA = "data"
        private val SnoozeTime = 10.minutes

        fun snoozeIntent(
            context: Context,
            id: Int,
            title: String,
            body: String?,
            data: Map<String, String>,
        ): PendingIntent = pendingIntent(context, ACTION_SNOOZE, id, title, body, data)

        private fun pendingIntent(
            context: Context,
            action: String,
            id: Int,
            title: String,
            body: String?,
            data: Map<String, String>,
        ): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                id,
                Intent(context, SnoozeReceiver::class.java)
                    .setAction(action)
                    .putExtra(EXTRA_ID, id)
                    .putExtra(EXTRA_TITLE, title)
                    .putExtra(EXTRA_BODY, body)
                    .putExtra(EXTRA_DATA, data.toBundle()),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )

        private fun Map<String, String>.toBundle() =
            Bundle().also { bundle -> forEach { (key, value) -> bundle.putString(key, value) } }

        private fun Bundle.toStringMap(): Map<String, String> =
            keySet().mapNotNull { key -> getString(key)?.let { key to it } }.toMap()
    }
}
