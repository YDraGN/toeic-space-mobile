package com.toeicspace.android.core.notifications

import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.datastore.UserPreferencesDataSource
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.core.network.DeviceApiService
import com.toeicspace.android.core.network.model.DeviceTokenRequestDto
import com.toeicspace.android.core.network.safeApiCall
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps push notifications tied to the signed-in account: the device token is sent to the backend
 * while someone is signed in, and thrown away once nobody is, however the session ended (signed
 * out, expired, password changed). Failures are silent and tried again on the next app start.
 */
@Singleton
class PushTokenRegistrar
    @Inject
    constructor(
        private val sessionRepository: SessionRepository,
        private val pushTokens: PushTokenProvider,
        private val deviceApiService: DeviceApiService,
        private val userPreferences: UserPreferencesDataSource,
        private val json: Json,
    ) {
        private val mutex = Mutex()

        private val userId =
            sessionRepository.session
                .filterIsInstance<SessionState.Ready>()
                .map { it.user?.id }

        /** Runs for as long as the app does. */
        suspend fun followSession() = userId.distinctUntilChanged().collect { sync() }

        /** Firebase replaced this device's token. */
        suspend fun onTokenChanged() = sync()

        // One at a time, on the session as it is by then: a slow delete from the last sign-out must
        // not throw away the token the next account has just registered.
        private suspend fun sync() =
            mutex.withLock {
                if (userId.first() != null) register() else forget()
            }

        private suspend fun register() {
            val token = pushTokens.token() ?: return
            // Saved first: the backend may have stored the token even when its answer gets lost.
            userPreferences.setRegisteredPushToken(token)
            safeApiCall(json) { deviceApiService.register(DeviceTokenRequestDto(token)) }
        }

        private suspend fun forget() {
            if (userPreferences.registeredPushToken.first() == null) return
            if (pushTokens.deleteToken()) userPreferences.setRegisteredPushToken(null)
        }
    }
