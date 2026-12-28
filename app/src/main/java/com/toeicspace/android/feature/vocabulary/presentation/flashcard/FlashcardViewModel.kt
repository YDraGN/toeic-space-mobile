package com.toeicspace.android.feature.vocabulary.presentation.flashcard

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
import com.toeicspace.android.feature.vocabulary.domain.VocabularyWord
import com.toeicspace.android.feature.vocabulary.domain.toggleSaved
import com.toeicspace.android.feature.vocabulary.navigation.FlashcardDestination
import com.toeicspace.android.feature.vocabulary.presentation.set.afterToggle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FlashcardUiState(
    val isLoading: Boolean = true,
    val setTitle: String = "",
    /** Every word of the set. */
    val allWords: List<VocabularyWord> = emptyList(),
    /** The cards of this round: the whole set, or only the ones still being learned. */
    val words: List<VocabularyWord> = emptyList(),
    val index: Int = 0,
    /** The current card shows its back: meaning and example. */
    val isFlipped: Boolean = false,
    /** Every card of the round has been sorted; the screen shows the round's summary. */
    val isFinished: Boolean = false,
    /** The learner's marks for this set, keyed by word id, saved on the device. */
    val marks: Map<String, FlashcardMark> = emptyMap(),
    val isSignedIn: Boolean = false,
    val error: AppError? = null,
    /** The server could not answer: the cards are the copy saved on this device. */
    val staleError: AppError? = null,
    /** Word id to saved word id; null while unknown: a signed-in learner gets no save button then. */
    val savedWordIds: Map<String, String>? = null,
    val savingWordIds: Set<String> = emptySet(),
    val saveFailed: Boolean = false,
    /** A guest tapped save. */
    val isAskingToSignIn: Boolean = false,
) {
    /** Null when the word gets no save button. */
    fun isSaved(wordId: String): Boolean? =
        if (isSignedIn) savedWordIds?.containsKey(wordId) else false

    val current: VocabularyWord? get() = words.getOrNull(index)

    /** The card after the current one, drawn underneath it as the next in the stack. */
    val upcoming: VocabularyWord? get() = words.getOrNull(index + 1)

    /** 1-based position for the "3/20" label. */
    val position: Int get() = if (words.isEmpty()) 0 else index + 1

    val progress: Float
        get() =
            when {
                words.isEmpty() -> 0f
                isFinished -> 1f
                else -> position.toFloat() / words.size
            }

    val hasPrevious: Boolean get() = isFinished || index > 0

    val hasNext: Boolean get() = index < words.lastIndex

    val isEmpty: Boolean get() = !isLoading && error == null && words.isEmpty()

    /** Cards of this round marked known. */
    val knownCount: Int get() = words.count { marks[it.id] == FlashcardMark.KNOWN }

    /** Cards of this round marked still learning. */
    val learningCount: Int get() = words.count { marks[it.id] == FlashcardMark.LEARNING }

    /** Words of the whole set still being learned, for "Học lại thẻ chưa thuộc". */
    val learningWords: List<VocabularyWord>
        get() = allWords.filter { marks[it.id] == FlashcardMark.LEARNING }
}

@HiltViewModel
class FlashcardViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val repository: VocabularyRepository,
        private val markRepository: FlashcardMarkRepository,
        private val libraryRepository: LibraryRepository,
        sessionRepository: SessionRepository,
    ) : ViewModel() {
        private val setId: String =
            checkNotNull(savedStateHandle[FlashcardDestination.ARG_SET_ID]) {
                "FlashcardDestination needs a setId"
            }
        private val startIndex: Int = savedStateHandle[FlashcardDestination.ARG_START_INDEX] ?: 0

        private val _uiState = MutableStateFlow(FlashcardUiState())
        val uiState: StateFlow<FlashcardUiState> = _uiState.asStateFlow()

        init {
            viewModelScope.launch {
                sessionRepository.session
                    .filterIsInstance<SessionState.Ready>()
                    .map { it.isSignedIn }
                    .distinctUntilChanged()
                    .collect { signedIn ->
                        _uiState.update { it.copy(isSignedIn = signedIn, savedWordIds = null) }
                        if (signedIn) loadSavedWords()
                    }
            }
            load()
        }

        fun onRetry() {
            val state = _uiState.value
            if (state.isLoading) return
            load()
            if (state.isSignedIn && state.savedWordIds == null) {
                viewModelScope.launch { loadSavedWords() }
            }
        }

        /** Saves the word to the word book, or takes it out again. Guests are asked to sign in. */
        fun onToggleSave(wordId: String) {
            val state = _uiState.value
            if (!state.isSignedIn) {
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

        fun onSignInAnswered() = _uiState.update { it.copy(isAskingToSignIn = false) }

        fun onSaveFailedShown() = _uiState.update { it.copy(saveFailed = false) }

        fun onFlip() {
            _uiState.update {
                if (it.current == null || it.isFinished) it else it.copy(isFlipped = !it.isFlipped)
            }
        }

        /**
         * A swipe or a button sorted the current card: the mark is saved (and sent when signed in)
         * and the next card comes up, or the round's summary after the last one.
         */
        fun onMark(mark: FlashcardMark) {
            val state = _uiState.value
            val word = state.current ?: return
            if (state.isFinished) return
            _uiState.update {
                it.copy(
                    marks = it.marks + (word.id to mark),
                    index = if (it.hasNext) it.index + 1 else it.index,
                    isFinished = !it.hasNext,
                    isFlipped = false,
                )
            }
            viewModelScope.launch { markRepository.mark(setId, word.id, mark) }
        }

        /** Back one card; from the summary, back to the last card. */
        fun onPrevious() {
            _uiState.update {
                when {
                    it.isFinished -> it.copy(isFinished = false, isFlipped = false)
                    it.index > 0 -> it.copy(index = it.index - 1, isFlipped = false)
                    else -> it
                }
            }
        }

        /** A tap in the tablet word list; every new card starts on its front. */
        fun onCardSelect(index: Int) {
            _uiState.update { state ->
                if (index !in state.words.indices || (index == state.index && !state.isFinished)) {
                    state
                } else {
                    state.copy(index = index, isFlipped = false, isFinished = false)
                }
            }
        }

        /** The whole set again, from the first card. */
        fun onRestart() {
            _uiState.update {
                it.copy(words = it.allWords, index = 0, isFlipped = false, isFinished = false)
            }
        }

        /** Only the cards marked still learning, as a new round. */
        fun onStudyLearning() {
            _uiState.update {
                val learning = it.learningWords
                if (learning.isEmpty()) {
                    it
                } else {
                    it.copy(words = learning, index = 0, isFlipped = false, isFinished = false)
                }
            }
        }

        private suspend fun loadSavedWords() {
            val result = libraryRepository.getSetWords(setId)
            if (result is AppResult.Success) {
                _uiState.update { it.copy(savedWordIds = result.data.savedWordIds) }
            }
        }

        private fun load() {
            // Cards on screen stay there: this also runs by itself when the network is back.
            _uiState.update { it.copy(isLoading = it.words.isEmpty(), error = null) }
            // Reviews queued while offline go out as soon as there may be a connection again.
            viewModelScope.launch { markRepository.flushPending() }
            viewModelScope.launch {
                val marks = markRepository.getMarks(setId)
                repository.getSet(setId).collect { result ->
                    _uiState.update {
                        when (result) {
                            is AppResult.Success -> {
                                val set = result.data.data
                                val isNewRound = it.words.isEmpty()
                                val next = if (isNewRound) it.start(set, marks) else it.renew(set)
                                next.copy(
                                    isLoading = result.data.isRefreshing && set.words.isEmpty(),
                                    staleError = result.data.staleError,
                                )
                            }
                            is AppResult.Failure ->
                                it.copy(isLoading = false, error = result.error)
                        }
                    }
                }
            }
        }

        private fun FlashcardUiState.start(
            set: VocabularySetDetail,
            savedMarks: Map<String, FlashcardMark>,
        ) = copy(
            setTitle = set.title,
            allWords = set.words,
            words = set.words,
            index = startIndex.coerceIn(0, (set.words.size - 1).coerceAtLeast(0)),
            isFlipped = false,
            isFinished = false,
            marks = savedMarks,
        )

        /**
         * The server's answer arrived over the saved copy, maybe with the learner some cards in:
         * the round keeps its cards and place, only their text is renewed. Cards added to or taken
         * from the set count from the next round.
         */
        private fun FlashcardUiState.renew(set: VocabularySetDetail): FlashcardUiState {
            val newest = set.words.associateBy { it.id }
            return copy(
                setTitle = set.title,
                allWords = set.words,
                words = words.map { newest[it.id] ?: it },
            )
        }
    }
