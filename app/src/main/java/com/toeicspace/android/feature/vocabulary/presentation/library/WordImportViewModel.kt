package com.toeicspace.android.feature.vocabulary.presentation.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.vocabulary.domain.ImportFormat
import com.toeicspace.android.feature.vocabulary.domain.ImportItem
import com.toeicspace.android.feature.vocabulary.domain.ImportLimits
import com.toeicspace.android.feature.vocabulary.domain.ImportPreviewItem
import com.toeicspace.android.feature.vocabulary.domain.ImportProblem
import com.toeicspace.android.feature.vocabulary.domain.ImportRejection
import com.toeicspace.android.feature.vocabulary.domain.ImportResult
import com.toeicspace.android.feature.vocabulary.domain.LibraryFolder
import com.toeicspace.android.feature.vocabulary.domain.LibraryRepository
import com.toeicspace.android.feature.vocabulary.domain.WordImportRepository
import com.toeicspace.android.feature.vocabulary.navigation.WordImportDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

internal const val CODE_INVALID_IMPORT_JSON = "INVALID_IMPORT_JSON"
internal const val CODE_FOLDER_NOT_FOUND = "VOCABULARY_FOLDER_NOT_FOUND"

private const val KEY_TEXT = "import_text"
private const val KEY_FORMAT = "import_format"
private const val KEY_FOLDER = "import_folder"

data class ImportRow(
    val preview: ImportPreviewItem,
    val isSelected: Boolean,
) {
    val canSelect: Boolean get() = !preview.item.isTooLong
}

data class FailedImport(
    val item: ImportItem,
    val problem: ImportProblem,
)

/** One run over the chosen words, 50 at a time; it stops at the first request that fails. */
data class ImportRun(
    /** What this run sends, in order: the first [done] have been answered. */
    val items: List<ImportItem>,
    val done: Int = 0,
    val created: Int = 0,
    val updated: Int = 0,
    val failed: List<FailedImport> = emptyList(),
    /** Words not confirmed as saved because a request failed. */
    val remaining: List<ImportItem> = emptyList(),
    val error: AppError? = null,
    val isRunning: Boolean = true,
) {
    val total: Int get() = items.size

    /** The lookup of a missing meaning can work the next time; the other problems cannot. */
    val retryable: List<ImportItem>
        get() =
            failed.filter { it.problem == ImportProblem.MEANING_MISSING }.map { it.item } +
                remaining

    val isFullySaved: Boolean get() = !isRunning && failed.isEmpty() && remaining.isEmpty()
}

data class WordImportUiState(
    val format: ImportFormat = ImportFormat.LIST,
    val text: String = "",
    /** The last paste was longer than the server takes. */
    val isTextCut: Boolean = false,
    val folders: List<LibraryFolder> = emptyList(),
    val folderId: String? = null,
    val usesCategories: Boolean = false,
    val isParsing: Boolean = false,
    val parseError: AppError? = null,
    /** Null until the text has been previewed. */
    val rows: List<ImportRow>? = null,
    val rejected: List<ImportRejection> = emptyList(),
    val run: ImportRun? = null,
) {
    val canPreview: Boolean get() = text.isNotBlank() && !isParsing

    val selectedCount: Int get() = rows.orEmpty().count { it.isSelected }

    val hasCategories: Boolean
        get() =
            rows.orEmpty().any {
                !it.preview.item.category
                    .isNullOrBlank()
            }
}

@HiltViewModel
class WordImportViewModel
    @Inject
    constructor(
        private val savedStateHandle: SavedStateHandle,
        private val importRepository: WordImportRepository,
        private val libraryRepository: LibraryRepository,
    ) : ViewModel() {
        private val _uiState =
            MutableStateFlow(
                WordImportUiState(
                    format =
                        savedStateHandle.get<String>(KEY_FORMAT)?.let(ImportFormat::valueOf)
                            ?: ImportFormat.LIST,
                    text = savedStateHandle[KEY_TEXT] ?: "",
                    folderId =
                        if (savedStateHandle.contains(KEY_FOLDER)) {
                            savedStateHandle[KEY_FOLDER]
                        } else {
                            savedStateHandle[WordImportDestination.ARG_FOLDER_ID]
                        },
                ),
            )
        val uiState: StateFlow<WordImportUiState> = _uiState.asStateFlow()

        private var parseJob: Job? = null

        init {
            loadFolders()
        }

        fun onFormatSelect(format: ImportFormat) {
            parseJob?.cancel()
            savedStateHandle[KEY_FORMAT] = format.name
            _uiState.update { it.copy(format = format, isParsing = false, parseError = null) }
        }

        fun onTextChange(value: String) {
            parseJob?.cancel()
            _uiState.update {
                it.copy(
                    text = value.take(ImportLimits.TEXT),
                    isTextCut = value.length > ImportLimits.TEXT,
                    isParsing = false,
                    parseError = null,
                )
            }
            savedStateHandle[KEY_TEXT] = _uiState.value.text
        }

        fun onPreview() {
            val state = _uiState.value
            if (!state.canPreview || state.rows != null) return
            _uiState.update { it.copy(isParsing = true, parseError = null) }
            parseJob =
                viewModelScope.launch {
                    val result = importRepository.preview(state.text, state.format)
                    _uiState.update {
                        when (result) {
                            is AppResult.Success ->
                                it.copy(
                                    isParsing = false,
                                    rows =
                                        result.data.items.map { item ->
                                            val row = ImportRow(item, isSelected = false)
                                            row.copy(
                                                isSelected = row.canSelect && !item.isDuplicate,
                                            )
                                        },
                                    rejected = result.data.rejected,
                                    usesCategories = false,
                                )
                            is AppResult.Failure ->
                                it.copy(isParsing = false, parseError = result.error)
                        }
                    }
                }
        }

        fun onRowToggle(index: Int) =
            updateRows { i, row -> if (i == index) !row.isSelected else row.isSelected }

        fun onSelectAll(selected: Boolean) = updateRows { _, _ -> selected }

        fun onFolderSelect(folderId: String?) {
            savedStateHandle[KEY_FOLDER] = folderId
            _uiState.update { it.copy(folderId = folderId) }
        }

        fun onCategoriesSelect(usesCategories: Boolean) =
            _uiState.update { it.copy(usesCategories = usesCategories) }

        /** Back to the pasted text, which is still there. */
        fun onEdit() {
            if (_uiState.value.run?.isRunning == true) return
            _uiState.update { it.copy(rows = null, rejected = emptyList(), run = null) }
        }

        fun onImport() {
            val state = _uiState.value
            if (state.run != null) return
            val items =
                state.rows
                    .orEmpty()
                    .filter { it.isSelected }
                    .map { it.preview.item }
            start(items, ImportRun(items))
        }

        /** Sends what is left; what was saved before stays counted. */
        fun onRetry() {
            val run = _uiState.value.run?.takeUnless { it.isRunning } ?: return
            val items = run.retryable
            start(
                items,
                ImportRun(
                    items = items,
                    created = run.created,
                    updated = run.updated,
                    failed = run.failed.filter { it.problem != ImportProblem.MEANING_MISSING },
                ),
            )
        }

        private fun start(
            items: List<ImportItem>,
            run: ImportRun,
        ) {
            if (items.isEmpty()) return
            // Set before the coroutine starts, so a second tap finds the run.
            _uiState.update { it.copy(run = run) }
            val target = _uiState.value
            viewModelScope.launch {
                items.chunked(ImportLimits.BATCH).forEachIndexed { index, batch ->
                    val result =
                        importRepository.importWords(
                            items = batch,
                            folderId = target.folderId.takeUnless { target.usesCategories },
                            foldersFromCategories = target.usesCategories,
                        )
                    when (result) {
                        is AppResult.Success -> updateRun { it.withBatch(batch, result.data) }
                        is AppResult.Failure -> {
                            stop(items.drop(index * ImportLimits.BATCH), result.error)
                            return@launch
                        }
                    }
                }
                updateRun { it.copy(isRunning = false) }
                // Everything is in the notebook: a restored screen must not offer it again.
                if (_uiState.value.run?.isFullySaved == true) onTextChange("")
            }
        }

        private fun stop(
            remaining: List<ImportItem>,
            error: AppError,
        ) {
            updateRun { it.copy(remaining = remaining, error = error, isRunning = false) }
            if ((error as? AppError.Server)?.code == CODE_FOLDER_NOT_FOUND) {
                onFolderSelect(null)
                loadFolders()
            }
        }

        private fun ImportRun.withBatch(
            batch: List<ImportItem>,
            result: ImportResult,
        ) = copy(
            done = done + batch.size,
            created = created + result.created,
            updated = updated + result.updated,
            failed =
                failed +
                    result.failed.mapNotNull { failure ->
                        batch.getOrNull(failure.index)?.let { FailedImport(it, failure.problem) }
                    },
        )

        private fun loadFolders() {
            viewModelScope.launch {
                // Folders are a convenience: without them the words keep the folder they came with.
                val result = libraryRepository.getLibrary()
                if (result is AppResult.Success) {
                    _uiState.update { it.copy(folders = result.data.folders) }
                }
            }
        }

        private fun updateRun(change: (ImportRun) -> ImportRun) =
            _uiState.update { it.copy(run = it.run?.let(change)) }

        private fun updateRows(isSelected: (Int, ImportRow) -> Boolean) =
            _uiState.update { state ->
                state.copy(
                    rows =
                        state.rows?.mapIndexed { index, row ->
                            row.copy(isSelected = row.canSelect && isSelected(index, row))
                        },
                )
            }
    }
