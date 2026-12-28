package com.toeicspace.android.feature.vocabulary.presentation.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.map
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.vocabulary.domain.LibraryFilter
import com.toeicspace.android.feature.vocabulary.domain.LibraryFolder
import com.toeicspace.android.feature.vocabulary.domain.LibraryLimits
import com.toeicspace.android.feature.vocabulary.domain.LibraryPage
import com.toeicspace.android.feature.vocabulary.domain.LibraryRepository
import com.toeicspace.android.feature.vocabulary.domain.LibraryWord
import com.toeicspace.android.feature.vocabulary.domain.VocabularyLibrary
import com.toeicspace.android.feature.vocabulary.domain.WordField
import com.toeicspace.android.feature.vocabulary.domain.WordOrigin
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
import kotlin.random.Random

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

data class LibrarySection(
    val origin: WordOrigin,
    val words: List<LibraryWord>,
)

data class LibraryUiState(
    /** Null until the session is known. */
    val isSignedIn: Boolean? = null,
    val library: VocabularyLibrary? = null,
    val filter: LibraryFilter = LibraryFilter.Sections,
    val query: String = "",
    /** The whole word book, null until it is loaded. */
    val book: List<LibraryWord>? = null,
    /** Decides the order of the shuffled list; it stays while words come and go. */
    val shuffleSeed: Int = 0,
    /** The words on screen: picked from [book], or the pages loaded so far. */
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

    /** The words on screen under a heading for each place they came from. */
    val sections: List<LibrarySection>
        get() =
            words
                .groupBy { it.origin }
                .toSortedMap()
                .map { (origin, words) -> LibrarySection(origin, words) }

    /** Mistakes have no search on the server. */
    val canSearch: Boolean get() = filter != LibraryFilter.Mistakes
}

private sealed interface LoadedWords {
    data class Book(
        val words: List<LibraryWord>,
    ) : LoadedWords

    data class FirstPage(
        val page: LibraryPage,
    ) : LoadedWords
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
            val state = _uiState.value
            if (filter == state.filter) return
            if (!filter.isFromWholeBook) {
                _uiState.update { it.copy(filter = filter).withoutWords() }
                reload()
                return
            }
            val seed = if (filter == LibraryFilter.All) newSeed() else state.shuffleSeed
            _uiState.update {
                it
                    .copy(filter = filter, shuffleSeed = seed, error = null)
                    .copy(isLoading = it.book == null)
                    .withBookWords()
            }
            // The book is on the device already, but may have changed while a folder was open.
            if (!state.filter.isFromWholeBook || state.book == null) reload()
        }

        /** The same words in another order. */
        fun onShuffle() = _uiState.update { it.copy(shuffleSeed = newSeed()).withBookWords() }

        fun onQueryChange(query: String) {
            _uiState.update { it.copy(query = query.take(LibraryLimits.SEARCH)).withBookWords() }
            if (_uiState.value.filter.isFromWholeBook) return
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
                _uiState.update { it.copy(dialog = null) }
                onFilterSelect(LibraryFilter.Sections)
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

        /** Counts and words together; a newer call replaces the one under way. */
        private fun reload(debounce: Long = 0) {
            loadJob?.cancel()
            moreJob?.cancel()
            _uiState.update { it.copy(isLoadingMore = false) }
            loadJob =
                viewModelScope.launch {
                    if (debounce > 0) delay(debounce)
                    val state = _uiState.value
                    val counts = async { repository.getLibrary() }
                    val load =
                        if (state.filter.isFromWholeBook) loadBook() else loadFirstPage(state)
                    val library = (counts.await() as? AppResult.Success)?.data
                    _uiState.update {
                        it
                            .copy(
                                isLoading = false,
                                isRefreshing = false,
                                library = library ?: it.library,
                            ).withLoaded(load)
                    }
                }
        }

        private suspend fun loadBook(): AppResult<LoadedWords> =
            repository.getAllWords().map { LoadedWords.Book(it) }

        private suspend fun loadFirstPage(state: LibraryUiState): AppResult<LoadedWords> =
            repository
                .getWords(state.filter, state.search, page = 1)
                .map { LoadedWords.FirstPage(it) }

        private fun LibraryUiState.withLoaded(load: AppResult<LoadedWords>): LibraryUiState =
            when (load) {
                is AppResult.Failure -> copy(error = load.error)
                is AppResult.Success ->
                    when (val loaded = load.data) {
                        is LoadedWords.Book ->
                            copy(book = loaded.words, error = null)
                                .withoutEmptySection()
                                .withBookWords()
                        is LoadedWords.FirstPage ->
                            copy(
                                words = loaded.page.words,
                                page = loaded.page.page,
                                hasMore = loaded.page.hasMore,
                                loadMoreFailed = false,
                                error = null,
                            )
                    }
            }

        /** Picks the words of the filter and the search from the book. */
        private fun LibraryUiState.withBookWords(): LibraryUiState {
            if (!filter.isFromWholeBook) return this
            val found = book.orEmpty().filter { it.matches(search) }
            val shown =
                when (filter) {
                    is LibraryFilter.Origin -> found.filter { it.origin == filter.origin }
                    LibraryFilter.All ->
                        found.sortedBy { Random(it.word.id.hashCode() xor shuffleSeed).nextInt() }
                    else -> found
                }
            return copy(words = shown, page = 0, hasMore = false)
        }

        private fun LibraryWord.matches(search: String) =
            word.headword.contains(search, ignoreCase = true) ||
                word.meaningVi.contains(search, ignoreCase = true)

        /** The last word of an open section is gone: back to the headings. */
        private fun LibraryUiState.withoutEmptySection(): LibraryUiState {
            val origin = (filter as? LibraryFilter.Origin)?.origin ?: return this
            val isEmpty = book.orEmpty().none { it.origin == origin }
            return if (isEmpty) copy(filter = LibraryFilter.Sections) else this
        }

        private fun newSeed() = Random.nextInt()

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
