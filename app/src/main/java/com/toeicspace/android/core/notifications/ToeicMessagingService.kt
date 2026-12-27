package com.toeicspace.android.core.notifications

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.toeicspace.android.BuildConfig
import com.toeicspace.android.R
import com.toeicspace.android.core.di.ApplicationScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Receives FCM messages. While the app is in the background the system shows notification
 * messages itself (manifest defaults: channel, icon, color); this service hands them to the
 * page on screen while the app is open, and shows data-only messages that carry a "title" and "body".
 *
 * Messages come from the backend's Notification service, or from the Firebase console when testing.
 */
@AndroidEntryPoint
class ToeicMessagingService : FirebaseMessagingService() {
    @Inject lateinit var pushTokenRegistrar: PushTokenRegistrar

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override fun onNewToken(token: String) {
        // Debug only: the token lets a developer send a test message from the console.
        if (BuildConfig.DEBUG) Log.d(TAG, "FCM token: $token")
        applicationScope.launch { pushTokenRegistrar.onTokenChanged() }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val title =
            message.notification?.title
                ?: message.data[KEY_TITLE]
                ?: getString(R.string.app_name)
        val body = message.notification?.body ?: message.data[KEY_BODY]
        if (body == null && message.notification == null && message.data[KEY_TITLE] == null) return
        if (InAppNotices.post(InAppNotice(title = title, body = body))) return
        AppNotifications.show(
            context = this,
            id = message.messageId?.hashCode() ?: System.currentTimeMillis().toInt(),
            title = title,
            body = body,
            data = message.data,
        )
    }

    companion object {
        /** Logcat tag; filter on "FCM" to find the token. */
        const val TAG = "FCM"
        private const val KEY_TITLE = "title"
        private const val KEY_BODY = "body"
    }
}
