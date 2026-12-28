package com.toeicspace.android.core.realtime

import com.toeicspace.android.core.common.Clock
import com.toeicspace.android.core.datastore.AccessToken
import com.toeicspace.android.core.datastore.SessionTokens
import com.toeicspace.android.core.network.SessionApiService
import com.toeicspace.android.core.network.TokenRefresher
import com.toeicspace.android.testing.FakeSessionTokenStore
import com.toeicspace.android.testing.TestUser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList

private const val NOW = 1_000_000L
private const val END = '\u001e'
private const val PATH = "/classroom/hubs/classroom"

/** The real client with the app's OkHttp against a small server that speaks SignalR's protocol. */
class SignalRHubConnectorTest {
    private val server = MockWebServer()
    private val store = FakeSessionTokenStore { NOW }
    private val tokens = CopyOnWriteArrayList<String?>()
    private var refusedTokens = emptySet<String>()
    private var negotiateStatus = 200
    private lateinit var connector: SignalRHubConnector

    private val hub =
        object : WebSocketListener() {
            override fun onMessage(
                webSocket: WebSocket,
                bytes: ByteString,
            ) = bytes
                .utf8()
                .split(END)
                .filter { it.isNotEmpty() }
                .forEach { answer(webSocket, it) }

            override fun onClosing(
                webSocket: WebSocket,
                code: Int,
                reason: String,
            ) {
                webSocket.close(code, null)
            }
        }

    private fun answer(
        webSocket: WebSocket,
        message: String,
    ) {
        when {
            "\"protocol\"" in message -> webSocket.send("{}$END")
            "\"Join\"" in message -> {
                webSocket.send("""{"type":3,"invocationId":"1"}$END""")
                val change = """{"eventId":"e1","classId":"c1","postId":"p1","replyId":null}"""
                webSocket.send("""{"type":1,"target":"PostCreated","arguments":[$change]}$END""")
            }
            "\"Refuse\"" in message ->
                webSocket.send("""{"type":3,"invocationId":"1","error":"HubException: no"}$END""")
            "\"Drop\"" in message -> webSocket.send("""{"type":7}$END""")
        }
    }

    @Before
    fun setUp() {
        server.dispatcher =
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.url.encodedPath
                    val token = request.headers["Authorization"]?.removePrefix("Bearer ")
                    return when {
                        "refresh" in path -> json(REFRESHED)
                        path.endsWith("/negotiate") -> {
                            tokens += token
                            val status = if (token in refusedTokens) 401 else negotiateStatus
                            if (status == 200) json(NEGOTIATED) else MockResponse(code = status)
                        }
                        else -> MockResponse.Builder().webSocketUpgrade(hub).build()
                    }
                }
            }
        server.start()
        val retrofit =
            Retrofit
                .Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(
                    Json { ignoreUnknownKeys = true }
                        .asConverterFactory("application/json".toMediaType()),
                ).build()
        val clock = Clock { NOW }
        val refresher =
            TokenRefresher(retrofit.create(SessionApiService::class.java), store, clock)
        connector = SignalRHubConnector(server.url("/").toString(), store, refresher)
        signIn(expiresAt = NOW + 600_000)
    }

    @After
    fun tearDown() = server.close()

    private fun json(body: String) =
        MockResponse
            .Builder()
            .setHeader("Content-Type", "application/json")
            .body(body)
            .build()

    private fun signIn(expiresAt: Long) =
        runBlocking {
            store.save(
                SessionTokens(AccessToken("access-1", expiresAt), "refresh-1", Long.MAX_VALUE),
                TestUser,
            )
        }

    private suspend fun connect() = connector.connect(PATH, setOf("PostCreated"))

    private fun live(test: suspend () -> Unit) = runBlocking { withTimeout(20_000) { test() } }

    @Test
    fun `calls a method and hears a message`() =
        live {
            val session = connect()
            session.invoke("Join", "c1")
            val message = session.messages.first()
            assertEquals("PostCreated", message.target)
            assertEquals("p1", message.string("postId"))
            assertEquals(null, message.string("replyId"))
            assertEquals(listOf<String?>("access-1"), tokens)
            session.close()
        }

    @Test
    fun `a refused call is told apart from a lost connection`() =
        live {
            val session = connect()
            val refusal = runCatching { session.invoke("Refuse") }.exceptionOrNull()
            assertTrue("$refusal", refusal is HubCallException)
            assertTrue("no" in refusal?.message.orEmpty())
            session.close()
        }

    @Test
    fun `the messages end when the server closes`() =
        live {
            val session = connect()
            val call = runCatching { session.invoke("Drop") }.exceptionOrNull()
            assertTrue("$call", call is IOException && call !is HubCallException)
            assertTrue(session.messages.toList().isEmpty())
            session.close()
        }

    @Test
    fun `an expired token is refreshed first`() =
        live {
            signIn(expiresAt = NOW)
            connect().close()
            assertEquals(listOf<String?>("access-2"), tokens)
        }

    @Test
    fun `a rejected token is refreshed once`() =
        live {
            refusedTokens = setOf("access-1")
            connect().close()
            assertEquals(listOf<String?>("access-1", "access-2"), tokens)

            refusedTokens = setOf("access-1", "access-2")
            assertThrows(HubRefusedException::class.java) { runBlocking { connect() } }
        }

    @Test
    fun `a missing hub is refused, a broken one is not`() {
        negotiateStatus = 404
        assertThrows(HubRefusedException::class.java) { runBlocking { connect() } }
        negotiateStatus = 503
        val error = assertThrows(IOException::class.java) { runBlocking { connect() } }
        assertTrue(error !is HubRefusedException)
        server.close()
        assertThrows(IOException::class.java) { runBlocking { connect() } }
    }

    private companion object {
        const val NEGOTIATED =
            """{"negotiateVersion":1,"connectionId":"c","connectionToken":"t",
                "availableTransports":[
                {"transport":"WebSockets","transferFormats":["Text","Binary"]}]}"""
        const val REFRESHED =
            """{"accessToken":"access-2","tokenType":"Bearer","expiresIn":600,
                "expiresAt":"2026-10-30T10:10:00+00:00",
                "user":{"id":"user-1","fullName":"Oysteic","email":"o@toeicspace.test","role":"User"},
                "refreshToken":"refresh-2","refreshTokenExpiresAt":"2099-01-01T00:00:00+00:00"}"""
    }
}
