package com.toeicspace.android.feature.course.presentation.featured

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.course.domain.CourseFilter
import com.toeicspace.android.feature.course.domain.CourseRepository
import com.toeicspace.android.feature.course.domain.CourseSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val FEATURED_COUNT = 6

/**
 * The first courses of the catalog, for a page that is about something else. The row is an extra,
 * so it just stays away while it loads or when it fails; coming back to the page tries again.
 */
@HiltViewModel
class FeaturedCoursesViewModel
    @Inject
    constructor(
        private val repository: CourseRepository,
    ) : ViewModel() {
        private val _courses = MutableStateFlow<List<CourseSummary>?>(null)

        /** Null until a load succeeds; empty when the catalog has no course at the moment. */
        val courses: StateFlow<List<CourseSummary>?> = _courses.asStateFlow()

        /** Reloads each time: the signed cover links do not last. */
        fun onResume() {
            viewModelScope.launch {
                val result =
                    repository.getCourses(
                        CourseFilter(),
                        page = 1,
                        pageSize = FEATURED_COUNT,
                    )
                if (result is AppResult.Success) _courses.value = result.data.items
            }
        }
    }
