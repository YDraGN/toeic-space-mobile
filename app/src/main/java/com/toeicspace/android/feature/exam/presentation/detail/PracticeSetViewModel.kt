package com.toeicspace.android.feature.exam.presentation.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.exam.domain.Attempt
import com.toeicspace.android.feature.exam.domain.ExamRepository
import com.toeicspace.android.feature.exam.domain.PracticeSelection
import com.toeicspace.android.feature.exam.domain.PracticeSet
import com.toeicspace.android.feature.exam.domain.SetProgress
import com.toeicspace.android.feature.exam.navigation.ExamSetDestination
import com.toeicspace.android.feature.exam.presentation.isServerCode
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

/** Session sizes offered for "Học tiếp" and "Ngẫu nhiên"; null = the whole set. */
val PracticeCounts: List<Int?> = listOf(10, 20, null)

data class ActiveSetProgress(
    val answered: Int,
    val total: Int,
    /** 1-based number of the first question without an answer. */
    val nextQuestion: Int,
)

data class PracticeSetUiState(
    val isLoading: Boolean = true,
    val set: PracticeSet? = null,
    val error: AppError? = null,
    val isSignedIn: Boolean = false,
    val progress: SetProgress? = null,
    val activeAttemptId: String? = null,
    /** How far the attempt in progress is; null until it is read. */
    val activeProgress: ActiveSetProgress? = null,
    val generation: Long = 0,
    val selection: PracticeSelection = PracticeSelection.CONTINUE,
    val count: Int? = 20,
    val isStarting: Boolean = false,
    val startError: AppError? = null,
    val openAttemptId: String? = null,
) {
    /** "Ôn câu sai" needs at least one wrong answer. */
    val canPracticeMistakes: Boolean get() = (progress?.wrongQuestions ?: 0) > 0

    /** Questions of the set never answered; null before the progress arrives. */
    val unansweredCount: Int?
        get() = progress?.let { (it.totalQuestions - it.answeredQuestions).coerceAtLeast(0) }

    /** Count only applies to the selections that pick a subset. */
    val usesCount: Boolean
        get() = selection == PracticeSelection.CONTINUE || selection == PracticeSelection.RANDOM
}

@HiltViewModel
class PracticeSetViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val repository: ExamRepository,
        sessionRepository: SessionRepository,
    ) : ViewModel() {
        private val setId: String = checkNotNull(savedStateHandle[ExamSetDestination.ARG_SET_ID])

        private val _uiState = MutableStateFlow(PracticeSetUiState())
        val uiState: StateFlow<PracticeSetUiState> = _uiState.asStateFlow()

        init {
            viewModelScope.launch {
                sessionRepository.session
                    .filterIsInstance<SessionState.Ready>()
                    .map { it.isSignedIn }
                    .distinctUntilChanged()
                    .collect { signedIn ->
                        _uiState.update {
                            it.copy(
                                isSignedIn = signedIn,
                                progress = null,
                                activeAttemptId = null,
                                activeProgress = null,
                            )
                        }
                        if (signedIn) loadLearnerState()
                    }
            }
            load()
        }

        fun onRetry() = load()

        fun onResume() {
            if (_uiState.value.isSignedIn) loadLearnerState()
        }

        fun onSelectionChange(selection: PracticeSelection) =
            _uiState.update {
                it.copy(selection = selection)
            }

        fun onCountChange(count: Int?) = _uiState.update { it.copy(count = count) }

        fun onContinue() {
            _uiState.value.activeAttemptId?.let { id ->
                _uiState.update { it.copy(openAttemptId = id) }
            }
        }

        fun onStart() {
            val state = _uiState.value
            if (!state.isSignedIn || state.isStarting) return
            _uiState.update { it.copy(isStarting = true, startError = null) }
            viewModelScope.launch {
                var result = startOnce()
                // Someone (another device) abandoned or finished an attempt meanwhile: read the
                // fence again and try once more.
                if (result is AppResult.Failure && result.error.isServerCode(STALE_GENERATION)) {
                    refreshActive()
                    result = startOnce()
                }
                _uiState.update {
                    when (result) {
                        is AppResult.Success ->
                            it.copy(
                                isStarting = false,
                                openAttemptId = result.data.id,
                            )
                        is AppResult.Failure ->
                            it.copy(
                                isStarting = false,
                                startError = result.error,
                            )
                    }
                }
            }
        }

        fun onAttemptOpened() = _uiState.update { it.copy(openAttemptId = null) }

        fun onStartErrorShown() = _uiState.update { it.copy(startError = null) }

        private suspend fun startOnce(): AppResult<Attempt> {
            val state = _uiState.value
            return repository.startSetAttempt(
                setId = setId,
                expectedGeneration = state.generation,
                selection = state.selection,
                count = if (state.usesCount) state.count else null,
                // A new start replaces the in-progress attempt; "Làm tiếp" is the way to keep it.
                restart = state.activeAttemptId != null,
            )
        }

        private fun load() {
            _uiState.update { it.copy(isLoading = true, error = null) }
            viewModelScope.launch {
                when (val result = repository.getPracticeSet(setId)) {
                    is AppResult.Success ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                set = result.data,
                            )
                        }
                    is AppResult.Failure ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = result.error,
                            )
                        }
                }
            }
        }

        private fun loadLearnerState() {
            viewModelScope.launch { refreshActive() }
            viewModelScope.launch {
                (repository.getSetsProgress() as? AppResult.Success)?.let { result ->
                    _uiState.update { it.copy(progress = result.data[setId]) }
                }
            }
        }

        private suspend fun refreshActive() {
            (repository.getActiveSetAttempt(setId) as? AppResult.Success)?.let { result ->
                _uiState.update {
                    it.copy(
                        generation = result.data.generation,
                        activeAttemptId = result.data.attemptId,
                        activeProgress =
                            it.activeProgress?.takeIf { _ ->
                                it.activeAttemptId == result.data.attemptId
                            },
                    )
                }
                result.data.attemptId?.let { id ->
                    viewModelScope.launch { loadActiveProgress(id) }
                }
            }
        }

        /** Only for the words of the resume sheet, so a failure is silent. */
        private suspend fun loadActiveProgress(attemptId: String) {
            val attempt = (repository.getAttempt(attemptId) as? AppResult.Success)?.data ?: return
            val questions = attempt.questions
            if (questions.isEmpty()) return
            val next = questions.indexOfFirst { it.userAnswer == null }
            _uiState.update {
                if (it.activeAttemptId != attemptId) return@update it
                it.copy(
                    activeProgress =
                        ActiveSetProgress(
                            answered = questions.count { q -> q.userAnswer != null },
                            total = questions.size,
                            nextQuestion = if (next >= 0) next + 1 else questions.size,
                        ),
                )
            }
        }

        private companion object {
            const val STALE_GENERATION = "STALE_START_GENERATION"
        }
    }
