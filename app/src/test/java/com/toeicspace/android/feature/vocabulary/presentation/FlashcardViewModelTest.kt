package com.toeicspace.android.feature.vocabulary.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.Loaded
import com.toeicspace.android.core.model.AuthUser
import com.toeicspace.android.core.model.UserRole
import com.toeicspace.android.feature.vocabulary.domain.FlashcardMark
import com.toeicspace.android.feature.vocabulary.domain.SetWords
import com.toeicspace.android.feature.vocabulary.navigation.FlashcardDestination
import com.toeicspace.android.feature.vocabulary.navigation.VocabularySetDestination
import com.toeicspace.android.feature.vocabulary.presentation.flashcard.FlashcardViewModel
import com.toeicspace.android.feature.vocabulary.presentation.set.VocabularySetViewModel
import com.toeicspace.android.testing.FakeFlashcardMarkRepository
import com.toeicspace.android.testing.FakeLibraryRepository
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.FakeVocabularyRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.testSetDetail
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FlashcardViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeVocabularyRepository()
    private val marks = FakeFlashcardMarkRepository()
    private val library = FakeLibraryRepository()
    private val user =
        AuthUser(id = "u1", fullName = "Lan", email = "lan@example.com", role = UserRole.User)

    private fun flashcards(
        startIndex: Int? = null,
        signedIn: Boolean = false,
    ) = FlashcardViewModel(
        savedStateHandle =
            SavedStateHandle(
                buildMap {
                    put(FlashcardDestination.ARG_SET_ID, "set1")
                    startIndex?.let { put(FlashcardDestination.ARG_START_INDEX, it) }
                },
            ),
        repository = repository,
        markRepository = marks,
        libraryRepository = library,
        sessionRepository =
            FakeSessionRepository(
                isOnboardingCompleted = true,
                user = if (signedIn) user else null,
                isGuest = !signedIn,
            ),
    )

    @Test
    fun `a card is saved to the word book and taken out again`() {
        library.setWords = AppResult.Success(SetWords(savedWordIds = mapOf("w2" to "s-w2")))
        val viewModel = flashcards(signedIn = true)
        assertEquals(false, viewModel.uiState.value.isSaved("w1"))
        assertEquals(true, viewModel.uiState.value.isSaved("w2"))

        viewModel.onToggleSave("w1")
        viewModel.onToggleSave("w2")

        assertEquals(true, viewModel.uiState.value.isSaved("w1"))
        assertEquals(false, viewModel.uiState.value.isSaved("w2"))
        assertEquals(listOf("save:w1:null", "remove:s-w2"), library.changes)
    }

    @Test
    fun `a guest who saves a card is asked to sign in`() {
        val viewModel = flashcards()
        assertEquals(false, viewModel.uiState.value.isSaved("w1"))

        viewModel.onToggleSave("w1")

        assertTrue(viewModel.uiState.value.isAskingToSignIn)
        assertTrue(library.changes.isEmpty())
    }

    @Test
    fun `cards start on the front of the first card with the next one underneath`() {
        val state = flashcards().uiState.value

        assertFalse(state.isLoading)
        assertEquals("word-w1", state.current?.headword)
        assertEquals("word-w2", state.upcoming?.headword)
        assertFalse(state.isFlipped)
        assertEquals(1, state.position)
        assertEquals(1f / 3, state.progress, 0.0001f)
        assertFalse(state.hasPrevious)
        assertEquals(1, marks.flushCount)
    }

    @Test
    fun `marking a card saves it and brings the next card up front side`() {
        val viewModel = flashcards()
        viewModel.onFlip()
        assertTrue(viewModel.uiState.value.isFlipped)

        viewModel.onMark(FlashcardMark.KNOWN)

        val state = viewModel.uiState.value
        assertEquals(2, state.position)
        assertFalse(state.isFlipped)
        assertEquals(FlashcardMark.KNOWN, state.marks["w1"])
        assertEquals(listOf("w1" to FlashcardMark.KNOWN), marks.marked)
    }

    @Test
    fun `the last mark ends the round with its counts and previous goes back to it`() {
        val viewModel = flashcards()
        viewModel.onMark(FlashcardMark.KNOWN)
        viewModel.onMark(FlashcardMark.LEARNING)
        viewModel.onMark(FlashcardMark.LEARNING)

        var state = viewModel.uiState.value
        assertTrue(state.isFinished)
        assertEquals(1f, state.progress, 0.0001f)
        assertEquals(1, state.knownCount)
        assertEquals(2, state.learningCount)
        viewModel.onMark(FlashcardMark.KNOWN)
        assertEquals(3, marks.marked.size)

        viewModel.onPrevious()
        state = viewModel.uiState.value
        assertFalse(state.isFinished)
        assertEquals(3, state.position)
    }

    @Test
    fun `studying the cards still being learned starts a round of just those`() {
        val viewModel = flashcards()
        viewModel.onMark(FlashcardMark.KNOWN)
        viewModel.onMark(FlashcardMark.LEARNING)
        viewModel.onMark(FlashcardMark.LEARNING)

        viewModel.onStudyLearning()

        var state = viewModel.uiState.value
        assertFalse(state.isFinished)
        assertEquals(listOf("w2", "w3"), state.words.map { it.id })
        assertEquals(1, state.position)

        viewModel.onMark(FlashcardMark.KNOWN)
        viewModel.onMark(FlashcardMark.KNOWN)
        state = viewModel.uiState.value
        assertTrue(state.isFinished)
        assertTrue(state.learningWords.isEmpty())

        viewModel.onRestart()
        assertEquals(3, viewModel.uiState.value.words.size)
        assertEquals(1, viewModel.uiState.value.position)
    }

    @Test
    fun `marks saved earlier show again and previous stops at the first card`() {
        marks.marks["set1"] = mutableMapOf("w2" to FlashcardMark.LEARNING)
        val viewModel = flashcards(startIndex = 1)

        assertEquals(FlashcardMark.LEARNING, viewModel.uiState.value.marks["w2"])
        assertEquals(2, viewModel.uiState.value.position)
        viewModel.onPrevious()
        viewModel.onPrevious()
        assertEquals(1, viewModel.uiState.value.position)
    }

    @Test
    fun `a start index past the end opens the last card`() {
        assertEquals(3, flashcards(startIndex = 10).uiState.value.position)
    }

    @Test
    fun `picking a card in the word list turns it front up`() {
        val viewModel = flashcards()
        viewModel.onFlip()

        viewModel.onCardSelect(0)
        assertTrue(viewModel.uiState.value.isFlipped)

        viewModel.onCardSelect(2)
        assertFalse(viewModel.uiState.value.isFlipped)
        assertEquals(3, viewModel.uiState.value.position)
    }

    @Test
    fun `the screen knows whether marks reach the account`() {
        assertFalse(flashcards().uiState.value.isSignedIn)
        assertTrue(flashcards(signedIn = true).uiState.value.isSignedIn)
    }

    @Test
    fun `a set without words is empty and a failure can be retried`() {
        repository.set = AppResult.Success(Loaded(testSetDetail(wordCount = 0)))
        assertTrue(flashcards().uiState.value.isEmpty)

        repository.set = AppResult.Failure(AppError.Network)
        val viewModel = flashcards()
        assertEquals(AppError.Network, viewModel.uiState.value.error)
        viewModel.onFlip()
        assertFalse(viewModel.uiState.value.isFlipped)
        viewModel.onMark(FlashcardMark.KNOWN)
        assertTrue(marks.marked.isEmpty())

        repository.set = AppResult.Success(Loaded(testSetDetail(), staleError = AppError.Network))
        viewModel.onRetry()
        assertNull(viewModel.uiState.value.error)
        assertEquals(AppError.Network, viewModel.uiState.value.staleError)
    }

    @Test
    fun `the server's answer renews the saved cards without moving the learner`() =
        runTest {
            val answer = CompletableDeferred<Unit>()
            repository.savedSet = testSetDetail(wordCount = 3)
            repository.beforeAnswer = { answer.await() }
            val newest = testSetDetail(wordCount = 4)
            val words = newest.words.map { it.copy(meaningVi = "mới") }
            repository.set = AppResult.Success(Loaded(newest.copy(words = words)))
            val viewModel = flashcards()
            viewModel.onMark(FlashcardMark.KNOWN)
            viewModel.onFlip()

            answer.complete(Unit)

            val state = viewModel.uiState.value
            assertEquals(2, state.position)
            assertTrue(state.isFlipped)
            assertEquals("mới", state.current?.meaningVi)
            assertEquals(3, state.words.size)
            assertEquals(FlashcardMark.KNOWN, state.marks["w1"])

            viewModel.onRestart()
            assertEquals(4, viewModel.uiState.value.words.size)
        }

    @Test
    fun `reloading saved cards never hides them, clears the notice and sends waiting marks`() =
        runTest {
            repository.set =
                AppResult.Success(Loaded(testSetDetail(), staleError = AppError.Network))
            val viewModel = flashcards()
            viewModel.onMark(FlashcardMark.KNOWN)
            val answer = CompletableDeferred<Unit>()
            repository.beforeAnswer = { answer.await() }
            repository.set = AppResult.Success(Loaded(testSetDetail()))

            viewModel.onRetry()

            assertFalse(viewModel.uiState.value.isLoading)
            assertEquals(2, viewModel.uiState.value.position)

            answer.complete(Unit)

            assertNull(viewModel.uiState.value.staleError)
            assertEquals(2, viewModel.uiState.value.position)
            assertEquals(2, marks.flushCount)
        }

    @Test
    fun `a saved set removed from the roadmap gives way to not found`() {
        repository.savedSet = testSetDetail()
        repository.set = AppResult.Failure(AppError.Server(code = null, status = 404))

        val state =
            setViewModel(SavedStateHandle(mapOf(VocabularySetDestination.ARG_SET_ID to "set1")))
                .uiState.value

        assertNull(state.set)
        assertTrue(state.isNotFound)
    }

    private fun setViewModel(handle: SavedStateHandle) =
        VocabularySetViewModel(
            handle,
            repository,
            FakeLibraryRepository(),
            FakeFlashcardMarkRepository(),
            FakeSessionRepository(isGuest = true),
        )

    @Test
    fun `set detail shows its words and reports a missing set as not found`() {
        val handle = SavedStateHandle(mapOf(VocabularySetDestination.ARG_SET_ID to "set1"))
        val loaded = setViewModel(handle).uiState.value
        assertEquals(3, loaded.set?.words?.size)

        repository.set =
            AppResult.Failure(AppError.Server(code = "VOCABULARY_SET_NOT_FOUND", status = 404))
        val missing = setViewModel(handle).uiState.value
        assertTrue(missing.isNotFound)
    }
}
