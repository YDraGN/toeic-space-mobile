package com.toeicspace.android.feature.vocabulary.presentation.set

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.vocabulary.domain.LibraryRepository
import com.toeicspace.android.feature.vocabulary.domain.VocabularyRepository
import com.toeicspace.android.feature.vocabulary.domain.VocabularySetDetail
import com.toeicspace.android.feature.vocabulary.navigation.VocabularySetDestination
import dagger.hilt.android.lifecycle.HiltViewModel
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
     * Word id to saved word id, for the words of this lesson in the learner's library. Null for a
     * guest, or while it is unknown: no save buttons then.
     */
    val savedWordIds: Map<String, String>? = null,
    /** Words whose save button is waiting for the server. */
    val savingWordIds: Set<String> = emptySet(),
    val saveFailed: Boolean = false,
) {
    /** Content answers 404 for a set that is hidden or does not exist. */
    val isNotFound: Boolean get() = (error as? AppError.Server)?.status == HTTP_NOT_FOUND
}

internal const val HTTP_NOT_FOUND = 404

@HiltViewModel
class VocabularySetViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val repository: VocabularyRepository,
        private val libraryRepository: LibraryRepository,
        private val sessionRepository: SessionRepository,
    ) : ViewModel() {
        // Read by key, not toRoute(), so plain JVM tests can build the handle from a map.
        private val setId: String =
            checkNotNull(savedStateHandle[VocabularySetDestination.ARG_SET_ID]) {
                "VocabularySetDestination needs a setId"
            }

        private val _uiState = MutableStateFlow(VocabularySetUiState())
        val uiState: StateFlow<VocabularySetUiState> = _uiState.asStateFlow()

        init {
            load()
            loadSavedWords()
        }

        fun onRetry() {
            if (_uiState.value.isLoading) return
            load()
            if (_uiState.value.savedWordIds == null) loadSavedWords()
        }

        fun onSaveFailedShown() = _uiState.update { it.copy(saveFailed = false) }

        /** Saves the word to the library, or takes it out again. */
        fun onToggleSave(wordId: String) {
            val state = _uiState.value
            val saved = state.savedWordIds ?: return
            if (wordId in state.savingWordIds) return
            _uiState.update { it.copy(savingWordIds = it.savingWordIds + wordId) }
            viewModelScope.launch {
                val savedWordId = saved[wordId]
                val change: ((Map<String, String>) -> Map<String, String>)? =
                    if (savedWordId == null) {
                        val result = libraryRepository.saveWord(wordId)
                        (result as? AppResult.Success)?.data?.savedWordId?.let { id ->
                            { ids -> ids + (wordId to id) }
                        }
                    } else {
                        val result = libraryRepository.removeWord(savedWordId)
                        if (result is AppResult.Success) ({ ids -> ids - wordId }) else null
                    }
                _uiState.update {
                    it.copy(
                        savedWordIds = change?.invoke(it.savedWordIds.orEmpty()) ?: it.savedWordIds,
                        savingWordIds = it.savingWordIds - wordId,
                        saveFailed = change == null,
                    )
                }
            }
        }

        /** Extra: when it fails the lesson simply shows no save buttons. */
        private fun loadSavedWords() {
            viewModelScope.launch {
                val session =
                    sessionRepository.session.filterIsInstance<SessionState.Ready>().first()
                if (!session.isSignedIn) return@launch
                val result = libraryRepository.getSavedWordIds(setId)
                if (result is AppResult.Success) {
                    _uiState.update { it.copy(savedWordIds = result.data) }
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
