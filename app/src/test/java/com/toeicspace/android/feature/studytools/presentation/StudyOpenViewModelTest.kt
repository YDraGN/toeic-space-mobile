package com.toeicspace.android.feature.studytools.presentation

import com.toeicspace.android.feature.studytools.alarm.StudyTapExtras
import com.toeicspace.android.feature.studytools.domain.RemindBefore
import com.toeicspace.android.feature.studytools.domain.Reminder
import com.toeicspace.android.feature.studytools.domain.StudyContent
import com.toeicspace.android.feature.studytools.domain.StudyKind
import com.toeicspace.android.feature.studytools.presentation.open.StudyOpenRequest
import com.toeicspace.android.feature.studytools.presentation.open.StudyOpenViewModel
import com.toeicspace.android.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StudyOpenViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @get:Rule val mainDispatcherRule = MainDispatcherRule(dispatcher)

    private val rig = StudyToolsRig()
    private val viewModel by lazy {
        StudyOpenViewModel(rig.store, rig.owner, rig.catalog, rig.notifier, rig.timer)
    }
    private val state get() = viewModel.uiState.value
    private val stage = StudyContent(StudyKind.DICTATION, id = "104", group = "1", order = 4)
    private val nextStage = StudyContent.next(StudyKind.DICTATION)

    private suspend fun saveReminder(content: StudyContent?) =
        rig.reminders.save(
            Reminder(
                id = "evening",
                content = content,
                startDate = "2026-12-28",
                hour = 20,
                minute = 0,
                repeatDays = emptySet(),
                before = RemindBefore.ON_TIME,
            ),
        )

    private fun tap(vararg extras: Pair<String, String>) = viewModel.onTapped(extras.toMap()::get)

    @Test
    fun `a tapped reminder opens the lesson the learner has reached`() =
        runTest(dispatcher) {
            saveReminder(nextStage)
            rig.catalog.next = stage
            tap(StudyTapExtras.REMINDER_ID to "evening")
            advanceUntilIdle()
            assertEquals(StudyOpenRequest.Lesson(stage), state.request)
            assertTrue("evening" in rig.notifier.dismissedReminders)
            viewModel.onOpened()
            assertNull(state.request)
        }

    @Test
    fun `without an answer the page of the game opens`() =
        runTest(dispatcher) {
            rig.catalog.isStuck = true
            viewModel.open(nextStage)
            runCurrent()
            assertTrue(state.isFindingLesson)
            advanceUntilIdle()
            assertFalse(state.isFindingLesson)
            assertEquals(StudyOpenRequest.Lesson(nextStage), state.request)
        }

    @Test
    fun `a deleted reminder or one without a lesson only opens the app`() =
        runTest(dispatcher) {
            tap(StudyTapExtras.REMINDER_ID to "gone")
            advanceUntilIdle()
            assertNull(state.request)
            saveReminder(content = null)
            tap(StudyTapExtras.REMINDER_ID to "evening")
            advanceUntilIdle()
            assertNull(state.request)
        }

    @Test
    fun `the timer notification opens the timer and others are left alone`() =
        runTest(dispatcher) {
            tap("notificationId" to "42")
            assertNull(state.request)
            tap(StudyTapExtras.TIMER to "true")
            assertEquals(StudyOpenRequest.Timer, state.request)
        }
}
