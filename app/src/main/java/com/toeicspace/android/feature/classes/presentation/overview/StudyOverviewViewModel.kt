package com.toeicspace.android.feature.classes.presentation.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.Clock
import com.toeicspace.android.feature.classes.domain.AssignmentAvailability
import com.toeicspace.android.feature.classes.domain.ClassAssignment
import com.toeicspace.android.feature.classes.domain.ClassAssignmentRepository
import com.toeicspace.android.feature.classes.domain.StudentClass
import com.toeicspace.android.feature.classes.domain.StudyOverview
import com.toeicspace.android.feature.classes.domain.StudyOverviewRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

/** Open work of one class; [classId] is the class it was asked from. */
data class TodoItem(
    val classId: String,
    val className: String,
    val assignment: ClassAssignment,
)

data class StudyOverviewUiState(
    val overview: StudyOverview? = null,
    /** Nearest deadline first. Null until it is loaded, which comes after the overview. */
    val todo: List<TodoItem>? = null,
    /** The work of at least one class could not be loaded, so [todo] may lack some. */
    val isTodoIncomplete: Boolean = false,
    val now: Instant = Instant.EPOCH,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    val showAllSessions: Boolean = false,
    val showAllTodo: Boolean = false,
)

@HiltViewModel
class StudyOverviewViewModel
    @Inject
    constructor(
        private val overviewRepository: StudyOverviewRepository,
        private val assignmentRepository: ClassAssignmentRepository,
        private val clock: Clock,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(StudyOverviewUiState())
        val uiState: StateFlow<StudyOverviewUiState> = _uiState.asStateFlow()

        private var loadJob: Job? = null

        /** Also reloads on the way back from an assignment, which may have been handed in. */
        fun onResume() = load()

        fun onRefresh() {
            _uiState.update { it.copy(isRefreshing = true) }
            load()
        }

        fun onRetry() {
            _uiState.update { it.copy(isLoading = it.overview == null, error = null) }
            load()
        }

        fun onShowAllSessions() = _uiState.update { it.copy(showAllSessions = true) }

        fun onShowAllTodo() = _uiState.update { it.copy(showAllTodo = true) }

        private fun load() {
            loadJob?.cancel()
            loadJob =
                viewModelScope.launch {
                    when (val result = overviewRepository.getOverview()) {
                        is AppResult.Failure ->
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    isRefreshing = false,
                                    error = result.error,
                                )
                            }
                        is AppResult.Success -> {
                            _uiState.update {
                                it.copy(
                                    overview = result.data,
                                    now = Instant.ofEpochMilli(clock.nowMillis()),
                                    isLoading = false,
                                    error = null,
                                )
                            }
                            loadTodo(result.data.classes.filterNot { it.isReadOnly })
                        }
                    }
                }
        }

        /** Classroom lists work class by class; one that fails does not hide the others. */
        private suspend fun loadTodo(classes: List<StudentClass>) {
            val results =
                coroutineScope {
                    classes
                        .map { async { it to assignmentRepository.getAssignments(it.id) } }
                        .awaitAll()
                }
            val open =
                results.flatMap { (studentClass, result) ->
                    (result as? AppResult.Success)
                        ?.data
                        .orEmpty()
                        .filter { it.isTodo }
                        .map { TodoItem(studentClass.id, studentClass.name, it) }
                }
            _uiState.update { state ->
                state.copy(
                    todo = open.sortedBy { it.assignment.dueAt ?: Instant.MAX },
                    isTodoIncomplete = results.any { (_, result) -> result is AppResult.Failure },
                    isRefreshing = false,
                )
            }
        }
    }

private val ClassAssignment.isTodo: Boolean
    get() = !hasSubmitted && availability == AssignmentAvailability.OPEN
