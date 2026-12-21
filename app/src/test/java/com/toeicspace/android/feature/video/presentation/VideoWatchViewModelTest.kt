package com.toeicspace.android.feature.video.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.video.domain.SubtitleFetch
import com.toeicspace.android.feature.video.domain.WatchProgress
import com.toeicspace.android.feature.video.navigation.VideoWatchDestination
import com.toeicspace.android.feature.video.presentation.watch.CODE_SUBTITLES_TIMEOUT
import com.toeicspace.android.feature.video.presentation.watch.SUBTITLES_MAX_WAIT_MILLIS
import com.toeicspace.android.feature.video.presentation.watch.SubtitleLoad
import com.toeicspace.android.feature.video.presentation.watch.VideoLoad
import com.toeicspace.android.feature.video.presentation.watch.VideoWatchViewModel
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.FakeVideoRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.TestUser
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VideoWatchViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val repository = FakeVideoRepository()

    private fun TestScope.started(signedIn: Boolean = true): VideoWatchViewModel =
        VideoWatchViewModel(
            savedStateHandle =
                SavedStateHandle(
                    mapOf(
                        VideoWatchDestination.ARG_VIDEO_ID to "vid00000001",
                        VideoWatchDestination.ARG_TITLE to "From card",
                    ),
                ),
            videoRepository = repository,
            sessionRepository =
                FakeSessionRepository(
                    isOnboardingCompleted = true,
                    user = if (signedIn) TestUser else null,
                    isGuest = !signedIn,
                ),
            applicationScope = backgroundScope,
        ).also { runCurrent() }

    @Test
    fun `guests are asked to sign in and nothing is opened`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started(signedIn = false)

            assertEquals(VideoLoad.SignInRequired, viewModel.uiState.value.video)
            assertEquals(0, repository.openCalls)
            assertEquals("From card", viewModel.uiState.value.title)
        }

    @Test
    fun `opens the video and builds the bilingual transcript from the English track`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val state = started().uiState.value

            assertTrue(state.video is VideoLoad.Ready)
            assertEquals(SubtitleLoad.Ready, state.subtitles)
            assertEquals(listOf(listOf("en", "vi")), repository.subtitleRequests)
            assertEquals(3, state.lines.size)
            assertEquals("Cho tôi một ly latte nhé?", state.lines[1].translation)
            assertTrue(state.hasTranslation)
            assertEquals("Ordering coffee", state.title)
        }

    @Test
    fun `resumes from the saved position`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.progressResult =
                AppResult.Success(
                    listOf(WatchProgress("vid00000001", 120, 300, 40, completed = false)),
                )

            val video = started().uiState.value.video as VideoLoad.Ready

            assertEquals(120, video.startSeconds)
        }

    @Test
    fun `a failed open shows the error`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.openResult =
                AppResult.Failure(AppError.Server(code = "VIDEO_UNAVAILABLE", status = 404))

            val state = started().uiState.value

            assertEquals(VideoLoad.Failed(AppError.Server("VIDEO_UNAVAILABLE", 404)), state.video)
        }

    @Test
    fun `polls while the subtitles are preparing`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.subtitleResults =
                listOf(
                    AppResult.Success(SubtitleFetch.Processing(3)),
                    AppResult.Success(SubtitleFetch.Processing(3)),
                    FakeVideoRepository().subtitleResults.single(),
                )
            val viewModel = started()
            assertEquals(SubtitleLoad.Preparing, viewModel.uiState.value.subtitles)

            advanceTimeBy(3_001)
            assertEquals(2, repository.subtitleRequests.size)
            advanceTimeBy(5_001)

            assertEquals(SubtitleLoad.Ready, viewModel.uiState.value.subtitles)
            assertEquals(3, repository.subtitleRequests.size)
        }

    @Test
    fun `gives up after two minutes of preparing`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.subtitleResults = listOf(AppResult.Success(SubtitleFetch.Processing(3)))
            val viewModel = started()

            advanceTimeBy(SUBTITLES_MAX_WAIT_MILLIS + 10_000)

            assertEquals(
                SubtitleLoad.Failed(AppError.Server(CODE_SUBTITLES_TIMEOUT, status = 0)),
                viewModel.uiState.value.subtitles,
            )
        }

    @Test
    fun `the player clock lights the spoken line and saves every 15 seconds of playback`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            viewModel.onPlayingChange(true)

            viewModel.onPlaybackTime(2.4, 300.0)
            assertEquals(1, viewModel.uiState.value.activeIndex)
            assertTrue(repository.savedProgress.isEmpty())

            viewModel.onPlaybackTime(16.0, 300.0)
            runCurrent()
            assertEquals(listOf(16.0 to 300.0), repository.savedProgress)

            viewModel.onPlayingChange(false)
            viewModel.onPlaybackTime(20.0, 300.0)
            viewModel.onPlayingChange(true)
            viewModel.onPlayingChange(false)
            runCurrent()
            assertEquals(20.0, repository.savedProgress.last().first, 0.0)
        }

    @Test
    fun `tapping a line or replaying asks the player to seek`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()

            viewModel.onLineClick(2)
            assertEquals(5.0, viewModel.uiState.value.pendingSeekSeconds!!, 0.0)
            viewModel.onSeekHandled()
            assertNull(viewModel.uiState.value.pendingSeekSeconds)

            viewModel.onPlaybackTime(6.8, 300.0)
            viewModel.onReplayLine()
            assertEquals(5.0, viewModel.uiState.value.pendingSeekSeconds!!, 0.0)

            viewModel.onPlaybackTime(5.5, 300.0)
            viewModel.onReplayLine()
            assertEquals(2.0, viewModel.uiState.value.pendingSeekSeconds!!, 0.0)
        }

    @Test
    fun `a tapped word opens its card without punctuation`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()

            viewModel.onWordClick("Latte?")
            runCurrent()

            val card = viewModel.uiState.value.wordCard!!
            assertEquals(listOf("latte"), repository.wordRequests)
            assertEquals("cà phê sữa", card.info?.meaning)

            viewModel.onWordCardDismiss()
            assertNull(viewModel.uiState.value.wordCard)
        }
}
