package com.toeicspace.android.core.realtime

import com.microsoft.signalr.HttpRequestException
import com.microsoft.signalr.HubConnection
import com.microsoft.signalr.HubConnectionBuilder
import com.microsoft.signalr.HubException
import com.toeicspace.android.core.datastore.SessionTokenStore
import com.toeicspace.android.core.network.RefreshResult
import com.toeicspace.android.core.network.TokenRefresher
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.plugins.RxJavaPlugins
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.net.HttpURLConnection.HTTP_FORBIDDEN
import java.net.HttpURLConnection.HTTP_NOT_FOUND
import java.net.HttpURLConnection.HTTP_UNAUTHORIZED
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.Duration.Companion.seconds

private val START_TIMEOUT = 30.seconds
private val CALL_TIMEOUT = 15.seconds

/** [HubConnector] on Microsoft's Java client, the only place that knows about it and RxJava. */
class SignalRHubConnector(
    private val baseUrl: String,
    private val sessionTokenStore: SessionTokenStore,
    private val tokenRefresher: TokenRefresher,
) : HubConnector {
    init {
        // An error that arrives after its subscriber left would otherwise crash the app. Only the
        // SignalR client uses RxJava here, and a lost connection already ends the messages.
        RxJavaPlugins.setErrorHandler { }
    }

    override suspend fun connect(
        path: String,
        targets: Set<String>,
    ): HubSession {
        val token = accessToken(rejected = null)
        return try {
            open(path, targets, token)
        } catch (exception: HttpRequestException) {
            if (exception.statusCode != HTTP_UNAUTHORIZED) throw exception.toIOException()
            // The same single retry TokenAuthenticator gives a REST call.
            try {
                open(path, targets, accessToken(rejected = token))
            } catch (second: HttpRequestException) {
                throw second.toIOException()
            }
        }
    }

    private suspend fun open(
        path: String,
        targets: Set<String>,
        token: String,
    ): HubSession {
        val connection =
            HubConnectionBuilder
                .create(baseUrl.trimEnd('/') + path)
                .withAccessTokenProvider(Single.just(token))
                .build()
        val session = SignalRHubSession(connection, targets)
        try {
            session.start()
        } catch (exception: Throwable) {
            session.close()
            throw exception
        }
        return session
    }

    private suspend fun accessToken(rejected: String?): String {
        val stored = sessionTokenStore.accessToken()
        if (stored != null && stored.value != rejected && tokenRefresher.isUsable(stored)) {
            return stored.value
        }
        // Refresh tokens are single use: leaving the page must not lose the answer.
        val result =
            withContext(NonCancellable) { tokenRefresher.refresh(rejected ?: stored?.value) }
        return when (result) {
            is RefreshResult.Refreshed -> result.accessToken.value
            RefreshResult.SessionEnded -> throw HubRefusedException("Signed out")
            RefreshResult.Unavailable -> throw IOException("No access token")
        }
    }

    private fun HttpRequestException.toIOException(): IOException =
        when (statusCode) {
            HTTP_UNAUTHORIZED, HTTP_FORBIDDEN, HTTP_NOT_FOUND ->
                HubRefusedException("Hub answered $statusCode")
            else -> IOException(this)
        }
}

private class SignalRHubSession(
    private val connection: HubConnection,
    targets: Set<String>,
) : HubSession {
    private val received = Channel<HubMessage>(Channel.UNLIMITED)
    override val messages: Flow<HubMessage> = received.receiveAsFlow()

    init {
        targets.forEach { target ->
            // A plain map needs no reflection on our classes.
            connection.on(
                target,
                { payload: Map<*, *>? ->
                    if (payload != null) received.trySend(HubMessage(target, payload))
                },
                Map::class.java,
            )
        }
        connection.onClosed { received.close() }
    }

    suspend fun start() =
        withTimeoutOrNull(START_TIMEOUT) { connection.start().await() }
            ?: throw IOException("The hub did not answer")

    override suspend fun invoke(
        method: String,
        vararg args: Any,
    ) {
        withTimeoutOrNull(CALL_TIMEOUT) {
            val call =
                try {
                    connection.invoke(method, *args)
                } catch (exception: RuntimeException) {
                    // Thrown, not returned, when the connection is already gone.
                    throw IOException(exception)
                }
            call.await()
        } ?: throw IOException("$method was not answered")
    }

    override fun close() {
        received.close()
        // Without a network the goodbye can take a minute to fail, so nobody waits for it.
        connection
            .stop()
            .onErrorComplete()
            .doOnTerminate(::release)
            .subscribe()
    }

    /** Ends the threads of the client's own HTTP stack. */
    private fun release() {
        try {
            connection.close()
        } catch (_: RuntimeException) {
            // Already closed by the failure that brought us here.
        }
    }
}

private suspend fun Completable.await() =
    suspendCancellableCoroutine { continuation ->
        val subscription =
            subscribe(
                { continuation.resume(Unit) },
                { error -> continuation.resumeWithException(error.toCallError()) },
            )
        continuation.invokeOnCancellation { subscription.dispose() }
    }

/** Leaves the HTTP status visible to the connector; everything else becomes an [IOException]. */
private fun Throwable.toCallError(): Throwable =
    when (this) {
        is HttpRequestException, is IOException -> this
        is HubException -> HubCallException(message.orEmpty())
        else -> IOException(this)
    }
