package com.toeicspace.android.feature.studytools.presentation

import com.toeicspace.android.feature.studytools.alarm.testUser
import com.toeicspace.android.feature.studytools.domain.PermissionNotice
import com.toeicspace.android.feature.studytools.domain.RemindBefore
import com.toeicspace.android.feature.studytools.domain.StudyPermissions
import com.toeicspace.android.feature.studytools.presentation.reminder.ReminderEditor
import com.toeicspace.android.feature.studytools.presentation.reminder.ReminderViewModel
import com.toeicspace.android.feature.studytools.presentation.reminder.monthCells
import com.toeicspace.android.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

class ReminderViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val rig = StudyToolsRig()
    private val noNotifications = StudyPermissions(canNotify = false, canUseExactAlarms = true)
    private val viewModel by lazy {
        ReminderViewModel(
            manager = rig.reminders,
            store = rig.store,
            permissions = rig.permissions,
            clock = { rig.now.toEpochMilli() },
            zones = { rig.zone },
        )
    }
    private val state get() = viewModel.uiState.value

    private fun edit(change: ReminderEditor.() -> ReminderEditor) =
        viewModel.onEditorChange(checkNotNull(state.editor).change())

    @Test
    fun `a new reminder is saved, listed and rings next`() =
        runTest {
            viewModel.onAddClick(LocalTime.of(20, 0))
            viewModel.onSaveClick()
            assertNull(state.editor)
            assertEquals(1, state.reminders.size)
            assertEquals(rig.at("2026-12-28T19:30"), state.next?.second?.ringAt)
            assertEquals(rig.at("2026-12-28T19:30"), rig.alarms.reminderCheck)
        }

    @Test
    fun `a one-off in the past stays in the form`() =
        runTest {
            viewModel.onAddClick(LocalTime.of(9, 0))
            edit { copy(days = emptySet()) }
            viewModel.onSaveClick()
            assertNotNull(state.editor)
            assertTrue(state.reminders.isEmpty())
            edit { copy(date = LocalDate.of(2026, 12, 29)) }
            viewModel.onSaveClick()
            assertEquals(1, state.reminders.size)
        }

    @Test
    fun `editing keeps the id and everything untouched`() =
        runTest {
            viewModel.onAddClick(LocalTime.of(20, 0))
            edit { copy(message = "  Cố lên  ", before = RemindBefore.HOUR_1) }
            viewModel.onSaveClick()
            val saved = state.reminders.single()
            viewModel.onReminderClick(saved.id)
            edit { copy(time = LocalTime.of(21, 0)) }
            viewModel.onSaveClick()
            val edited = state.reminders.single()
            assertEquals(saved.id, edited.id)
            assertEquals("Cố lên", edited.message)
            assertEquals(RemindBefore.HOUR_1, edited.before)
            assertEquals(LocalTime.of(21, 0), edited.time)
        }

    @Test
    fun `deleting closes the form`() =
        runTest {
            viewModel.onAddClick(LocalTime.of(20, 0))
            viewModel.onSaveClick()
            viewModel.onReminderClick(state.reminders.single().id)
            viewModel.onDeleteClick()
            assertNull(state.editor)
            assertTrue(state.reminders.isEmpty())
            assertNull(rig.alarms.reminderCheck)
        }

    @Test
    fun `notifications are asked for once, after the first save`() =
        runTest {
            rig.permissions.permissions = noNotifications
            viewModel.onAddClick(LocalTime.of(20, 0))
            assertFalse(state.isAskingForNotifications)
            viewModel.onSaveClick()
            assertTrue(state.isAskingForNotifications)
            assertEquals(1, state.reminders.size)
            viewModel.onNotificationsAnswered()
            viewModel.onAddClick(LocalTime.of(21, 0))
            viewModel.onSaveClick()
            assertFalse(state.isAskingForNotifications)
            assertEquals(PermissionNotice.NOTIFICATIONS_OFF, state.notice)
        }

    @Test
    fun `a guest is asked to sign in and cannot open the form`() =
        runTest {
            rig.session.signOut()
            assertTrue(state.isGuest)
            viewModel.onAddClick(LocalTime.of(20, 0))
            assertNull(state.editor)

            rig.session.signIn(testUser("an"))
            assertFalse(state.isGuest)
            viewModel.onAddClick(LocalTime.of(20, 0))
            assertNotNull(state.editor)
        }

    @Test
    fun `signing out closes a new reminder that was not saved`() =
        runTest {
            viewModel.onAddClick(LocalTime.of(20, 0))
            rig.session.signOut()
            assertNull(state.editor)
        }

    @Test
    fun `a month is shown in whole weeks from Monday`() {
        val december = monthCells(YearMonth.of(2026, 12))
        assertEquals(LocalDate.of(2026, 11, 30), december.first())
        assertEquals(LocalDate.of(2027, 1, 3), december.last())
        assertEquals(0, december.size % DayOfWeek.entries.size)
        // Exactly four weeks: nothing around it.
        assertEquals(28, monthCells(YearMonth.of(2027, 2)).size)
    }
}
