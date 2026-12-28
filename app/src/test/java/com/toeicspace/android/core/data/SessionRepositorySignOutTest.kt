package com.toeicspace.android.core.data

import com.toeicspace.android.core.data.repository.SessionRepositoryImpl
import com.toeicspace.android.core.datastore.AccessToken
import com.toeicspace.android.core.datastore.SessionTokens
import com.toeicspace.android.core.datastore.UserPreferencesDataSource
import com.toeicspace.android.core.model.AuthUser
import com.toeicspace.android.core.model.UserRole
import com.toeicspace.android.core.network.SessionApiService
import com.toeicspace.android.testing.FakeSessionTokenStore
import com.toeicspace.android.testing.InMemoryPreferencesDataStore
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class SessionRepositorySignOutTest {
    private val server = MockWebServer()
    private val tokenStore = FakeSessionTokenStore()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.close()

    /** Signs out and returns what reached the server, by method and path. */
    private suspend fun TestScope.signOut(pushToken: String?): Map<String, Pair<String?, String?>> {
        val preferences = UserPreferencesDataSource(InMemoryPreferencesDataStore())
        preferences.setRegisteredPushToken(pushToken)
        tokenStore.save(SessionTokens(AccessToken("access", 1), "refresh", 1), LAN)
        repeat(2) { server.enqueue(MockResponse.Builder().code(204).build()) }
        val retrofit =
            Retrofit
                .Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(Json.asConverterFactory("application/json".toMediaType()))
                .build()
        val requests = TestScope(testScheduler)
        SessionRepositoryImpl(
            preferences,
            tokenStore,
            retrofit.create(SessionApiService::class.java),
            Json,
            requests,
        ).signOut()
        testScheduler.advanceUntilIdle()
        requests.coroutineContext.job.children
            .toList()
            .joinAll()
        return List(server.requestCount) { server.takeRequest() }.associate {
            "${it.method} ${it.target}" to (it.headers["Authorization"] to it.body?.utf8())
        }
    }

    @Test
    fun `signing out stops push for the account that leaves`() =
        runTest {
            val requests = signOut(pushToken = "t1")

            assertNull(tokenStore.accessToken())
            assertEquals(
                mapOf(
                    "DELETE /notification/api/v1/devices" to
                        ("Bearer access" to """{"token":"t1"}"""),
                    "POST /identity/api/auth/logout" to (null to """{"refreshToken":"refresh"}"""),
                ),
                requests,
            )
        }

    @Test
    fun `a device that never registered only signs out`() =
        runTest {
            assertEquals(
                setOf("POST /identity/api/auth/logout"),
                signOut(pushToken = null).keys,
            )
        }

    private companion object {
        val LAN = AuthUser("u1", "Lan", "lan@example.com", UserRole.User)
    }
}
