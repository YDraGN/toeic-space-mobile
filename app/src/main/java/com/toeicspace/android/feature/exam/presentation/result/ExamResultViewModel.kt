package com.toeicspace.android.feature.exam.presentation.result

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.exam.domain.Attempt
import com.toeicspace.android.feature.exam.domain.AttemptMode
import com.toeicspace.android.feature.exam.domain.AttemptResult
import com.toeicspace.android.feature.exam.domain.AttemptSourceKind
import com.toeicspace.android.feature.exam.domain.ExamRepository
import com.toeicspace.android.feature.exam.domain.RetakeScope
import com.toeicspace.android.feature.exam.domain.counts
import com.toeicspace.android.feature.exam.navigation.ExamResultDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** What the "again" buttons of the result page do. */
enum class RetakeAction { WRONG, AGAIN }

data class ExamResultUiState(
    val isLoading: Boolean = true,
    val result: AttemptResult? = null,
    val error: AppError? = null,
    val pendingAction: RetakeAction? = null,
    val actionError: AppError? = null,
    /** One-shot: a new attempt to open in the player. */
    val openAttemptId: String? = null,
    /** Given by a class: the server only starts it again from the assignment. */
    val forAssignment: Boolean = false,
) {
    /** "Luyện lại câu sai" needs a wrong or skipped question. */
    val canRetakeWrong: Boolean
        get() =
            !forAssignment &&
                result?.score?.counts()?.let { it.wrong + it.skipped > 0 } == true
}

@HiltViewModel
class ExamResultViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val repository: ExamRepository,
    ) : ViewModel() {
        private val attemptId: String =
            checkNotNull(savedStateHandle[ExamResultDestination.ARG_ATTEMPT_ID])

        private val _uiState =
            MutableStateFlow(
                ExamResultUiState(
                    forAssignment =
                        savedStateHandle[ExamResultDestination.ARG_FOR_ASSIGNMENT] ?: false,
                ),
            )
        val uiState: StateFlow<ExamResultUiState> = _uiState.asStateFlow()

        init {
            load()
        }

        fun onRetry() = load()

        fun onRetakeWrong() =
            act(RetakeAction.WRONG) {
                repository.retakeAttempt(attemptId, RetakeScope.WRONG)
            }

        /** A mock test starts a fresh mock test; practice redoes every question of the attempt. */
        fun onAgain() {
            val result = _uiState.value.result ?: return
            act(RetakeAction.AGAIN) {
                if (result.mode == AttemptMode.FULL_TEST &&
                    result.source.kind == AttemptSourceKind.TEST
                ) {
                    repository.startTestAttempt(result.source.id, AttemptMode.FULL_TEST)
                } else {
                    repository.retakeAttempt(attemptId, RetakeScope.ALL)
                }
            }
        }

        fun onAttemptOpened() = _uiState.update { it.copy(openAttemptId = null) }

        fun onActionErrorShown() = _uiState.update { it.copy(actionError = null) }

        private fun act(
            action: RetakeAction,
            call: suspend () -> AppResult<Attempt>,
        ) {
            if (_uiState.value.pendingAction != null) return
            _uiState.update { it.copy(pendingAction = action, actionError = null) }
            viewModelScope.launch {
                val result = call()
                _uiState.update {
                    when (result) {
                        is AppResult.Success ->
                            it.copy(
                                pendingAction = null,
                                openAttemptId = result.data.id,
                            )
                        is AppResult.Failure ->
                            it.copy(
                                pendingAction = null,
                                actionError = result.error,
                            )
                    }
                }
            }
        }

        private fun load() {
            _uiState.update { it.copy(isLoading = true, error = null) }
            viewModelScope.launch {
                when (val result = repository.getResult(attemptId)) {
                    is AppResult.Success ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                result = result.data,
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
    }
