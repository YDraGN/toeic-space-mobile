package com.toeicspace.android.feature.exam.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.exam.domain.AttemptSummary
import com.toeicspace.android.feature.exam.domain.ExamRepository
import com.toeicspace.android.feature.exam.domain.PracticeSet
import com.toeicspace.android.feature.exam.domain.PracticeStats
import com.toeicspace.android.feature.exam.domain.SetProgress
import com.toeicspace.android.feature.exam.domain.TestProgress
import com.toeicspace.android.feature.exam.domain.ToeicParts
import com.toeicspace.android.feature.exam.domain.ToeicTest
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

/** The four views of the practice home, like the web practice space. */
enum class ExamSegment { EXAM, LISTENING, READING, HISTORY }

/** A list that is loaded once and can fail. */
data class Loadable<T>(
    val isLoading: Boolean = true,
    val data: T? = null,
    val error: AppError? = null,
)

data class HistoryState(
    val isLoading: Boolean = false,
    val items: List<AttemptSummary> = emptyList(),
    val page: Int = 0,
    val hasNextPage: Boolean = true,
    val error: AppError? = null,
) {
    val isLoaded: Boolean get() = page > 0
}

data class ExamHomeUiState(
    val segment: ExamSegment = ExamSegment.EXAM,
    val isSignedIn: Boolean = false,
    val tests: Loadable<List<ToeicTest>> = Loadable(),
    val testProgress: Map<String, TestProgress> = emptyMap(),
    val stats: PracticeStats? = null,
    val listeningPart: Int = ToeicParts.LISTENING.first(),
    val readingPart: Int = ToeicParts.READING.first(),
    val sets: Map<Int, Loadable<List<PracticeSet>>> = emptyMap(),
    val setProgress: Map<String, SetProgress> = emptyMap(),
    val history: HistoryState = HistoryState(),
) {
    /** The part shown by the Listening or Reading view. */
    val selectedPart: Int
        get() = if (segment == ExamSegment.READING) readingPart else listeningPart

    val selectedSets: Loadable<List<PracticeSet>>?
        get() = sets[selectedPart]
}

@HiltViewModel
class ExamHomeViewModel
    @Inject
    constructor(
        private val repository: ExamRepository,
        sessionRepository: SessionRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(ExamHomeUiState())
        val uiState: StateFlow<ExamHomeUiState> = _uiState.asStateFlow()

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
                                testProgress = emptyMap(),
                                setProgress = emptyMap(),
                                stats = null,
                                history = HistoryState(),
                            )
                        }
                        if (signedIn) refreshProgress()
                    }
            }
            loadTests()
        }

        fun onSegmentSelect(segment: ExamSegment) {
            _uiState.update { it.copy(segment = segment) }
            when (segment) {
                ExamSegment.EXAM -> Unit
                ExamSegment.LISTENING, ExamSegment.READING ->
                    ensureSets(
                        _uiState.value.selectedPart,
                    )
                ExamSegment.HISTORY ->
                    if (!_uiState.value.history.isLoaded) {
                        loadHistory(
                            reset = true,
                        )
                    }
            }
        }

        fun onPartSelect(part: Int) {
            _uiState.update {
                if (ToeicParts.isListening(
                        part,
                    )
                ) {
                    it.copy(listeningPart = part)
                } else {
                    it.copy(readingPart = part)
                }
            }
            ensureSets(part)
        }

        fun onRetryTests() = loadTests()

        fun onRetrySets() = loadSets(_uiState.value.selectedPart)

        fun onLoadMoreHistory() {
            val history = _uiState.value.history
            if (history.isLoading || !history.hasNextPage) return
            loadHistory(reset = false)
        }

        fun onRetryHistory() = loadHistory(reset = !_uiState.value.history.isLoaded)

        /** Back on screen after an exam: progress, stats and history may have changed. */
        fun onResume() {
            if (!_uiState.value.isSignedIn) return
            refreshProgress()
            if (_uiState.value.history.isLoaded) loadHistory(reset = true)
        }

        private fun loadTests() {
            _uiState.update { it.copy(tests = it.tests.copy(isLoading = true, error = null)) }
            viewModelScope.launch {
                val result = repository.getTests()
                _uiState.update {
                    it.copy(
                        tests =
                            when (result) {
                                is AppResult.Success ->
                                    Loadable(
                                        isLoading = false,
                                        data = result.data,
                                    )
                                is AppResult.Failure ->
                                    it.tests.copy(
                                        isLoading = false,
                                        error = result.error,
                                    )
                            },
                    )
                }
            }
        }

        private fun ensureSets(part: Int) {
            val loaded = _uiState.value.sets[part]
            if (loaded == null || loaded.error != null) loadSets(part)
        }

        private fun loadSets(part: Int) {
            _uiState.update { it.copy(sets = it.sets + (part to Loadable())) }
            viewModelScope.launch {
                val result = repository.getPracticeSets(part)
                val loaded =
                    when (result) {
                        is AppResult.Success -> Loadable(isLoading = false, data = result.data)
                        is AppResult.Failure ->
                            Loadable<List<PracticeSet>>(
                                isLoading = false,
                                error = result.error,
                            )
                    }
                _uiState.update { it.copy(sets = it.sets + (part to loaded)) }
            }
        }

        /** Progress is optional decoration: a failure keeps the cards without it. */
        private fun refreshProgress() {
            viewModelScope.launch {
                (repository.getTestsProgress() as? AppResult.Success)?.let { result ->
                    _uiState.update { it.copy(testProgress = result.data) }
                }
            }
            viewModelScope.launch {
                (repository.getSetsProgress() as? AppResult.Success)?.let { result ->
                    _uiState.update { it.copy(setProgress = result.data) }
                }
            }
            viewModelScope.launch {
                (repository.getStats() as? AppResult.Success)?.let { result ->
                    _uiState.update { it.copy(stats = result.data) }
                }
            }
        }

        private fun loadHistory(reset: Boolean) {
            if (!_uiState.value.isSignedIn) return
            val nextPage = if (reset) 1 else _uiState.value.history.page + 1
            _uiState.update { it.copy(history = it.history.copy(isLoading = true, error = null)) }
            viewModelScope.launch {
                val result = repository.getHistory(nextPage)
                _uiState.update { state ->
                    val history = state.history
                    state.copy(
                        history =
                            when (result) {
                                is AppResult.Success ->
                                    HistoryState(
                                        isLoading = false,
                                        items =
                                            if (reset) {
                                                result.data.items
                                            } else {
                                                history.items +
                                                    result.data.items
                                            },
                                        page = nextPage,
                                        hasNextPage = result.data.hasNextPage,
                                    )
                                is AppResult.Failure ->
                                    history.copy(
                                        isLoading = false,
                                        error = result.error,
                                    )
                            },
                    )
                }
            }
        }
    }
