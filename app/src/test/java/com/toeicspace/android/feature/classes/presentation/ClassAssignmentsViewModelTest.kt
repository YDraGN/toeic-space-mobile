package com.toeicspace.android.feature.classes.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.classes.domain.StudentClassStatus
import com.toeicspace.android.feature.classes.navigation.ClassAssignmentsDestination
import com.toeicspace.android.feature.classes.presentation.assignment.AssignmentFilter
import com.toeicspace.android.feature.classes.presentation.assignment.ClassAssignmentsViewModel
import com.toeicspace.android.testing.FakeClassAssignmentRepository
import com.toeicspace.android.testing.FakeStudentClassRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.testAssignment
import com.toeicspace.android.testing.testClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ClassAssignmentsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository =
        FakeClassAssignmentRepository().apply {
            assignments =
                AppResult.Success(
                    listOf(testAssignment("done", hasSubmitted = true), testAssignment("todo")),
                )
        }

    private val classes = FakeStudentClassRepository()

    private fun viewModel() =
        ClassAssignmentsViewModel(
            SavedStateHandle(mapOf(ClassAssignmentsDestination.ARG_CLASS_ID to "c1")),
            repository,
            classes,
            clock = { 0L },
        ).also { it.onResume() }

    private fun ClassAssignmentsViewModel.ids() = uiState.value.visible.map { it.id }

    @Test
    fun `work to do is listed first and can be filtered`() {
        val viewModel = viewModel()
        assertEquals(listOf("todo", "done"), viewModel.ids())

        viewModel.onFilterSelect(AssignmentFilter.TODO)
        assertEquals(listOf("todo"), viewModel.ids())
        viewModel.onFilterSelect(AssignmentFilter.DONE)
        assertEquals(listOf("done"), viewModel.ids())
    }

    @Test
    fun `coming back shows what was handed in meanwhile`() {
        val viewModel = viewModel()
        repository.assignments =
            AppResult.Success(listOf(testAssignment("todo", hasSubmitted = true)))
        viewModel.onFilterSelect(AssignmentFilter.TODO)
        viewModel.onResume()

        assertEquals(emptyList<String>(), viewModel.ids())
    }

    @Test
    fun `a failed refresh keeps the list, a failed first load can be retried`() {
        val loaded = viewModel()
        repository.assignments = AppResult.Failure(AppError.Network)
        loaded.onRefresh()
        assertEquals(2, loaded.ids().size)
        assertEquals(AppError.Network, loaded.uiState.value.error)
        assertFalse(loaded.uiState.value.isRefreshing)

        val empty = viewModel()
        assertNull(empty.uiState.value.assignments)
        repository.assignments = AppResult.Success(emptyList())
        empty.onRetry()
        assertNull(empty.uiState.value.error)
        assertEquals(
            0,
            empty.uiState.value.assignments
                ?.size,
        )
    }

    @Test
    fun `a paused class is told, also when only the class seen before is known`() {
        classes.cachedDetail = testClass("c1", StudentClassStatus.PAUSED)
        val viewModel = viewModel()
        assertTrue(viewModel.uiState.value.isClassPaused)
        assertEquals(2, viewModel.ids().size)

        classes.detail = AppResult.Success(testClass("c1"))
        viewModel.onRefresh()
        assertFalse(viewModel.uiState.value.isClassPaused)
    }
}
