package com.toeicspace.android.feature.enrollment.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.enrollment.domain.EnrollmentRepository
import com.toeicspace.android.feature.enrollment.domain.MyCourse
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val RECENT_COUNT = 2

data class RecentCoursesUiState(
    val courses: List<MyCourse> = emptyList(),
    /** All the courses the learner is enrolled in, not only the ones in [courses]. */
    val totalCount: Int = 0,
    val isLoaded: Boolean = false,
)

/** The newest enrollments for the "Lớp học" tab; the full list has its own page. */
@HiltViewModel
class RecentCoursesViewModel
    @Inject
    constructor(
        private val repository: EnrollmentRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(RecentCoursesUiState())
        val uiState: StateFlow<RecentCoursesUiState> = _uiState.asStateFlow()

        /** Reloads each time: the signed cover links last five minutes. */
        fun onResume() {
            viewModelScope.launch {
                val result = repository.getMyCourses(search = "", page = 1, pageSize = RECENT_COUNT)
                if (result is AppResult.Success) {
                    _uiState.value =
                        RecentCoursesUiState(
                            courses = result.data.items.take(RECENT_COUNT),
                            totalCount = result.data.totalCount,
                            isLoaded = true,
                        )
                }
            }
        }
    }
