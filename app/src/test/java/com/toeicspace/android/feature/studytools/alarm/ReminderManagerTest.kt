package com.toeicspace.android.feature.studytools.alarm

import com.toeicspace.android.core.database.GUEST_OWNER_ID
import com.toeicspace.android.core.database.OfflineOwner
import com.toeicspace.android.feature.studytools.data.StudyToolsStore
import com.toeicspace.android.feature.studytools.domain.RemindBefore
import com.toeicspace.android.feature.studytools.domain.Reminder
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.InMemoryPreferencesDataStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderManagerTest {
    private var zone: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
    private var now = at("2026-12-28T12:00")
    private val session = FakeSessionRepository(user = testUser("an"))
    private val dataStore = InMemoryPreferencesDataStore()
    private val alarms = FakeStudyAlarms()
    private val notifier = FakeStudyNotifier()
    private val manager = newManager()

    /** As after the app was killed: only what is saved is left. */
    private fun newManager() =
        ReminderManager(
            store = StudyToolsStore(dataStore),
            owner = OfflineOwner(session),
            alarms = alarms,
            notifier = notifier,
            clock = { now.toEpochMilli() },
            zones = { zone },
        )

    private fun at(text: String): Instant = LocalDateTime.parse(text).atZone(zone).toInstant()

    private fun reminder(
        id: String = "evening",
        hour: Int = 20,
        days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    ) = Reminder(
        id = id,
        content = null,
        startDate = "2026-12-28",
        hour = hour,
        minute = 0,
        repeatDays = days,
        before = RemindBefore.MINUTES_30,
    )

    @Test
    fun `saving schedules the first ring and replaces by id`() =
        runTest {
            manager.save(reminder())
            assertEquals(at("2026-12-28T19:30"), alarms.reminderCheck)
            manager.save(reminder(hour = 21))
            assertEquals(1, manager.reminders.first().size)
            assertEquals(at("2026-12-28T20:30"), alarms.reminderCheck)
        }

    @Test
    fun `turning off and deleting take the alarm away`() =
        runTest {
            manager.save(reminder())
            manager.setEnabled("evening", false)
            assertNull(alarms.reminderCheck)
            manager.setEnabled("evening", true)
            assertEquals(at("2026-12-28T19:30"), alarms.reminderCheck)
            manager.delete("evening")
            assertNull(alarms.reminderCheck)
            assertTrue(manager.reminders.first().isEmpty())
        }

    @Test
    fun `the alarm shows it once and moves on to tomorrow`() =
        runTest {
            manager.save(reminder())
            now = at("2026-12-28T19:30")
            manager.sync()
            // The app start that the alarm causes checks as well.
            newManager().sync()
            assertEquals(listOf("evening"), notifier.shownReminders)
            assertEquals(at("2026-12-29T19:30"), alarms.reminderCheck)
        }

    @Test
    fun `a guest has no reminders, not even ones saved before they needed an account`() =
        runTest {
            StudyToolsStore(dataStore).saveReminders(GUEST_OWNER_ID, listOf(reminder()))
            session.signOut()
            assertTrue(manager.isGuest.first())
            manager.save(reminder(id = "morning", hour = 7))
            assertTrue(manager.reminders.first().isEmpty())
            assertNull(alarms.reminderCheck)

            now = at("2026-12-28T19:30")
            manager.sync()
            assertTrue(notifier.shownReminders.isEmpty())
        }

    @Test
    fun `a one-off is off once it has rung`() =
        runTest {
            manager.save(reminder(days = emptySet()))
            now = at("2026-12-28T19:31")
            manager.sync()
            assertFalse(
                manager.reminders
                    .first()
                    .single()
                    .isEnabled,
            )
            assertNull(alarms.reminderCheck)
        }

    @Test
    fun `after a restart the alarm is set again from what is saved`() =
        runTest {
            manager.save(reminder())
            alarms.setReminderCheck(null)
            newManager().sync()
            assertEquals(at("2026-12-28T19:30"), alarms.reminderCheck)
        }

    @Test
    fun `a ring missed by a day is skipped`() =
        runTest {
            manager.save(reminder())
            now = at("2026-12-29T09:00")
            newManager().sync()
            assertTrue(notifier.shownReminders.isEmpty())
            assertEquals(at("2026-12-29T19:30"), alarms.reminderCheck)
        }

    @Test
    fun `another time zone moves the alarm`() =
        runTest {
            manager.save(reminder())
            zone = ZoneId.of("Asia/Tokyo")
            manager.sync()
            assertEquals(at("2026-12-28T19:30"), alarms.reminderCheck)
        }

    @Test
    fun `a snooze rings ten minutes later and survives a restart`() =
        runTest {
            manager.save(reminder(days = emptySet()))
            now = at("2026-12-28T19:30")
            manager.sync()
            manager.snooze("evening", at("2026-12-28T20:00"))
            assertEquals(at("2026-12-28T19:40"), alarms.reminderCheck)
            now = at("2026-12-28T19:40")
            newManager().sync()
            assertEquals(listOf("evening", "evening"), notifier.shownReminders)
        }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun `only the account in use is reminded, and its reminders come back with it`() =
        runTest(UnconfinedTestDispatcher()) {
            val follow = launch { manager.followOwner() }
            manager.save(reminder())

            session.signOut()
            assertNull(alarms.reminderCheck)
            assertTrue("evening" in notifier.dismissedReminders)
            assertTrue(manager.reminders.first().isEmpty())

            session.signIn(testUser("binh"))
            assertNull(alarms.reminderCheck)

            session.signIn(testUser("an"))
            assertEquals(at("2026-12-28T19:30"), alarms.reminderCheck)
            follow.cancel()
        }
}
