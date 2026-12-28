package com.toeicspace.android.feature.classes.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.classes.domain.AttendanceStatus
import com.toeicspace.android.feature.classes.domain.MeetState
import com.toeicspace.android.feature.classes.domain.MeetStatus
import com.toeicspace.android.feature.classes.domain.ScheduleConflict
import com.toeicspace.android.feature.classes.domain.SessionMode
import com.toeicspace.android.feature.classes.domain.SessionStatus
import com.toeicspace.android.feature.classes.navigation.MyClassDetailDestination
import com.toeicspace.android.feature.classes.presentation.detail.MyClassDetailEvent
import com.toeicspace.android.feature.classes.presentation.detail.MyClassDetailViewModel
import com.toeicspace.android.testing.FakeClassSessionRepository
import com.toeicspace.android.testing.FakeStudentClassRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.testClass
import com.toeicspace.android.testing.testRecord
import com.toeicspace.android.testing.testSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Duration
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ClassSessionsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val now = Instant.parse("2026-12-07T11:30:00Z")
    private val classes = FakeStudentClassRepository()
    private val sessions = FakeClassSessionRepository()

    private val past =
        testSession("past", now.minus(Duration.ofDays(7)), status = SessionStatus.COMPLETED)
    private val cancelled =
        testSession("cancelled", now.plus(Duration.ofHours(2)), status = SessionStatus.CANCELLED)
    private val next = testSession("next", now.plus(Duration.ofDays(1)))
    private val later =
        testSession("later", now.plus(Duration.ofDays(8)), mode = SessionMode.OFFLINE)

    @Before
    fun setUp() {
        classes.detail = AppResult.Success(testClass("c1"))
        sessions.sessions = AppResult.Success(listOf(past, cancelled, next, later))
        sessions.meetStatus = AppResult.Success(MeetStatus(MeetState.READY, canJoin = true))
    }

    private fun TestScope.started(): MyClassDetailViewModel =
        MyClassDetailViewModel(
            savedStateHandle =
                SavedStateHandle(
                    mapOf(MyClassDetailDestination.ARG_CLASS_ID to "c1"),
                ),
            repository = classes,
            sessionRepository = sessions,
            clock = { now.toEpochMilli() },
        ).also { runCurrent() }

    @Test
    fun `splits upcoming from past and highlights the next session that is not cancelled`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val state = started().uiState.value

            assertEquals(listOf("cancelled", "next", "later"), state.upcomingSessions.map { it.id })
            assertEquals(listOf("past"), state.pastSessions.map { it.id })
            assertEquals("next", state.nextSession?.id)
            assertFalse(state.isSessionsLoading)
            assertFalse(state.isRefreshing)
        }

    @Test
    fun `the next online session opens with its room checked`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val state = started().uiState.value

            assertEquals("next", state.selectedSessionId)
            assertEquals("next", sessions.lastMeetSessionId)
            assertEquals(MeetStatus(MeetState.READY, canJoin = true), state.meet?.status)
            assertFalse(state.meet!!.isChecking)
        }

    @Test
    fun `an offline session opens without asking for a room`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            val calls = sessions.meetStatusCalls

            viewModel.onSessionClick("later")
            runCurrent()

            assertEquals("later", viewModel.uiState.value.selectedSessionId)
            assertNull(viewModel.uiState.value.meet)
            assertEquals(calls, sessions.meetStatusCalls)
        }

    @Test
    fun `tapping the open session closes it`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()

            viewModel.onSessionClick("next")

            assertNull(viewModel.uiState.value.selectedSessionId)
            assertNull(viewModel.uiState.value.meet)
        }

    @Test
    fun `joining fetches the link and asks the screen to open it`() =
        runTest(mainDispatcherRule.testDispatcher) {
            sessions.meetLink = AppResult.Success("https://meet.google.com/abc-defg-hij")
            val viewModel = started()

            viewModel.onJoinMeet()
            runCurrent()

            assertEquals(
                MyClassDetailEvent.OpenMeet("https://meet.google.com/abc-defg-hij"),
                viewModel.events.first(),
            )
            assertFalse(
                viewModel.uiState.value.meet!!
                    .isJoining,
            )
        }

    @Test
    fun `a room that is not open yet cannot be joined`() =
        runTest(mainDispatcherRule.testDispatcher) {
            sessions.meetStatus = AppResult.Success(MeetStatus(MeetState.READY, canJoin = false))
            val viewModel = started()

            viewModel.onJoinMeet()
            runCurrent()

            assertEquals(0, sessions.meetLinkCalls)
        }

    @Test
    fun `a link refused with 403 shows the error and checks the room again`() =
        runTest(mainDispatcherRule.testDispatcher) {
            sessions.meetLink = AppResult.Failure(AppError.Server("MEET_LINK_UNAVAILABLE", 403))
            val viewModel = started()
            sessions.meetStatus = AppResult.Success(MeetStatus(MeetState.READY, canJoin = false))
            val calls = sessions.meetStatusCalls

            viewModel.onJoinMeet()
            runCurrent()

            val meet = viewModel.uiState.value.meet!!
            assertNotNull(meet.joinError)
            assertEquals(calls + 1, sessions.meetStatusCalls)
            assertFalse(meet.status!!.canJoin)
        }

    @Test
    fun `a failed room check can be retried`() =
        runTest(mainDispatcherRule.testDispatcher) {
            sessions.meetStatus = AppResult.Failure(AppError.Network)
            val viewModel = started()
            assertEquals(
                AppError.Network,
                viewModel.uiState.value.meet
                    ?.error,
            )

            sessions.meetStatus = AppResult.Success(MeetStatus(MeetState.PENDING, canJoin = false))
            viewModel.onCheckMeet()
            runCurrent()

            assertNull(
                viewModel.uiState.value.meet
                    ?.error,
            )
            assertEquals(
                MeetState.PENDING,
                viewModel.uiState.value.meet
                    ?.status
                    ?.state,
            )
        }

    @Test
    fun `no app to open the link is shown on the room`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()

            viewModel.onMeetLinkNotOpened()

            assertTrue(
                viewModel.uiState.value.meet!!
                    .cannotOpenLink,
            )
        }

    @Test
    fun `attendance keeps only this class's sessions and counts each status`() =
        runTest(mainDispatcherRule.testDispatcher) {
            sessions.attendance =
                AppResult.Success(
                    listOf(
                        testRecord("past", AttendanceStatus.LATE),
                        testRecord("next", AttendanceStatus.PRESENT),
                        testRecord("other-class", AttendanceStatus.ABSENT),
                    ),
                )

            val state = started().uiState.value

            assertEquals(setOf("past", "next"), state.attendanceBySession.keys)
            assertEquals(1, state.attendanceSummary.present)
            assertEquals(1, state.attendanceSummary.late)
            assertEquals(0, state.attendanceSummary.absent)
            assertEquals(100, state.attendanceSummary.attendedPercent)
        }

    @Test
    fun `nothing recorded has no attendance rate`() =
        runTest(mainDispatcherRule.testDispatcher) {
            assertNull(
                started()
                    .uiState.value.attendanceSummary.attendedPercent,
            )
        }

    @Test
    fun `sessions failing keeps the class and can be retried on their own`() =
        runTest(mainDispatcherRule.testDispatcher) {
            sessions.sessions = AppResult.Failure(AppError.ServerUnreachable)
            val viewModel = started()
            assertEquals(AppError.ServerUnreachable, viewModel.uiState.value.sessionsError)
            assertNotNull(viewModel.uiState.value.studentClass)
            assertNull(viewModel.uiState.value.sessions)

            sessions.sessions = AppResult.Success(listOf(next))
            viewModel.onRetrySessions()
            runCurrent()

            assertNull(viewModel.uiState.value.sessionsError)
            assertEquals(listOf(next), viewModel.uiState.value.sessions)
        }

    @Test
    fun `cached sessions show at once and stay when the refresh fails offline`() =
        runTest(mainDispatcherRule.testDispatcher) {
            classes.cachedDetail = testClass("c1")
            sessions.cachedSessionList = listOf(next)
            sessions.sessions = AppResult.Failure(AppError.Network)

            val state = started().uiState.value

            assertEquals(listOf(next), state.sessions)
            assertEquals(AppError.Network, state.sessionsError)
        }

    @Test
    fun `no server skips the sessions and stops loading at once`() =
        runTest(mainDispatcherRule.testDispatcher) {
            classes.cachedDetail = testClass("c1")
            classes.detail = AppResult.Failure(AppError.ServerUnreachable)

            val state = started().uiState.value

            assertEquals(0, sessions.sessionCalls)
            assertEquals(AppError.ServerUnreachable, state.sessionsError)
            assertFalse(state.isSessionsLoading)
            assertFalse(state.isRefreshing)
            assertTrue(state.isStale)
        }

    @Test
    fun `a class the student left drops its sessions`() =
        runTest(mainDispatcherRule.testDispatcher) {
            classes.cachedDetail = testClass("c1")
            sessions.cachedSessionList = listOf(next)
            classes.detail = AppResult.Failure(AppError.Server("CLASS_NOT_FOUND", 404))

            val state = started().uiState.value

            assertNull(state.sessions)
            assertNull(state.meet)
            assertTrue(state.isNotFound)
        }

    @Test
    fun `refresh keeps the open session and checks its room again`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            val calls = sessions.meetStatusCalls

            viewModel.onRefresh()
            runCurrent()

            assertEquals("next", viewModel.uiState.value.selectedSessionId)
            assertEquals(calls + 1, sessions.meetStatusCalls)
        }

    @Test
    fun `only this class's upcoming conflicts are shown, from now on`() =
        runTest(mainDispatcherRule.testDispatcher) {
            sessions.conflicts =
                AppResult.Success(
                    listOf(
                        conflict(classId = "c1", sessionId = "later", start = later.startAt),
                        conflict(classId = "c2", sessionId = "x", start = later.startAt),
                        conflict(classId = "c1", sessionId = "past", start = past.startAt),
                    ),
                )

            val state = started().uiState.value

            assertEquals(listOf("later"), state.classConflicts.map { it.sessionId })
            assertEquals(now, sessions.lastConflictRange?.first)
        }

    @Test
    fun `sessions are asked for a range Classroom accepts`() =
        runTest(mainDispatcherRule.testDispatcher) {
            started()

            val (from, to) = sessions.lastRange!!
            assertTrue(from.isBefore(now))
            assertTrue(to.isAfter(now))
            assertTrue(Duration.between(from, to).toDays() <= 366)
        }

    private fun conflict(
        classId: String,
        sessionId: String,
        start: Instant,
    ) = ScheduleConflict(
        classId = classId,
        sessionId = sessionId,
        otherSessionId = "o-$sessionId",
        otherClassId = "other",
        overlapStart = start,
        overlapEnd = start.plus(Duration.ofHours(1)),
    )
}
