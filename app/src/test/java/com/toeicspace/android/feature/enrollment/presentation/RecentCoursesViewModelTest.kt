package com.toeicspace.android.feature.enrollment.presentation

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.testing.FakeEnrollmentRepository
import com.toeicspace.android.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class RecentCoursesViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeEnrollmentRepository()

    @Test
    fun `shows the newest courses and how many there are in all`() {
        val viewModel = RecentCoursesViewModel(repository)

        viewModel.onResume()

        val state = viewModel.uiState.value
        assertEquals(listOf("1", "2"), state.courses.map { it.courseId })
        assertEquals(5, state.totalCount)
    }

    @Test
    fun `a failure is not shown as having no course`() {
        repository.myCoursesFailure = AppError.Network
        val viewModel = RecentCoursesViewModel(repository)

        viewModel.onResume()

        assertFalse(viewModel.uiState.value.isLoaded)
    }

    @Test
    fun `a failed reload keeps the courses`() {
        val viewModel = RecentCoursesViewModel(repository)
        viewModel.onResume()
        repository.myCoursesFailure = AppError.Network

        viewModel.onResume()

        assertEquals(2, viewModel.uiState.value.courses.size)
    }
}
