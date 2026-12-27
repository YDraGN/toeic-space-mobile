package com.toeicspace.android.feature.news.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.news.domain.NewsDictationGrade
import com.toeicspace.android.feature.news.domain.NewsDictationRecord
import com.toeicspace.android.feature.news.domain.NewsParagraph
import com.toeicspace.android.feature.news.domain.NewsSentence
import com.toeicspace.android.feature.news.navigation.NewsDictationDestination
import com.toeicspace.android.feature.news.presentation.dictation.NewsDictationViewModel
import com.toeicspace.android.testing.FakeDeviceVoice
import com.toeicspace.android.testing.FakeDictationAudio
import com.toeicspace.android.testing.FakeNewsRepository
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.TestUser
import com.toeicspace.android.testing.testNewsArticle
import com.toeicspace.android.testing.testReadingState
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

private val Passed = NewsDictationRecord(passed = true, unaided = true, attempts = 1)
private val LongSentence = "Workers rest " + "and rest ".repeat(30)

private fun grade(
    correct: Boolean,
    recorded: Boolean = false,
) = AppResult.Success(
    NewsDictationGrade(
        correct = correct,
        words = emptyList(),
        correctCount = 1,
        total = 2,
        extra = 0,
        recorded = recorded,
    ),
)

@OptIn(ExperimentalCoroutinesApi::class)
class NewsDictationViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val repository =
        FakeNewsRepository().apply {
            article =
                AppResult.Success(
                    testNewsArticle("a1").copy(
                        paragraphs =
                            listOf(
                                NewsParagraph(
                                    "p1",
                                    listOf(
                                        NewsSentence("p1s1", "One.", "Một."),
                                        NewsSentence("p1s2", "Two.", "Hai."),
                                    ),
                                ),
                                NewsParagraph(
                                    "p2",
                                    listOf(NewsSentence("p2s1", LongSentence, "Ba.")),
                                ),
                            ),
                    ),
                )
        }
    private val audio = FakeDictationAudio()
    private val voice = FakeDeviceVoice()

    private fun TestScope.started(
        signedIn: Boolean = false,
        handle: SavedStateHandle = handle(),
        visible: Boolean = true,
    ): NewsDictationViewModel =
        NewsDictationViewModel(
            savedStateHandle = handle,
            newsRepository = repository,
            sessionRepository =
                FakeSessionRepository(
                    isOnboardingCompleted = true,
                    user = if (signedIn) TestUser else null,
                    isGuest = !signedIn,
                ),
            audio = audio,
            voice = voice,
            applicationScope = backgroundScope,
        ).also {
            if (visible) it.onScreenStarted()
            runCurrent()
        }

    private fun handle() = SavedStateHandle(mapOf(NewsDictationDestination.ARG_SLUG to "a1"))

    private fun TestScope.check(
        viewModel: NewsDictationViewModel,
        text: String,
    ) {
        viewModel.onTypedChange(text)
        viewModel.onCheck()
        runCurrent()
    }

    @Test
    fun `guest starts at the first sentence not passed and hears it`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.guestDictation = mapOf("p1s1" to Passed)

            val state = started().uiState.value

            assertEquals(1, state.index)
            assertEquals(1, state.passedCount)
            assertEquals(listOf("https://speech.test/Two."), audio.plays.map { it.first })
            assertEquals(0, repository.openCount)
        }

    @Test
    fun `failed check keeps the text and shows why`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.grades += AppResult.Failure(AppError.Server("rate_limited", 429))
            val viewModel = started()

            check(viewModel, "one")

            val state = viewModel.uiState.value
            assertEquals("one", state.typed)
            assertEquals(AppError.Server("rate_limited", 429), state.checkError)
            assertFalse(state.isChecking)
            assertEquals(0, state.record.attempts)
        }

    @Test
    fun `text and sentence survive recreation`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val handle = handle()
            val first = started(handle = handle)
            first.onTypedChange("on")
            first.onNextSentence()
            first.onTypedChange("tw")

            val again = started(handle = handle)

            assertEquals(1, again.uiState.value.index)
            assertEquals("tw", again.uiState.value.typed)
            again.onPreviousSentence()
            assertEquals("on", again.uiState.value.typed)
        }

    @Test
    fun `guest progress is kept on the device`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.grades += listOf(grade(correct = false), grade(correct = true))
            val viewModel = started()

            check(viewModel, "on")
            check(viewModel, "one")

            val saved = repository.guestDictation.getValue("p1s1")
            assertTrue(saved.passed)
            assertTrue(saved.unaided)
            assertEquals(2, saved.attempts)
            assertTrue(repository.savedDictations.isEmpty())
        }

    @Test
    fun `answer opened first is sent with the check and is not unaided`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.grades += grade(correct = true, recorded = true)
            val viewModel = started(signedIn = true)

            viewModel.onReveal()
            check(viewModel, "one")

            assertEquals(Triple("p1s1", "one", true), repository.checks.single())
            val record = viewModel.uiState.value.record
            assertTrue(record.passed)
            assertFalse(record.unaided)
            // Only the reveal: the server recorded the attempt itself.
            assertEquals(1, repository.savedDictations.size)
        }

    @Test
    fun `attempt the server did not record is saved for a member`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.grades += grade(correct = true, recorded = false)
            val viewModel = started(signedIn = true)

            check(viewModel, "one")

            val (records, reset) = repository.savedDictations.single()
            assertTrue(records.getValue("p1s1").passed)
            assertFalse(reset)
        }

    @Test
    fun `member progress failure still lets them write, and a retry keeps new work`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.openResult = AppResult.Failure(AppError.Network)
            repository.grades += grade(correct = false, recorded = true)
            val viewModel = started(signedIn = true)
            assertTrue(viewModel.uiState.value.progressFailed)
            check(viewModel, "on")
            viewModel.onNextSentence()
            check(viewModel, "to")

            repository.openResult =
                AppResult.Success(
                    testReadingState("a1").copy(
                        dictation =
                            mapOf("p1s1" to Passed, "p1s2" to NewsDictationRecord(input = "old")),
                    ),
                )
            viewModel.onRetryProgress()
            runCurrent()

            val state = viewModel.uiState.value
            assertFalse(state.progressFailed)
            assertTrue(state.records.getValue("p1s1").passed)
            assertEquals("to", state.records.getValue("p1s2").input)
        }

    @Test
    fun `last passed sentence leads to the summary, restart clears everything`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.guestDictation = mapOf("p1s2" to Passed, "p2s1" to Passed)
            repository.grades += grade(correct = true)
            val viewModel = started()
            check(viewModel, "one")

            viewModel.onContinue()
            assertTrue(viewModel.uiState.value.showSummary)
            assertEquals(3, viewModel.uiState.value.unaidedCount)

            viewModel.onRestart()
            runCurrent()
            val state = viewModel.uiState.value
            assertFalse(state.showSummary)
            assertEquals(0, state.passedCount)
            assertEquals("", state.typed)
            assertTrue(repository.guestDictation.isEmpty())
        }

    @Test
    fun `failed restart keeps the member's progress`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.openResult =
                AppResult.Success(
                    testReadingState("a1").copy(
                        dictation = listOf("p1s1", "p1s2", "p2s1").associateWith { Passed },
                    ),
                )
            repository.saveDictationResult = AppResult.Failure(AppError.Network)
            val viewModel = started(signedIn = true)
            assertTrue(viewModel.uiState.value.showSummary)

            viewModel.onRestart()
            runCurrent()

            val state = viewModel.uiState.value
            assertEquals(AppError.Network, state.restartError)
            assertEquals(3, state.passedCount)
            assertTrue(state.showSummary)
        }

    @Test
    fun `device voice reads what the server cannot`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            audio.isPlaying.value = false
            audio.failures.value++
            runCurrent()
            assertEquals("One.", voice.spoken.single().first)

            viewModel.onNextSentence()
            viewModel.onNextSentence()
            assertEquals(LongSentence, voice.spoken.last().first)
            assertFalse(audio.isPlaying.value)

            voice.fail()
            runCurrent()
            assertTrue(viewModel.uiState.value.audioFailed)
            viewModel.onPlaySlow()
            assertFalse(viewModel.uiState.value.audioFailed)
            assertEquals(NewsDictationViewModel.SLOW_SPEED, voice.spoken.last().second)
        }

    @Test
    fun `audio stops with the screen and a late clip failure stays silent`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            assertTrue(viewModel.uiState.value.isPlaying)

            viewModel.onScreenStopped()
            audio.failures.value++
            runCurrent()

            assertFalse(viewModel.uiState.value.isPlaying)
            assertTrue(voice.spoken.isEmpty())
        }

    @Test
    fun `sentence loaded in the background plays only when the screen comes back`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started(visible = false)
            assertTrue(audio.plays.isEmpty())

            viewModel.onScreenStarted()

            assertEquals(1, audio.plays.size)
        }

    @Test
    fun `article failure can be retried`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val article = repository.article
            repository.article = AppResult.Failure(AppError.Network)
            val viewModel = started()
            assertEquals(AppError.Network, viewModel.uiState.value.error)

            repository.article = article
            viewModel.onRetry()
            runCurrent()

            assertNull(viewModel.uiState.value.error)
            assertEquals(3, viewModel.uiState.value.sentences.size)
        }
}
