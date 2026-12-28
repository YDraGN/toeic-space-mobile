package com.toeicspace.android.feature.studytools.alarm

import android.app.NotificationManager
import android.content.Context
import com.toeicspace.android.core.notifications.AppNotifications
import com.toeicspace.android.feature.studytools.domain.StudyPermissions
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Read anew each time: the learner changes these in the phone's settings. */
interface StudyPermissionChecker {
    fun forReminders(): StudyPermissions

    fun forTimer(): StudyPermissions
}

internal class AndroidStudyPermissionChecker
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : StudyPermissionChecker {
        override fun forReminders() = permissions(StudyChannels.REMINDERS)

        override fun forTimer() = permissions(StudyChannels.TIMER_END)

        private fun permissions(channelId: String): StudyPermissions {
            val channel =
                context
                    .getSystemService(NotificationManager::class.java)
                    ?.getNotificationChannel(channelId)
            val isChannelOn = channel?.importance != NotificationManager.IMPORTANCE_NONE
            return StudyPermissions(
                canNotify = AppNotifications.canPost(context) && isChannelOn,
                canUseExactAlarms = context.canUseExactAlarms(),
            )
        }
    }
