package com.toeicspace.android.feature.classes.presentation.assignment

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.Clock
import com.toeicspace.android.feature.classes.domain.ClassAssignment
import com.toeicspace.android.feature.classes.domain.ClassAssignmentRepository
import com.toeicspace.android.feature.classes.domain.StudentClassRepository
import com.toeicspace.android.feature.classes.domain.isPaused
import com.toeicspace.android.feature.classes.domain.sortedForStudent
import com.toeicspace.android.feature.classes.navigation.ClassAssignmentsDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

enum class AssignmentFilter {
    ALL,
    TODO,
    DONE,
    ;

    fun accepts(assignment: ClassAssignment): Boolean =
        when (this) {
            ALL -> true
            TODO -> !assignment.hasSubmitted
            DONE -> assignment.hasSubmitted
        }
}

data class ClassAssignmentsUiState(
    /** Null until the first load answers. */
    val assignments: List<ClassAssignment>? = null,
    val filter: AssignmentFilter = AssignmentFilter.ALL,
    val now: Instant = Instant.EPOCH,
    val isClassPaused: Boolean = false,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
) {
    val visible: List<ClassAssignment>
        get() = assignments.orEmpty().filter { filter.accepts(it) }

    fun countOf(filter: AssignmentFilter): Int = assignments.orEmpty().count { filter.accepts(it) }
}

@HiltViewModel
class ClassAssignmentsViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val repository: ClassAssignmentRepository,
        private val classRepository: StudentClassRepository,
        private val clock: Clock,
    ) : ViewModel() {
        private val classId: String =
            checkNotNull(savedStateHandle[ClassAssignmentsDestination.ARG_CLASS_ID])

        private val _uiState = MutableStateFlow(ClassAssignmentsUiState())
        val uiState: StateFlow<ClassAssignmentsUiState> = _uiState.asStateFlow()

        private var loadJob: Job? = null

        /** Also reloads on the way back from an assignment, which may have been handed in. */
        fun onResume() = load()

        fun onRefresh() {
            _uiState.update { it.copy(isRefreshing = true) }
            load()
        }

        fun onRetry() {
            _uiState.update { it.copy(isLoading = true, error = null) }
            load()
        }

        fun onFilterSelect(filter: AssignmentFilter) = _uiState.update { it.copy(filter = filter) }

        private fun load() {
            loadJob?.cancel()
            loadJob =
                viewModelScope.launch {
                    // Classroom lists work of a paused class as open, but accepts none of it.
                    launch {
                        val isPaused = classRepository.isPaused(classId)
                        _uiState.update { it.copy(isClassPaused = isPaused) }
                    }
                    val result = repository.getAssignments(classId)
                    _uiState.update {
                        val loaded =
                            it.copy(
                                now = Instant.ofEpochMilli(clock.nowMillis()),
                                isLoading = false,
                                isRefreshing = false,
                            )
                        when (result) {
                            is AppResult.Success ->
                                loaded.copy(
                                    assignments = result.data.sortedForStudent(),
                                    error = null,
                                )
                            is AppResult.Failure -> loaded.copy(error = result.error)
                        }
                    }
                }
        }
    }
