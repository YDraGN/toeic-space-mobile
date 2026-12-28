package com.toeicspace.android.feature.grammar.presentation.topic

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.grammar.domain.GrammarCurriculum
import com.toeicspace.android.feature.grammar.domain.GrammarRepository
import com.toeicspace.android.feature.grammar.domain.GrammarTopicContent
import com.toeicspace.android.feature.grammar.domain.LessonPart
import com.toeicspace.android.feature.grammar.domain.LessonProgress
import com.toeicspace.android.feature.grammar.navigation.GrammarTopicDestination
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

data class GrammarTopicUiState(
    val topic: Int = 1,
    /** From the curriculum, so the bar has a title before the content arrives. */
    val title: String = "",
    val stage: String = "",
    val part: LessonPart = LessonPart.THEORY,
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val content: GrammarTopicContent? = null,
    /** The content is the copy saved on the device: the device is offline. */
    val fromCache: Boolean = false,
    val lesson: LessonProgress = LessonProgress(),
    val isSignedIn: Boolean = false,
    /** Signed in: words of the topic marked as known. */
    val knownWords: Set<String> = emptySet(),
    /** The part being confirmed ("Tôi đã hiểu bài"). */
    val confirming: LessonPart? = null,
    @StringRes val messageRes: Int? = null,
)

private data class TopicLocalState(
    val part: LessonPart,
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val content: GrammarTopicContent? = null,
    val fromCache: Boolean = false,
    val knownWords: Set<String> = emptySet(),
    val confirming: LessonPart? = null,
    @StringRes val messageRes: Int? = null,
)

/**
 * One topic: theory, words and its exercise blocks. The progress shown (parts done, best scores)
 * is the shared roadmap progress, so a quiz finished on top of this screen shows here at once.
 */
@HiltViewModel
class GrammarTopicViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val repository: GrammarRepository,
        sessionRepository: SessionRepository,
    ) : ViewModel() {
        private val topic: Int = savedStateHandle[GrammarTopicDestination.ARG_TOPIC] ?: 1
        private val local =
            MutableStateFlow(
                TopicLocalState(
                    part = LessonPart.fromApi(savedStateHandle[GrammarTopicDestination.ARG_PART]),
                ),
            )

        val uiState: StateFlow<GrammarTopicUiState> =
            combine(repository.progress, local) { progress, local ->
                GrammarTopicUiState(
                    topic = topic,
                    title = local.content?.title ?: GrammarCurriculum.topic(topic)?.title.orEmpty(),
                    stage = GrammarCurriculum.stageOfTopic(topic)?.number.orEmpty(),
                    part = local.part,
                    isLoading = local.isLoading,
                    error = local.error,
                    content = local.content,
                    fromCache = local.fromCache,
                    lesson = progress.lesson(topic) ?: LessonProgress(),
                    isSignedIn = progress.isSignedIn,
                    knownWords = local.knownWords,
                    confirming = local.confirming,
                    messageRes = local.messageRes,
                )
            }.stateIn(viewModelScope, SharingStarted.Eagerly, GrammarTopicUiState(topic = topic))

        init {
            viewModelScope.launch {
                sessionRepository.session
                    .filterIsInstance<SessionState.Ready>()
                    .map { it.isSignedIn }
                    .distinctUntilChanged()
                    .collect { signedIn ->
                        val progress = repository.progress.value
                        if (!progress.isLoaded || progress.isSignedIn != signedIn) {
                            repository.refreshProgress(signedIn)
                        }
                        repository.rememberPosition(topic, local.value.part)
                        if (signedIn) loadKnownWords()
                    }
            }
            load()
        }

        fun onPartSelect(part: LessonPart) {
            if (part == local.value.part) return
            local.update { it.copy(part = part) }
            viewModelScope.launch { repository.rememberPosition(topic, part) }
        }

        fun onConfirm(part: LessonPart) {
            if (local.value.confirming != null) return
            local.update { it.copy(confirming = part) }
            viewModelScope.launch {
                val failed = repository.confirmPart(topic, part) is AppResult.Failure
                local.update {
                    it.copy(
                        confirming = null,
                        messageRes = if (failed) R.string.grammar_msg_confirm_failed else null,
                    )
                }
            }
        }

        /** Signed in only: marks a word known or not, undone if the server refuses. */
        fun onToggleKnown(word: String) {
            if (!uiState.value.isSignedIn) return
            val known = word !in local.value.knownWords
            local.update {
                it.copy(
                    knownWords =
                        if (known) {
                            it.knownWords + word
                        } else {
                            it.knownWords -
                                word
                        },
                )
            }
            viewModelScope.launch {
                if (repository.setKnownWord(topic, word, known) is AppResult.Failure) {
                    local.update {
                        it.copy(
                            knownWords = if (known) it.knownWords - word else it.knownWords + word,
                            messageRes = R.string.grammar_msg_confirm_failed,
                        )
                    }
                }
            }
        }

        fun onMessageShown() {
            local.update { it.copy(messageRes = null) }
        }

        fun onRetry() {
            if (local.value.isLoading) return
            load()
        }

        private fun load() {
            local.update { it.copy(isLoading = true, error = null) }
            viewModelScope.launch {
                when (val result = repository.getTopic(topic)) {
                    is AppResult.Success ->
                        local.update {
                            it.copy(
                                isLoading = false,
                                content = result.data.data,
                                fromCache = result.data.fromCache,
                            )
                        }
                    is AppResult.Failure ->
                        local.update {
                            it.copy(
                                isLoading = false,
                                error = result.error,
                            )
                        }
                }
            }
        }

        private suspend fun loadKnownWords() {
            val result = repository.getKnownWords(topic)
            if (result is AppResult.Success) local.update { it.copy(knownWords = result.data) }
        }
    }
