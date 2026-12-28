package com.toeicspace.android.feature.dictation.presentation.roadmap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.dictation.domain.DictationLevel
import com.toeicspace.android.feature.dictation.domain.DictationRepository
import com.toeicspace.android.feature.dictation.domain.DictationRoadmap
import com.toeicspace.android.feature.dictation.domain.DictationStage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DictationRoadmapUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val roadmap: DictationRoadmap? = null,
    /** 1–5; follows the learner's current stage on the first load. */
    val selectedLevel: Int = 1,
    /** The stage whose sheet is open (stats and the two modes). */
    val pickedStage: DictationStage? = null,
) {
    val level: DictationLevel?
        get() = roadmap?.levels?.firstOrNull { it.level == selectedLevel }

    val isGuest: Boolean get() = roadmap?.authenticated == false
}

/** The TOEIC roadmap: 5 levels, one stage per course, with the learner's progress when signed in. */
@HiltViewModel
class DictationRoadmapViewModel
    @Inject
    constructor(
        private val repository: DictationRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(DictationRoadmapUiState())
        val uiState: StateFlow<DictationRoadmapUiState> = _uiState.asStateFlow()

        private var loadJob: Job? = null
        private var levelChosen = false

        init {
            load()
            viewModelScope.launch {
                repository.learnerStateSaved.collect { onResume() }
            }
        }

        /** Back from a stage: progress and stars may have changed. */
        fun onResume() {
            if (_uiState.value.roadmap != null) load()
        }

        fun onRetry() = load()

        fun onLevelSelect(level: Int) {
            levelChosen = true
            _uiState.update { it.copy(selectedLevel = level, pickedStage = null) }
        }

        fun onStageClick(stage: DictationStage) {
            _uiState.update { it.copy(pickedStage = stage) }
        }

        fun onDismissStage() {
            _uiState.update { it.copy(pickedStage = null) }
        }

        private fun load() {
            loadJob?.cancel()
            _uiState.update { it.copy(isLoading = true, error = null) }
            loadJob =
                viewModelScope.launch {
                    when (val result = repository.getRoadmap()) {
                        is AppResult.Success -> {
                            val roadmap = result.data
                            _uiState.update { state ->
                                val level =
                                    if (levelChosen) {
                                        state.selectedLevel
                                    } else {
                                        roadmap.continueStage?.first?.level
                                            ?: roadmap.levels.firstOrNull()?.level
                                            ?: 1
                                    }
                                state.copy(
                                    isLoading = false,
                                    roadmap = roadmap,
                                    selectedLevel = level,
                                )
                            }
                        }
                        // A refresh that fails keeps the map that is already on screen.
                        is AppResult.Failure ->
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    error = if (it.roadmap == null) result.error else null,
                                )
                            }
                    }
                }
        }
    }
