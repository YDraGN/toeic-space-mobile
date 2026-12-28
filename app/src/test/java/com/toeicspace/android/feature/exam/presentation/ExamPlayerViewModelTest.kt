package com.toeicspace.android.feature.exam.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.exam.domain.AnswerOption
import com.toeicspace.android.feature.exam.domain.AttemptMode
import com.toeicspace.android.feature.exam.domain.AttemptStatus
import com.toeicspace.android.feature.exam.domain.QuestionReveal
import com.toeicspace.android.feature.exam.domain.Reveal
import com.toeicspace.android.feature.exam.domain.testAttempt
import com.toeicspace.android.feature.exam.navigation.ExamPlayerDestination
import com.toeicspace.android.feature.exam.presentation.player.ExamPlayerViewModel
import com.toeicspace.android.feature.exam.presentation.player.SaveStatus
import com.toeicspace.android.testing.FakeExamAudio
import com.toeicspace.android.testing.FakeExamRepository
import com.toeicspace.android.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ExamPlayerViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeExamRepository()
    private val audio = FakeExamAudio()
    private var now = 0L

    private fun viewModel(review: Boolean = false) =
        ExamPlayerViewModel(
            savedStateHandle =
                SavedStateHandle(
                    mapOf(
                        ExamPlayerDestination.ARG_ATTEMPT_ID to "a1",
                        ExamPlayerDestination.ARG_REVIEW to review,
                    ),
                ),
            repository = repository,
            clock = { now },
            audio = audio,
        )

    @Test
    fun `leaving the app pauses the track and the learner can resume it while the timer ran on`() {
        val vm = viewModel()
        vm.onGroupSelect(0)
        val loads = audio.loads.size

        vm.onScreenPaused()
        assertEquals(1, audio.paused)
        now = 60_000
        vm.onScreenResumed()
        mainDispatcherRule.testDispatcher.scheduler.advanceTimeBy(1_001)

        assertEquals(7_140L, vm.uiState.value.remainingSeconds)
        // The same track is still loaded, so play carries on from where it stopped.
        assertEquals(loads, audio.loads.size)
    }

    @Test
    fun `a track opened in the background waits for the learner`() {
        val vm = viewModel()

        vm.onScreenPaused()
        vm.onGroupSelect(0)
        assertEquals("audio-q1" to false, audio.loads.last())

        vm.onScreenResumed()
        vm.onGroupSelect(1)
        vm.onGroupSelect(0)
        assertEquals("audio-q1" to true, audio.loads.last())
    }

    @Test
    fun `an in-progress attempt is resumed on the first group with an unanswered question`() {
        val state = viewModel().uiState.value

        assertFalse(state.isLoading)
        assertEquals(listOf("resume"), repository.calls)
        assertEquals(3, state.groups.size)
        // Group 0 (Part 2) is answered, so the paper opens on the Part 7 passage.
        assertEquals(1, state.currentIndex)
        assertEquals(7_200L, state.remainingSeconds)
        assertTrue(state.isMock)
        // Reading group: no audio.
        assertEquals(null to true, audio.loads.last())
    }

    @Test
    fun `listening audio of a mock test plays by itself`() {
        val vm = viewModel()
        vm.onGroupSelect(0)
        assertEquals("audio-q1" to true, audio.loads.last())
    }

    @Test
    fun `answers are saved with the question revision and the time spent`() {
        val vm = viewModel()
        now = 42_000

        vm.onAnswerSelect("q2", AnswerOption.C)

        val save = repository.saves.single()
        assertEquals("q2", save.questionId)
        assertEquals(AnswerOption.C, save.answer)
        assertEquals(1L, save.expectedRevision)
        assertEquals(42, save.timeSpentSeconds)
        val q2 =
            vm.uiState.value.groups[1]
                .questions
                .first()
        assertEquals(AnswerOption.C, q2.userAnswer)
        assertEquals(2L, q2.revision)
        assertEquals(SaveStatus.SAVED, vm.uiState.value.saveStatus)
    }

    @Test
    fun `the next save of the same question uses the new revision`() {
        val vm = viewModel()
        vm.onAnswerSelect("q2", AnswerOption.C)
        vm.onAnswerSelect("q2", AnswerOption.D)

        assertEquals(listOf(1L, 2L), repository.saves.map { it.expectedRevision })
    }

    @Test
    fun `a revision conflict reads the server revision and sends the choice again`() {
        val vm = viewModel()
        repository.saveQueue += AppResult.Failure(AppError.Server("ANSWER_REVISION_CONFLICT", 409))
        val base = testAttempt()
        repository.attempt =
            AppResult.Success(
                base.copy(
                    questions =
                        base.questions.map {
                            if (it.id ==
                                "q2"
                            ) {
                                it.copy(revision = 7)
                            } else {
                                it
                            }
                        },
                ),
            )

        vm.onAnswerSelect("q2", AnswerOption.B)

        assertEquals(listOf(1L, 7L), repository.saves.map { it.expectedRevision })
        assertEquals(SaveStatus.SAVED, vm.uiState.value.saveStatus)
        assertEquals(
            8L,
            vm.uiState.value.groups[1]
                .questions
                .first()
                .revision,
        )
    }

    @Test
    fun `a network failure keeps the choice queued and blocks the submit`() {
        val vm = viewModel()
        repository.saveQueue += AppResult.Failure(AppError.Network)

        vm.onAnswerSelect("q2", AnswerOption.A)
        assertEquals(SaveStatus.FAILED, vm.uiState.value.saveStatus)
        // The choice stays on screen.
        assertEquals(
            AnswerOption.A,
            vm.uiState.value.groups[1]
                .questions
                .first()
                .userAnswer,
        )

        repository.saveQueue += AppResult.Failure(AppError.Network)
        vm.onSubmitConfirm()

        assertFalse("submit" in repository.calls)
        assertEquals(AppError.Network, vm.uiState.value.message)

        // Back online: the retry sends it.
        vm.onRetrySaves()
        assertEquals(SaveStatus.SAVED, vm.uiState.value.saveStatus)
        assertEquals(3, repository.saves.size)
    }

    @Test
    fun `a locked answer is rolled back to the server value`() {
        val vm = viewModel()
        repository.saveQueue += AppResult.Failure(AppError.Server("ANSWER_LOCKED", 409))

        vm.onAnswerSelect("q2", AnswerOption.D)

        assertNull(
            vm.uiState.value.groups[1]
                .questions
                .first()
                .userAnswer,
        )
        assertEquals("ANSWER_LOCKED", (vm.uiState.value.message as AppError.Server).code)
        assertEquals(SaveStatus.SAVED, vm.uiState.value.saveStatus)
    }

    @Test
    fun `flags toggle at once and roll back when refused`() {
        val vm = viewModel()
        vm.onFlagToggle("q2")
        assertTrue(
            vm.uiState.value.groups[1]
                .questions
                .first()
                .flagged,
        )

        repository.flag = AppResult.Failure(AppError.Network)
        vm.onFlagToggle("q2")
        assertTrue(
            vm.uiState.value.groups[1]
                .questions
                .first()
                .flagged,
        )
        assertEquals(AppError.Network, vm.uiState.value.message)
    }

    @Test
    fun `submitting opens the result`() {
        val vm = viewModel()
        vm.onSubmitClick()
        assertTrue(vm.uiState.value.showSubmitDialog)

        vm.onSubmitConfirm()

        assertFalse(vm.uiState.value.showSubmitDialog)
        assertEquals("a1", vm.uiState.value.finishedAttemptId)
        assertTrue(audio.paused > 0)
    }

    @Test
    fun `the mock test submits itself when the time is up`() {
        now = 7_300_000
        val vm = viewModel()

        assertEquals(0L, vm.uiState.value.remainingSeconds)
        assertTrue("submit" in repository.calls)
        assertEquals("a1", vm.uiState.value.finishedAttemptId)
    }

    @Test
    fun `a completed attempt goes straight to its result`() {
        repository.resume = AppResult.Failure(AppError.Server("ATTEMPT_NOT_ACTIVE", 409))
        repository.attempt = AppResult.Success(testAttempt().copy(status = AttemptStatus.COMPLETED))

        val state = viewModel().uiState.value

        assertEquals(listOf("resume", "get"), repository.calls)
        assertEquals("a1", state.finishedAttemptId)
    }

    @Test
    fun `practice can check the current group, which locks it`() {
        repository.attempt =
            AppResult.Success(
                testAttempt().copy(mode = AttemptMode.PRACTICE, deadlineMillis = null),
            )
        repository.check =
            AppResult.Success(
                Reveal(
                    questions =
                        listOf(
                            QuestionReveal("q2", AnswerOption.A, null, null, "why", null),
                        ),
                ),
            )
        val vm = viewModel()
        assertNull(vm.uiState.value.remainingSeconds)
        assertTrue(vm.uiState.value.canCheckCurrent)

        vm.onCheckCurrent()

        assertEquals(listOf("q2", "q3"), repository.checks.single())
        val q2 =
            vm.uiState.value.groups[1]
                .questions
                .first()
        assertTrue(q2.checked)
        assertEquals("why", q2.reveal?.explanation)
        // Checked questions no longer accept answers.
        vm.onAnswerSelect("q2", AnswerOption.B)
        assertTrue(repository.saves.isEmpty())
    }

    @Test
    fun `a mock test cannot check before submitting`() {
        assertFalse(viewModel().uiState.value.canCheckCurrent)
    }

    @Test
    fun `review reads the revealed attempt and is read only`() {
        val vm = viewModel(review = true)

        assertEquals(listOf("review"), repository.calls)
        assertTrue(vm.uiState.value.isReview)
        assertEquals(0, vm.uiState.value.currentIndex)
        assertNull(vm.uiState.value.remainingSeconds)
        vm.onAnswerSelect("q2", AnswerOption.A)
        vm.onFlagToggle("q2")
        assertTrue(repository.saves.isEmpty())
        assertFalse(
            vm.uiState.value.groups[1]
                .questions
                .first()
                .flagged,
        )
    }

    @Test
    fun `navigation moves between groups and jumps to a question`() {
        val vm = viewModel()
        vm.onNext()
        assertEquals(2, vm.uiState.value.currentIndex)
        vm.onNext()
        assertEquals(2, vm.uiState.value.currentIndex)
        vm.onQuestionSelect("q1")
        assertEquals(0, vm.uiState.value.currentIndex)
        vm.onPrevious()
        assertEquals(0, vm.uiState.value.currentIndex)
    }

    @Test
    fun `a load failure shows the error and retry loads again`() {
        repository.resume = AppResult.Failure(AppError.Network)
        val vm = viewModel()
        assertEquals(AppError.Network, vm.uiState.value.error)

        repository.resume = null
        vm.onRetry()
        assertNull(vm.uiState.value.error)
        assertEquals(3, vm.uiState.value.groups.size)
    }
}
