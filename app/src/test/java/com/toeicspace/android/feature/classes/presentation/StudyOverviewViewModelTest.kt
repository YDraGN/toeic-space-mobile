package com.toeicspace.android.feature.classes.presentation

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.classes.domain.AssignmentAvailability
import com.toeicspace.android.feature.classes.domain.AttendanceSummary
import com.toeicspace.android.feature.classes.domain.StudentClassStatus
import com.toeicspace.android.feature.classes.domain.StudyOverview
import com.toeicspace.android.feature.classes.presentation.overview.StudyOverviewViewModel
import com.toeicspace.android.testing.FakeClassAssignmentRepository
import com.toeicspace.android.testing.FakeStudyOverviewRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.testAssignment
import com.toeicspace.android.testing.testClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class StudyOverviewViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val overview =
        StudyOverview(
            classes =
                listOf(
                    testClass("c1"),
                    testClass("c2"),
                    testClass("old", StudentClassStatus.COMPLETED),
                    testClass("paused", StudentClassStatus.PAUSED),
                ),
            sessions = emptyList(),
            attendance = AttendanceSummary(present = 3, late = 1),
        )
    private val overviews = FakeStudyOverviewRepository(AppResult.Success(overview))
    private val assignments = FakeClassAssignmentRepository()

    private fun viewModel() =
        StudyOverviewViewModel(overviews, assignments, clock = { 0L }).also { it.onResume() }

    @Test
    fun `open work of all current classes is listed by deadline`() {
        assignments.assignmentsByClass =
            mapOf(
                "c1" to
                    AppResult.Success(
                        listOf(
                            testAssignment("none"),
                            testAssignment("late", dueAt = "2026-12-20T00:00:00Z"),
                            testAssignment("done", hasSubmitted = true),
                        ),
                    ),
                "c2" to
                    AppResult.Success(
                        listOf(
                            testAssignment("soon", dueAt = "2026-12-10T00:00:00Z"),
                            testAssignment(
                                "closed",
                                availability = AssignmentAvailability.CLOSED,
                            ),
                        ),
                    ),
                "old" to AppResult.Success(listOf(testAssignment("old"))),
                // Classroom still calls it open, but takes no work until the class resumes.
                "paused" to AppResult.Success(listOf(testAssignment("paused"))),
            )

        val state = viewModel().uiState.value

        assertEquals(
            listOf("c2" to "soon", "c1" to "late", "c1" to "none"),
            state.todo?.map { it.classId to it.assignment.id },
        )
        assertEquals("Class c2", state.todo?.first()?.className)
        assertFalse(state.isTodoIncomplete)
    }

    @Test
    fun `work of one class failing does not hide the rest`() {
        assignments.assignmentsByClass =
            mapOf(
                "c1" to AppResult.Failure(AppError.Network),
                "c2" to AppResult.Success(listOf(testAssignment("a1"))),
            )

        val state = viewModel().uiState.value

        assertEquals(listOf("a1"), state.todo?.map { it.assignment.id })
        assertTrue(state.isTodoIncomplete)
        assertNull(state.error)
    }

    @Test
    fun `the overview stays on screen when refreshing fails`() {
        val viewModel = viewModel()

        overviews.overview = AppResult.Failure(AppError.Network)
        viewModel.onRefresh()

        val state = viewModel.uiState.value
        assertEquals(overview, state.overview)
        assertEquals(AppError.Network, state.error)
        assertFalse(state.isRefreshing)
    }

    @Test
    fun `retrying after a failed first load shows the overview`() {
        overviews.overview = AppResult.Failure(AppError.Network)
        val viewModel = viewModel()
        assertNull(viewModel.uiState.value.overview)
        assertFalse(viewModel.uiState.value.isLoading)

        overviews.overview = AppResult.Success(overview)
        viewModel.onRetry()

        assertEquals(overview, viewModel.uiState.value.overview)
        assertNull(viewModel.uiState.value.error)
    }
}
