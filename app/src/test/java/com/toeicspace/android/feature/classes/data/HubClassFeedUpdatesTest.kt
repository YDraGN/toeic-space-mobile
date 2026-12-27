package com.toeicspace.android.feature.classes.data

import com.toeicspace.android.core.realtime.HubCallException
import com.toeicspace.android.core.realtime.HubRefusedException
import com.toeicspace.android.feature.classes.domain.FeedEvent
import com.toeicspace.android.feature.classes.domain.FeedSignal
import com.toeicspace.android.testing.FakeHubConnector
import com.toeicspace.android.testing.FakeNetworkMonitor
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.TestUser
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class HubClassFeedUpdatesTest {
    private val hub = FakeHubConnector()
    private val network = FakeNetworkMonitor()
    private val session = FakeSessionRepository(user = TestUser)

    private fun TestScope.updates() = HubClassFeedUpdates(hub, session, network, backgroundScope)

    private fun TestScope.watch(
        updates: HubClassFeedUpdates,
        into: MutableList<FeedSignal> = mutableListOf(),
    ): Job =
        backgroundScope.launch { updates.watch("c1").collect { into += it } }.also { runCurrent() }

    @Test
    fun `joins while a screen watches, then leaves and disconnects`() =
        runTest {
            val updates = updates()
            assertEquals(0, hub.attempts)
            val signals = mutableListOf<FeedSignal>()
            val screen = watch(updates, signals)
            assertEquals(listOf("JoinClassroom c1"), hub.current.calls)
            assertEquals(listOf<FeedSignal>(FeedSignal.Joined), signals)

            screen.cancel()
            advanceTimeBy(2_000)

            assertEquals(listOf("JoinClassroom c1", "LeaveClassroom c1"), hub.current.calls)
            assertTrue(hub.current.isClosed)
            advanceTimeBy(120_000)
            assertEquals(1, hub.attempts)
        }

    @Test
    fun `going from the feed to a post keeps the connection`() =
        runTest {
            val updates = updates()
            val feed = watch(updates)
            feed.cancel()
            advanceTimeBy(500)
            val signals = mutableListOf<FeedSignal>()
            watch(updates, signals)
            advanceTimeBy(5_000)

            assertEquals(1, hub.attempts)
            assertFalse(hub.current.isClosed)
            // The page is told to read again: it did not hear what came before.
            assertEquals(listOf<FeedSignal>(FeedSignal.Joined), signals)
        }

    @Test
    fun `a lost connection is opened and joined again`() =
        runTest {
            val signals = mutableListOf<FeedSignal>()
            watch(updates(), signals)
            hub.current.drop()
            runCurrent()
            assertTrue(hub.current.isClosed)
            assertEquals(1, hub.attempts)

            advanceTimeBy(1_300)

            assertEquals(2, hub.attempts)
            assertEquals("JoinClassroom c1", hub.current.calls.first())
            assertEquals(listOf<FeedSignal>(FeedSignal.Joined, FeedSignal.Joined), signals)
        }

    @Test
    fun `an unreachable hub is asked less and less often and never fails`() =
        runTest {
            hub.connectError = IOException("down")
            val signals = mutableListOf<FeedSignal>()
            watch(updates(), signals)

            advanceTimeBy(10 * 60_000)

            // 1, 2, 4, 8 and 16 seconds, then every 30: around 24 attempts.
            assertTrue("${hub.attempts} attempts", hub.attempts in 18..32)
            assertTrue(signals.isEmpty())

            hub.connectError = null
            advanceTimeBy(40_000)
            assertEquals(listOf<FeedSignal>(FeedSignal.Joined), signals)
        }

    @Test
    fun `offline it waits, and connects as soon as the network is back`() =
        runTest {
            network.setOnline(false)
            watch(updates())
            advanceTimeBy(60_000)
            assertEquals(0, hub.attempts)

            hub.connectError = IOException("down")
            network.setOnline(true)
            advanceTimeBy(60_000)
            val before = hub.attempts
            network.setOnline(false)
            runCurrent()
            hub.connectError = null
            network.setOnline(true)
            runCurrent()

            assertEquals(before + 1, hub.attempts)
        }

    @Test
    fun `a refused join is told once and not repeated`() =
        runTest {
            hub.joinError = HubCallException("HubException: classroom_access_denied")
            val signals = mutableListOf<FeedSignal>()
            watch(updates(), signals)

            advanceTimeBy(120_000)

            assertEquals(1, hub.attempts)
            assertTrue(hub.current.isClosed)
            assertEquals(listOf<FeedSignal>(FeedSignal.Denied), signals)
        }

    @Test
    fun `a join that fails for another reason is tried again`() =
        runTest {
            hub.joinError = HubCallException("An unexpected error occurred")
            watch(updates())
            advanceTimeBy(1_300)
            assertEquals(2, hub.attempts)
            assertTrue(hub.sessions.first().isClosed)
        }

    @Test
    fun `a hub that is switched off is left alone`() =
        runTest {
            hub.connectError = HubRefusedException("Hub answered 404")
            watch(updates())
            advanceTimeBy(120_000)
            assertEquals(1, hub.attempts)
        }

    @Test
    fun `an event is told once and only for this class`() =
        runTest {
            val signals = mutableListOf<FeedSignal>()
            watch(updates(), signals)
            hub.current.send("PostUpdated", eventId = "e1")
            hub.current.send("PostUpdated", eventId = "e1")
            hub.current.send("PostUpdated", eventId = "e2", classId = "c2")
            // The same id under another name is another event.
            hub.current.send("PostReplyCreated", eventId = "e1", classId = "C1")
            hub.current.send("SomethingNew", eventId = "e3")
            runCurrent()

            assertEquals(
                listOf(
                    FeedSignal.Joined,
                    FeedSignal.Changed(FeedEvent.POST_UPDATED, "p1"),
                    FeedSignal.Changed(FeedEvent.REPLY_CREATED, "p1"),
                ),
                signals,
            )
        }

    @Test
    fun `signing out ends the connection at once`() =
        runTest {
            watch(updates())
            session.signOut()
            runCurrent()
            assertTrue(hub.current.isClosed)

            session.signIn(TestUser.copy(id = "other"))
            runCurrent()
            assertEquals(2, hub.sessions.size)
        }
}
