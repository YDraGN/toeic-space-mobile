package com.toeicspace.android.feature.grammar.presentation.mistakes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.grammar.domain.GrammarRepository
import com.toeicspace.android.feature.grammar.domain.MistakeGroup
import com.toeicspace.android.feature.grammar.domain.TrapStat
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

data class GrammarMistakesUiState(
    val isLoading: Boolean = true,
    val isSignedIn: Boolean = false,
    val error: AppError? = null,
    val groups: List<MistakeGroup> = emptyList(),
    val traps: List<TrapStat> = emptyList(),
) {
    val isEmpty: Boolean get() = !isLoading && error == null && isSignedIn && groups.isEmpty()
    val questionCount: Int get() = groups.sumOf { it.questions.size }
}

/** "Sổ lỗi": signed in only, like the web; loaded again each time the screen comes back. */
@HiltViewModel
class GrammarMistakesViewModel
    @Inject
    constructor(
        private val repository: GrammarRepository,
        sessionRepository: SessionRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(GrammarMistakesUiState())
        val uiState: StateFlow<GrammarMistakesUiState> = _uiState.asStateFlow()

        init {
            viewModelScope.launch {
                sessionRepository.session
                    .filterIsInstance<SessionState.Ready>()
                    .map { it.isSignedIn }
                    .distinctUntilChanged()
                    .collect { signedIn ->
                        _uiState.update { it.copy(isSignedIn = signedIn) }
                        if (signedIn) {
                            load()
                        } else {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    groups = emptyList(),
                                    traps = emptyList(),
                                )
                            }
                        }
                    }
            }
        }

        fun onRetry() = refresh()

        /** Called when the screen is shown again, after a round of mistakes. */
        fun refresh() {
            if (!_uiState.value.isSignedIn) return
            viewModelScope.launch { load() }
        }

        private suspend fun load() {
            _uiState.update { it.copy(isLoading = it.groups.isEmpty(), error = null) }
            val mistakes = repository.getMistakes()
            val traps = repository.getTraps()
            _uiState.update {
                when (mistakes) {
                    is AppResult.Failure -> it.copy(isLoading = false, error = mistakes.error)
                    is AppResult.Success ->
                        it.copy(
                            isLoading = false,
                            groups = mistakes.data.filter { group -> group.questions.isNotEmpty() },
                            traps = (traps as? AppResult.Success)?.data.orEmpty(),
                        )
                }
            }
        }
    }
