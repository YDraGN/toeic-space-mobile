package com.toeicspace.android.feature.grammar.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.model.AuthUser
import com.toeicspace.android.core.model.UserRole
import com.toeicspace.android.feature.grammar.domain.Fetched
import com.toeicspace.android.feature.grammar.domain.GrammarAnswer
import com.toeicspace.android.feature.grammar.domain.GrammarStageTest
import com.toeicspace.android.feature.grammar.domain.MistakeGroup
import com.toeicspace.android.feature.grammar.domain.MistakeQuestion
import com.toeicspace.android.feature.grammar.domain.StageProgress
import com.toeicspace.android.feature.grammar.navigation.GrammarQuizDestination
import com.toeicspace.android.feature.grammar.presentation.quiz.GrammarQuizViewModel
import com.toeicspace.android.feature.grammar.presentation.quiz.QuizMode
import com.toeicspace.android.feature.grammar.presentation.quiz.QuizPhase
import com.toeicspace.android.testing.FakeGrammarRepository
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.choice
import com.toeicspace.android.testing.testTopic
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class GrammarQuizViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository =
        FakeGrammarRepository().apply {
            correctLetters =
                mapOf("q1" to "C", "q2" to "A", "m1" to "B", "m2" to "D")
        }
    private val user =
        AuthUser(id = "u1", fullName = "Lan", email = "lan@example.com", role = UserRole.User)

    private fun quiz(
        destination: GrammarQuizDestination,
        signedIn: Boolean = false,
    ) = GrammarQuizViewModel(
        savedStateHandle =
            SavedStateHandle(
                mapOf(
                    GrammarQuizDestination.ARG_TOPIC to destination.topic,
                    GrammarQuizDestination.ARG_BLOCK to destination.block,
                    GrammarQuizDestination.ARG_STAGE to destination.stage,
                    GrammarQuizDestination.ARG_MISTAKE_UNIT to destination.mistakeUnit,
                ),
            ),
        repository = repository,
        sessionRepository =
            FakeSessionRepository(
                isOnboardingCompleted = true,
                user = if (signedIn) user else null,
                isGuest = !signedIn,
            ),
    )

    private val quickCheck = GrammarQuizDestination(topic = 1, block = "qc-1")
    private val miniTest = GrammarQuizDestination(topic = 1, block = "mt")

    @Test
    fun `a quick check is practised one question at a time with the unit as title`() {
        val vm = quiz(quickCheck)

        val state = vm.uiState.value
        assertEquals(QuizMode.PRACTICE, state.mode)
        assertEquals(QuizPhase.ANSWERING, state.phase)
        assertEquals("Thành phần của câu", state.title)
        assertEquals(listOf("q1", "q2"), state.questions.map { it.id })
        assertEquals(listOf(false), repository.refreshCalls)
    }

    @Test
    fun `checking grades the answer at once and keeps the first try`() {
        val vm = quiz(quickCheck)

        vm.onAnswer("q1", GrammarAnswer.Choice("A"))
        vm.onCheck()
        val wrong = vm.uiState.value
        assertFalse(wrong.isCorrect(wrong.current!!))
        assertEquals(false, wrong.firstResults["q1"])

        // A new pick clears the colours until it is checked again.
        vm.onAnswer("q1", GrammarAnswer.Choice("C"))
        assertFalse(vm.uiState.value.isGraded(vm.uiState.value.current!!))
        vm.onCheck()

        val state = vm.uiState.value
        assertTrue(state.isCorrect(state.current!!))
        assertEquals(false, state.firstResults["q1"])
        assertEquals(
            listOf("q1" to JsonPrimitive("A"), "q1" to JsonPrimitive("C")),
            repository.answered,
        )
        // Right: the answer is locked.
        vm.onAnswer("q1", GrammarAnswer.Choice("B"))
        assertEquals(GrammarAnswer.Choice("C"), vm.uiState.value.answers["q1"])
    }

    @Test
    fun `finishing saves only the answers right on the first try`() {
        val vm = quiz(quickCheck)
        vm.onAnswer("q1", GrammarAnswer.Choice("C"))
        vm.onCheck()
        vm.onNext()
        vm.onAnswer("q2", GrammarAnswer.Choice("B"))
        vm.onCheck()

        vm.onFinish()

        val (block, answers) = repository.submitted.single()
        assertEquals("qc-1", block)
        assertEquals(mapOf("q1" to JsonPrimitive("C")), answers)
        val state = vm.uiState.value
        assertEquals(QuizPhase.RESULT, state.phase)
        assertEquals(1, state.firstTryScore)
        assertFalse(state.saveFailed)
    }

    @Test
    fun `a reveal before answering counts as a miss`() {
        val vm = quiz(quickCheck)

        vm.onReveal()

        val state = vm.uiState.value
        assertEquals(listOf("q1"), repository.revealed)
        assertEquals(listOf("C"), state.reveal(state.current!!).single().answer)
        assertEquals(false, state.firstResults["q1"])
    }

    @Test
    fun `the mini test is submitted whole, then reviewed and fixed in place`() {
        val vm = quiz(miniTest, signedIn = true)
        assertEquals(QuizPhase.INTRO, vm.uiState.value.phase)
        assertEquals(15 * 60, vm.uiState.value.timeMinutes!! * 60)

        vm.onStartTest()
        assertEquals(15 * 60, vm.uiState.value.remainingSeconds)
        vm.onAnswer("m1", GrammarAnswer.Choice("B"))
        // Tests show no grading while answering.
        vm.onCheck()
        assertTrue(repository.answered.isEmpty())
        vm.onNext()
        vm.onAnswer("m2", GrammarAnswer.Choice("A"))
        vm.onSubmit()

        val result = vm.uiState.value
        assertEquals(QuizPhase.RESULT, result.phase)
        assertEquals(1, result.attempt?.score)
        assertNull(result.remainingSeconds)

        vm.onReview()
        val review = vm.uiState.value
        assertEquals(QuizPhase.REVIEW, review.phase)
        assertEquals("m2", review.current?.id)
        vm.onAnswer("m2", GrammarAnswer.Choice("D"))
        vm.onCheck()

        assertEquals(Triple("42", "m2", JsonPrimitive("D")), repository.retried.single())
        assertTrue(vm.uiState.value.isCorrect(vm.uiState.value.current!!))
        // The score of the attempt never changes.
        assertEquals(
            1,
            vm.uiState.value.attempt
                ?.score,
        )
    }

    @Test
    fun `a failed submit goes back to the questions with a message`() {
        repository.submitFailure = AppError.Server(code = "GRAMMAR_ATTEMPT_NOT_FOUND", status = 404)
        val vm = quiz(miniTest)
        vm.onStartTest()

        vm.onSubmit()

        val state = vm.uiState.value
        assertEquals(QuizPhase.ANSWERING, state.phase)
        assertEquals(R.string.grammar_msg_attempt_expired, state.messageRes)
    }

    @Test
    fun `a locked stage test stays on its intro`() {
        repository.stageResult =
            AppResult.Success(
                GrammarStageTest(
                    stage = "01",
                    title = "Checkpoint 250+",
                    questionCount = 1,
                    timeMinutes = 40,
                    passMark = 1,
                    questions = listOf(choice("s1", "a", "b")),
                    status =
                        StageProgress(
                            unlocked = false,
                            completedTopics = 2,
                            requiredTopics = 8,
                            topicCount = 9,
                        ),
                ),
            )
        val vm = quiz(GrammarQuizDestination(stage = "01"), signedIn = true)

        vm.onStartTest()

        val state = vm.uiState.value
        assertTrue(state.isLocked)
        assertEquals(QuizPhase.INTRO, state.phase)
        assertEquals("Checkpoint 250+", state.title)
    }

    @Test
    fun `an open stage test is submitted to the stage`() {
        repository.correctLetters = mapOf("s1" to "A")
        val vm = quiz(GrammarQuizDestination(stage = "01"), signedIn = true)
        vm.onStartTest()
        vm.onAnswer("s1", GrammarAnswer.Choice("A"))

        vm.onSubmit()

        assertEquals("stage-01", repository.submitted.single().first)
        assertEquals(
            1,
            vm.uiState.value.attempt
                ?.score,
        )
    }

    @Test
    fun `the mistakes of a unit are found in their topic and graded one by one`() {
        repository.mistakesResult =
            AppResult.Success(
                listOf(
                    MistakeGroup(
                        unitCode = "CĐ01.1",
                        unitTitle = "Thành phần của câu",
                        topic = "01",
                        questions =
                            listOf(
                                MistakeQuestion("q2", "qc-1", 2, "01", null),
                                MistakeQuestion("m1", "mt", 1, "01", null),
                            ),
                    ),
                ),
            )
        val vm = quiz(GrammarQuizDestination(mistakeUnit = "CĐ01.1"), signedIn = true)

        assertEquals(QuizMode.MISTAKES, vm.uiState.value.mode)
        assertEquals(
            listOf("q2", "m1"),
            vm.uiState.value.questions
                .map { it.id },
        )
        vm.onAnswer("q2", GrammarAnswer.Choice("A"))
        vm.onCheck()
        vm.onFinish()

        val state = vm.uiState.value
        assertEquals(QuizPhase.RESULT, state.phase)
        assertEquals(1, state.fixedCount)
        assertTrue(repository.submitted.isEmpty())
    }

    @Test
    fun `a topic that cannot be loaded shows the error and can be retried`() {
        repository.topicResult = AppResult.Failure(AppError.Network)
        val vm = quiz(quickCheck)
        assertEquals(AppError.Network, vm.uiState.value.error)

        repository.topicResult = AppResult.Success(Fetched(testTopic()))
        vm.onRetry()

        assertNull(vm.uiState.value.error)
        assertEquals(2, vm.uiState.value.questions.size)
    }
}
