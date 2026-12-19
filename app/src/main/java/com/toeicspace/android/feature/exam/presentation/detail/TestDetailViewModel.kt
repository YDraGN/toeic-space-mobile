package com.toeicspace.android.feature.exam.presentation.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.exam.domain.ActiveTestAttempt
import com.toeicspace.android.feature.exam.domain.AttemptMode
import com.toeicspace.android.feature.exam.domain.ExamRepository
import com.toeicspace.android.feature.exam.domain.ToeicParts
import com.toeicspace.android.feature.exam.domain.ToeicTestDetail
import com.toeicspace.android.feature.exam.navigation.ExamTestDestination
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

data class TestDetailUiState(
    val isLoading: Boolean = true,
    val detail: ToeicTestDetail? = null,
    val error: AppError? = null,
    val isSignedIn: Boolean = false,
    /** In-progress attempt of this test, mock or part practice. */
    val active: ActiveTestAttempt? = null,
    /** Parts picked for "Luyện theo part". */
    val selectedParts: Set<Int> = emptySet(),
    val startingMode: AttemptMode? = null,
    val startError: AppError? = null,
    /** One-shot: the attempt to open in the exam player. */
    val openAttemptId: String? = null,
) {
    val hasActive: Boolean get() = active?.attemptId != null
}

@HiltViewModel
class TestDetailViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val repository: ExamRepository,
        sessionRepository: SessionRepository,
    ) : ViewModel() {
        private val testId: String = checkNotNull(savedStateHandle[ExamTestDestination.ARG_TEST_ID])

        private val _uiState = MutableStateFlow(TestDetailUiState())
        val uiState: StateFlow<TestDetailUiState> = _uiState.asStateFlow()

        init {
            viewModelScope.launch {
                sessionRepository.session
                    .filterIsInstance<SessionState.Ready>()
                    .map { it.isSignedIn }
                    .distinctUntilChanged()
                    .collect { signedIn ->
                        _uiState.update { it.copy(isSignedIn = signedIn, active = null) }
                        if (signedIn) loadActive()
                    }
            }
            load()
        }

        fun onRetry() = load()

        fun onResume() {
            if (_uiState.value.isSignedIn) loadActive()
        }

        fun onPartToggle(part: Int) {
            _uiState.update {
                val parts =
                    if (part in
                        it.selectedParts
                    ) {
                        it.selectedParts - part
                    } else {
                        it.selectedParts + part
                    }
                it.copy(selectedParts = parts)
            }
        }

        /** Selects a whole section, or clears it when every part of it is already selected. */
        fun onSectionToggle(listening: Boolean) {
            val section = if (listening) ToeicParts.LISTENING else ToeicParts.READING
            _uiState.update {
                val all = it.selectedParts.containsAll(section)
                it.copy(
                    selectedParts =
                        if (all) {
                            it.selectedParts - section.toSet()
                        } else {
                            it.selectedParts +
                                section
                        },
                )
            }
        }

        /** Opens the in-progress attempt as it is. */
        fun onContinue() {
            _uiState.value.active?.attemptId?.let { id ->
                _uiState.update { it.copy(openAttemptId = id) }
            }
        }

        fun onStartMock() = start(AttemptMode.FULL_TEST, parts = null)

        fun onStartPractice() {
            val parts = _uiState.value.selectedParts
            if (parts.isNotEmpty()) start(AttemptMode.PRACTICE, parts.sorted())
        }

        fun onAttemptOpened() = _uiState.update { it.copy(openAttemptId = null) }

        fun onStartErrorShown() = _uiState.update { it.copy(startError = null) }

        private fun start(
            mode: AttemptMode,
            parts: List<Int>?,
        ) {
            val state = _uiState.value
            if (!state.isSignedIn || state.startingMode != null) return
            _uiState.update { it.copy(startingMode = mode, startError = null) }
            viewModelScope.launch {
                // A new start replaces the in-progress attempt; "Làm tiếp" is the way to keep it.
                val result =
                    repository.startTestAttempt(
                        testId,
                        mode,
                        parts,
                        restart = state.hasActive,
                    )
                _uiState.update {
                    when (result) {
                        is AppResult.Success ->
                            it.copy(
                                startingMode = null,
                                openAttemptId = result.data.id,
                            )
                        is AppResult.Failure ->
                            it.copy(
                                startingMode = null,
                                startError = result.error,
                            )
                    }
                }
            }
        }

        private fun load() {
            _uiState.update { it.copy(isLoading = true, error = null) }
            viewModelScope.launch {
                when (val result = repository.getTest(testId)) {
                    is AppResult.Success ->
                        _uiState.update { it.copy(isLoading = false, detail = result.data) }
                    is AppResult.Failure ->
                        _uiState.update { it.copy(isLoading = false, error = result.error) }
                }
            }
        }

        private fun loadActive() {
            viewModelScope.launch {
                (repository.getActiveTestAttempt(testId) as? AppResult.Success)?.let { result ->
                    _uiState.update {
                        it.copy(
                            active =
                                result.data.takeIf { a ->
                                    a.attemptId != null
                                },
                        )
                    }
                }
            }
        }
    }
