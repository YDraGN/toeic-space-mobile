package com.toeicspace.android.feature.video.presentation

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.video.domain.VideoTrack
import com.toeicspace.android.feature.video.domain.WatchProgress
import com.toeicspace.android.feature.video.presentation.path.LearningPathViewModel
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.FakeVideoRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.TestUser
import com.toeicspace.android.testing.testPath
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LearningPathViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val repository = FakeVideoRepository()

    private fun TestScope.started(signedIn: Boolean = true) =
        LearningPathViewModel(
            repository,
            FakeSessionRepository(
                isOnboardingCompleted = true,
                user = TestUser.takeIf { signedIn },
                isGuest = !signedIn,
            ),
        ).also { runCurrent() }

    private fun watched(id: String) = WatchProgress(id, 120, 120, 100, completed = true)

    @Test
    fun `guests get the easy path from its first step and save nothing`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started(signedIn = false)
            assertEquals(0, viewModel.uiState.value.nextIndex)

            viewModel.onTrackSelect(VideoTrack.HARD)
            runCurrent()

            assertEquals(listOf(VideoTrack.EASY, VideoTrack.HARD), repository.pathRequests)
            assertTrue(repository.savedTracks.isEmpty())
        }

    @Test
    fun `opens on the saved track and the first unfinished step`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.pathTrackResult = AppResult.Success(VideoTrack.MEDIUM)
            repository.progressResult = AppResult.Success(listOf(watched("a")))

            val state = started().uiState.value

            assertEquals(VideoTrack.MEDIUM, state.track)
            assertEquals(listOf(VideoTrack.MEDIUM), repository.pathRequests)
            assertEquals(1, state.nextIndex)
            assertEquals(1, state.watchedCount)
        }

    @Test
    fun `an unknown saved track falls back to easy`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.pathTrackResult = FakeVideoRepository.Offline

            val state = started().uiState.value

            assertEquals(VideoTrack.EASY, state.track)
            assertEquals(3, state.path?.steps?.size)
        }

    @Test
    fun `choosing a track saves it, going back does not load it again`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()

            viewModel.onTrackSelect(VideoTrack.MEDIUM)
            runCurrent()
            viewModel.onTrackSelect(VideoTrack.EASY)
            runCurrent()

            assertEquals(listOf(VideoTrack.MEDIUM, VideoTrack.EASY), repository.savedTracks)
            assertEquals(listOf(VideoTrack.EASY, VideoTrack.MEDIUM), repository.pathRequests)
        }

    @Test
    fun `a failed track shows its error and never the steps of another`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            repository.pathResult = { FakeVideoRepository.Offline }
            viewModel.onTrackSelect(VideoTrack.HARD)
            runCurrent()
            assertEquals(AppError.Network, viewModel.uiState.value.error)
            assertNull(viewModel.uiState.value.path)

            repository.pathResult = { AppResult.Success(testPath(it, "h")) }
            viewModel.onRetry()
            runCurrent()

            assertNull(viewModel.uiState.value.error)
            assertEquals(
                1,
                viewModel.uiState.value.path
                    ?.steps
                    ?.size,
            )
        }

    @Test
    fun `unknown progress names no next step until it is loaded`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.progressResult = FakeVideoRepository.Offline
            val viewModel = started()
            assertTrue(viewModel.uiState.value.isProgressMissing)
            repository.savedProgress.emit(watched("c"))
            runCurrent()
            assertNull(viewModel.uiState.value.nextIndex)

            repository.progressResult = AppResult.Success(listOf(watched("a"), watched("b")))
            viewModel.onRetryProgress()
            runCurrent()

            assertEquals(2, viewModel.uiState.value.nextIndex)
        }

    @Test
    fun `a video finished on the watch page moves the path on`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()

            repository.savedProgress.emit(watched("a"))
            runCurrent()

            assertEquals(1, viewModel.uiState.value.nextIndex)
        }
}
