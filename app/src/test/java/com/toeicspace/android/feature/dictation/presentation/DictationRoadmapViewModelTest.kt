package com.toeicspace.android.feature.dictation.presentation

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.dictation.domain.StageState
import com.toeicspace.android.feature.dictation.presentation.roadmap.DictationRoadmapViewModel
import com.toeicspace.android.testing.FakeDictationRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.testLevel
import com.toeicspace.android.testing.testRoadmap
import com.toeicspace.android.testing.testStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DictationRoadmapViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeDictationRepository()

    @Test
    fun `the map opens on the level the learner is working on`() {
        repository.roadmap =
            AppResult.Success(
                testRoadmap(
                    levels =
                        listOf(
                            testLevel(1, listOf(testStage(1, StageState.DONE, passed = 10))),
                            testLevel(
                                2,
                                listOf(testStage(1, StageState.CURRENT, passed = 3), testStage(2)),
                            ),
                        ),
                ),
            )

        val state = DictationRoadmapViewModel(repository).uiState.value

        assertEquals(2, state.selectedLevel)
        assertEquals(2, state.level?.level)
    }

    @Test
    fun `a new learner starts on level 1`() {
        val state = DictationRoadmapViewModel(repository).uiState.value

        assertEquals(1, state.selectedLevel)
    }

    @Test
    fun `a guest map says so`() {
        repository.roadmap = AppResult.Success(testRoadmap(authenticated = false))

        assertTrue(DictationRoadmapViewModel(repository).uiState.value.isGuest)
    }

    @Test
    fun `picking a level keeps it across refreshes`() {
        val vm = DictationRoadmapViewModel(repository)

        vm.onLevelSelect(2)
        vm.onResume()

        assertEquals(2, vm.uiState.value.selectedLevel)
        assertEquals(2, repository.roadmapCalls)
    }

    @Test
    fun `a stage opens and closes its sheet`() {
        val vm = DictationRoadmapViewModel(repository)
        val stage =
            vm.uiState.value.level!!
                .stages
                .first()

        vm.onStageClick(stage)
        assertEquals(stage, vm.uiState.value.pickedStage)

        vm.onDismissStage()
        assertNull(vm.uiState.value.pickedStage)
    }

    @Test
    fun `a first load failure shows the error and retry loads the map`() {
        repository.roadmap = AppResult.Failure(AppError.Network)
        val vm = DictationRoadmapViewModel(repository)
        assertEquals(AppError.Network, vm.uiState.value.error)

        repository.roadmap = AppResult.Success(testRoadmap())
        vm.onRetry()

        assertNull(vm.uiState.value.error)
        assertNotNull(vm.uiState.value.roadmap)
    }

    @Test
    fun `a failed refresh keeps the map on screen`() {
        val vm = DictationRoadmapViewModel(repository)
        repository.roadmap = AppResult.Failure(AppError.Network)

        vm.onResume()

        assertNull(vm.uiState.value.error)
        assertNotNull(vm.uiState.value.roadmap)
    }

    @Test
    fun `stars saved after leaving the stage bring the map up to date`() {
        val vm = DictationRoadmapViewModel(repository)
        assertNotNull(vm.uiState.value.roadmap)

        repository.learnerStateSaved.tryEmit(Unit)

        assertEquals(2, repository.roadmapCalls)
    }
}
