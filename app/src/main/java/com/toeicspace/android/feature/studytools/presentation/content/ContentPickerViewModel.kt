package com.toeicspace.android.feature.studytools.presentation.content

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.studytools.domain.StudyCatalog
import com.toeicspace.android.feature.studytools.domain.StudyContent
import com.toeicspace.android.feature.studytools.domain.StudyCount
import com.toeicspace.android.feature.studytools.domain.StudyItem
import com.toeicspace.android.feature.studytools.domain.StudyKind
import com.toeicspace.android.feature.studytools.domain.StudyLessons
import com.toeicspace.android.feature.studytools.domain.StudyStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LessonFilter { ALL, NOT_DONE, DONE }

data class ContentPickerUiState(
    val counts: Map<StudyKind, StudyCount> = emptyMap(),
    /** Null while the learner still chooses a kind. */
    val kind: StudyKind? = null,
    val isLoading: Boolean = false,
    /** While another group loads, still the chips of the last one, without lessons. */
    val lessons: StudyLessons? = null,
    val error: AppError? = null,
    /** The group just tapped, before its lessons are there. */
    val group: String? = null,
    val filter: LessonFilter = LessonFilter.ALL,
    val selected: StudyContent? = null,
) {
    /** The app knows what the learner has done here, so there is something to filter by. */
    val canFilter: Boolean get() = lessons?.items.orEmpty().any { it.status != null }

    val visibleItems: List<StudyItem>
        get() {
            val items = lessons?.items.orEmpty()
            return when (filter) {
                LessonFilter.ALL -> items
                LessonFilter.NOT_DONE -> items.filter { it.status != StudyStatus.DONE }
                LessonFilter.DONE -> items.filter { it.status == StudyStatus.DONE }
            }
        }

    /** Chosen from the lessons on screen; a finished one is to be studied again. */
    val isStudyingAgain: Boolean
        get() =
            lessons?.items.orEmpty().any {
                it.content == selected && it.status == StudyStatus.DONE
            }
}

/** "Bạn muốn học gì?": a kind, then one of its lessons. */
@HiltViewModel
class ContentPickerViewModel
    @Inject
    constructor(
        private val catalog: StudyCatalog,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(ContentPickerUiState())
        val uiState: StateFlow<ContentPickerUiState> = _uiState.asStateFlow()

        private var countsJob: Job? = null
        private var lessonsJob: Job? = null

        /** Starts over; [opensKind] goes straight to the lessons beside [selected]. */
        fun open(
            selected: StudyContent?,
            opensKind: Boolean,
        ) {
            _uiState.update { ContentPickerUiState(counts = it.counts, selected = selected) }
            countsJob?.cancel()
            countsJob =
                viewModelScope.launch {
                    catalog.counts().collect { counts ->
                        _uiState.update { it.copy(counts = counts) }
                    }
                }
            if (opensKind) {
                val kind = selected?.kind ?: StudyKind.DICTATION
                load(kind, selected?.group?.takeIf { it.isNotEmpty() })
            }
        }

        fun onKindClick(kind: StudyKind) {
            _uiState.update { it.copy(selected = it.selected?.takeIf { s -> s.kind == kind }) }
            load(
                kind,
                _uiState.value.selected
                    ?.group
                    ?.takeIf { it.isNotEmpty() },
            )
        }

        fun onBackToKinds() {
            lessonsJob?.cancel()
            _uiState.update { ContentPickerUiState(counts = it.counts, selected = it.selected) }
        }

        fun onGroupClick(groupId: String) {
            val state = _uiState.value
            val kind = state.kind ?: return
            if (groupId == state.group) return
            // The next lesson of a part belongs to that part.
            val selected =
                state.selected?.let {
                    if (it.isNext && kind == StudyKind.PART) it.copy(group = groupId) else it
                }
            _uiState.update { it.copy(selected = selected) }
            load(kind, groupId)
        }

        fun onRetry() {
            val state = _uiState.value
            load(state.kind ?: return, state.group)
        }

        fun onFilterClick(filter: LessonFilter) = _uiState.update { it.copy(filter = filter) }

        fun onNextClick() =
            _uiState.update { state ->
                val kind = state.kind ?: return@update state
                val next = StudyContent.next(kind)
                state.copy(
                    selected =
                        if (kind ==
                            StudyKind.PART
                        ) {
                            next.copy(group = state.group.orEmpty())
                        } else {
                            next
                        },
                )
            }

        fun onItemClick(item: StudyItem) {
            if (item.status == StudyStatus.LOCKED) return
            _uiState.update { it.copy(selected = item.content) }
        }

        private fun load(
            kind: StudyKind,
            groupId: String?,
        ) {
            lessonsJob?.cancel()
            _uiState.update {
                it.copy(
                    kind = kind,
                    lessons =
                        it.lessons
                            ?.takeIf { _ ->
                                it.kind == kind
                            }?.copy(items = emptyList()),
                    group = groupId,
                    error = null,
                    isLoading = true,
                    filter = if (it.kind == kind) it.filter else LessonFilter.ALL,
                )
            }
            lessonsJob =
                viewModelScope.launch {
                    when (val result = catalog.lessons(kind, groupId)) {
                        is AppResult.Success ->
                            _uiState.update {
                                it.copy(
                                    lessons = result.data,
                                    group = result.data.selectedGroup,
                                    isLoading = false,
                                )
                            }
                        is AppResult.Failure ->
                            _uiState.update { it.copy(error = result.error, isLoading = false) }
                    }
                }
        }
    }
