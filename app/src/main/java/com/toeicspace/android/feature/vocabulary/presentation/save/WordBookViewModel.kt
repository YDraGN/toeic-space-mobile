package com.toeicspace.android.feature.vocabulary.presentation.save

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.vocabulary.domain.LookedUpWord
import com.toeicspace.android.feature.vocabulary.domain.WordOrigin
import com.toeicspace.android.feature.vocabulary.domain.WordSaveState
import com.toeicspace.android.feature.vocabulary.domain.WordSaver
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WordBookUiState(
    /** By [wordKey]; words nobody tapped are missing. */
    val saves: Map<String, WordSaveState> = emptyMap(),
    val isAskingToSignIn: Boolean = false,
)

internal fun wordKey(word: String): String = word.trim().lowercase()

/** Saves words from pages that only show them: grammar topics and dictation. */
@HiltViewModel
class WordBookViewModel
    @Inject
    constructor(
        private val wordSaver: WordSaver,
        private val sessionRepository: SessionRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(WordBookUiState())
        val uiState: StateFlow<WordBookUiState> = _uiState.asStateFlow()

        fun onSave(
            word: LookedUpWord,
            origin: WordOrigin,
        ) {
            viewModelScope.launch {
                val session =
                    sessionRepository.session.filterIsInstance<SessionState.Ready>().first()
                if (!session.isSignedIn) {
                    _uiState.update { it.copy(isAskingToSignIn = true) }
                    return@launch
                }
                val key = wordKey(word.word)
                val save = _uiState.value.saves[key]
                if (save == WordSaveState.SAVING || save == WordSaveState.SAVED) return@launch
                setSave(key, WordSaveState.SAVING)
                val isSaved = wordSaver.save(word, origin)
                setSave(key, if (isSaved) WordSaveState.SAVED else WordSaveState.FAILED)
            }
        }

        fun onSignInAnswered() = _uiState.update { it.copy(isAskingToSignIn = false) }

        private fun setSave(
            key: String,
            save: WordSaveState,
        ) = _uiState.update { it.copy(saves = it.saves + (key to save)) }
    }
