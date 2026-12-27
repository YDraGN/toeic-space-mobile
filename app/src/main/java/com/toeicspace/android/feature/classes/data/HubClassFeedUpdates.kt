package com.toeicspace.android.feature.classes.data

import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.di.ApplicationScope
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.core.network.NetworkMonitor
import com.toeicspace.android.core.realtime.HubCallException
import com.toeicspace.android.core.realtime.HubConnector
import com.toeicspace.android.core.realtime.HubMessage
import com.toeicspace.android.core.realtime.HubRefusedException
import com.toeicspace.android.core.realtime.HubSession
import com.toeicspace.android.feature.classes.domain.ClassFeedUpdates
import com.toeicspace.android.feature.classes.domain.FeedEvent
import com.toeicspace.android.feature.classes.domain.FeedSignal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Same address as the web app: the gateway sends /classroom to the Classroom service. */
private const val HUB_PATH = "/classroom/hubs/classroom"
private const val JOIN = "JoinClassroom"
private const val LEAVE = "LeaveClassroom"
private const val ACCESS_DENIED = "classroom_access_denied"

/** Long enough to go from the feed to a post, or to rotate, on the same connection. */
private val LINGER = 1500.milliseconds
private val LEAVE_TIMEOUT = 1.seconds
private val FIRST_RETRY = 1.seconds
private val LONGEST_RETRY = 30.seconds
private const val LONGEST_RETRY_ATTEMPT = 5
private const val RETRY_JITTER = 0.25

/** A connection that lasted this long was a good one, so the next retry is quick again. */
private val STABLE_AFTER = 30.seconds
private const val SEEN_LIMIT = 500

private val EventByTarget = FeedEvent.entries.associateBy { it.target }

@Singleton
internal class HubClassFeedUpdates
    @Inject
    constructor(
        private val connector: HubConnector,
        private val sessionRepository: SessionRepository,
        private val networkMonitor: NetworkMonitor,
        @param:ApplicationScope private val scope: CoroutineScope,
    ) : ClassFeedUpdates {
        private val feeds = ConcurrentHashMap<String, Flow<FeedSignal>>()

        override fun watch(classId: String): Flow<FeedSignal> =
            feeds.getOrPut(classId) { SharedFeed(classId).signals }

        /** One connection for every open screen of the class. */
        private inner class SharedFeed(
            private val classId: String,
        ) {
            /** Joined or Denied, for a screen that comes later; null while there is no connection. */
            @Volatile
            private var standing: FeedSignal? = null

            @OptIn(ExperimentalCoroutinesApi::class)
            val signals: Flow<FeedSignal> =
                sessionRepository.session
                    .map { (it as? SessionState.Ready)?.user?.id }
                    .distinctUntilChanged()
                    // Another account never gets what was opened for the previous one.
                    .flatMapLatest { if (it == null) emptyFlow() else flow { stayConnected() } }
                    .shareIn(
                        scope,
                        SharingStarted.WhileSubscribed(LINGER.inWholeMilliseconds),
                    ).onSubscription { standing?.let { emit(it) } }

            private suspend fun FlowCollector<FeedSignal>.stayConnected() {
                standing = null
                val seen = SeenEvents()
                var attempt = 0
                while (true) {
                    networkMonitor.isOnline.first { it }
                    try {
                        val wasStable = listen(seen)
                        if (wasStable) attempt = 0
                    } catch (_: HubRefusedException) {
                        // Switched off on this server: pull to refresh is all there is.
                        return
                    } catch (exception: HubCallException) {
                        if (ACCESS_DENIED in exception.message.orEmpty()) {
                            standing = FeedSignal.Denied
                            emit(FeedSignal.Denied)
                            return
                        }
                    } catch (_: IOException) {
                        // Out of reach for now.
                    }
                    waitToRetry(attempt)
                    attempt++
                }
            }

            /** Until the connection is lost; true when it had been up for a while. */
            private suspend fun FlowCollector<FeedSignal>.listen(seen: SeenEvents): Boolean {
                val session = connector.connect(HUB_PATH, EventByTarget.keys)
                var isJoined = false
                var isStable = false
                try {
                    session.invoke(JOIN, classId)
                    isJoined = true
                    standing = FeedSignal.Joined
                    emit(FeedSignal.Joined)
                    coroutineScope {
                        val timer =
                            launch {
                                delay(STABLE_AFTER)
                                isStable = true
                            }
                        session.messages.collect { message ->
                            message.toSignal(seen)?.let { emit(it) }
                        }
                        timer.cancel()
                    }
                } finally {
                    standing = null
                    session.leave(isJoined)
                }
                return isStable
            }

            private suspend fun HubSession.leave(isJoined: Boolean) =
                withContext(NonCancellable) {
                    try {
                        if (isJoined) withTimeoutOrNull(LEAVE_TIMEOUT) { invoke(LEAVE, classId) }
                    } catch (_: IOException) {
                        // Closing ends the membership as well.
                    } finally {
                        close()
                    }
                }

            private fun HubMessage.toSignal(seen: SeenEvents): FeedSignal? {
                val event = EventByTarget[target]
                val postId = string("postId")
                val eventId = string("eventId")
                return when {
                    event == null || postId == null || eventId == null -> null
                    !string("classId").equals(classId, ignoreCase = true) -> null
                    // A new post and its event share an id, so the name is part of the key.
                    !seen.add("$target:$eventId") -> null
                    else -> FeedSignal.Changed(event, postId)
                }
            }
        }

        /** Waits longer after each failure, but not once the network is back. */
        private suspend fun waitToRetry(attempt: Int) {
            withTimeoutOrNull(retryDelay(attempt)) {
                networkMonitor.isOnline.dropWhile { it }.first { it }
            }
        }

        private fun retryDelay(attempt: Int): Duration {
            val doubled = FIRST_RETRY * (1 shl attempt.coerceAtMost(LONGEST_RETRY_ATTEMPT))
            // A restarted server is not met by every phone at the same moment.
            val jitter = 1 + Random.nextDouble(-RETRY_JITTER, RETRY_JITTER)
            return doubled.coerceAtMost(LONGEST_RETRY) * jitter
        }
    }

/** The latest events, so one that is delivered twice is told once. */
private class SeenEvents {
    private val keys = LinkedHashSet<String>()

    fun add(key: String): Boolean {
        if (!keys.add(key)) return false
        if (keys.size > SEEN_LIMIT) keys.remove(keys.first())
        return true
    }
}
