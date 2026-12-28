package com.toeicspace.android.core.notifications

import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/** This device's FCM token, for the backend and the debug tools. */
interface PushTokenProvider {
    /** Null when Google Play services cannot give one (no network on first run, no Play services). */
    suspend fun token(): String?

    /** Messages to the current token stop arriving; the next [token] is a new one. False on failure. */
    suspend fun deleteToken(): Boolean
}

object NoOpPushTokenProvider : PushTokenProvider {
    override suspend fun token(): String? = null

    override suspend fun deleteToken(): Boolean = true
}

@Singleton
internal class FirebasePushTokenProvider
    @Inject
    constructor(
        private val messaging: FirebaseMessaging,
    ) : PushTokenProvider {
        override suspend fun token(): String? =
            suspendCancellableCoroutine { continuation ->
                messaging.token.addOnCompleteListener { task ->
                    continuation.resume(if (task.isSuccessful) task.result else null)
                }
            }

        override suspend fun deleteToken(): Boolean =
            suspendCancellableCoroutine { continuation ->
                messaging.deleteToken().addOnCompleteListener { task ->
                    continuation.resume(task.isSuccessful)
                }
            }
    }
