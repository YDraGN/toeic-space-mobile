package com.toeicspace.android.core.notifications

import com.toeicspace.android.core.datastore.UserPreferencesDataSource
import com.toeicspace.android.core.model.AuthUser
import com.toeicspace.android.core.model.UserRole
import com.toeicspace.android.core.network.DeviceApiService
import com.toeicspace.android.core.network.model.DeviceTokenRequestDto
import com.toeicspace.android.testing.FakePushTokenProvider
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.InMemoryPreferencesDataStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class PushTokenRegistrarTest {
    private val session = FakeSessionRepository(isOnboardingCompleted = true, isGuest = true)
    private val tokens = FakePushTokenProvider("t1")
    private val api = FakeDeviceApiService()
    private val preferences = UserPreferencesDataSource(InMemoryPreferencesDataStore())
    private val registrar = PushTokenRegistrar(session, tokens, api, preferences, Json)

    private fun TestScope.follow() =
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            registrar.followSession()
        }

    @Test
    fun `a guest registers nothing and keeps the token`() =
        runTest {
            follow()

            assertEquals(emptyList<String>(), api.registered)
            assertEquals(0, tokens.deleteCount)
        }

    @Test
    fun `signing in registers this device and a new token replaces it`() =
        runTest {
            follow()
            session.signIn(LAN)
            assertEquals(listOf("t1"), api.registered)

            tokens.token = "t2"
            registrar.onTokenChanged()

            assertEquals(listOf("t1", "t2"), api.registered)
            assertEquals("t2", preferences.registeredPushToken.first())
        }

    @Test
    fun `a new token without an account is not sent`() =
        runTest {
            registrar.onTokenChanged()

            assertEquals(emptyList<String>(), api.registered)
        }

    @Test
    fun `a session that ends on its own also gives up the token`() =
        runTest {
            follow()
            session.signIn(LAN)

            session.expireSession()

            assertEquals(1, tokens.deleteCount)
            assertNull(preferences.registeredPushToken.first())
        }

    @Test
    fun `a token that could not be deleted is tried again on the next start`() =
        runTest {
            val firstRun = follow()
            session.signIn(LAN)
            tokens.canDelete = false
            session.signOut()
            assertEquals("t1", preferences.registeredPushToken.first())
            firstRun.cancel()

            tokens.canDelete = true
            follow()

            assertEquals(2, tokens.deleteCount)
            assertNull(preferences.registeredPushToken.first())
        }

    @Test
    fun `a failed registration still counts, since its answer may be what got lost`() =
        runTest {
            api.fails = true
            follow()
            session.signIn(LAN)
            session.signOut()

            assertEquals(1, tokens.deleteCount)
        }

    @Test
    fun `no token means nothing to send`() =
        runTest {
            tokens.token = null
            follow()
            session.signIn(LAN)

            assertEquals(emptyList<String>(), api.registered)
        }

    private class FakeDeviceApiService : DeviceApiService {
        val registered = mutableListOf<String>()
        var fails = false

        override suspend fun register(body: DeviceTokenRequestDto) {
            if (fails) throw IOException("Connection reset")
            registered += body.token
        }
    }

    private companion object {
        val LAN = AuthUser("u1", "Lan", "lan@example.com", UserRole.User)
    }
}
