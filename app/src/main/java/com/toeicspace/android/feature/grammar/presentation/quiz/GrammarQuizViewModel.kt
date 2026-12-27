package com.toeicspace.android.feature.grammar.presentation.quiz

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.grammar.domain.AnswerResult
import com.toeicspace.android.feature.grammar.domain.AttemptResult
import com.toeicspace.android.feature.grammar.domain.GrammarAnswer
import com.toeicspace.android.feature.grammar.domain.GrammarBlock
import com.toeicspace.android.feature.grammar.domain.GrammarCurriculum
import com.toeicspace.android.feature.grammar.domain.GrammarQuestion
import com.toeicspace.android.feature.grammar.domain.GrammarRepository
import com.toeicspace.android.feature.grammar.domain.QuestionResult
import com.toeicspace.android.feature.grammar.domain.Reveal
import com.toeicspace.android.feature.grammar.domain.StageProgress
import com.toeicspace.android.feature.grammar.domain.isComplete
import com.toeicspace.android.feature.grammar.domain.toApiValues
import com.toeicspace.android.feature.grammar.navigation.GrammarQuizDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import javax.inject.Inject

/**
 * How a round is played. Quick checks and the mistake book grade each question at once; the
 * mini test and stage tests are graded as a whole, then reviewed and fixed in place.
 */
enum class QuizMode {
    PRACTICE,
    TEST,
    MISTAKES,
}

enum class QuizPhase {
    /** Tests: the rules, the timer and the start button, or the lock of a stage test. */
    INTRO,
    ANSWERING,
    SUBMITTING,
    RESULT,

    /** Tests after submitting: question by question with results, wrong ones fixable. */
    REVIEW,
}

data class GrammarQuizUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val mode: QuizMode = QuizMode.PRACTICE,
    val phase: QuizPhase = QuizPhase.ANSWERING,
    val title: String = "",
    val subtitle: String = "",
    val questions: List<GrammarQuestion> = emptyList(),
    val index: Int = 0,
    val answers: Map<String, GrammarAnswer> = emptyMap(),
    /** Latest grading, by scored id (a passage has one per gap). */
    val results: Map<String, QuestionResult> = emptyMap(),
    /** Practice: whether the first answer was right, by scored id; the score counts these. */
    val firstResults: Map<String, Boolean> = emptyMap(),
    /** Practice: the first answer sent, by scored id, submitted at the end to save the score. */
    val firstValues: Map<String, JsonElement> = emptyMap(),
    /** Question ids being graded. */
    val checking: Set<String> = emptySet(),
    /** Revealed answers by scored id. */
    val reveals: Map<String, Reveal> = emptyMap(),
    val revealing: Set<String> = emptySet(),
    val attempt: AttemptResult? = null,
    val timeMinutes: Int? = null,
    val remainingSeconds: Int? = null,
    val passMark: Int? = null,
    /** Stage tests: the status from the server; locked tests stay on the intro. */
    val stageStatus: StageProgress? = null,
    /** Stage tests: the TOEIC score the stage aims at, "450+". */
    val stageScore: String? = null,
    /** Mini tests: the topic they close, and the one after it on the roadmap. */
    val topicNumber: Int? = null,
    val nextTopic: Int? = null,
    /** Tests: time from the start to the submit. */
    val tookSeconds: Int? = null,
    val isSignedIn: Boolean = false,
    /** The score could not be saved (practice) or was saved on the device only (guest). */
    val saveFailed: Boolean = false,
    @StringRes val messageRes: Int? = null,
) {
    val current: GrammarQuestion? get() = questions.getOrNull(index)
    val total: Int get() = questions.sumOf { it.scoredIds.size }
    val isLocked: Boolean get() = stageStatus?.unlocked == false

    fun isGraded(question: GrammarQuestion): Boolean = question.scoredIds.all { it in results }

    fun isCorrect(question: GrammarQuestion): Boolean =
        question.scoredIds.all {
            results[it]?.correct ==
                true
        }

    fun reveal(question: GrammarQuestion): List<Reveal> =
        question.scoredIds.mapNotNull { reveals[it] }

    /** Answers still blank, for the reminder before submitting. */
    val unansweredCount: Int
        get() = questions.count { !answers[it.id].isComplete(it) }

    /** Practice: right on the first try. */
    val firstTryScore: Int get() = firstResults.values.count { it }

    /** Mistake book: questions now answered right. */
    val fixedCount: Int get() = questions.count { isGraded(it) && isCorrect(it) }

    /** Answers can change: always while answering a test, until right otherwise. */
    fun canEdit(question: GrammarQuestion): Boolean =
        when (phase) {
            QuizPhase.ANSWERING ->
                mode == QuizMode.TEST ||
                    !(isGraded(question) && isCorrect(question))
            QuizPhase.REVIEW -> !isCorrect(question) && reveal(question).isEmpty()
            else -> false
        }
}

private const val SECONDS_PER_MINUTE = 60
private const val TICK_MS = 1_000L
private const val HTTP_TOO_MANY_REQUESTS = 429
private const val ATTEMPT_NOT_FOUND = "GRAMMAR_ATTEMPT_NOT_FOUND"

@HiltViewModel
class GrammarQuizViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val repository: GrammarRepository,
        sessionRepository: SessionRepository,
    ) : ViewModel() {
        private val topic: Int = savedStateHandle[GrammarQuizDestination.ARG_TOPIC] ?: 0
        private val blockKey: String = savedStateHandle[GrammarQuizDestination.ARG_BLOCK] ?: ""
        private val stage: String = savedStateHandle[GrammarQuizDestination.ARG_STAGE] ?: ""
        private val mistakeUnit: String =
            savedStateHandle[GrammarQuizDestination.ARG_MISTAKE_UNIT] ?: ""

        private val mode: QuizMode =
            when {
                mistakeUnit.isNotEmpty() -> QuizMode.MISTAKES
                stage.isNotEmpty() || blockKey == GrammarBlock.MINI_TEST -> QuizMode.TEST
                else -> QuizMode.PRACTICE
            }

        private val _uiState = MutableStateFlow(GrammarQuizUiState(mode = mode))
        val uiState: StateFlow<GrammarQuizUiState> = _uiState.asStateFlow()

        private var timerJob: Job? = null

        init {
            viewModelScope.launch {
                sessionRepository.session
                    .filterIsInstance<SessionState.Ready>()
                    .map { it.isSignedIn }
                    .distinctUntilChanged()
                    .collect { signedIn ->
                        _uiState.update { it.copy(isSignedIn = signedIn) }
                        val progress = repository.progress.value
                        if (!progress.isLoaded || progress.isSignedIn != signedIn) {
                            repository.refreshProgress(signedIn)
                        }
                    }
            }
            load()
        }

        fun onRetry() {
            if (_uiState.value.isLoading) return
            load()
        }

        fun onAnswer(
            questionId: String,
            answer: GrammarAnswer,
        ) {
            val state = _uiState.value
            val question = state.questions.firstOrNull { it.id == questionId } ?: return
            if (!state.canEdit(question)) return
            // A changed answer is no longer the one graded: its colours go until it is checked again.
            val keepResults = state.mode == QuizMode.TEST && state.phase == QuizPhase.ANSWERING
            _uiState.update {
                it.copy(
                    answers = it.answers + (questionId to answer),
                    results =
                        if (keepResults) {
                            it.results
                        } else {
                            it.results -
                                question.scoredIds.toSet()
                        },
                )
            }
        }

        fun onSelectQuestion(index: Int) {
            _uiState.update { if (index in it.questions.indices) it.copy(index = index) else it }
        }

        fun onNext() = onSelectQuestion(_uiState.value.index + 1)

        fun onPrevious() = onSelectQuestion(_uiState.value.index - 1)

        /** Grades the current question: on its own (practice, mistakes) or as a fix of the attempt. */
        fun onCheck() {
            val state = _uiState.value
            val question = state.current ?: return
            // Tests are graded only on submit, so Check does nothing while answering.
            if (state.mode == QuizMode.TEST && state.phase == QuizPhase.ANSWERING) return
            if (question.id in state.checking || !state.canEdit(question)) return
            val values = state.answers[question.id].toApiValues(question)
            if (values.isEmpty()) return
            val attemptId = state.attempt?.attemptId
            if (state.phase == QuizPhase.REVIEW && attemptId == null) return
            _uiState.update { it.copy(checking = it.checking + question.id) }
            viewModelScope.launch {
                val graded = mutableMapOf<String, QuestionResult>()
                var failure: AppError? = null
                for ((id, value) in values) {
                    val result =
                        if (state.phase == QuizPhase.REVIEW && attemptId != null) {
                            repository.retryAnswer(attemptId, id, value)
                        } else {
                            repository.answerQuestion(id, value)
                        }
                    when (result) {
                        is AppResult.Success -> graded[id] = result.data.toResult()
                        is AppResult.Failure -> failure = result.error
                    }
                }
                _uiState.update { s ->
                    val firsts =
                        if (s.mode ==
                            QuizMode.PRACTICE
                        ) {
                            graded.filterKeys { it !in s.firstResults }
                        } else {
                            emptyMap()
                        }
                    s.copy(
                        checking = s.checking - question.id,
                        results = s.results + graded,
                        firstResults = s.firstResults + firsts.mapValues { (_, r) -> r.correct },
                        firstValues = s.firstValues + values.filterKeys { it in firsts },
                        messageRes =
                            failure?.let {
                                messageFor(
                                    it,
                                    R.string.grammar_msg_check_failed,
                                )
                            },
                    )
                }
            }
        }

        /** Shows the answer and the full explanation of the current question. */
        fun onReveal() {
            val state = _uiState.value
            val question = state.current ?: return
            if (question.id in state.revealing) return
            val attemptId = state.attempt?.attemptId
            _uiState.update { it.copy(revealing = it.revealing + question.id) }
            viewModelScope.launch {
                val revealed = mutableMapOf<String, Reveal>()
                var failure: AppError? = null
                for (id in question.scoredIds) {
                    val result =
                        if (attemptId != null && state.phase == QuizPhase.REVIEW) {
                            repository.revealInAttempt(attemptId, id)
                        } else {
                            repository.revealQuestion(id)
                        }
                    when (result) {
                        is AppResult.Success -> revealed[id] = result.data
                        is AppResult.Failure -> failure = result.error
                    }
                }
                _uiState.update { s ->
                    // A reveal before any answer counts as a miss on the first try.
                    val misses =
                        if (s.mode == QuizMode.PRACTICE) {
                            question.scoredIds
                                .filter {
                                    it !in s.firstResults
                                }.associateWith { false }
                        } else {
                            emptyMap()
                        }
                    s.copy(
                        revealing = s.revealing - question.id,
                        reveals = s.reveals + revealed,
                        firstResults = s.firstResults + misses,
                        messageRes =
                            failure?.let {
                                messageFor(
                                    it,
                                    R.string.grammar_msg_check_failed,
                                )
                            },
                    )
                }
            }
        }

        fun onStartTest() {
            val state = _uiState.value
            if (state.phase != QuizPhase.INTRO ||
                state.isLocked ||
                state.questions.isEmpty()
            ) {
                return
            }
            _uiState.update {
                it.copy(
                    phase = QuizPhase.ANSWERING,
                    index = 0,
                    remainingSeconds = it.timeMinutes?.times(SECONDS_PER_MINUTE),
                )
            }
            startTimer()
        }

        /** Practice: the end of the round. The first answers that were right are saved as the score. */
        fun onFinish() {
            val state = _uiState.value
            if (state.phase != QuizPhase.ANSWERING || state.mode == QuizMode.TEST) return
            if (state.mode == QuizMode.MISTAKES) {
                _uiState.update { it.copy(phase = QuizPhase.RESULT) }
                return
            }
            _uiState.update { it.copy(phase = QuizPhase.SUBMITTING) }
            viewModelScope.launch {
                // Only first-try hits: a wrong first answer was already recorded when it was checked.
                val hits = state.firstValues.filterKeys { state.firstResults[it] == true }
                val result = repository.submitTopicBlock(topic, blockKey, hits)
                _uiState.update {
                    it.copy(
                        phase = QuizPhase.RESULT,
                        attempt = (result as? AppResult.Success)?.data,
                        saveFailed = result is AppResult.Failure,
                    )
                }
            }
        }

        /** Tests: grades every answer at once. */
        fun onSubmit() {
            val state = _uiState.value
            if (state.phase != QuizPhase.ANSWERING || state.mode != QuizMode.TEST) return
            timerJob?.cancel()
            val took =
                state.remainingSeconds?.let { left ->
                    (state.timeMinutes ?: 0) * SECONDS_PER_MINUTE - left
                }
            _uiState.update { it.copy(phase = QuizPhase.SUBMITTING) }
            val answers =
                state.questions.fold(emptyMap<String, JsonElement>()) { acc, q ->
                    acc +
                        state.answers[q.id].toApiValues(q)
                }
            viewModelScope.launch {
                val result =
                    if (stage.isNotEmpty()) {
                        repository.submitStageTest(stage, answers)
                    } else {
                        repository.submitTopicBlock(topic, blockKey, answers)
                    }
                when (result) {
                    is AppResult.Success ->
                        _uiState.update {
                            it.copy(
                                phase = QuizPhase.RESULT,
                                attempt = result.data,
                                results = result.data.results,
                                passMark = result.data.passMark ?: it.passMark,
                                remainingSeconds = null,
                                tookSeconds = took,
                            )
                        }
                    is AppResult.Failure -> {
                        _uiState.update {
                            it.copy(
                                phase = QuizPhase.ANSWERING,
                                messageRes =
                                    messageFor(
                                        result.error,
                                        R.string.grammar_msg_submit_failed,
                                    ),
                            )
                        }
                        startTimer()
                    }
                }
            }
        }

        fun onReview() {
            _uiState.update {
                if (it.phase != QuizPhase.RESULT || it.mode != QuizMode.TEST) {
                    it
                } else {
                    val firstWrong = it.questions.indexOfFirst { q -> !it.isCorrect(q) }
                    it.copy(phase = QuizPhase.REVIEW, index = firstWrong.coerceAtLeast(0))
                }
            }
        }

        fun onBackToResult() {
            _uiState.update {
                if (it.phase ==
                    QuizPhase.REVIEW
                ) {
                    it.copy(phase = QuizPhase.RESULT)
                } else {
                    it
                }
            }
        }

        /** A fresh round of the same questions. */
        fun onRetake() {
            timerJob?.cancel()
            _uiState.update {
                it.copy(
                    phase = if (it.mode == QuizMode.TEST) QuizPhase.INTRO else QuizPhase.ANSWERING,
                    index = 0,
                    answers = emptyMap(),
                    results = emptyMap(),
                    firstResults = emptyMap(),
                    firstValues = emptyMap(),
                    reveals = emptyMap(),
                    attempt = null,
                    remainingSeconds = null,
                    tookSeconds = null,
                    saveFailed = false,
                )
            }
        }

        fun onMessageShown() {
            _uiState.update { it.copy(messageRes = null) }
        }

        private fun startTimer() {
            val seconds = _uiState.value.remainingSeconds ?: return
            timerJob?.cancel()
            timerJob =
                viewModelScope.launch {
                    var left = seconds
                    while (left > 0) {
                        delay(TICK_MS)
                        left -= 1
                        _uiState.update { it.copy(remainingSeconds = left) }
                    }
                    if (_uiState.value.phase == QuizPhase.ANSWERING) {
                        _uiState.update { it.copy(messageRes = R.string.grammar_msg_time_up) }
                        onSubmit()
                    }
                }
        }

        private fun load() {
            _uiState.update { it.copy(isLoading = true, error = null) }
            viewModelScope.launch {
                when {
                    mode == QuizMode.MISTAKES -> loadMistakes()
                    stage.isNotEmpty() -> loadStage()
                    else -> loadTopicBlock()
                }
            }
        }

        private suspend fun loadTopicBlock() {
            when (val result = repository.getTopic(topic)) {
                is AppResult.Failure ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = result.error,
                        )
                    }
                is AppResult.Success -> {
                    val content = result.data.data
                    val block =
                        if (blockKey == GrammarBlock.MINI_TEST) {
                            content.miniTest
                        } else {
                            content.quickChecks.firstOrNull { it.key == blockKey }
                        }
                    val unitTitle =
                        block?.unitCode?.let { code ->
                            content.knowledge.units
                                .firstOrNull {
                                    it.code ==
                                        code
                                }?.title
                        }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            title = unitTitle ?: content.title,
                            subtitle = block?.unitCode ?: content.title,
                            questions = block?.questions.orEmpty(),
                            timeMinutes = block?.timeMinutes,
                            passMark = block?.passMark,
                            topicNumber = topic,
                            nextTopic =
                                (topic + 1).takeIf { n -> GrammarCurriculum.topic(n) != null },
                            phase =
                                if (mode ==
                                    QuizMode.TEST
                                ) {
                                    QuizPhase.INTRO
                                } else {
                                    QuizPhase.ANSWERING
                                },
                        )
                    }
                }
            }
        }

        private suspend fun loadStage() {
            when (val result = repository.getStageTest(stage)) {
                is AppResult.Failure ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = result.error,
                        )
                    }
                is AppResult.Success -> {
                    val test = result.data
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            title =
                                test.title.ifBlank {
                                    GrammarCurriculum
                                        .stage(
                                            stage,
                                        )?.testTitle
                                        .orEmpty()
                                },
                            subtitle = GrammarCurriculum.stage(stage)?.title.orEmpty(),
                            questions = test.questions,
                            timeMinutes = test.timeMinutes.takeIf { m -> m > 0 },
                            passMark = test.passMark,
                            stageStatus = test.status,
                            stageScore = GrammarCurriculum.stage(stage)?.score,
                            phase = QuizPhase.INTRO,
                        )
                    }
                }
            }
        }

        /** The unit's mistakes, found in their topics (or stage tests) so they can be answered again. */
        private suspend fun loadMistakes() {
            val groups =
                when (val result = repository.getMistakes()) {
                    is AppResult.Failure -> {
                        _uiState.update { it.copy(isLoading = false, error = result.error) }
                        return
                    }
                    is AppResult.Success -> result.data
                }
            val group = groups.firstOrNull { it.unitCode == mistakeUnit }
            val pool = mutableListOf<GrammarQuestion>()
            val topics =
                group
                    ?.questions
                    .orEmpty()
                    .mapNotNull { it.topic?.toIntOrNull() }
                    .distinct()
            val stages =
                group
                    ?.questions
                    .orEmpty()
                    .mapNotNull { it.stage }
                    .distinct()
            for (number in topics) {
                val content =
                    (repository.getTopic(number) as? AppResult.Success)?.data?.data ?: continue
                pool += content.quickChecks.flatMap { it.questions } + content.miniTest.questions
            }
            for (number in stages) {
                pool +=
                    (
                        repository.getStageTest(
                            number,
                        ) as? AppResult.Success
                    )?.data?.questions.orEmpty()
            }
            // A gap of a passage brings its whole passage, once.
            val questions =
                group
                    ?.questions
                    .orEmpty()
                    .mapNotNull { mistake ->
                        pool.firstOrNull {
                            it.id == mistake.questionId ||
                                mistake.questionId in it.scoredIds
                        }
                    }.distinctBy { it.id }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    title = group?.unitTitle ?: mistakeUnit,
                    subtitle = mistakeUnit,
                    questions = questions,
                    phase = QuizPhase.ANSWERING,
                )
            }
        }

        private fun AnswerResult.toResult() =
            QuestionResult(correct = correct, explanation = explanation)

        @StringRes
        private fun messageFor(
            error: AppError,
            @StringRes fallback: Int,
        ): Int {
            val server = error as? AppError.Server
            return when {
                server?.code == ATTEMPT_NOT_FOUND -> R.string.grammar_msg_attempt_expired
                server?.status == HTTP_TOO_MANY_REQUESTS -> R.string.grammar_msg_rate_limited
                else -> fallback
            }
        }
    }
