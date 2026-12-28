package com.toeicspace.android.feature.classes.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.classes.domain.InstantMeeting
import com.toeicspace.android.feature.classes.domain.StudentClassStatus
import com.toeicspace.android.feature.classes.navigation.MyClassDetailDestination
import com.toeicspace.android.feature.classes.presentation.detail.InstantMeetingUiState
import com.toeicspace.android.feature.classes.presentation.detail.MyClassDetailEvent
import com.toeicspace.android.feature.classes.presentation.detail.MyClassDetailViewModel
import com.toeicspace.android.testing.FakeClassSessionRepository
import com.toeicspace.android.testing.FakeStudentClassRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.testClass
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

private const val POLL_MS = 30_000L

@OptIn(ExperimentalCoroutinesApi::class)
class InstantMeetingViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val classes =
        FakeStudentClassRepository().apply { detail = AppResult.Success(testClass("c1")) }
    private val sessions = FakeClassSessionRepository()
    private val meeting =
        InstantMeeting("m1", Instant.EPOCH, "https://meet.google.com/abc-defg-hij")

    private fun TestScope.started(): MyClassDetailViewModel =
        MyClassDetailViewModel(
            savedStateHandle =
                SavedStateHandle(mapOf(MyClassDetailDestination.ARG_CLASS_ID to "c1")),
            repository = classes,
            sessionRepository = sessions,
            clock = { 0L },
        ).also { runCurrent() }

    private fun TestScope.check(viewModel: MyClassDetailViewModel): InstantMeetingUiState {
        viewModel.onCheckInstantMeeting()
        runCurrent()
        return viewModel.uiState.value.instantMeeting
    }

    @Test
    fun `a meeting appears and goes away while the page is visible, and only then`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            val visible = launch { viewModel.watchInstantMeeting() }
            runCurrent()
            assertEquals(InstantMeetingUiState(), viewModel.uiState.value.instantMeeting)

            sessions.instantMeeting = AppResult.Success(meeting)
            advanceTimeBy(POLL_MS)
            runCurrent()
            assertEquals(meeting, viewModel.uiState.value.instantMeeting.meeting)

            sessions.instantMeeting = AppResult.Success(null)
            advanceTimeBy(POLL_MS)
            runCurrent()
            assertNull(viewModel.uiState.value.instantMeeting.meeting)

            visible.cancel()
            val calls = sessions.instantMeetingCalls
            advanceTimeBy(POLL_MS * 3)
            assertEquals(calls, sessions.instantMeetingCalls)
        }

    @Test
    fun `pull to refresh also looks for a meeting`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            sessions.instantMeeting = AppResult.Success(meeting)

            viewModel.onRefresh()
            runCurrent()

            assertEquals(meeting, viewModel.uiState.value.instantMeeting.meeting)
        }

    @Test
    fun `a failed check is told apart from no meeting and leaves the page alone`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            sessions.instantMeeting = AppResult.Failure(AppError.ServerUnreachable)

            val failed = check(viewModel)

            assertEquals(AppError.ServerUnreachable, failed.error)
            assertFalse(failed.isChecking)
            assertNull(viewModel.uiState.value.error)
            assertEquals(
                "c1",
                viewModel.uiState.value.studentClass
                    ?.id,
            )

            sessions.instantMeeting = AppResult.Success(null)
            assertEquals(InstantMeetingUiState(), check(viewModel))
        }

    @Test
    fun `a dropped connection keeps the meeting, lost access removes it`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            sessions.instantMeeting = AppResult.Success(meeting)
            check(viewModel)

            sessions.instantMeeting = AppResult.Failure(AppError.Network)
            assertEquals(meeting, check(viewModel).meeting)

            sessions.instantMeeting =
                AppResult.Failure(AppError.Server("CLASS_NOT_FOUND", status = 404))
            assertNull(check(viewModel).meeting)
        }

    @Test
    fun `joining opens the link, and says so when no app can`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            sessions.instantMeeting = AppResult.Success(meeting)
            check(viewModel)

            viewModel.onJoinInstantMeeting()
            runCurrent()
            assertEquals(
                MyClassDetailEvent.OpenInstantMeeting(meeting.joinUrl!!),
                viewModel.events.first(),
            )

            viewModel.onInstantMeetingNotOpened()
            // The next poll finds the same meeting, so the message stays.
            assertTrue(check(viewModel).cannotOpenLink)
        }

    @Test
    fun `a finished class is not asked for meetings`() =
        runTest(mainDispatcherRule.testDispatcher) {
            classes.detail = AppResult.Success(testClass("c1", StudentClassStatus.COMPLETED))
            val viewModel = started()

            check(viewModel)

            assertEquals(0, sessions.instantMeetingCalls)
        }
}
