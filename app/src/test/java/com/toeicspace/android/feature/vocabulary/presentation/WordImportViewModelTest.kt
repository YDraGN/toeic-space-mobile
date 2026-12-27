package com.toeicspace.android.feature.vocabulary.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.vocabulary.domain.ImportFailure
import com.toeicspace.android.feature.vocabulary.domain.ImportFormat
import com.toeicspace.android.feature.vocabulary.domain.ImportItem
import com.toeicspace.android.feature.vocabulary.domain.ImportLimits
import com.toeicspace.android.feature.vocabulary.domain.ImportPreview
import com.toeicspace.android.feature.vocabulary.domain.ImportPreviewItem
import com.toeicspace.android.feature.vocabulary.domain.ImportProblem
import com.toeicspace.android.feature.vocabulary.domain.ImportResult
import com.toeicspace.android.feature.vocabulary.navigation.WordImportDestination
import com.toeicspace.android.feature.vocabulary.presentation.library.WordImportViewModel
import com.toeicspace.android.testing.FakeLibraryRepository
import com.toeicspace.android.testing.FakeWordImportRepository
import com.toeicspace.android.testing.ImportCall
import com.toeicspace.android.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class WordImportViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeWordImportRepository()
    private val library = FakeLibraryRepository()
    private val handle = SavedStateHandle(mapOf(WordImportDestination.ARG_FOLDER_ID to "f1"))

    private fun viewModel() = WordImportViewModel(handle, repository, library)

    private fun previewed(vararg items: ImportPreviewItem): WordImportViewModel {
        repository.previewResult = AppResult.Success(ImportPreview(items.toList(), emptyList()))
        return viewModel().apply {
            onTextChange("pasted")
            onPreview()
        }
    }

    private fun previewedWords(count: Int) =
        previewed(*Array(count) { ImportPreviewItem(ImportItem("word$it", "nghĩa")) })

    private val WordImportViewModel.run get() = uiState.value.run!!

    private val offline = AppResult.Failure(AppError.Network)

    @Test
    fun `repeated and too long rows start unselected and too long ones stay so`() {
        val viewModel =
            previewed(
                ImportPreviewItem(ImportItem("agenda", "lịch họp"), isExisting = true),
                ImportPreviewItem(ImportItem("agenda"), isDuplicate = true),
                ImportPreviewItem(ImportItem("venue", "x".repeat(201))),
            )
        assertEquals(1, viewModel.uiState.value.selectedCount)

        viewModel.onSelectAll(true)
        viewModel.onRowToggle(2)

        assertEquals(
            listOf(true, true, false),
            viewModel.uiState.value.rows
                ?.map { it.isSelected },
        )
    }

    @Test
    fun `words are saved 50 at a time in the chosen folder`() {
        val viewModel = previewedWords(120)

        viewModel.onImport()

        assertEquals(listOf(50, 50, 20), repository.imports.map { it.headwords.size })
        assertTrue(repository.imports.all { it.folderId == "f1" && !it.foldersFromCategories })
        assertEquals(120, viewModel.run.created)
        assertTrue(viewModel.run.isFullySaved)
    }

    @Test
    fun `a second tap while saving sends nothing`() {
        val gate = CompletableDeferred<Unit>()
        repository.onImport = {
            gate.await()
            AppResult.Success(ImportResult(it.size, 0, emptyList()))
        }
        val viewModel = previewedWords(2)

        viewModel.onImport()
        viewModel.onImport()
        viewModel.onRetry()
        viewModel.onEdit()

        assertEquals(1, repository.imports.size)
        assertTrue(viewModel.run.isRunning)
        gate.complete(Unit)
        assertFalse(viewModel.run.isRunning)
    }

    @Test
    fun `a failed request stops the run and a retry sends only what is left`() {
        repository.onImport = {
            if (repository.imports.size == 2) {
                offline
            } else {
                AppResult.Success(ImportResult(it.size, 0, emptyList()))
            }
        }
        val viewModel = previewedWords(120)

        viewModel.onImport()

        assertEquals(2, repository.imports.size)
        assertEquals(50, viewModel.run.created)
        assertEquals(70, viewModel.run.remaining.size)
        assertEquals(AppError.Network, viewModel.run.error)
        assertEquals("pasted", viewModel.uiState.value.text)

        viewModel.onRetry()

        assertEquals("word50", repository.imports[2].headwords.first())
        assertEquals(120, viewModel.run.created)
        assertNull(viewModel.run.error)
        assertTrue(viewModel.run.isFullySaved)
    }

    @Test
    fun `only a missing meaning is worth another try`() {
        repository.onImport = {
            AppResult.Success(
                ImportResult(
                    created = 1,
                    updated = 0,
                    failed =
                        listOf(
                            ImportFailure(0, ImportProblem.TOO_LONG),
                            ImportFailure(2, ImportProblem.MEANING_MISSING),
                        ),
                ),
            )
        }
        val viewModel = previewedWords(3)
        viewModel.onImport()
        assertEquals(listOf("word2"), viewModel.run.retryable.map { it.headword })

        repository.onImport = { AppResult.Success(ImportResult(1, 0, emptyList())) }
        viewModel.onRetry()

        assertEquals(listOf("word2"), repository.imports.last().headwords)
        assertEquals(2, viewModel.run.created)
        assertEquals(listOf("word0"), viewModel.run.failed.map { it.item.headword })
        assertFalse(viewModel.run.isFullySaved)
    }

    @Test
    fun `a deleted folder is dropped so the learner can choose again`() {
        repository.onImport = {
            AppResult.Failure(AppError.Server("VOCABULARY_FOLDER_NOT_FOUND", status = 404))
        }
        val viewModel = previewedWords(1)
        viewModel.onImport()
        assertNull(viewModel.uiState.value.folderId)
        assertNotNull(viewModel.run.error)

        viewModel.onFolderSelect("f2")
        viewModel.onRetry()

        assertEquals("f2", repository.imports.last().folderId)
    }

    @Test
    fun `folders by category replace the chosen folder`() {
        val viewModel =
            previewed(ImportPreviewItem(ImportItem("agenda", "lịch họp", category = "Họp")))
        assertTrue(viewModel.uiState.value.hasCategories)
        viewModel.onCategoriesSelect(true)

        viewModel.onImport()

        assertEquals(ImportCall(listOf("agenda"), null, true), repository.imports.single())
    }

    @Test
    fun `the text survives a failed preview and a new process`() {
        repository.previewResult = offline
        val viewModel = viewModel()
        viewModel.onFormatSelect(ImportFormat.JSON)
        viewModel.onTextChange("[\"agenda\"]")
        viewModel.onFolderSelect(null)
        viewModel.onPreview()
        assertEquals(AppError.Network, viewModel.uiState.value.parseError)

        val restored = viewModel().uiState.value

        assertEquals("[\"agenda\"]", restored.text)
        assertEquals(ImportFormat.JSON, restored.format)
        assertNull(restored.folderId)
    }

    @Test
    fun `a saved list is not offered again`() {
        val viewModel = previewedWords(1)
        viewModel.onImport()

        assertEquals("", viewModel().uiState.value.text)
        viewModel.onEdit()
        assertNull(viewModel.uiState.value.rows)
        assertEquals("", viewModel.uiState.value.text)
    }

    @Test
    fun `a paste over the limit is cut and says so`() {
        val viewModel = viewModel()
        viewModel.onTextChange("a".repeat(ImportLimits.TEXT + 1))

        assertEquals(ImportLimits.TEXT, viewModel.uiState.value.text.length)
        assertTrue(viewModel.uiState.value.isTextCut)
    }
}
