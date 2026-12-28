package com.toeicspace.android.feature.classes.presentation.result

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.classes.domain.ClassResults
import com.toeicspace.android.feature.classes.domain.ClassResultsRepository
import com.toeicspace.android.feature.classes.navigation.ClassResultsDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ClassResultsUiState(
    val results: ClassResults? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    /** The history starts folded to its latest attempts. */
    val showAllHistory: Boolean = false,
)

@HiltViewModel
class ClassResultsViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val repository: ClassResultsRepository,
    ) : ViewModel() {
        private val classId: String =
            checkNotNull(savedStateHandle[ClassResultsDestination.ARG_CLASS_ID])

        private val _uiState = MutableStateFlow(ClassResultsUiState())
        val uiState: StateFlow<ClassResultsUiState> = _uiState.asStateFlow()

        private var loadJob: Job? = null

        init {
            load()
        }

        fun onRefresh() {
            _uiState.update { it.copy(isRefreshing = true) }
            load()
        }

        fun onRetry() {
            _uiState.update { it.copy(isLoading = it.results == null, error = null) }
            load()
        }

        fun onToggleHistory() = _uiState.update { it.copy(showAllHistory = !it.showAllHistory) }

        private fun load() {
            loadJob?.cancel()
            loadJob =
                viewModelScope.launch {
                    val result = repository.getResults(classId)
                    _uiState.update {
                        val loaded = it.copy(isLoading = false, isRefreshing = false)
                        when (result) {
                            is AppResult.Success ->
                                loaded.copy(results = result.data, error = null)
                            is AppResult.Failure -> loaded.copy(error = result.error)
                        }
                    }
                }
        }
    }
