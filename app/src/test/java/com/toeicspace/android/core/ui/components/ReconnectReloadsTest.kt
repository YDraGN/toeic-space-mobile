package com.toeicspace.android.core.ui.components

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.testing.FakeNetworkMonitor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReconnectReloadsTest {
    private val network = FakeNetworkMonitor(isOnline = false)
    private var reloadCount = 0

    private fun TestScope.reloads() = ReconnectReloads(nowMillis = { currentTime })

    /** What the composable does while an error is on screen; cancel it to take the error away. */
    private fun TestScope.show(
        reloads: ReconnectReloads,
        error: AppError = AppError.Network,
        place: String = "page",
        onReload: () -> Unit = { reloadCount++ },
    ): Job {
        val job = backgroundScope.launch { reloads.watch(place, error, network.isOnline, onReload) }
        runCurrent()
        return job
    }

    private fun TestScope.waitLong() = advanceTimeBy(ONE_HOUR)

    @Test
    fun `nothing reloads while the device stays offline`() =
        runTest {
            show(reloads())
            waitLong()
            assertEquals(0, reloadCount)
        }

    @Test
    fun `the network coming back reloads once when that works`() =
        runTest {
            lateinit var error: Job
            error =
                show(reloads()) {
                    reloadCount++
                    error.cancel()
                }
            network.setOnline(true)
            waitLong()
            assertEquals(1, reloadCount)
        }

    @Test
    fun `failures right after reconnecting get two more tries and then stop`() =
        runTest {
            show(reloads())
            network.setOnline(true)
            waitLong()
            assertEquals(3, reloadCount)
        }

    @Test
    fun `an error that comes back after each reload does not start the count again`() =
        runTest {
            val reloads = reloads()
            var error = show(reloads)
            network.setOnline(true)
            repeat(10) {
                advanceTimeBy(10_000)
                // Loading replaces the error, then the server does not answer.
                error.cancel()
                error = show(reloads, AppError.ServerUnreachable)
            }
            assertEquals(3, reloadCount)
        }

    @Test
    fun `a server that is down while the network is up never reloads by itself`() =
        runTest {
            network.setOnline(true)
            show(reloads(), AppError.ServerUnreachable)
            waitLong()
            assertEquals(0, reloadCount)
        }

    @Test
    fun `other errors never reload, even across a reconnection`() =
        runTest {
            val reloads = reloads()
            show(reloads, AppError.ServerUnreachable, place = "a")
            show(reloads, AppError.Unauthorized, place = "b")
            show(reloads, AppError.Server(code = null, status = 500), place = "c")
            show(reloads, AppError.Unknown, place = "d")
            network.setOnline(true)
            waitLong()
            assertEquals(0, reloadCount)
        }

    @Test
    fun `an answer from the server ends the follow-ups`() =
        runTest {
            val reloads = reloads()
            val error = show(reloads)
            network.setOnline(true)
            advanceTimeBy(1_000)
            error.cancel()
            show(reloads, AppError.Server(code = null, status = 500))
            waitLong()
            assertEquals(1, reloadCount)
        }

    @Test
    fun `a server failure long after the reconnection is not followed up`() =
        runTest {
            val reloads = reloads()
            val error = show(reloads)
            network.setOnline(true)
            advanceTimeBy(1_000)
            error.cancel()
            waitLong()
            show(reloads, AppError.ServerUnreachable)
            waitLong()
            assertEquals(1, reloadCount)
        }

    @Test
    fun `a network that returned while the page was hidden reloads when it is back`() =
        runTest {
            val reloads = reloads()
            show(reloads).cancel()
            network.setOnline(true)
            waitLong()
            assertEquals(0, reloadCount)

            lateinit var error: Job
            error =
                show(reloads) {
                    reloadCount++
                    error.cancel()
                }
            waitLong()
            assertEquals(1, reloadCount)
        }

    @Test
    fun `losing the network again starts afresh for the next reconnection`() =
        runTest {
            show(reloads())
            network.setOnline(true)
            waitLong()
            network.setOnline(false)
            waitLong()
            assertEquals(3, reloadCount)

            network.setOnline(true)
            advanceTimeBy(1_000)
            assertEquals(4, reloadCount)
        }

    @Test
    fun `a network that drops at once does not reload`() =
        runTest {
            show(reloads())
            network.setOnline(true)
            advanceTimeBy(100)
            network.setOnline(false)
            waitLong()
            assertEquals(0, reloadCount)
        }

    @Test
    fun `each error on a page reloads its own part once`() =
        runTest {
            val reloads = reloads()
            val calls = mutableListOf<String>()
            listOf("tests", "sets", "history").forEach { place ->
                lateinit var error: Job
                error =
                    show(reloads, place = place) {
                        calls += place
                        error.cancel()
                    }
            }
            network.setOnline(true)
            waitLong()
            assertEquals(listOf("tests", "sets", "history"), calls)
        }

    private companion object {
        const val ONE_HOUR = 3_600_000L
    }
}
