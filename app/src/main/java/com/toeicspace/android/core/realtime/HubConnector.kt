package com.toeicspace.android.core.realtime

import kotlinx.coroutines.flow.Flow
import java.io.IOException

/** Opens connections to the backend's SignalR hubs. Tests use a fake. */
interface HubConnector {
    /**
     * Opens [path], a path under the API address, as the signed-in user. Only messages named in
     * [targets] are heard.
     *
     * @throws HubRefusedException when trying again would not help.
     * @throws IOException when the hub cannot be reached now.
     */
    suspend fun connect(
        path: String,
        targets: Set<String>,
    ): HubSession
}

/** One open connection. It never reconnects by itself: the server forgets it once it is closed. */
interface HubSession {
    /** Can be collected once; completes when the connection is lost or closed. */
    val messages: Flow<HubMessage>

    /**
     * Calls a hub method and waits until the server has run it.
     *
     * @throws HubCallException when the server refused the call.
     * @throws IOException when there was no answer.
     */
    suspend fun invoke(
        method: String,
        vararg args: Any,
    )

    /** Returns at once; the connection ends in the background. */
    fun close()
}

data class HubMessage(
    val target: String,
    /** The JSON object sent with the message. */
    val payload: Map<*, *>,
) {
    fun string(key: String): String? = payload[key] as? String
}

/** The hub is switched off on this server, or this user may not use it. */
class HubRefusedException(
    message: String,
) : IOException(message)

/** The server ran the hub method and it failed. */
class HubCallException(
    message: String,
) : IOException(message)
