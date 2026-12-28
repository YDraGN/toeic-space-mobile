package com.toeicspace.android.feature.studytools.alarm

import com.toeicspace.android.core.database.OfflineOwner
import com.toeicspace.android.feature.studytools.data.StudyToolsStore
import com.toeicspace.android.feature.studytools.domain.DeviceTime
import com.toeicspace.android.feature.studytools.domain.StudyContent
import com.toeicspace.android.feature.studytools.domain.StudyKind
import com.toeicspace.android.feature.studytools.domain.TimerPhase
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.InMemoryPreferencesDataStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class StudyTimerControllerTest {
    private var now = DeviceTime(wallMillis = 1_000_000_000, elapsedMillis = 50_000, bootCount = 1)
    private val session = FakeSessionRepository(user = testUser("an"))
    private val dataStore = InMemoryPreferencesDataStore()
    private val store = StudyToolsStore(dataStore)
    private val alarms = FakeStudyAlarms()
    private val notifier = FakeStudyNotifier()
    private val controller = newController()

    private fun newController(clock: () -> DeviceTime = { now }) =
        StudyTimerController(store, OfflineOwner(session), alarms, notifier, clock)

    private fun pass(time: Duration) {
        now =
            now.copy(
                wallMillis = now.wallMillis + time.inWholeMilliseconds,
                elapsedMillis = now.elapsedMillis + time.inWholeMilliseconds,
            )
    }

    private suspend fun start(hasAlert: Boolean = true) =
        controller.start(
            length = 25.minutes,
            content = StudyContent.next(StudyKind.DICTATION),
            hasAlert = hasAlert,
        )

    @Test
    fun `starting sets the alarm, the notification and the next default`() =
        runTest {
            start(hasAlert = false)
            assertEquals(now.elapsedMillis + 25.minutes.inWholeMilliseconds, alarms.timerEnd)
            assertEquals(TimerPhase.RUNNING, notifier.timerPhase)
            assertEquals(false, store.timerDefaults.first().hasAlert)
        }

    @Test
    fun `pausing drops the alarm and going on sets it anew`() =
        runTest {
            start()
            pass(5.minutes)
            controller.pause()
            assertNull(alarms.timerEnd)
            assertEquals(TimerPhase.PAUSED, notifier.timerPhase)
            pass(1.hours)
            controller.resume()
            assertEquals(now.elapsedMillis + 20.minutes.inWholeMilliseconds, alarms.timerEnd)
        }

    @Test
    fun `the alarm finishes it once however often it is asked`() =
        runTest {
            start()
            pass(25.minutes)
            controller.sync()
            controller.sync()
            newController().sync()
            assertEquals(listOf(true), notifier.timerEnds)
            assertEquals(TimerPhase.FINISHED, controller.timer.value?.phase)
        }

    @Test
    fun `a killed app picks the timer up where it is`() =
        runTest {
            start()
            pass(10.minutes)
            val restarted = newController()
            restarted.sync()
            assertEquals(15.minutes, restarted.timer.value?.remaining(now))
        }

    @Test
    fun `an end missed for hours while the phone was off is forgotten`() =
        runTest {
            start()
            now = DeviceTime(now.wallMillis + 5.hours.inWholeMilliseconds, 30_000, 2)
            val restarted = newController()
            restarted.sync()
            assertNull(restarted.timer.value)
            assertEquals(emptyList<Boolean>(), notifier.timerEnds)
            assertNull(store.timer())
        }

    @Test
    fun `an end missed by a while after a restart is quiet`() =
        runTest {
            start()
            now = DeviceTime(now.wallMillis + 40.minutes.inWholeMilliseconds, 30_000, 2)
            newController().sync()
            assertEquals(listOf(false), notifier.timerEnds)
        }

    @Test
    fun `studying on and taking a break start five minutes from the finished one`() =
        runTest {
            start()
            controller.studyMore()
            assertEquals(25.minutes, controller.timer.value?.total)
            pass(25.minutes)
            controller.studyMore()
            assertEquals(5.minutes, controller.timer.value?.remaining(now))
            assertEquals(false, controller.timer.value?.isBreak)
            pass(5.minutes)
            controller.takeBreak()
            assertEquals(true, controller.timer.value?.isBreak)
        }

    @Test
    fun `ending takes everything away`() =
        runTest {
            start()
            controller.end()
            assertNull(controller.timer.value)
            assertNull(alarms.timerEnd)
            assertNull(notifier.timerPhase)
            assertNull(store.timer())
        }

    @Test
    fun `the ring falls silent but stays shown`() =
        runTest {
            start()
            controller.onRingTimeout()
            assertEquals(emptyList<Boolean>(), notifier.timerEnds)
            pass(25.minutes)
            controller.sync()
            controller.onRingTimeout()
            assertEquals(listOf(true, false), notifier.timerEnds)
        }

    @Test
    fun `finishes by itself while the app is alive`() =
        runTest(UnconfinedTestDispatcher()) {
            val live = newController { deviceTime() }
            val follow = launch { live.follow() }
            live.start(10.seconds, content = null, hasAlert = true)
            advanceTimeBy(9.seconds)
            assertEquals(TimerPhase.RUNNING, live.timer.value?.phase)
            advanceTimeBy(2.seconds)
            assertEquals(TimerPhase.FINISHED, live.timer.value?.phase)
            follow.cancel()
        }

    @Test
    fun `a guest cannot start with a lesson`() =
        runTest {
            session.signOut()
            controller.start(10.seconds, StudyContent.next(StudyKind.DICTATION), hasAlert = true)
            assertEquals(TimerPhase.RUNNING, controller.timer.value?.phase)
            assertNull(controller.timer.value?.content)
        }

    @Test
    fun `another account does not see the content`() =
        runTest(UnconfinedTestDispatcher()) {
            val follow = launch { controller.followOwner() }
            start()
            assertEquals(
                StudyKind.DICTATION,
                controller.timer.value
                    ?.content
                    ?.kind,
            )
            session.signIn(testUser("binh"))
            assertNull(controller.timer.value?.content)
            assertEquals(TimerPhase.RUNNING, controller.timer.value?.phase)
            follow.cancel()
        }

    private fun TestScope.deviceTime() =
        DeviceTime(
            wallMillis = 1_000_000_000 + currentTime,
            elapsedMillis = currentTime,
            bootCount = 1,
        )
}
