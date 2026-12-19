package com.toeicspace.android.feature.grammar.presentation.roadmap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.grammar.domain.CurriculumStage
import com.toeicspace.android.feature.grammar.domain.GrammarCurriculum
import com.toeicspace.android.feature.grammar.domain.GrammarProgress
import com.toeicspace.android.feature.grammar.domain.GrammarRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GrammarRoadmapUiState(
    val progress: GrammarProgress = GrammarProgress(),
    /** Stage shown in the topic path, "01". */
    val selectedStage: String = GrammarCurriculum.stages.first().number,
    /** Signed in, progress could not be loaded; the roadmap still shows from the curriculum. */
    val error: AppError? = null,
) {
    val isLoading: Boolean get() = !progress.isLoaded
    val isSignedIn: Boolean get() = progress.isSignedIn
    val stages: List<CurriculumStage> get() = GrammarCurriculum.stages
    val stage: CurriculumStage
        get() = GrammarCurriculum.stage(selectedStage) ?: GrammarCurriculum.stages.first()
}

private data class RoadmapLocalState(
    val selectedStage: String? = null,
    val error: AppError? = null,
)

/**
 * The roadmap is drawn from the curriculum, so it shows at once (offline too); progress comes in
 * from [GrammarRepository.progress] and is loaded again whenever the session changes.
 */
@HiltViewModel
class GrammarRoadmapViewModel
    @Inject
    constructor(
        private val repository: GrammarRepository,
        sessionRepository: SessionRepository,
    ) : ViewModel() {
        private val local = MutableStateFlow(RoadmapLocalState())
        private var signedIn = false

        val uiState: StateFlow<GrammarRoadmapUiState> =
            combine(repository.progress, local) { progress, local ->
                GrammarRoadmapUiState(
                    progress = progress,
                    selectedStage = local.selectedStage ?: defaultStage(progress),
                    error = local.error,
                )
            }.stateIn(viewModelScope, SharingStarted.Eagerly, GrammarRoadmapUiState())

        init {
            viewModelScope.launch {
                sessionRepository.session
                    .filterIsInstance<SessionState.Ready>()
                    .map { it.isSignedIn }
                    .distinctUntilChanged()
                    .collect { isSignedIn ->
                        signedIn = isSignedIn
                        load()
                    }
            }
        }

        fun onStageSelect(stage: String) {
            if (GrammarCurriculum.stage(stage) == null) return
            local.update { it.copy(selectedStage = stage) }
        }

        fun onRetry() {
            viewModelScope.launch { load() }
        }

        private suspend fun load() {
            val result = repository.refreshProgress(signedIn)
            local.update { it.copy(error = (result as? AppResult.Failure)?.error) }
        }

        /** The stage of the topic being studied, else the first stage not passed yet. */
        private fun defaultStage(progress: GrammarProgress): String {
            progress.current
                ?.topicNumber
                ?.let { GrammarCurriculum.stageOfTopic(it) }
                ?.let { return it.number }
            return GrammarCurriculum.stages
                .firstOrNull { stage ->
                    stage.topics.any {
                        progress.lesson(it.number)?.completed !=
                            true
                    }
                }?.number ?: GrammarCurriculum.stages.first().number
        }
    }
