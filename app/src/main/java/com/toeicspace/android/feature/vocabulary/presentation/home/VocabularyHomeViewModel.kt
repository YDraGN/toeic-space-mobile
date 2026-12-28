package com.toeicspace.android.feature.vocabulary.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.Loaded
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.vocabulary.domain.FlashcardMarkRepository
import com.toeicspace.android.feature.vocabulary.domain.SetProgress
import com.toeicspace.android.feature.vocabulary.domain.StageProgress
import com.toeicspace.android.feature.vocabulary.domain.VocabularyRepository
import com.toeicspace.android.feature.vocabulary.domain.VocabularySet
import com.toeicspace.android.feature.vocabulary.domain.VocabularyStage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The sets of one stage, loaded the first time the stage is opened. */
data class StageSetsState(
    val isLoading: Boolean = true,
    val sets: List<VocabularySet> = emptyList(),
    val error: AppError? = null,
    /** The server could not answer: [sets] are the copy saved on this device. */
    val staleError: AppError? = null,
)

data class VocabularyHomeUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val stages: List<VocabularyStage> = emptyList(),
    val error: AppError? = null,
    /** The server could not answer: [stages] are the copy saved on this device. */
    val stagesStaleError: AppError? = null,
    val selectedStageId: String? = null,
    val stageSets: Map<String, StageSetsState> = emptyMap(),
    /** Signed-in learners only: progress per set id, for every stage opened so far. */
    val progress: Map<String, SetProgress> = emptyMap(),
    /** Signed-in learners only: progress per stage id, for the bar on each stage card. */
    val stageProgress: Map<String, StageProgress> = emptyMap(),
    val isSignedIn: Boolean = false,
) {
    val selectedStage: VocabularyStage? get() = stages.firstOrNull { it.id == selectedStageId }

    val selectedSets: StageSetsState? get() = selectedStageId?.let(stageSets::get)

    /** Something on screen is the saved copy, so the page says it may be out of date. */
    val staleError: AppError? get() = stagesStaleError ?: selectedSets?.staleError
}

@HiltViewModel
class VocabularyHomeViewModel
    @Inject
    constructor(
        private val repository: VocabularyRepository,
        private val markRepository: FlashcardMarkRepository,
        sessionRepository: SessionRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(VocabularyHomeUiState())
        val uiState: StateFlow<VocabularyHomeUiState> = _uiState.asStateFlow()

        private var stagesJob: Job? = null
        private var setsJob: Job? = null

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
                                progress = emptyMap(),
                                stageProgress = emptyMap(),
                            )
                        }
                        if (signedIn) {
                            _uiState.value.selectedStageId?.let(::loadProgress)
                            loadStagesProgress()
                        }
                    }
            }
            loadStages(refreshing = false)
        }

        fun onRetry() {
            if (_uiState.value.isLoading) return
            loadStages(refreshing = false)
        }

        /** Back from flashcards or a review: the words learned in the sets have moved on. */
        fun onResume() {
            val state = _uiState.value
            val stageId = state.selectedStageId ?: return
            if (!state.isSignedIn) return
            viewModelScope.launch {
                // The last cards may still be on their way; their answers count as well.
                markRepository.flushPending()
                loadProgress(stageId)
                loadStagesProgress()
            }
        }

        fun onRefresh() {
            if (_uiState.value.isLoading || _uiState.value.isRefreshing) return
            loadStages(refreshing = true)
        }

        fun onStageSelect(stageId: String) {
            if (stageId == _uiState.value.selectedStageId) return
            _uiState.update { it.copy(selectedStageId = stageId) }
            val loaded = _uiState.value.stageSets[stageId]
            // Also when an earlier load was cut short by choosing another stage, or found no network.
            val isUpToDate =
                loaded != null &&
                    !loaded.isLoading &&
                    loaded.error == null &&
                    loaded.staleError == null
            if (!isUpToDate) loadSets(stageId)
            if (_uiState.value.isSignedIn) loadProgress(stageId)
        }

        fun onRetrySets() {
            _uiState.value.selectedStageId?.let(::loadSets)
        }

        private fun loadStages(refreshing: Boolean) {
            stagesJob?.cancel()
            _uiState.update {
                it.copy(isLoading = !refreshing, isRefreshing = refreshing, error = null)
            }
            stagesJob =
                viewModelScope.launch {
                    var setsAskedFor: String? = null
                    repository.getStages().collect { result ->
                        when (result) {
                            is AppResult.Success -> {
                                showStages(result.data, refreshing)
                                // The saved stages and the server's both land here; ask for the
                                // sets once, unless the chosen stage changed in between.
                                val stageId = _uiState.value.selectedStageId
                                if (stageId != null && stageId != setsAskedFor) {
                                    setsAskedFor = stageId
                                    loadSets(stageId)
                                    if (_uiState.value.isSignedIn) loadProgress(stageId)
                                }
                            }
                            is AppResult.Failure -> onStagesFailed(result.error, refreshing)
                        }
                    }
                    if (refreshing && _uiState.value.isSignedIn) loadStagesProgress()
                }
        }

        private fun showStages(
            loaded: Loaded<List<VocabularyStage>>,
            refreshing: Boolean,
        ) = _uiState.update { state ->
            val stages = loaded.data
            val selectedId =
                state.selectedStageId?.takeIf { id -> stages.any { it.id == id } }
                    ?: stages.firstOrNull()?.id
            state.copy(
                isLoading = loaded.isRefreshing && !refreshing,
                isRefreshing = loaded.isRefreshing && refreshing,
                stages = stages,
                stagesStaleError = loaded.staleError,
                selectedStageId = selectedId,
                // A refresh reloads the other stages' sets too, when they are opened again.
                stageSets =
                    if (refreshing) {
                        state.stageSets.filterKeys { it == selectedId }
                    } else {
                        state.stageSets
                    },
            )
        }

        private fun onStagesFailed(
            error: AppError,
            refreshing: Boolean,
        ) = _uiState.update {
            // A failed refresh keeps what is already on screen.
            if (refreshing && it.stages.isNotEmpty()) {
                it.copy(isRefreshing = false)
            } else {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    stages = emptyList(),
                    error = error,
                )
            }
        }

        private fun loadSets(stageId: String) {
            setsJob?.cancel()
            updateSets(stageId) { it.copy(isLoading = true, error = null) }
            setsJob =
                viewModelScope.launch {
                    repository.getStageSets(stageId).collect { result ->
                        updateSets(stageId) {
                            when (result) {
                                is AppResult.Success ->
                                    StageSetsState(
                                        isLoading = result.data.isRefreshing,
                                        sets = result.data.data,
                                        staleError = result.data.staleError,
                                    )
                                is AppResult.Failure ->
                                    StageSetsState(isLoading = false, error = result.error)
                            }
                        }
                    }
                }
        }

        private fun updateSets(
            stageId: String,
            change: (StageSetsState) -> StageSetsState,
        ) = _uiState.update { state ->
            val sets = change(state.stageSets[stageId] ?: StageSetsState())
            state.copy(stageSets = state.stageSets + (stageId to sets))
        }

        /** Like set progress, extra: when it fails the stage cards simply show no bar. */
        private fun loadStagesProgress() {
            viewModelScope.launch {
                val result = repository.getStagesProgress()
                if (result is AppResult.Success && _uiState.value.isSignedIn) {
                    _uiState.update { it.copy(stageProgress = result.data) }
                }
            }
        }

        /** Progress is extra: when it fails the sets simply show no progress. */
        private fun loadProgress(stageId: String) {
            viewModelScope.launch {
                val result = repository.getStageProgress(stageId)
                if (result is AppResult.Success && _uiState.value.isSignedIn) {
                    _uiState.update { it.copy(progress = it.progress + result.data) }
                }
            }
        }
    }
