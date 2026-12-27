package com.toeicspace.android.feature.video.presentation

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.video.domain.DuplicateShare
import com.toeicspace.android.feature.video.domain.MyVideos
import com.toeicspace.android.feature.video.domain.WatchProgress
import com.toeicspace.android.feature.video.presentation.mine.CODE_WATCHED_VIDEO_NOT_FOUND
import com.toeicspace.android.feature.video.presentation.mine.MyVideosMessage
import com.toeicspace.android.feature.video.presentation.mine.MyVideosViewModel
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.FakeVideoRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.TestUser
import com.toeicspace.android.testing.testWatchedVideo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MyVideosViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val repository = FakeVideoRepository()
    private val session = FakeSessionRepository(isOnboardingCompleted = true, user = TestUser)

    private fun TestScope.started(sessionRepository: FakeSessionRepository = session) =
        MyVideosViewModel(repository, sessionRepository).also { runCurrent() }

    private val MyVideosViewModel.state get() = uiState.value

    @Test
    fun `guests load nothing until they sign in`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val guest = FakeSessionRepository(isOnboardingCompleted = true, isGuest = true)
            val viewModel = started(guest)
            assertEquals(false, viewModel.state.isSignedIn)
            assertEquals(0, repository.myVideosCalls)

            guest.signIn(TestUser)
            runCurrent()

            assertEquals(listOf("a", "b"), viewModel.state.mine.map { it.videoId })
            assertEquals(listOf("s"), viewModel.state.shared.map { it.videoId })
        }

    @Test
    fun `a failed first load is an error, not an empty list, and retry recovers`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val videos = repository.myVideosResult
            repository.myVideosResult = FakeVideoRepository.Offline
            val viewModel = started()
            assertEquals(AppError.Network, viewModel.state.error)

            repository.myVideosResult = videos
            viewModel.onRetry()
            runCurrent()

            assertNull(viewModel.state.error)
            assertEquals(2, viewModel.state.mine.size)
        }

    @Test
    fun `a failed reload keeps the videos and says they may be old`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            repository.myVideosResult = FakeVideoRepository.Offline

            viewModel.onResume()
            runCurrent()

            assertEquals(2, viewModel.state.mine.size)
            assertEquals(AppError.Network, viewModel.state.refreshError)
            assertNull(viewModel.state.error)
        }

    @Test
    fun `missing progress does not hide the videos`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.progressResult = FakeVideoRepository.Offline

            val viewModel = started()

            assertEquals(2, viewModel.state.mine.size)
            assertTrue(viewModel.state.isProgressMissing)
        }

    @Test
    fun `progress saved while leaving the watch page shows up`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()

            repository.savedProgress.emit(WatchProgress("a", 60, 120, 50, completed = false))
            runCurrent()

            assertEquals(50, viewModel.state.progress["a"]?.percent)
        }

    @Test
    fun `a removed video leaves the list only after the server agreed`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            val video = viewModel.state.mine.first()
            viewModel.onRemoveClick(video)
            assertTrue(repository.removeRequests.isEmpty())

            repository.removeResult = FakeVideoRepository.Offline
            viewModel.onDialogConfirm()
            runCurrent()
            assertEquals(MyVideosMessage.RemoveFailed, viewModel.state.message)
            assertEquals(2, viewModel.state.mine.size)

            repository.removeResult = AppResult.Success(Unit)
            viewModel.onRemoveClick(video)
            viewModel.onDialogConfirm()
            runCurrent()
            assertEquals(MyVideosMessage.Removed, viewModel.state.message)
            assertEquals(listOf("b"), viewModel.state.mine.map { it.videoId })
            assertEquals(listOf("row-a", "row-a"), repository.removeRequests)
        }

    @Test
    fun `a video already removed elsewhere counts as removed`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            repository.removeResult =
                AppResult.Failure(AppError.Server(CODE_WATCHED_VIDEO_NOT_FOUND, 404))

            viewModel.onRemoveClick(viewModel.state.mine.first())
            viewModel.onDialogConfirm()
            runCurrent()

            assertEquals(listOf("b"), viewModel.state.mine.map { it.videoId })
        }

    @Test
    fun `sharing is confirmed first, shows at once and is undone when it fails`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            val gate = CompletableDeferred<Unit>()
            repository.changeGate = gate
            repository.shareResult = FakeVideoRepository.Offline
            viewModel.onShareClick(viewModel.state.mine.first())
            runCurrent()
            assertTrue(repository.shareRequests.isEmpty())

            viewModel.onDialogConfirm()
            runCurrent()
            assertTrue(
                viewModel.state.mine
                    .first()
                    .isPublic,
            )

            gate.complete(Unit)
            runCurrent()
            assertFalse(
                viewModel.state.mine
                    .first()
                    .isPublic,
            )
            assertEquals(MyVideosMessage.ShareFailed, viewModel.state.message)
            assertEquals(listOf(Triple("row-a", true, "Oysteic")), repository.shareRequests)
            assertTrue(viewModel.state.saving.isEmpty())
        }

    @Test
    fun `stopping needs no confirmation, a duplicate names the first sharer`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            viewModel.onShareClick(viewModel.state.mine[1])
            runCurrent()
            assertEquals(MyVideosMessage.ShareStopped, viewModel.state.message)

            val duplicate = DuplicateShare(2, "Minh")
            repository.shareResult = AppResult.Success(duplicate)
            viewModel.onShareClick(viewModel.state.mine[1])
            viewModel.onDialogConfirm()
            runCurrent()
            assertEquals(MyVideosMessage.AlreadyShared(duplicate), viewModel.state.message)
        }

    @Test
    fun `the list is not reloaded over a change being saved`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            val gate = CompletableDeferred<Unit>()
            repository.changeGate = gate
            viewModel.onShareClick(viewModel.state.mine[1])
            runCurrent()

            viewModel.onResume()
            runCurrent()

            assertEquals(1, repository.myVideosCalls)
            assertFalse(viewModel.state.mine[1].isPublic)
            gate.complete(Unit)
        }

    @Test
    fun `a wrong link is refused, a good one is cleared once its video is in the list`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            viewModel.onLinkChange("https://example.com/watch")
            assertNull(viewModel.onLinkSubmit())
            assertTrue(viewModel.state.isLinkInvalid)

            viewModel.onLinkChange("https://youtu.be/R1vskiVDwl4?si=x")
            assertFalse(viewModel.state.isLinkInvalid)
            assertEquals("R1vskiVDwl4", viewModel.onLinkSubmit())
            viewModel.onResume()
            runCurrent()
            assertTrue(viewModel.state.link.isNotEmpty())

            repository.myVideosResult =
                AppResult.Success(MyVideos(listOf(testWatchedVideo("R1vskiVDwl4")), emptyList()))
            viewModel.onResume()
            runCurrent()
            assertEquals("", viewModel.state.link)
        }
}
