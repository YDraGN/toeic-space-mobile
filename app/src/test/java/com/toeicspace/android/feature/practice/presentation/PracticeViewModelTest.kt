package com.toeicspace.android.feature.practice.presentation

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.dictation.domain.StageState
import com.toeicspace.android.testing.FakeDictationRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.testLevel
import com.toeicspace.android.testing.testRoadmap
import com.toeicspace.android.testing.testStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class PracticeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeDictationRepository()

    // Made inside a test, once the main dispatcher is replaced.
    private val viewModel by lazy { PracticeViewModel(repository) }

    private fun started(authenticated: Boolean = true) =
        testRoadmap(
            authenticated = authenticated,
            levels =
                listOf(
                    testLevel(
                        1,
                        listOf(
                            testStage(1, StageState.DONE, passed = 10),
                            testStage(2, StageState.CURRENT, passed = 4),
                        ),
                    ),
                ),
        )

    @Test
    fun `shows the stage in progress`() {
        repository.roadmap = AppResult.Success(started())

        viewModel.onResume()

        assertEquals(2, viewModel.dictation.value?.stage)
        assertEquals(4, viewModel.dictation.value?.passed)
    }

    @Test
    fun `nothing is in progress for a guest or a new learner`() {
        repository.roadmap = AppResult.Success(started(authenticated = false))
        viewModel.onResume()
        assertNull(viewModel.dictation.value)

        repository.roadmap = AppResult.Success(testRoadmap())
        viewModel.onResume()
        assertNull(viewModel.dictation.value)
    }

    @Test
    fun `a failed reload keeps the stage`() {
        repository.roadmap = AppResult.Success(started())
        viewModel.onResume()
        repository.roadmap = AppResult.Failure(AppError.Network)

        viewModel.onResume()

        assertEquals(2, viewModel.dictation.value?.stage)
    }
}
