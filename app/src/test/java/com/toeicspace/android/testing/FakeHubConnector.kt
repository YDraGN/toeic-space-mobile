package com.toeicspace.android.testing

import com.toeicspace.android.core.realtime.HubConnector
import com.toeicspace.android.core.realtime.HubMessage
import com.toeicspace.android.core.realtime.HubSession
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import java.io.IOException

class FakeHubConnector : HubConnector {
    /** Thrown by every attempt while it is set. */
    var connectError: IOException? = null

    /** Thrown when joining while it is set. */
    var joinError: IOException? = null
    var attempts = 0
        private set
    val sessions = mutableListOf<Session>()
    val current: Session get() = sessions.last()

    override suspend fun connect(
        path: String,
        targets: Set<String>,
    ): HubSession {
        attempts++
        connectError?.let { throw it }
        return Session().also { sessions += it }
    }

    inner class Session : HubSession {
        private val channel = Channel<HubMessage>(Channel.UNLIMITED)
        override val messages = channel.receiveAsFlow()
        val calls = mutableListOf<String>()
        var isClosed = false
            private set

        override suspend fun invoke(
            method: String,
            vararg args: Any,
        ) {
            calls += "$method ${args.joinToString()}"
            if (method == "JoinClassroom") joinError?.let { throw it }
        }

        override fun close() {
            isClosed = true
            channel.close()
        }

        fun send(
            target: String,
            eventId: String = "e1",
            postId: String = "p1",
            classId: String = "c1",
        ) {
            val payload = mapOf("eventId" to eventId, "classId" to classId, "postId" to postId)
            channel.trySend(HubMessage(target, payload))
        }

        /** The connection breaks. */
        fun drop() {
            channel.close()
        }
    }
}
