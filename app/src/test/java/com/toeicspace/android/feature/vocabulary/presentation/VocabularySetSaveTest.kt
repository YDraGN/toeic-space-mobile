package com.toeicspace.android.feature.vocabulary.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.vocabulary.domain.FlashcardMark
import com.toeicspace.android.feature.vocabulary.domain.SetWords
import com.toeicspace.android.feature.vocabulary.navigation.VocabularySetDestination
import com.toeicspace.android.feature.vocabulary.presentation.set.VocabularySetViewModel
import com.toeicspace.android.testing.FakeFlashcardMarkRepository
import com.toeicspace.android.testing.FakeLibraryRepository
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.FakeVocabularyRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.TestUser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class VocabularySetSaveTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val library =
        FakeLibraryRepository().apply {
            setWords = AppResult.Success(SetWords(savedWordIds = mapOf("w1" to "s-w1")))
        }
    private val marks = FakeFlashcardMarkRepository()

    private fun viewModel(signedIn: Boolean) =
        VocabularySetViewModel(
            SavedStateHandle(mapOf(VocabularySetDestination.ARG_SET_ID to "set1")),
            FakeVocabularyRepository(),
            library,
            marks,
            FakeSessionRepository(true, TestUser.takeIf { signedIn }, isGuest = !signedIn),
        )

    @Test
    fun `a guest who taps save is asked to sign in and nothing is saved`() {
        val viewModel = viewModel(signedIn = false)
        assertEquals(false, viewModel.uiState.value.isSaved("w1"))

        viewModel.onToggleSave("w1")
        assertTrue(viewModel.uiState.value.isAskingToSignIn)
        assertTrue(library.changes.isEmpty())

        viewModel.onSignInAnswered()
        assertFalse(viewModel.uiState.value.isAskingToSignIn)
    }

    @Test
    fun `a learner gets no save buttons while the saved words are unknown`() {
        library.setWords = AppResult.Failure(AppError.Network)
        val viewModel = viewModel(signedIn = true)
        assertNull(viewModel.uiState.value.isSaved("w1"))
    }

    @Test
    fun `a word is saved and taken out again`() {
        val viewModel = viewModel(signedIn = true)
        viewModel.onToggleSave("w2")
        assertEquals(mapOf("w1" to "s-w1", "w2" to "s-w2"), viewModel.uiState.value.savedWordIds)

        viewModel.onToggleSave("w1")
        assertEquals(mapOf("w2" to "s-w2"), viewModel.uiState.value.savedWordIds)
        assertEquals(listOf("save:w2:null", "remove:s-w1"), library.changes)
    }

    @Test
    fun `a failed save changes nothing and says so`() {
        val viewModel = viewModel(signedIn = true)
        library.failure = AppResult.Failure(AppError.Network)
        viewModel.onToggleSave("w2")

        val state = viewModel.uiState.value
        assertEquals(setOf("w1"), state.savedWordIds?.keys)
        assertTrue(state.saveFailed)
        assertTrue(state.savingWordIds.isEmpty())
    }

    @Test
    fun `coming back from the flashcards renews how well each word is known`() {
        val viewModel = viewModel(signedIn = true)
        assertEquals(emptyMap<String, FlashcardMark>(), viewModel.uiState.value.marks)

        val studied = mapOf("w1" to FlashcardMark.KNOWN, "w2" to FlashcardMark.LEARNING)
        library.setWords = AppResult.Success(SetWords(marks = studied))
        viewModel.onResume()

        assertEquals(studied, viewModel.uiState.value.marks)
        assertEquals(2, marks.flushCount)
    }

    @Test
    fun `guests and learners offline see the marks kept on the device`() {
        marks.marks["set1"] = mutableMapOf("w1" to FlashcardMark.LEARNING)
        val expected = mapOf("w1" to FlashcardMark.LEARNING)
        val guest = viewModel(signedIn = false)
        assertEquals(expected, guest.uiState.value.marks)

        library.setWords = AppResult.Failure(AppError.Network)
        val offline = viewModel(signedIn = true)
        assertEquals(expected, offline.uiState.value.marks)
    }
}
