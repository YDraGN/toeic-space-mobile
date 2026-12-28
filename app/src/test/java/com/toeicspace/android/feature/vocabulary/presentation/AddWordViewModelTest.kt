package com.toeicspace.android.feature.vocabulary.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.vocabulary.domain.LibraryLookup
import com.toeicspace.android.feature.vocabulary.domain.PartOfSpeech
import com.toeicspace.android.feature.vocabulary.navigation.AddWordDestination
import com.toeicspace.android.feature.vocabulary.presentation.library.AddWordNotice
import com.toeicspace.android.feature.vocabulary.presentation.library.AddWordViewModel
import com.toeicspace.android.testing.FakeLibraryRepository
import com.toeicspace.android.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AddWordViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeLibraryRepository()

    private val agenda =
        LibraryLookup(
            headword = "agenda",
            phonetic = "/əˈdʒendə/",
            partOfSpeech = PartOfSpeech.NOUN,
            meaningVi = "chương trình nghị sự",
            definitionEn = "a list of matters",
            example = null,
            exampleVi = null,
            officialWordId = "w1",
            isAlreadySaved = false,
        )

    private fun viewModel(folderId: String? = "f1") =
        AddWordViewModel(
            SavedStateHandle(mapOf(AddWordDestination.ARG_FOLDER_ID to folderId)),
            repository,
        )

    @Test
    fun `an untouched roadmap word is saved by id in the chosen folder`() {
        repository.lookupResult = AppResult.Success(agenda)
        val viewModel = viewModel()
        viewModel.onHeadwordChange("agenda")
        viewModel.onLookup()
        assertEquals("chương trình nghị sự", viewModel.uiState.value.meaning)

        viewModel.onSave()

        assertEquals(listOf("save:w1:f1"), repository.changes)
        assertTrue(viewModel.uiState.value.isSaved)
    }

    @Test
    fun `a corrected meaning is kept as a private word`() {
        repository.lookupResult = AppResult.Success(agenda)
        val viewModel = viewModel()
        viewModel.onHeadwordChange("agenda")
        viewModel.onLookup()
        viewModel.onMeaningChange("lịch họp")

        viewModel.onSave()

        assertEquals(listOf("custom"), repository.changes)
        assertEquals("lịch họp", repository.savedDraft?.meaningVi)
        assertEquals("a list of matters", repository.savedDraft?.definitionEn)
    }

    @Test
    fun `changing the headword forgets the lookup`() {
        repository.lookupResult = AppResult.Success(agenda)
        val viewModel = viewModel()
        viewModel.onHeadwordChange("agenda")
        viewModel.onLookup()
        viewModel.onHeadwordChange("agendas")

        viewModel.onSave()

        assertEquals("agendas", repository.savedDraft?.headword)
        assertNull(repository.savedDraft?.definitionEn)
        assertEquals("", repository.savedDraft?.phonetic)
    }

    @Test
    fun `a word already in the library cannot be saved again`() {
        repository.lookupResult = AppResult.Success(agenda.copy(isAlreadySaved = true))
        val viewModel = viewModel()
        viewModel.onHeadwordChange("agenda")
        viewModel.onLookup()

        assertEquals(AddWordNotice.ALREADY_SAVED, viewModel.uiState.value.notice)
        assertFalse(viewModel.uiState.value.canSave)
    }

    @Test
    fun `a failed lookup leaves the form usable, a duplicate is explained`() {
        val viewModel = viewModel(folderId = null)
        viewModel.onHeadwordChange("agenda")
        viewModel.onLookup()
        assertEquals(AddWordNotice.LOOKUP_FAILED, viewModel.uiState.value.notice)

        viewModel.onMeaningChange("lịch họp")
        repository.failure =
            AppResult.Failure(AppError.Server(code = "CUSTOM_WORD_EXISTS", status = 409))
        viewModel.onSave()

        assertEquals(AddWordNotice.ALREADY_SAVED, viewModel.uiState.value.notice)
        assertFalse(viewModel.uiState.value.isSaved)
    }
}
