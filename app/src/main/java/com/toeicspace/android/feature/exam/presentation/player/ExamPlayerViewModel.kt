package com.toeicspace.android.feature.exam.presentation.player

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.exam.data.repository.ExamClock
import com.toeicspace.android.feature.exam.domain.AnswerOption
import com.toeicspace.android.feature.exam.domain.Attempt
import com.toeicspace.android.feature.exam.domain.AttemptMode
import com.toeicspace.android.feature.exam.domain.AttemptStatus
import com.toeicspace.android.feature.exam.domain.ExamRepository
import com.toeicspace.android.feature.exam.domain.QuestionGroup
import com.toeicspace.android.feature.exam.domain.buildAttemptGroups
import com.toeicspace.android.feature.exam.domain.remainingSeconds
import com.toeicspace.android.feature.exam.navigation.ExamPlayerDestination
import com.toeicspace.android.feature.exam.presentation.isServerCode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
import javax.inject.Inject

enum class SaveStatus { IDLE, SAVING, SAVED, FAILED }

data class ExamPlayerUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val isReview: Boolean = false,
    val title: String = "",
    val mode: AttemptMode = AttemptMode.PRACTICE,
    val groups: List<QuestionGroup> = emptyList(),
    val currentIndex: Int = 0,
    /** Mock tests only. */
    val remainingSeconds: Long? = null,
    val saveStatus: SaveStatus = SaveStatus.IDLE,
    val isChecking: Boolean = false,
    val isSubmitting: Boolean = false,
    val showSubmitDialog: Boolean = false,
    /** Transient error for the snackbar. */
    val message: AppError? = null,
    /** One-shot: the attempt was submitted (or was already), open its result. */
    val finishedAttemptId: String? = null,
) {
    val currentGroup: QuestionGroup? get() = groups.getOrNull(currentIndex)
    val isMock: Boolean get() = mode == AttemptMode.FULL_TEST
    val canAnswer: Boolean get() = !isReview && !isSubmitting && finishedAttemptId == null

    /** Practice attempts may reveal a group before submitting; a checked group is locked. */
    val canCheckCurrent: Boolean
        get() =
            !isReview &&
                mode == AttemptMode.PRACTICE &&
                currentGroup?.questions?.any { it.reveal == null } == true

    /** Mock tests warn in the last five minutes. */
    val isTimeLow: Boolean get() = (remainingSeconds ?: Long.MAX_VALUE) <= LOW_TIME_SECONDS
}

private const val LOW_TIME_SECONDS = 5 * 60L

/**
 * The exam paper of one attempt: answers saved as you go (revision fence + idempotent mutation
 * ids), flags, the mock-test timer with auto-submit, per-group check in practice, and the read-only
 * review of a completed attempt.
 */
@HiltViewModel
class ExamPlayerViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val repository: ExamRepository,
        private val clock: ExamClock,
        val audio: ExamAudio,
    ) : ViewModel() {
        private val attemptId: String =
            checkNotNull(savedStateHandle[ExamPlayerDestination.ARG_ATTEMPT_ID])
        private val isReview: Boolean = savedStateHandle[ExamPlayerDestination.ARG_REVIEW] ?: false

        private val _uiState = MutableStateFlow(ExamPlayerUiState(isReview = isReview))
        val uiState: StateFlow<ExamPlayerUiState> = _uiState.asStateFlow()

        private var attempt: Attempt? = null

        /** Latest unsent choice per question; the saver drains it one request at a time. */
        private val pendingAnswers = linkedMapOf<String, AnswerOption>()
        private val saveMutex = Mutex()
        private var saverJob: Job? = null
        private var timerJob: Job? = null
        private var lastSaveError: AppError? = null

        /** When the learner last answered or arrived on the current group, for `timeSpentSeconds`. */
        private var activeSinceMillis: Long = clock.nowMillis()

        /** False in the background, where no track may start. */
        private var isVisible = true

        init {
            load()
        }

        fun onRetry() = load()

        fun onScreenResumed() {
            isVisible = true
        }

        /** The mock timer runs on; the track waits where it was for the learner to press play. */
        fun onScreenPaused() {
            isVisible = false
            audio.pause()
        }

        fun onGroupSelect(index: Int) {
            val groups = _uiState.value.groups
            if (index !in groups.indices || index == _uiState.value.currentIndex) return
            _uiState.update { it.copy(currentIndex = index) }
            activeSinceMillis = clock.nowMillis()
            loadAudio()
        }

        fun onNext() = onGroupSelect(_uiState.value.currentIndex + 1)

        fun onPrevious() = onGroupSelect(_uiState.value.currentIndex - 1)

        fun onQuestionSelect(questionId: String) {
            val index =
                _uiState.value.groups.indexOfFirst { g ->
                    g.questions.any {
                        it.id ==
                            questionId
                    }
                }
            if (index >= 0) onGroupSelect(index)
        }

        fun onAnswerSelect(
            questionId: String,
            option: AnswerOption,
        ) {
            val current = attempt ?: return
            if (!_uiState.value.canAnswer || current.status != AttemptStatus.IN_PROGRESS) return
            val question = current.questions.firstOrNull { it.id == questionId } ?: return
            if (question.checked || question.userAnswer == option) return
            updateAttempt { a ->
                a.copy(
                    questions =
                        a.questions.map {
                            if (it.id ==
                                questionId
                            ) {
                                it.copy(userAnswer = option)
                            } else {
                                it
                            }
                        },
                )
            }
            pendingAnswers[questionId] = option
            drainSaves()
        }

        fun onFlagToggle(questionId: String) {
            val current = attempt ?: return
            if (isReview || current.status != AttemptStatus.IN_PROGRESS) return
            val flagged =
                !(
                    current.questions
                        .firstOrNull {
                            it.id == questionId
                        }?.flagged ?: return
                )
            setFlagLocally(questionId, flagged)
            viewModelScope.launch {
                val result = repository.setFlag(attemptId, questionId, flagged)
                if (result is AppResult.Failure) {
                    setFlagLocally(questionId, !flagged)
                    _uiState.update { it.copy(message = result.error) }
                }
            }
        }

        /** Practice: grades the current group (its answers lock) and shows the explanations. */
        fun onCheckCurrent() {
            val state = _uiState.value
            val group = state.currentGroup ?: return
            if (!state.canCheckCurrent || state.isChecking) return
            _uiState.update { it.copy(isChecking = true) }
            viewModelScope.launch {
                flushSaves()
                val ids = group.questions.map { it.id }
                when (val result = repository.checkAnswers(attemptId, ids)) {
                    is AppResult.Success ->
                        updateAttempt { a ->
                            a.copy(
                                reveal = a.reveal + result.data,
                                questions =
                                    a.questions.map {
                                        if (it.id in
                                            ids
                                        ) {
                                            it.copy(checked = true)
                                        } else {
                                            it
                                        }
                                    },
                            )
                        }
                    is AppResult.Failure -> _uiState.update { it.copy(message = result.error) }
                }
                _uiState.update { it.copy(isChecking = false) }
            }
        }

        fun onRetrySaves() = drainSaves()

        fun onSubmitClick() = _uiState.update { it.copy(showSubmitDialog = true) }

        fun onSubmitDismiss() = _uiState.update { it.copy(showSubmitDialog = false) }

        fun onSubmitConfirm() {
            _uiState.update { it.copy(showSubmitDialog = false) }
            submit()
        }

        fun onMessageShown() = _uiState.update { it.copy(message = null) }

        fun onFinishedHandled() = _uiState.update { it.copy(finishedAttemptId = null) }

        private fun load() {
            _uiState.update { it.copy(isLoading = true, error = null) }
            viewModelScope.launch {
                val result =
                    if (isReview) {
                        repository.getReview(attemptId)
                    } else {
                        // Resume refreshes the activity of an in-progress attempt; a finished one
                        // cannot be resumed, so read it as it is.
                        when (val resumed = repository.resumeAttempt(attemptId)) {
                            is AppResult.Success -> resumed
                            is AppResult.Failure ->
                                if (resumed.error.isServerCode("ATTEMPT_NOT_ACTIVE")) {
                                    repository.getAttempt(attemptId)
                                } else {
                                    resumed
                                }
                        }
                    }
                when (result) {
                    is AppResult.Success -> onLoaded(result.data)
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

        private fun onLoaded(loaded: Attempt) {
            if (!isReview && loaded.status == AttemptStatus.COMPLETED) {
                _uiState.update { it.copy(isLoading = false, finishedAttemptId = loaded.id) }
                return
            }
            attempt = loaded
            val groups = buildAttemptGroups(loaded)
            // Resume on the first group with an unanswered question.
            val start =
                if (isReview) {
                    0
                } else {
                    groups.indexOfFirst { g -> g.questions.any { !it.isAnswered } }.coerceAtLeast(0)
                }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    title = loaded.title,
                    mode = loaded.mode,
                    groups = groups,
                    currentIndex =
                        if (it.groups.isEmpty()) {
                            start
                        } else {
                            it.currentIndex.coerceIn(
                                0,
                                groups.lastIndex.coerceAtLeast(0),
                            )
                        },
                    remainingSeconds =
                        if (isReview) {
                            null
                        } else {
                            loaded.remainingSeconds(
                                clock.nowMillis(),
                            )
                        },
                )
            }
            activeSinceMillis = clock.nowMillis()
            loadAudio()
            if (!isReview &&
                loaded.status == AttemptStatus.IN_PROGRESS &&
                loaded.isTimed
            ) {
                startTimer()
            }
            if (!isReview && loaded.status == AttemptStatus.ABANDONED) {
                _uiState.update {
                    it.copy(
                        error = AppError.Server("ATTEMPT_NOT_ACTIVE", status = 409),
                    )
                }
            }
        }

        private fun loadAudio() {
            val group = _uiState.value.currentGroup
            val audioUrl = group?.audioUrl?.takeIf { group.isListening }
            // A mock test plays like the real exam; practice and review wait for the learner.
            audio.load(audioUrl, autoPlay = _uiState.value.isMock && !isReview && isVisible)
        }

        private fun startTimer() {
            timerJob?.cancel()
            timerJob =
                viewModelScope.launch {
                    while (isActive) {
                        val remaining = attempt?.remainingSeconds(clock.nowMillis()) ?: break
                        _uiState.update { it.copy(remainingSeconds = remaining) }
                        if (remaining <= 0) {
                            submit()
                            break
                        }
                        delay(TICK_MS)
                    }
                }
        }

        private fun submit() {
            if (_uiState.value.isSubmitting || _uiState.value.finishedAttemptId != null) return
            _uiState.update { it.copy(isSubmitting = true) }
            audio.pause()
            viewModelScope.launch {
                flushSaves()
                val timeUp = (_uiState.value.remainingSeconds ?: 1) <= 0
                if (pendingAnswers.isNotEmpty() && !timeUp) {
                    // Submitting now would lose the unsaved choices: let the learner retry first.
                    _uiState.update {
                        it.copy(isSubmitting = false, message = lastSaveError ?: AppError.Network)
                    }
                    return@launch
                }
                when (val result = repository.submitAttempt(attemptId)) {
                    is AppResult.Success -> {
                        timerJob?.cancel()
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                finishedAttemptId = result.data.attemptId,
                            )
                        }
                    }
                    is AppResult.Failure ->
                        _uiState.update { it.copy(isSubmitting = false, message = result.error) }
                }
            }
        }

        /** Starts the saver unless it is already running. */
        private fun drainSaves() {
            if (saverJob?.isActive == true) return
            saverJob = viewModelScope.launch { flushSaves() }
        }

        /** Sends every pending answer, one at a time; returns when none is left or one failed. */
        private suspend fun flushSaves() {
            saveMutex.withLock {
                while (pendingAnswers.isNotEmpty()) {
                    val (questionId, option) = pendingAnswers.entries.first()
                    _uiState.update { it.copy(saveStatus = SaveStatus.SAVING) }
                    if (!saveOne(questionId, option)) {
                        _uiState.update { it.copy(saveStatus = SaveStatus.FAILED) }
                        return
                    }
                    // A newer choice made meanwhile stays queued for the next round.
                    if (pendingAnswers[questionId] == option) pendingAnswers.remove(questionId)
                }
                _uiState.update { it.copy(saveStatus = SaveStatus.SAVED) }
            }
        }

        /** True when the answer is settled (saved, or refused for good and rolled back). */
        private suspend fun saveOne(
            questionId: String,
            option: AnswerOption,
            retried: Boolean = false,
        ): Boolean {
            val question = attempt?.questions?.firstOrNull { it.id == questionId } ?: return true
            val now = clock.nowMillis()
            val spent = ((now - activeSinceMillis) / MILLIS_PER_SECOND).toInt()
            val result =
                repository.saveAnswer(
                    attemptId = attemptId,
                    questionId = questionId,
                    answer = option,
                    expectedRevision = question.revision,
                    mutationId = UUID.randomUUID().toString(),
                    timeSpentSeconds = spent,
                )
            return when (result) {
                is AppResult.Success -> {
                    activeSinceMillis = now
                    updateAttempt { a ->
                        a.copy(
                            questions =
                                a.questions.map {
                                    if (it.id ==
                                        questionId
                                    ) {
                                        it.copy(revision = result.data.revision)
                                    } else {
                                        it
                                    }
                                },
                        )
                    }
                    true
                }
                is AppResult.Failure -> {
                    lastSaveError = result.error
                    handleSaveFailure(questionId, option, result.error, retried)
                }
            }
        }

        private suspend fun handleSaveFailure(
            questionId: String,
            option: AnswerOption,
            error: AppError,
            retried: Boolean,
        ): Boolean =
            when {
                // Changed on another device: take the server's revision and send this choice again.
                !retried &&
                    (
                        error.isServerCode("ANSWER_REVISION_CONFLICT") ||
                            error.isServerCode("MUTATION_CONFLICT")
                    ) -> {
                    val fresh = repository.getAttempt(attemptId)
                    if (fresh is AppResult.Success) {
                        val revision =
                            fresh.data.questions
                                .firstOrNull { it.id == questionId }
                                ?.revision
                        updateAttempt { a ->
                            a.copy(
                                questions =
                                    a.questions.map {
                                        if (it.id == questionId &&
                                            revision != null
                                        ) {
                                            it.copy(revision = revision)
                                        } else {
                                            it
                                        }
                                    },
                            )
                        }
                        saveOne(questionId, option, retried = true)
                    } else {
                        false
                    }
                }
                error.isServerCode("ATTEMPT_TIME_UP") -> {
                    pendingAnswers.clear()
                    _uiState.update { it.copy(message = error) }
                    viewModelScope.launch { submit() }
                    true
                }
                error.isServerCode("ATTEMPT_NOT_ACTIVE") -> {
                    pendingAnswers.clear()
                    _uiState.update { it.copy(message = error, finishedAttemptId = attemptId) }
                    true
                }
                error is AppError.Server && error.status in CLIENT_ERRORS -> {
                    // Refused for good (locked, invalid): show the server's answer again.
                    pendingAnswers.remove(questionId)
                    reloadQuestion(questionId)
                    _uiState.update { it.copy(message = error) }
                    true
                }
                else -> false
            }

        private suspend fun reloadQuestion(questionId: String) {
            val fresh = repository.getAttempt(attemptId) as? AppResult.Success ?: return
            val server = fresh.data.questions.firstOrNull { it.id == questionId } ?: return
            updateAttempt { a ->
                a.copy(
                    questions =
                        a.questions.map {
                            if (it.id ==
                                questionId
                            ) {
                                server
                            } else {
                                it
                            }
                        },
                )
            }
        }

        private fun setFlagLocally(
            questionId: String,
            flagged: Boolean,
        ) = updateAttempt { a ->
            a.copy(
                questions =
                    a.questions.map {
                        if (it.id ==
                            questionId
                        ) {
                            it.copy(flagged = flagged)
                        } else {
                            it
                        }
                    },
            )
        }

        private fun updateAttempt(transform: (Attempt) -> Attempt) {
            val updated = transform(attempt ?: return)
            attempt = updated
            _uiState.update { it.copy(groups = buildAttemptGroups(updated)) }
        }

        override fun onCleared() {
            audio.release()
        }

        private companion object {
            const val TICK_MS = 1_000L
            const val MILLIS_PER_SECOND = 1_000L
            val CLIENT_ERRORS = 400..499
        }
    }
