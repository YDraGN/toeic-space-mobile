package com.toeicspace.android.feature.grammar.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.model.AuthUser
import com.toeicspace.android.core.model.UserRole
import com.toeicspace.android.feature.grammar.domain.GrammarProgress
import com.toeicspace.android.feature.grammar.domain.LessonPart
import com.toeicspace.android.feature.grammar.domain.MistakeGroup
import com.toeicspace.android.feature.grammar.domain.MistakeQuestion
import com.toeicspace.android.feature.grammar.domain.StudyPosition
import com.toeicspace.android.feature.grammar.navigation.GrammarTopicDestination
import com.toeicspace.android.feature.grammar.presentation.mistakes.GrammarMistakesViewModel
import com.toeicspace.android.feature.grammar.presentation.roadmap.GrammarRoadmapViewModel
import com.toeicspace.android.feature.grammar.presentation.topic.GrammarTopicViewModel
import com.toeicspace.android.testing.FakeGrammarRepository
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class GrammarScreensViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeGrammarRepository()
    private val user =
        AuthUser(id = "u1", fullName = "Lan", email = "lan@example.com", role = UserRole.User)

    private fun session(signedIn: Boolean) =
        FakeSessionRepository(
            isOnboardingCompleted = true,
            user = if (signedIn) user else null,
            isGuest = !signedIn,
        )

    // ---- Roadmap ----

    @Test
    fun `the roadmap loads the guest's progress and opens on the first stage`() {
        val vm = GrammarRoadmapViewModel(repository, session(signedIn = false))

        val state = vm.uiState.value
        assertEquals(listOf(false), repository.refreshCalls)
        assertFalse(state.isLoading)
        assertFalse(state.isSignedIn)
        assertEquals("01", state.selectedStage)
        assertEquals(5, state.stages.size)
    }

    @Test
    fun `the roadmap opens on the stage of the topic being studied`() {
        repository.setProgress(
            GrammarProgress(current = StudyPosition(topic = "12", part = "vocab")),
        )

        val vm = GrammarRoadmapViewModel(repository, session(signedIn = true))

        assertEquals(listOf(true), repository.refreshCalls)
        assertEquals("02", vm.uiState.value.selectedStage)
        vm.onStageSelect("04")
        assertEquals("04", vm.uiState.value.selectedStage)
        vm.onStageSelect("09")
        assertEquals("04", vm.uiState.value.selectedStage)
    }

    @Test
    fun `signing in loads the roadmap progress again`() {
        val sessions = session(signedIn = false)
        GrammarRoadmapViewModel(repository, sessions)

        sessions.signIn(user)

        assertEquals(listOf(false, true), repository.refreshCalls)
    }

    // ---- Topic ----

    private fun topic(
        part: String = "theory",
        signedIn: Boolean = false,
    ) = GrammarTopicViewModel(
        savedStateHandle =
            SavedStateHandle(
                mapOf(
                    GrammarTopicDestination.ARG_TOPIC to 1,
                    GrammarTopicDestination.ARG_PART to part,
                ),
            ),
        repository = repository,
        sessionRepository = session(signedIn),
    )

    @Test
    fun `a topic opens on the requested part and remembers it`() {
        val vm = topic(part = "exercises")

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertEquals(LessonPart.EXERCISES, state.part)
        assertEquals("Cấu trúc câu", state.title)
        assertEquals("01", state.stage)
        assertEquals(listOf(1 to LessonPart.EXERCISES), repository.positions)
    }

    @Test
    fun `switching part saves the new position`() {
        val vm = topic()

        vm.onPartSelect(LessonPart.VOCAB)
        vm.onPartSelect(LessonPart.VOCAB)

        assertEquals(listOf(1 to LessonPart.THEORY, 1 to LessonPart.VOCAB), repository.positions)
        assertEquals(LessonPart.VOCAB, vm.uiState.value.part)
    }

    @Test
    fun `confirming the theory marks it done in the shared progress`() {
        val vm = topic()

        vm.onConfirm(LessonPart.THEORY)

        assertEquals(listOf(1 to LessonPart.THEORY), repository.confirmed)
        assertTrue(vm.uiState.value.lesson.theoryDone)
        assertNull(vm.uiState.value.confirming)
    }

    @Test
    fun `a confirmation that fails says so`() {
        repository.confirmResult = AppResult.Failure(AppError.Network)
        val vm = topic(signedIn = true)

        vm.onConfirm(LessonPart.VOCAB)

        assertEquals(R.string.grammar_msg_confirm_failed, vm.uiState.value.messageRes)
        assertFalse(vm.uiState.value.lesson.vocabDone)
        vm.onMessageShown()
        assertNull(vm.uiState.value.messageRes)
    }

    @Test
    fun `a topic that fails to load shows the error`() {
        repository.topicResult = AppResult.Failure(AppError.Server(code = null, status = 404))

        val vm = topic()

        assertEquals(404, (vm.uiState.value.error as AppError.Server).status)
        assertNull(vm.uiState.value.content)
    }

    // ---- Mistake book ----

    @Test
    fun `guests get no mistake book request`() {
        val vm = GrammarMistakesViewModel(repository, session(signedIn = false))

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isSignedIn)
        assertFalse(state.isEmpty)
    }

    @Test
    fun `the mistake book lists units with mistakes left`() {
        repository.mistakesResult =
            AppResult.Success(
                listOf(
                    MistakeGroup(
                        "CĐ01.1",
                        "Thành phần của câu",
                        "01",
                        listOf(MistakeQuestion("q1", "qc-1", 1, "01", null)),
                    ),
                    MistakeGroup("CĐ01.2", "Mẫu câu", "01", emptyList()),
                ),
            )

        val vm = GrammarMistakesViewModel(repository, session(signedIn = true))

        val state = vm.uiState.value
        assertEquals(listOf("CĐ01.1"), state.groups.map { it.unitCode })
        assertEquals(1, state.questionCount)
    }

    @Test
    fun `an empty mistake book says so`() {
        val vm = GrammarMistakesViewModel(repository, session(signedIn = true))

        assertTrue(vm.uiState.value.isEmpty)
    }
}
