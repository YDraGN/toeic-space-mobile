package com.toeicspace.android.feature.video.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.video.domain.SubtitleFetch
import com.toeicspace.android.feature.video.domain.WatchProgress
import com.toeicspace.android.feature.video.navigation.VideoWatchDestination
import com.toeicspace.android.feature.video.presentation.watch.CODE_SUBTITLES_TIMEOUT
import com.toeicspace.android.feature.video.presentation.watch.PHRASE_LOOKUP_DELAY_MILLIS
import com.toeicspace.android.feature.video.presentation.watch.PlayerCue
import com.toeicspace.android.feature.video.presentation.watch.ReaderMode
import com.toeicspace.android.feature.video.presentation.watch.SUBTITLES_MAX_WAIT_MILLIS
import com.toeicspace.android.feature.video.presentation.watch.SubtitleLoad
import com.toeicspace.android.feature.video.presentation.watch.VideoLoad
import com.toeicspace.android.feature.video.presentation.watch.VideoWatchViewModel
import com.toeicspace.android.feature.vocabulary.domain.WordSaveState
import com.toeicspace.android.feature.vocabulary.domain.WordSaver
import com.toeicspace.android.testing.FakeLibraryRepository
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VideoWatchViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val repository = FakeVideoRepository()
    private val library = FakeLibraryRepository()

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
            wordSaver = WordSaver(library),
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
            assertTrue(repository.progressSaves.isEmpty())

            viewModel.onPlaybackTime(16.0, 300.0)
            runCurrent()
            assertEquals(listOf(16.0 to 300.0), repository.progressSaves)

            viewModel.onPlayingChange(false)
            viewModel.onPlaybackTime(20.0, 300.0)
            viewModel.onPlayingChange(true)
            viewModel.onPlayingChange(false)
            runCurrent()
            assertEquals(20.0, repository.progressSaves.last().first, 0.0)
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
    fun `a line heard slowly goes back to the normal speed after it`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            viewModel.onPlayingChange(true)
            viewModel.onPlaybackTime(2.5, 300.0)

            viewModel.onSlowLine()
            assertEquals(2.0, viewModel.uiState.value.pendingSeekSeconds!!, 0.0)
            assertTrue(
                viewModel.uiState.value.pendingCue!!
                    .rate < 1.0,
            )

            viewModel.onSeekHandled()
            viewModel.onPlaybackTime(5.1, 300.0)
            assertEquals(PlayerCue(play = true), viewModel.uiState.value.pendingCue)
        }

    @Test
    fun `the word of the card goes into the word book`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            viewModel.onWordClick(lineIndex = 1, position = 4)
            runCurrent()

            viewModel.onSaveWord()
            runCurrent()

            assertEquals(
                WordSaveState.SAVED,
                viewModel.uiState.value.wordCard
                    ?.save,
            )
        }

    @Test
    fun `a tapped word opens its card without punctuation`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()

            // "latte?" in "Could I get a latte?"
            viewModel.onWordClick(lineIndex = 1, position = 4)
            runCurrent()

            val card = viewModel.uiState.value.wordCard!!
            assertEquals(listOf("latte"), repository.wordRequests)
            assertEquals("cà phê sữa", card.info?.meaning)

            viewModel.onWordCardDismiss()
            assertNull(viewModel.uiState.value.wordCard)
        }

    @Test
    fun `tapping neighbours in the card looks up the finished phrase once`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            viewModel.onWordClick(lineIndex = 1, position = 2)
            runCurrent()

            viewModel.onCardWordClick(3)
            viewModel.onCardWordClick(4)
            runCurrent()
            assertTrue(repository.phraseRequests.isEmpty())
            advanceTimeBy(PHRASE_LOOKUP_DELAY_MILLIS + 1)

            assertEquals(listOf("get a latte"), repository.phraseRequests)
            assertEquals(
                2..4,
                viewModel.uiState.value.wordCard!!
                    .selection,
            )
            assertFalse(
                viewModel.uiState.value.wordCard!!
                    .isLoading,
            )
        }

    @Test
    fun `a failed phrase lookup says so and retries the same phrase`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            repository.phraseResult = FakeVideoRepository.Offline
            viewModel.onWordClick(lineIndex = 1, position = 3)
            viewModel.onCardWordClick(4)
            advanceTimeBy(PHRASE_LOOKUP_DELAY_MILLIS + 1)
            assertEquals(
                AppError.Network,
                viewModel.uiState.value.wordCard!!
                    .error,
            )

            viewModel.onRetryWord()
            advanceTimeBy(PHRASE_LOOKUP_DELAY_MILLIS + 1)

            assertEquals(listOf("a latte", "a latte"), repository.phraseRequests)
        }

    @Test
    fun `a word without a free meaning is asked once more, its other details stay`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val word = (repository.wordResult as AppResult.Success).data
            repository.wordResult = AppResult.Success(word.copy(meaning = ""))
            val viewModel = started()

            viewModel.onWordClick(lineIndex = 1, position = 4)
            runCurrent()

            val card = viewModel.uiState.value.wordCard!!
            assertEquals(listOf("latte"), repository.phraseRequests)
            assertEquals("cà phê sữa", card.info?.meaning)
            assertEquals(word.ipa, card.info?.ipa)
            assertFalse(card.isMeaningLoading)
        }

    @Test
    fun `only errors about the video itself are reported, and once`() =
        runTest(mainDispatcherRule.testDispatcher) {
            started().onPlayerError(153)
            runCurrent()
            assertTrue(repository.unplayableReports.isEmpty())

            val viewModel = started()
            viewModel.onPlayerError(150)
            viewModel.onPlayerError(150)
            runCurrent()

            assertEquals(listOf("vid00000001" to 150), repository.unplayableReports)
        }

    @Test
    fun `an exercise plays one sentence and stops at its end`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()

            viewModel.onModeSelect(ReaderMode.CLOZE)

            // "Hello there." and "Thank you." are too short to hide a word in.
            val state = viewModel.uiState.value
            assertEquals(listOf(1), state.exercise.lineIndexes)
            assertEquals(2.0, state.pendingSeekSeconds!!, 0.0)
            assertEquals(PlayerCue(play = true), state.pendingCue)
            viewModel.onSeekHandled()
            assertNull(viewModel.uiState.value.pendingCue)

            viewModel.onPlayingChange(true)
            viewModel.onPlaybackTime(4.0, 300.0)
            assertNull(viewModel.uiState.value.pendingCue)
            viewModel.onPlaybackTime(5.1, 300.0)
            assertEquals(PlayerCue(play = false), viewModel.uiState.value.pendingCue)
        }

    @Test
    fun `the old position reported right after a replay does not stop it`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            viewModel.onModeSelect(ReaderMode.REWRITE)
            viewModel.onPlayingChange(true)
            viewModel.onPlaybackTime(1.0, 300.0)

            viewModel.onListen(slow = true)
            assertEquals(
                0.75,
                viewModel.uiState.value.pendingCue!!
                    .rate,
                0.0,
            )
            viewModel.onSeekHandled()
            viewModel.onPlaybackTime(2.1, 300.0)

            assertNull(viewModel.uiState.value.pendingCue)
        }

    @Test
    fun `turns are kept when moving between sentences and modes`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            viewModel.onModeSelect(ReaderMode.REWRITE)
            viewModel.onRewriteChange("hello there")
            viewModel.onCheck()
            assertTrue(viewModel.uiState.value.exercise.isLineDone)

            viewModel.onNextSentence()
            assertEquals(1, viewModel.uiState.value.exercise.index)
            assertFalse(viewModel.uiState.value.exercise.isLineDone)

            viewModel.onModeSelect(ReaderMode.READ)
            viewModel.onModeSelect(ReaderMode.REWRITE)
            assertEquals(1, viewModel.uiState.value.exercise.score)

            viewModel.onPreviousSentence()
            viewModel.onRetrySentence()
            assertEquals(0, viewModel.uiState.value.exercise.score)
        }

    @Test
    fun `a video that cannot be played goes back to the transcript`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            viewModel.onModeSelect(ReaderMode.CLOZE)

            viewModel.onPlayerError(150)

            assertFalse(viewModel.uiState.value.exercise.isActive)
        }
}
