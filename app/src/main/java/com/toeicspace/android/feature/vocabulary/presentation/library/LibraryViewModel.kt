package com.toeicspace.android.feature.vocabulary.presentation.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.vocabulary.domain.LibraryFilter
import com.toeicspace.android.feature.vocabulary.domain.LibraryFolder
import com.toeicspace.android.feature.vocabulary.domain.LibraryLimits
import com.toeicspace.android.feature.vocabulary.domain.LibraryRepository
import com.toeicspace.android.feature.vocabulary.domain.LibraryWord
import com.toeicspace.android.feature.vocabulary.domain.VocabularyLibrary
import com.toeicspace.android.feature.vocabulary.domain.WordField
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

internal const val SEARCH_DEBOUNCE_MILLIS = 400L
internal const val CODE_FOLDER_NAME_TAKEN = "FOLDER_NAME_TAKEN"

/** The dialog on top of the library. */
sealed interface LibraryDialog {
    /** A null [folder] creates a new one. */
    data class EditFolder(
        val folder: LibraryFolder?,
        val nameTaken: Boolean = false,
    ) : LibraryDialog

    data class FolderMenu(
        val folder: LibraryFolder,
    ) : LibraryDialog

    data class DeleteFolder(
        val folder: LibraryFolder,
    ) : LibraryDialog

    data class RemoveWord(
        val word: LibraryWord,
    ) : LibraryDialog
}

enum class LibraryMessage {
    ACTION_FAILED,
    WORD_REMOVED,
    WORD_SAVED,
    NOTE_SAVED,
}

/** The AI fill of one word, shown in its sheet. */
data class AiFillState(
    val savedWordId: String,
    val status: AiFillStatus = AiFillStatus.Running,
) {
    val isRunning: Boolean get() = status == AiFillStatus.Running
}

sealed interface AiFillStatus {
    data object Running : AiFillStatus

    data class Done(
        val filled: List<WordField>,
    ) : AiFillStatus

    data class Failed(
        val error: AppError,
    ) : AiFillStatus
}

data class LibraryUiState(
    /** Null until the session is known. */
    val isSignedIn: Boolean? = null,
    val library: VocabularyLibrary? = null,
    val filter: LibraryFilter = LibraryFilter.All,
    val query: String = "",
    val words: List<LibraryWord> = emptyList(),
    val page: Int = 0,
    val hasMore: Boolean = false,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val loadMoreFailed: Boolean = false,
    val error: AppError? = null,
    val selected: LibraryWord? = null,
    val dialog: LibraryDialog? = null,
    /** A change is being saved; its buttons wait. */
    val isSaving: Boolean = false,
    val message: LibraryMessage? = null,
    val aiFill: AiFillState? = null,
) {
    val folders: List<LibraryFolder> get() = library?.folders.orEmpty()

    val selectedFolder: LibraryFolder?
        get() =
            (filter as? LibraryFilter.Folder)?.let { f ->
                folders.firstOrNull { it.id == f.id }
            }

    /** Mistakes have no search on the server. */
    val canSearch: Boolean get() = filter != LibraryFilter.Mistakes
}

@HiltViewModel
class LibraryViewModel
    @Inject
    constructor(
        private val repository: LibraryRepository,
        sessionRepository: SessionRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(LibraryUiState())
        val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

        private var loadJob: Job? = null
        private var moreJob: Job? = null

        init {
            viewModelScope.launch {
                sessionRepository.session
                    .filterIsInstance<SessionState.Ready>()
                    .map { it.isSignedIn }
                    .distinctUntilChanged()
                    .collect { signedIn ->
                        _uiState.value = LibraryUiState(isSignedIn = signedIn, isLoading = signedIn)
                        if (signedIn) reload()
                    }
            }
        }

        fun onRetry() {
            _uiState.update { it.copy(isLoading = true, error = null) }
            reload()
        }

        fun onRefresh() {
            if (_uiState.value.isRefreshing) return
            _uiState.update { it.copy(isRefreshing = true) }
            reload()
        }

        /** Back from adding a word or a review: fetch again behind what is on screen. */
        fun onResume() {
            val state = _uiState.value
            if (state.isSignedIn == true && !state.isLoading) reload()
        }

        fun onFilterSelect(filter: LibraryFilter) {
            if (filter == _uiState.value.filter) return
            _uiState.update { it.copy(filter = filter).withoutWords() }
            reload()
        }

        fun onQueryChange(query: String) {
            _uiState.update { it.copy(query = query.take(LibraryLimits.SEARCH)) }
            reload(debounce = SEARCH_DEBOUNCE_MILLIS)
        }

        fun onLoadMore() {
            val state = _uiState.value
            if (!state.hasMore || state.isLoading || state.isLoadingMore) return
            _uiState.update { it.copy(isLoadingMore = true, loadMoreFailed = false) }
            moreJob =
                viewModelScope.launch {
                    when (
                        val result =
                            repository.getWords(state.filter, state.search, state.page + 1)
                    ) {
                        is AppResult.Success ->
                            _uiState.update {
                                it.copy(
                                    // A word saved meanwhile shifts the pages: drop repeats.
                                    words =
                                        (it.words + result.data.words)
                                            .distinctBy { row -> row.word.id },
                                    page = result.data.page,
                                    hasMore = result.data.hasMore,
                                    isLoadingMore = false,
                                )
                            }
                        is AppResult.Failure ->
                            _uiState.update {
                                it.copy(isLoadingMore = false, loadMoreFailed = true)
                            }
                    }
                }
        }

        fun onWordClick(word: LibraryWord) =
            _uiState.update { it.withoutFinishedFill().copy(selected = word) }

        fun onWordDismiss() = _uiState.update { it.withoutFinishedFill().copy(selected = null) }

        fun onMessageShown() = _uiState.update { it.copy(message = null) }

        fun onDialogDismiss() = _uiState.update { it.copy(dialog = null) }

        fun onCreateFolderClick() =
            _uiState.update { it.copy(dialog = LibraryDialog.EditFolder(folder = null)) }

        fun onFolderMenuClick() {
            val folder = _uiState.value.selectedFolder ?: return
            _uiState.update { it.copy(dialog = LibraryDialog.FolderMenu(folder)) }
        }

        fun onRenameFolderClick() {
            val folder = _uiState.value.selectedFolder ?: return
            _uiState.update { it.copy(dialog = LibraryDialog.EditFolder(folder)) }
        }

        fun onDeleteFolderClick() {
            val folder = _uiState.value.selectedFolder ?: return
            _uiState.update { it.copy(dialog = LibraryDialog.DeleteFolder(folder)) }
        }

        fun onRemoveWordClick() {
            val word = _uiState.value.selected?.takeIf { it.savedWordId != null } ?: return
            _uiState.update { it.copy(dialog = LibraryDialog.RemoveWord(word)) }
        }

        fun onFolderNameSubmit(name: String) {
            val dialog = _uiState.value.dialog as? LibraryDialog.EditFolder ?: return
            if (name.isBlank()) return
            save({
                if (dialog.folder == null) {
                    repository.createFolder(name)
                } else {
                    repository.renameFolder(dialog.folder.id, name)
                }
            }, onFailure = { error ->
                val taken = (error as? AppError.Server)?.code == CODE_FOLDER_NAME_TAKEN
                if (taken) {
                    _uiState.update { it.copy(dialog = dialog.copy(nameTaken = true)) }
                }
                taken
            }) { folder ->
                _uiState.update { it.copy(dialog = null) }
                if (dialog.folder == null) {
                    onFilterSelect(LibraryFilter.Folder(folder.id))
                } else {
                    reload()
                }
            }
        }

        fun onDeleteFolderConfirm() {
            val dialog = _uiState.value.dialog as? LibraryDialog.DeleteFolder ?: return
            save({ repository.deleteFolder(dialog.folder.id) }) {
                _uiState.update {
                    it
                        .copy(
                            dialog = null,
                            filter = LibraryFilter.All,
                        ).withoutWords()
                }
                reload()
            }
        }

        fun onRemoveWordConfirm() {
            val dialog = _uiState.value.dialog as? LibraryDialog.RemoveWord ?: return
            val savedWordId = dialog.word.savedWordId ?: return
            save({ repository.removeWord(savedWordId) }) {
                _uiState.update {
                    it.copy(
                        dialog = null,
                        selected = null,
                        message = LibraryMessage.WORD_REMOVED,
                    )
                }
                reload()
            }
        }

        fun onMoveWord(folderId: String?) {
            val selected = _uiState.value.selected ?: return
            val savedWordId = selected.savedWordId ?: return
            if (selected.folderId == folderId) return
            save({ repository.moveWord(savedWordId, folderId) }) { moved ->
                _uiState.update { it.withSelected(moved) }
                reload()
            }
        }

        fun onNoteSave(note: String) {
            val savedWordId = _uiState.value.selected?.savedWordId ?: return
            save({ repository.updateNote(savedWordId, note) }) { updated ->
                _uiState.update {
                    it.withSelected(updated).copy(message = LibraryMessage.NOTE_SAVED)
                }
                reload()
            }
        }

        /** Runs next to other changes: it can take 12 seconds and only adds to blank fields. */
        fun onAiFill() {
            val state = _uiState.value
            val savedWordId = state.selected?.takeIf { it.canAiFill }?.savedWordId ?: return
            if (state.aiFill?.isRunning == true) return
            _uiState.update { it.copy(aiFill = AiFillState(savedWordId)) }
            viewModelScope.launch {
                val result = repository.aiFill(savedWordId)
                _uiState.update { current ->
                    // Signed out meanwhile: the answer belongs to nobody on screen.
                    if (current.aiFill?.savedWordId != savedWordId) return@update current
                    val open = current.selected?.takeIf { it.savedWordId == savedWordId }
                    val status =
                        when (result) {
                            is AppResult.Success -> AiFillStatus.Done(result.data.filled)
                            is AppResult.Failure -> AiFillStatus.Failed(result.error)
                        }
                    current.copy(
                        aiFill = AiFillState(savedWordId, status).takeIf { open != null },
                        // Only the word itself: the note or folder may have changed since.
                        selected =
                            if (open != null && result is AppResult.Success) {
                                open.copy(word = result.data.word)
                            } else {
                                current.selected
                            },
                    )
                }
                if (result is AppResult.Success && _uiState.value.isSignedIn == true) reload()
            }
        }

        /** Puts a mistake that is not in the library yet into it. */
        fun onSaveMistake() {
            val selected = _uiState.value.selected?.takeIf { it.savedWordId == null } ?: return
            save({ repository.saveWord(selected.word.id) }) { saved ->
                _uiState.update {
                    it.withSelected(saved).copy(message = LibraryMessage.WORD_SAVED)
                }
                reload()
            }
        }

        /** Runs one change at a time. [onFailure] returns true when it has shown the error itself. */
        private fun <T> save(
            call: suspend () -> AppResult<T>,
            onFailure: (AppError) -> Boolean = { false },
            onSuccess: (T) -> Unit,
        ) {
            if (_uiState.value.isSaving) return
            _uiState.update { it.copy(isSaving = true) }
            viewModelScope.launch {
                val result = call()
                _uiState.update { it.copy(isSaving = false) }
                when (result) {
                    is AppResult.Success -> onSuccess(result.data)
                    is AppResult.Failure ->
                        if (!onFailure(result.error)) {
                            _uiState.update { it.copy(message = LibraryMessage.ACTION_FAILED) }
                        }
                }
            }
        }

        /** Counts and the first page together; a newer call replaces the one under way. */
        private fun reload(debounce: Long = 0) {
            loadJob?.cancel()
            moreJob?.cancel()
            _uiState.update { it.copy(isLoadingMore = false) }
            loadJob =
                viewModelScope.launch {
                    if (debounce > 0) delay(debounce)
                    val state = _uiState.value
                    val counts = async { repository.getLibrary() }
                    val words = repository.getWords(state.filter, state.search, page = 1)
                    val library = counts.await()
                    _uiState.update { current ->
                        val next =
                            current.copy(
                                isLoading = false,
                                isRefreshing = false,
                                library =
                                    (library as? AppResult.Success)?.data ?: current.library,
                            )
                        when (words) {
                            is AppResult.Success ->
                                next.copy(
                                    words = words.data.words,
                                    page = words.data.page,
                                    hasMore = words.data.hasMore,
                                    loadMoreFailed = false,
                                    error = null,
                                )
                            is AppResult.Failure -> next.copy(error = words.error)
                        }
                    }
                }
        }

        private fun LibraryUiState.withoutFinishedFill() =
            copy(aiFill = aiFill?.takeIf { it.isRunning })

        private val LibraryUiState.search: String get() = if (canSearch) query.trim() else ""

        private fun LibraryUiState.withoutWords() =
            copy(words = emptyList(), page = 0, hasMore = false, isLoading = true, error = null)

        /** Keeps what only the mistakes list knows, and leaves a sheet closed meanwhile closed. */
        private fun LibraryUiState.withSelected(updated: LibraryWord): LibraryUiState {
            val current = selected?.takeIf { it.word.id == updated.word.id } ?: return this
            return copy(selected = updated.copy(mistakeCount = current.mistakeCount))
        }
    }
