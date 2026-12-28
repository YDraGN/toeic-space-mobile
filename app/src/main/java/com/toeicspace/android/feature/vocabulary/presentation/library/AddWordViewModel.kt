package com.toeicspace.android.feature.vocabulary.presentation.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.vocabulary.domain.LibraryFolder
import com.toeicspace.android.feature.vocabulary.domain.LibraryLimits
import com.toeicspace.android.feature.vocabulary.domain.LibraryLookup
import com.toeicspace.android.feature.vocabulary.domain.LibraryRepository
import com.toeicspace.android.feature.vocabulary.domain.PartOfSpeech
import com.toeicspace.android.feature.vocabulary.domain.WordDraft
import com.toeicspace.android.feature.vocabulary.domain.WordOrigin
import com.toeicspace.android.feature.vocabulary.navigation.AddWordDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

internal const val CODE_CUSTOM_WORD_EXISTS = "CUSTOM_WORD_EXISTS"

enum class AddWordNotice {
    LOOKUP_FAILED,
    NOTHING_FOUND,
    ALREADY_SAVED,
    SAVE_FAILED,
}

data class AddWordUiState(
    val headword: String = "",
    val phonetic: String = "",
    val partOfSpeech: PartOfSpeech = PartOfSpeech.NOUN,
    val meaning: String = "",
    val example: String = "",
    val exampleVi: String = "",
    val folders: List<LibraryFolder> = emptyList(),
    val folderId: String? = null,
    val isLookingUp: Boolean = false,
    val isSaving: Boolean = false,
    val notice: AddWordNotice? = null,
    /** The last lookup, while the headword is still the one that was looked up. */
    val lookup: LibraryLookup? = null,
    val isSaved: Boolean = false,
) {
    /** The meaning on the form is the one the dictionary gave. */
    val isMeaningFound: Boolean get() = meaning.isNotBlank() && meaning == lookup?.meaningVi

    val canLookup: Boolean get() = headword.isNotBlank() && !isLookingUp && !isSaving

    val canSave: Boolean
        get() =
            headword.isNotBlank() &&
                meaning.isNotBlank() &&
                !isLookingUp &&
                !isSaving &&
                notice != AddWordNotice.ALREADY_SAVED
}

@HiltViewModel
class AddWordViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val repository: LibraryRepository,
    ) : ViewModel() {
        private val _uiState =
            MutableStateFlow(
                AddWordUiState(folderId = savedStateHandle[AddWordDestination.ARG_FOLDER_ID]),
            )
        val uiState: StateFlow<AddWordUiState> = _uiState.asStateFlow()

        private var lookupJob: Job? = null

        init {
            viewModelScope.launch {
                // Folders are a convenience: without them the word is simply saved unfiled.
                val result = repository.getLibrary()
                if (result is AppResult.Success) {
                    _uiState.update { it.copy(folders = result.data.folders) }
                }
            }
        }

        fun onHeadwordChange(value: String) {
            lookupJob?.cancel()
            _uiState.update {
                it.copy(
                    headword = value.take(LibraryLimits.HEADWORD),
                    phonetic = "",
                    lookup = null,
                    notice = null,
                    isLookingUp = false,
                )
            }
        }

        fun onMeaningChange(value: String) =
            _uiState.update { it.copy(meaning = value.take(LibraryLimits.MEANING)) }

        fun onExampleChange(value: String) =
            _uiState.update { it.copy(example = value.take(LibraryLimits.EXAMPLE)) }

        fun onExampleViChange(value: String) =
            _uiState.update { it.copy(exampleVi = value.take(LibraryLimits.EXAMPLE)) }

        fun onPartOfSpeechSelect(value: PartOfSpeech) =
            _uiState.update { it.copy(partOfSpeech = value) }

        fun onFolderSelect(folderId: String?) = _uiState.update { it.copy(folderId = folderId) }

        /** Fills the form from the dictionary; what was not found stays as typed. */
        fun onLookup() {
            val state = _uiState.value
            if (!state.canLookup) return
            _uiState.update { it.copy(isLookingUp = true, notice = null) }
            lookupJob =
                viewModelScope.launch {
                    when (val result = repository.lookup(state.headword)) {
                        is AppResult.Success ->
                            _uiState.update { it.filledWith(result.data) }
                        is AppResult.Failure ->
                            _uiState.update {
                                it.copy(
                                    isLookingUp = false,
                                    notice = AddWordNotice.LOOKUP_FAILED,
                                )
                            }
                    }
                }
        }

        fun onSave() {
            val state = _uiState.value
            if (!state.canSave) return
            _uiState.update { it.copy(isSaving = true, notice = null) }
            viewModelScope.launch {
                val officialId =
                    state.lookup?.officialWordId?.takeIf {
                        state.isUnedited(
                            state.lookup,
                        )
                    }
                val result =
                    if (officialId != null) {
                        repository.saveWord(officialId, state.folderId, WordOrigin.CUSTOM)
                    } else {
                        repository.addCustomWord(state.toDraft())
                    }
                _uiState.update {
                    when (result) {
                        is AppResult.Success -> it.copy(isSaving = false, isSaved = true)
                        is AppResult.Failure ->
                            it.copy(isSaving = false, notice = result.error.toNotice())
                    }
                }
            }
        }

        private fun AppError.toNotice() =
            if ((this as? AppError.Server)?.code == CODE_CUSTOM_WORD_EXISTS) {
                AddWordNotice.ALREADY_SAVED
            } else {
                AddWordNotice.SAVE_FAILED
            }

        private fun AddWordUiState.filledWith(found: LibraryLookup) =
            copy(
                headword = found.headword.ifBlank { headword }.take(LibraryLimits.HEADWORD),
                phonetic = found.phonetic.orEmpty(),
                partOfSpeech = found.partOfSpeech ?: partOfSpeech,
                meaning = (found.meaningVi ?: meaning).take(LibraryLimits.MEANING),
                example = (found.example ?: example).take(LibraryLimits.EXAMPLE),
                exampleVi = (found.exampleVi ?: exampleVi).take(LibraryLimits.EXAMPLE),
                lookup = found,
                isLookingUp = false,
                notice =
                    when {
                        found.isAlreadySaved -> AddWordNotice.ALREADY_SAVED
                        found.meaningVi == null -> AddWordNotice.NOTHING_FOUND
                        else -> null
                    },
            )

        /**
         * A roadmap word is saved by id only while the form still says what the roadmap says;
         * once the learner changes something, their version is kept as a private word.
         */
        private fun AddWordUiState.isUnedited(found: LibraryLookup): Boolean =
            meaning.trim() ==
                found.meaningVi
                    .orEmpty()
                    .take(LibraryLimits.MEANING)
                    .trim() &&
                example.trim() ==
                found.example
                    .orEmpty()
                    .take(LibraryLimits.EXAMPLE)
                    .trim() &&
                exampleVi.trim() ==
                found.exampleVi
                    .orEmpty()
                    .take(LibraryLimits.EXAMPLE)
                    .trim() &&
                (found.partOfSpeech == null || partOfSpeech == found.partOfSpeech)

        private fun AddWordUiState.toDraft() =
            WordDraft(
                headword = headword,
                phonetic = phonetic,
                partOfSpeech = partOfSpeech,
                meaningVi = meaning,
                definitionEn = lookup?.definitionEn?.take(LibraryLimits.EXAMPLE),
                example = example,
                exampleVi = exampleVi,
                folderId = folderId,
            )
    }
