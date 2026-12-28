package com.toeicspace.android.feature.course.presentation.featured

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.testing.FakeCourseRepository
import com.toeicspace.android.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class FeaturedCoursesViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeCourseRepository()

    @Test
    fun `shows the first page of the catalog`() {
        val viewModel = FeaturedCoursesViewModel(repository)

        viewModel.onResume()

        assertEquals(listOf("1", "2"), viewModel.courses.value?.map { it.id })
    }

    @Test
    fun `coming back after a failure loads the courses`() {
        repository.failure = AppError.Network
        val viewModel = FeaturedCoursesViewModel(repository)
        viewModel.onResume()
        assertNull(viewModel.courses.value)

        repository.failure = null
        viewModel.onResume()

        assertEquals(2, viewModel.courses.value?.size)
    }

    @Test
    fun `a catalog without courses is empty, not still loading`() {
        repository.courses = emptyList()
        val viewModel = FeaturedCoursesViewModel(repository)

        viewModel.onResume()

        assertEquals(emptyList<Any>(), viewModel.courses.value)
    }
}
