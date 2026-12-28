package com.toeicspace.android.feature.vocabulary.presentation

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.vocabulary.domain.LookedUpWord
import com.toeicspace.android.feature.vocabulary.domain.PartOfSpeech
import com.toeicspace.android.feature.vocabulary.domain.WordOrigin
import com.toeicspace.android.feature.vocabulary.domain.WordSaveState
import com.toeicspace.android.feature.vocabulary.domain.WordSaver
import com.toeicspace.android.feature.vocabulary.presentation.save.WordBookViewModel
import com.toeicspace.android.testing.FakeLibraryRepository
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.TestUser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class WordBookViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val library = FakeLibraryRepository()
    private val word =
        LookedUpWord("Invoice", meaningVi = "hoá đơn", partOfSpeech = PartOfSpeech.NOUN)

    private fun viewModel(signedIn: Boolean = true) =
        WordBookViewModel(
            wordSaver = WordSaver(library),
            sessionRepository =
                FakeSessionRepository(
                    isOnboardingCompleted = true,
                    user = TestUser.takeIf { signedIn },
                    isGuest = !signedIn,
                ),
        )

    @Test
    fun `a word is saved once, with where it was met`() {
        val viewModel = viewModel()
        viewModel.onSave(word, WordOrigin.GRAMMAR)
        viewModel.onSave(word, WordOrigin.GRAMMAR)

        assertEquals(mapOf("invoice" to WordSaveState.SAVED), viewModel.uiState.value.saves)
        assertEquals(listOf("custom"), library.changes)
        assertEquals(WordOrigin.GRAMMAR, library.savedOrigin)
        assertEquals(PartOfSpeech.NOUN, library.savedDraft?.partOfSpeech)
    }

    @Test
    fun `a word that could not be saved can be tried again`() {
        library.failure = AppResult.Failure(AppError.Network)
        val viewModel = viewModel()
        viewModel.onSave(word, WordOrigin.DICTATION)
        assertEquals(mapOf("invoice" to WordSaveState.FAILED), viewModel.uiState.value.saves)

        library.failure = null
        viewModel.onSave(word, WordOrigin.DICTATION)
        assertEquals(mapOf("invoice" to WordSaveState.SAVED), viewModel.uiState.value.saves)
    }

    @Test
    fun `a guest is asked to sign in and nothing is saved`() {
        val viewModel = viewModel(signedIn = false)
        viewModel.onSave(word, WordOrigin.GRAMMAR)
        assertTrue(viewModel.uiState.value.isAskingToSignIn)
        assertTrue(library.changes.isEmpty())

        viewModel.onSignInAnswered()
        assertFalse(viewModel.uiState.value.isAskingToSignIn)
    }
}
