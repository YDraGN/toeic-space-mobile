package com.toeicspace.android.feature.studytools.presentation

import com.toeicspace.android.feature.studytools.domain.StudyContent
import com.toeicspace.android.feature.studytools.domain.StudyKind
import com.toeicspace.android.feature.studytools.domain.StudyPermissions
import com.toeicspace.android.feature.studytools.domain.TimerPhase
import com.toeicspace.android.feature.studytools.presentation.timer.TimerViewModel
import com.toeicspace.android.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

class TimerViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val rig = StudyToolsRig()
    private val noNotifications = StudyPermissions(canNotify = false, canUseExactAlarms = true)
    private val viewModel by lazy { newViewModel() }
    private val state get() = viewModel.uiState.value
    private val lesson = StudyContent.next(StudyKind.DICTATION)

    private fun newViewModel() = TimerViewModel(rig.timer, rig.store, rig.permissions)

    @Test
    fun `starting opens the lesson and remembers the length`() =
        runTest {
            viewModel.onContentChange(lesson)
            viewModel.onLengthChange(45.minutes)
            viewModel.onStartClick()
            assertEquals(TimerPhase.RUNNING, state.timer?.phase)
            assertEquals(lesson, state.contentToOpen)
            viewModel.onContentOpened()
            assertNull(state.contentToOpen)
            assertEquals(45.minutes, newViewModel().uiState.value.length)
        }

    @Test
    fun `a guest times without a lesson`() =
        runTest {
            viewModel.onContentChange(lesson)
            rig.session.signOut()
            assertTrue(state.isGuest)
            assertNull(state.content)
            viewModel.onContentChange(lesson)
            viewModel.onStartClick()
            assertEquals(TimerPhase.RUNNING, state.timer?.phase)
            assertNull(state.timer?.content)
            assertNull(state.contentToOpen)
        }

    @Test
    fun `nothing starts with no time on the wheels`() =
        runTest {
            viewModel.onLengthChange(Duration.ZERO)
            viewModel.onStartClick()
            assertFalse(state.canStart)
            assertNull(state.timer)
        }

    @Test
    fun `the timer runs while notifications are asked for and the lesson waits`() =
        runTest {
            rig.permissions.permissions = noNotifications
            viewModel.onContentChange(lesson)
            viewModel.onStartClick()
            assertEquals(TimerPhase.RUNNING, state.timer?.phase)
            assertTrue(state.isAskingForNotifications)
            assertNull(state.contentToOpen)
            viewModel.onNotificationsAnswered(isAllowed = true)
            // Android's own question is over the page now; it comes back when that is answered.
            assertNull(state.contentToOpen)
            viewModel.onResume()
            assertEquals(lesson, state.contentToOpen)
        }

    @Test
    fun `a refusal opens the lesson at once`() =
        runTest {
            rig.permissions.permissions = noNotifications
            viewModel.onContentChange(lesson)
            viewModel.onStartClick()
            viewModel.onNotificationsAnswered(isAllowed = false)
            assertEquals(lesson, state.contentToOpen)
            assertTrue(rig.store.wasNotificationAsked())
        }

    @Test
    fun `ending goes back to the wheels`() =
        runTest {
            viewModel.onStartClick()
            viewModel.onPauseClick()
            assertEquals(TimerPhase.PAUSED, state.timer?.phase)
            viewModel.onEndClick()
            assertNull(state.timer)
        }
}
