package com.toeicspace.android.feature.vocabulary.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.vocabulary.navigation.VocabularySetDestination
import com.toeicspace.android.feature.vocabulary.presentation.set.VocabularySetViewModel
import com.toeicspace.android.testing.FakeLibraryRepository
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.FakeVocabularyRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.TestUser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class VocabularySetSaveTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val library =
        FakeLibraryRepository().apply { savedIds = AppResult.Success(mapOf("w1" to "s-w1")) }

    private fun viewModel(signedIn: Boolean) =
        VocabularySetViewModel(
            SavedStateHandle(mapOf(VocabularySetDestination.ARG_SET_ID to "set1")),
            FakeVocabularyRepository(),
            library,
            FakeSessionRepository(true, TestUser.takeIf { signedIn }, isGuest = !signedIn),
        )

    @Test
    fun `guests get no save buttons`() {
        assertNull(viewModel(signedIn = false).uiState.value.savedWordIds)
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
}
