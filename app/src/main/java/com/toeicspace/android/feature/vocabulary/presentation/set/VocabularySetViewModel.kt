package com.toeicspace.android.feature.vocabulary.presentation.set

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.vocabulary.domain.FlashcardMark
import com.toeicspace.android.feature.vocabulary.domain.FlashcardMarkRepository
import com.toeicspace.android.feature.vocabulary.domain.LibraryRepository
import com.toeicspace.android.feature.vocabulary.domain.VocabularyRepository
import com.toeicspace.android.feature.vocabulary.domain.VocabularySetDetail
import com.toeicspace.android.feature.vocabulary.domain.toggleSaved
import com.toeicspace.android.feature.vocabulary.navigation.VocabularySetDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VocabularySetUiState(
    val isLoading: Boolean = true,
    val set: VocabularySetDetail? = null,
    val error: AppError? = null,
    /** The server could not answer: [set] is the copy saved on this device. */
    val staleError: AppError? = null,
    /**
     * Word id to saved word id, for the words of this lesson in the learner's library. Null while
     * it is unknown: no save buttons then.
     */
    val savedWordIds: Map<String, String>? = null,
    /** Guests get the save buttons as well; tapping one asks them to sign in. */
    val isGuest: Boolean = false,
    val isAskingToSignIn: Boolean = false,
    /** Words studied so far and how well they went, keyed by word id; the others show nothing. */
    val marks: Map<String, FlashcardMark> = emptyMap(),
    /** Words whose save button is waiting for the server. */
    val savingWordIds: Set<String> = emptySet(),
    val saveFailed: Boolean = false,
) {
    /** Null when the word gets no save button. */
    fun isSaved(wordId: String): Boolean? =
        if (isGuest) false else savedWordIds?.containsKey(wordId)

    /** Content answers 404 for a set that is hidden or does not exist. */
    val isNotFound: Boolean get() = (error as? AppError.Server)?.status == HTTP_NOT_FOUND
}

internal const val HTTP_NOT_FOUND = 404

/** Word id to saved word id, once [toggleSaved] has answered for [wordId]. */
internal fun Map<String, String>.afterToggle(
    wordId: String,
    result: AppResult<String?>,
): Map<String, String> {
    if (result !is AppResult.Success) return this
    return result.data?.let { this + (wordId to it) } ?: (this - wordId)
}

@HiltViewModel
class VocabularySetViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val repository: VocabularyRepository,
        private val libraryRepository: LibraryRepository,
        private val markRepository: FlashcardMarkRepository,
        private val sessionRepository: SessionRepository,
    ) : ViewModel() {
        // Read by key, not toRoute(), so plain JVM tests can build the handle from a map.
        private val setId: String =
            checkNotNull(savedStateHandle[VocabularySetDestination.ARG_SET_ID]) {
                "VocabularySetDestination needs a setId"
            }

        private val _uiState = MutableStateFlow(VocabularySetUiState())
        val uiState: StateFlow<VocabularySetUiState> = _uiState.asStateFlow()

        private var wordsJob: Job? = null

        init {
            load()
            loadSetWords()
        }

        fun onRetry() {
            if (_uiState.value.isLoading) return
            load()
            if (_uiState.value.savedWordIds == null) loadSetWords()
        }

        /** Back from the flashcards or from signing in: the words may have moved on. */
        fun onResume() {
            // The first resume comes while the load started with the screen still runs.
            if (wordsJob?.isActive != true) loadSetWords()
        }

        fun onSignInAnswered() = _uiState.update { it.copy(isAskingToSignIn = false) }

        fun onSaveFailedShown() = _uiState.update { it.copy(saveFailed = false) }

        /** Saves the word to the library, or takes it out again. Guests are asked to sign in. */
        fun onToggleSave(wordId: String) {
            val state = _uiState.value
            if (state.isGuest) {
                _uiState.update { it.copy(isAskingToSignIn = true) }
                return
            }
            val saved = state.savedWordIds ?: return
            if (wordId in state.savingWordIds) return
            _uiState.update { it.copy(savingWordIds = it.savingWordIds + wordId) }
            viewModelScope.launch {
                val result = libraryRepository.toggleSaved(wordId, saved[wordId])
                _uiState.update {
                    it.copy(
                        savedWordIds = it.savedWordIds.orEmpty().afterToggle(wordId, result),
                        savingWordIds = it.savingWordIds - wordId,
                        saveFailed = result is AppResult.Failure,
                    )
                }
            }
        }

        /**
         * Which words are saved and how well each one is known. The marks kept on this device stand
         * in for a guest, for words the server has no answer for, or when it cannot be reached;
         * a signed-in learner then gets no save buttons either.
         */
        private fun loadSetWords() {
            wordsJob?.cancel()
            wordsJob =
                viewModelScope.launch {
                    val session =
                        sessionRepository.session.filterIsInstance<SessionState.Ready>().first()
                    val marks = markRepository.getMarks(setId)
                    _uiState.update {
                        it.copy(isGuest = !session.isSignedIn, marks = it.marks + marks)
                    }
                    if (!session.isSignedIn) return@launch
                    // The last cards may still be on their way; their answers count as well.
                    markRepository.flushPending()
                    val result = libraryRepository.getSetWords(setId)
                    if (result is AppResult.Success) {
                        val words = result.data
                        _uiState.update {
                            it.copy(
                                // A save still on its way is newer than this list.
                                savedWordIds =
                                    if (it.savingWordIds.isEmpty()) {
                                        words.savedWordIds
                                    } else {
                                        it.savedWordIds
                                    },
                                marks = marks + words.marks,
                            )
                        }
                    }
                }
        }

        private fun load() {
            _uiState.update { it.copy(isLoading = true, error = null) }
            viewModelScope.launch {
                repository.getSet(setId).collect { result ->
                    _uiState.update {
                        when (result) {
                            is AppResult.Success ->
                                it.copy(
                                    isLoading = result.data.isRefreshing,
                                    set = result.data.data,
                                    staleError = result.data.staleError,
                                )
                            // Removed from the roadmap: a copy shown a moment ago goes too.
                            is AppResult.Failure ->
                                it.copy(isLoading = false, set = null, error = result.error)
                        }
                    }
                }
            }
        }
    }
