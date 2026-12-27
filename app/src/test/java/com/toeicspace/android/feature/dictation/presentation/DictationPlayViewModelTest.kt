package com.toeicspace.android.feature.dictation.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.model.AuthUser
import com.toeicspace.android.core.model.UserRole
import com.toeicspace.android.feature.dictation.domain.DictationAudio
import com.toeicspace.android.feature.dictation.domain.DictationExercises
import com.toeicspace.android.feature.dictation.domain.DictationHint
import com.toeicspace.android.feature.dictation.domain.DictationLearnerState
import com.toeicspace.android.feature.dictation.domain.DictationMode
import com.toeicspace.android.feature.dictation.domain.DictationVocabWord
import com.toeicspace.android.feature.dictation.domain.HintMode
import com.toeicspace.android.feature.dictation.navigation.DictationPlayDestination
import com.toeicspace.android.feature.dictation.presentation.play.DictationPlayEvent
import com.toeicspace.android.feature.dictation.presentation.play.DictationPlayViewModel
import com.toeicspace.android.feature.dictation.presentation.play.SentencePhase
import com.toeicspace.android.testing.FakeDictationAudio
import com.toeicspace.android.testing.FakeDictationRepository
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.testCheck
import com.toeicspace.android.testing.testExercise
import kotlinx.coroutines.CoroutineScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class DictationPlayViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeDictationRepository()
    private val audio = FakeDictationAudio()
    private var now = START
    private val user =
        AuthUser(id = "u1", fullName = "Lan", email = "lan@example.com", role = UserRole.User)

    private fun viewModel(
        level: Int = 1,
        mode: DictationMode = DictationMode.PRO,
        signedIn: Boolean = true,
    ) = DictationPlayViewModel(
        savedStateHandle =
            SavedStateHandle(
                mapOf(
                    DictationPlayDestination.ARG_LEVEL to level,
                    DictationPlayDestination.ARG_STAGE to 2,
                    DictationPlayDestination.ARG_COURSE_ID to 7,
                    DictationPlayDestination.ARG_MODE to mode.name,
                ),
            ),
        repository = repository,
        audio = audio,
        sessionRepository =
            FakeSessionRepository(
                isOnboardingCompleted = true,
                user = if (signedIn) user else null,
                isGuest = !signedIn,
            ),
        clock = { now },
        appScope = CoroutineScope(mainDispatcherRule.testDispatcher),
    )

    private fun exercises(
        vararg list: com.toeicspace.android.feature.dictation.domain.DictationExercise,
        authenticated: Boolean = true,
        level: Int = 1,
    ) {
        repository.exercises =
            AppResult.Success(
                DictationExercises(
                    level,
                    "Starter",
                    "10-250",
                    "Course",
                    authenticated,
                    list.toList(),
                ),
            )
    }

    @Test
    fun `leaving the app silences the sentence and coming back does not replay it`() {
        val vm = viewModel()
        assertTrue(vm.uiState.value.isPlaying)

        vm.onScreenStopped()
        assertFalse(vm.uiState.value.isPlaying)

        vm.onScreenStarted()
        assertEquals(1, audio.plays.size)
    }

    @Test
    fun `a sentence loaded in the background plays once the learner is back`() {
        exercises(testExercise(1, unlocked = true), testExercise(2, unlocked = true))
        val vm = viewModel()

        vm.onScreenStopped()
        vm.onSentenceSelect(1)
        assertEquals(1, audio.plays.size)

        vm.onScreenStarted()
        vm.onScreenStarted()
        assertEquals(2, audio.plays.size)
    }

    @Test
    fun `the stage resumes at the first sentence not done and plays it`() {
        exercises(testExercise(1, passed = true), testExercise(2, unlocked = true), testExercise(3))

        val state = viewModel().uiState.value

        assertFalse(state.isLoading)
        assertEquals(1, state.index)
        assertEquals(listOf(true, true, false), state.sentences.map { it.unlocked })
        assertEquals(1, state.doneCount)
        assertNotNull(state.skeleton)
        assertEquals(
            "https://audio.test/2?voice=andrew" to DictationAudio.NORMAL_SPEED,
            audio.plays.single(),
        )
        // The server renders the following sentences in the same voice ahead of time.
        assertEquals(Triple(2, "andrew", listOf(3)), repository.skeletonRequests.single())
    }

    @Test
    fun `the learner's saved voice is used when the server still offers it`() {
        repository.learnerState =
            AppResult.Success(DictationLearnerState(emptyMap(), emptyMap(), "emma"))

        val state = viewModel().uiState.value

        assertEquals("emma", state.voice)
    }

    @Test
    fun `guests never read the learner state`() {
        exercises(testExercise(1), authenticated = false)

        val state = viewModel(signedIn = false).uiState.value

        assertTrue(state.isGuest)
        assertEquals(0, repository.learnerStateCalls)
    }

    @Test
    fun `slow replay plays at the slow speed`() {
        val vm = viewModel()

        vm.onPlaySlow()

        assertEquals(DictationAudio.SLOW_SPEED, audio.plays.last().second)
    }

    @Test
    fun `a right first try without hints is clean and opens the next sentence`() {
        repository.checks =
            mutableListOf(
                AppResult.Success(testCheck(correct = true, saved = true, unlocks = true)),
            )
        val vm = viewModel()

        vm.onTypedChange("The bananas sold")
        vm.onCheck()

        val state = vm.uiState.value
        assertEquals(SentencePhase.PASSED, state.phase)
        assertTrue(state.sentences[0].done)
        assertTrue(state.sentences[0].clean)
        assertTrue(state.sentences[1].unlocked)
        assertFalse(state.needsCleanPass)
        assertEquals("The bananas sold", repository.checkRequests.single().text)
        assertFalse(repository.checkRequests.single().assisted)
    }

    @Test
    fun `a wrong check marks the words and lets the answer open`() {
        repository.checks = mutableListOf(AppResult.Success(testCheck(correct = false)))
        val vm = viewModel()

        vm.onTypedChange("The banana")
        vm.onCheck()

        val state = vm.uiState.value
        assertEquals(SentencePhase.TYPING, state.phase)
        assertEquals(1, state.attempts)
        assertEquals(3, state.checkedWords.size)
        assertTrue(state.canReveal)

        vm.onReveal()
        assertEquals(SentencePhase.REVEALED, vm.uiState.value.phase)
        assertEquals("The bananas sold", vm.uiState.value.correctText)
    }

    @Test
    fun `the answer cannot open before a first check`() {
        val vm = viewModel()

        vm.onReveal()

        assertEquals(SentencePhase.TYPING, vm.uiState.value.phase)
    }

    @Test
    fun `basic mode opens the answer after three wrong checks`() {
        repository.checks = mutableListOf(AppResult.Success(testCheck(correct = false)))
        val vm = viewModel(mode = DictationMode.BASIC)
        vm.onInterludeDone()

        repeat(3) {
            vm.onTypedChange("x")
            vm.onCheck()
        }

        assertEquals(SentencePhase.REVEALED, vm.uiState.value.phase)
    }

    @Test
    fun `a hint fills the text and the check counts it as help`() {
        repository.hint =
            AppResult.Success(DictationHint(index = 1, word = "bananas", letter = null))
        val vm = viewModel()

        vm.onTypedChange("The food")
        vm.onHint(HintMode.REVEAL_WORD)
        vm.onCheck()

        assertEquals("The food" to HintMode.REVEAL_WORD, repository.hintRequests.single())
        val check = repository.checkRequests.single()
        assertEquals("The bananas ", check.text)
        assertEquals(1, check.hints)
        assertTrue(check.assisted)
        assertFalse(
            vm.uiState.value.sentences[0]
                .clean,
        )
    }

    @Test
    fun `from level 3 a guest's helped pass does not open the next sentence`() {
        exercises(testExercise(1), testExercise(2), authenticated = false, level = 3)
        repository.checks =
            mutableListOf(AppResult.Success(testCheck(correct = true, saved = false)))
        val vm = viewModel(level = 3, signedIn = false)

        vm.onTypedChange("The b")
        vm.onHint(HintMode.FIRST_LETTER)
        vm.onCheck()

        val state = vm.uiState.value
        assertEquals(SentencePhase.PASSED, state.phase)
        assertTrue(state.needsCleanPass)
        assertFalse(state.sentences[0].done)
        assertFalse(state.sentences[1].unlocked)

        // "Câu tiếp" stays on the same sentence: it has to be written again.
        vm.onNext()
        assertEquals(0, vm.uiState.value.index)
        assertEquals(SentencePhase.TYPING, vm.uiState.value.phase)
    }

    @Test
    fun `from level 3 meaning and keywords wait for the first check`() {
        exercises(testExercise(1), level = 3)
        repository.checks = mutableListOf(AppResult.Success(testCheck(correct = false)))
        val vm = viewModel(level = 3)

        assertFalse(vm.uiState.value.showSupport)
        vm.onTypedChange("x")
        vm.onCheck()
        assertTrue(vm.uiState.value.showSupport)
    }

    @Test
    fun `the last sentence finishes the stage and saves stars and study time`() {
        exercises(
            testExercise(1, passed = true),
            testExercise(2, passed = true, clean = false, unlocked = true),
            testExercise(3, unlocked = true),
        )
        repository.checks =
            mutableListOf(AppResult.Success(testCheck(correct = true, saved = true)))
        repository.learnerState =
            AppResult.Success(DictationLearnerState(emptyMap(), mapOf(startDay() to 60), ""))
        val vm = viewModel()
        assertEquals(2, vm.uiState.value.index)

        now += 90_000
        vm.onTypedChange("The bananas sold")
        vm.onCheck()
        vm.onNext()

        val finished = vm.uiState.value.finished
        assertNotNull(finished)
        // Sentences 1 and 3 clean of 3: 2 stars.
        assertEquals(2, finished!!.stars)
        assertEquals(2, finished.cleanCount)
        assertEquals(2, finished.minutes)
        val saved = repository.savedStates.single()
        assertEquals(mapOf("toeic-L1-S2-C7" to 2), saved.stars)
        assertEquals(mapOf(startDay() to 150), saved.dailySeconds)
    }

    @Test
    fun `basic mode shows the new words before their sentences, then plays`() {
        repository.vocab =
            AppResult.Success(listOf(DictationVocabWord("sell", "bán", "verb", "/sel/", 1)))
        val vm = viewModel(mode = DictationMode.BASIC)

        assertEquals(
            listOf("sell"),
            vm.uiState.value.interlude
                ?.map { it.word },
        )
        assertTrue(audio.plays.isEmpty())

        vm.onInterludeDone()

        assertNull(vm.uiState.value.interlude)
        assertEquals(1, audio.plays.size)
    }

    @Test
    fun `pro mode does not load the course words`() {
        viewModel(mode = DictationMode.PRO)

        assertEquals(0, repository.vocabCalls)
    }

    @Test
    fun `a failed check keeps the text and reports it`() {
        repository.checks = mutableListOf(AppResult.Failure(AppError.Network))
        val vm = viewModel()

        vm.onTypedChange("The bananas")
        vm.onCheck()

        val state = vm.uiState.value
        assertEquals("The bananas", state.typed)
        assertEquals(0, state.attempts)
        assertFalse(state.isChecking)
        assertEquals(listOf(DictationPlayEvent.ActionFailed(AppError.Network)), vm.events.value)
    }

    @Test
    fun `a failed stage load shows the error and can be retried`() {
        repository.exercises = AppResult.Failure(AppError.ServerUnreachable)
        val vm = viewModel()
        assertEquals(AppError.ServerUnreachable, vm.uiState.value.error)

        exercises(testExercise(1))
        vm.onRetry()

        assertNull(vm.uiState.value.error)
        assertEquals(1, vm.uiState.value.sentences.size)
    }

    @Test
    fun `an empty stage shows the empty state`() {
        exercises()

        val state = viewModel().uiState.value

        assertTrue(state.isEmpty)
        assertTrue(audio.plays.isEmpty())
    }

    @Test
    fun `a stage done before is replayed in order`() {
        exercises(testExercise(1, passed = true), testExercise(2, passed = true))
        val vm = viewModel()
        assertTrue(vm.uiState.value.isReplay)
        assertEquals(0, vm.uiState.value.index)

        vm.onTypedChange("The bananas sold")
        vm.onCheck()
        vm.onNext()

        assertEquals(1, vm.uiState.value.index)
        assertNull(vm.uiState.value.finished)
    }

    @Test
    fun `previewing a voice plays the sentence in it without switching or saving`() {
        val vm = viewModel()

        vm.onVoicePreview("emma")

        assertEquals("https://audio.test/1?voice=emma", audio.plays.last().first)
        assertEquals("andrew", vm.uiState.value.voice)
        assertTrue(repository.savedStates.isEmpty())
    }

    @Test
    fun `changing the voice replays the sentence and saves it for members`() {
        val vm = viewModel()

        vm.onVoiceSelect("emma")

        assertEquals("emma", vm.uiState.value.voice)
        assertEquals("https://audio.test/1?voice=emma", audio.plays.last().first)
        assertEquals("emma", repository.savedStates.single().voice)
    }

    private fun startDay(): String =
        Instant
            .ofEpochMilli(START)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .toString()

    private companion object {
        const val START = 1_763_500_000_000L
    }
}
