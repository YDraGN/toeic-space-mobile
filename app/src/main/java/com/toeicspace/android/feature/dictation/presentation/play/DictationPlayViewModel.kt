package com.toeicspace.android.feature.dictation.presentation.play

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.Clock
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.di.ApplicationScope
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.dictation.domain.CheckedWord
import com.toeicspace.android.feature.dictation.domain.DictationAudio
import com.toeicspace.android.feature.dictation.domain.DictationConfig
import com.toeicspace.android.feature.dictation.domain.DictationMode
import com.toeicspace.android.feature.dictation.domain.DictationRepository
import com.toeicspace.android.feature.dictation.domain.DictationSkeleton
import com.toeicspace.android.feature.dictation.domain.DictationVocabWord
import com.toeicspace.android.feature.dictation.domain.DictationVoice
import com.toeicspace.android.feature.dictation.domain.HintMode
import com.toeicspace.android.feature.dictation.domain.VocabChunk
import com.toeicspace.android.feature.dictation.domain.applyHint
import com.toeicspace.android.feature.dictation.domain.dictationStageKey
import com.toeicspace.android.feature.dictation.domain.planVocabChunks
import com.toeicspace.android.feature.dictation.domain.starsFor
import com.toeicspace.android.feature.dictation.navigation.DictationPlayDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

enum class SentencePhase {
    /** Listening and writing; wrong words are marked after each check. */
    TYPING,

    /** Every word right. */
    PASSED,

    /** The answer was opened (by the learner, or after too many wrong checks). */
    REVEALED,
}

/** One sentence of the stage in the progress strip. */
data class SentenceSlot(
    val id: Int,
    val number: Int,
    val unlocked: Boolean,
    /** Passed in a way that opens the next sentence (from level 3: without help). */
    val done: Boolean,
    /** Passed at the first check without hints. */
    val clean: Boolean,
)

data class DictationFinish(
    val stars: Int,
    val cleanCount: Int,
    val total: Int,
    val minutes: Int,
)

data class DictationPlayUiState(
    val level: Int,
    val stage: Int,
    val mode: DictationMode,
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val levelName: String = "",
    val courseTitle: String = "",
    val isGuest: Boolean = true,
    val voices: List<DictationVoice> = emptyList(),
    val voice: String = "",
    val sentences: List<SentenceSlot> = emptyList(),
    val index: Int = 0,
    val skeleton: DictationSkeleton? = null,
    val skeletonError: AppError? = null,
    val typed: String = "",
    val attempts: Int = 0,
    val hints: Int = 0,
    val phase: SentencePhase = SentencePhase.TYPING,
    /** Per-word result of the last check. */
    val checkedWords: List<CheckedWord> = emptyList(),
    val correctText: String = "",
    /** Passed, but with help at a level that needs a clean pass: the next sentence stays shut. */
    val needsCleanPass: Boolean = false,
    val isChecking: Boolean = false,
    val isHinting: Boolean = false,
    val isPlaying: Boolean = false,
    /** From the support-gated level, meaning and keywords open after the first check. */
    val supportGated: Boolean = false,
    /** Basic mode: words to learn before the next sentences; shown instead of the sentence. */
    val interlude: List<DictationVocabWord>? = null,
    val finished: DictationFinish? = null,
    /** Every sentence was done when the stage opened: they play in order, once each. */
    val isReplay: Boolean = false,
) {
    val current: SentenceSlot? get() = sentences.getOrNull(index)
    val doneCount: Int get() = sentences.count { it.done }
    val isEmpty: Boolean get() = !isLoading && error == null && sentences.isEmpty()
    val canReveal: Boolean get() = phase == SentencePhase.TYPING && attempts > 0
    val showSupport: Boolean get() = !supportGated || attempts > 0 || phase != SentencePhase.TYPING
    val canCheck: Boolean
        get() =
            phase == SentencePhase.TYPING &&
                typed.isNotBlank() &&
                skeleton != null &&
                !isChecking
}

/** One-off messages for a snackbar. */
sealed interface DictationPlayEvent {
    data class ActionFailed(
        val error: AppError,
    ) : DictationPlayEvent

    data object AudioFailed : DictationPlayEvent
}

/**
 * Plays one stage of the TOEIC roadmap like the web's CoursePlayPage: listen (normal or slow),
 * write the whole sentence, check it on the server (right / wrong / missing words), ask for a
 * hint, open the answer after a first try. A sentence opens the next one once it is passed (from
 * level 3: without help). Signed-in progress lives on the server, so the stage resumes at the
 * first sentence not done yet; stars and study time also go to `me/state`.
 */
@HiltViewModel
class DictationPlayViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val repository: DictationRepository,
        private val audio: DictationAudio,
        private val sessionRepository: SessionRepository,
        private val clock: Clock,
        @param:ApplicationScope private val appScope: CoroutineScope,
    ) : ViewModel() {
        private val level: Int = checkNotNull(savedStateHandle[DictationPlayDestination.ARG_LEVEL])
        private val stage: Int = checkNotNull(savedStateHandle[DictationPlayDestination.ARG_STAGE])
        private val courseId: Int =
            checkNotNull(savedStateHandle[DictationPlayDestination.ARG_COURSE_ID])
        private val mode: DictationMode =
            savedStateHandle
                .get<String>(DictationPlayDestination.ARG_MODE)
                ?.let { name -> DictationMode.entries.firstOrNull { it.name == name } }
                ?: DictationMode.BASIC

        private val _uiState = MutableStateFlow(DictationPlayUiState(level, stage, mode))
        val uiState: StateFlow<DictationPlayUiState> = _uiState.asStateFlow()

        private val _events = MutableStateFlow<List<DictationPlayEvent>>(emptyList())

        /** Events not shown yet; the screen calls [onEventShown] for each. */
        val events: StateFlow<List<DictationPlayEvent>> = _events.asStateFlow()

        private var config = DictationConfig.Default
        private var chunks: List<VocabChunk> = emptyList()
        private val shownChunks = mutableSetOf<Int>()
        private var loadJob: Job? = null
        private var sentenceJob: Job? = null
        private var signedIn = false

        /** Every sentence was already done when the stage opened: play them in order once. */
        private var replay = false

        private var isVisible = true

        /** A sentence loaded in the background: heard once the learner is back. */
        private var playWhenVisible = false

        // Study time: seconds already saved today on the server plus this visit's time.
        private var todaySecondsBase = 0
        private var startedAt = 0L
        private var savedSeconds = 0

        init {
            viewModelScope.launch {
                audio.isPlaying.collect { p ->
                    _uiState.update { it.copy(isPlaying = p) }
                }
            }
            viewModelScope.launch {
                audio.failures.drop(1).collect { emit(DictationPlayEvent.AudioFailed) }
            }
            load()
        }

        fun onRetry() = load()

        fun onScreenStarted() {
            isVisible = true
            if (playWhenVisible) play(slow = false)
        }

        fun onScreenStopped() {
            isVisible = false
            audio.stop()
        }

        fun onEventShown(event: DictationPlayEvent) {
            _events.update { it - event }
        }

        private fun emit(event: DictationPlayEvent) {
            _events.update { it + event }
        }

        private fun load() {
            loadJob?.cancel()
            _uiState.update { it.copy(isLoading = true, error = null) }
            loadJob =
                viewModelScope.launch {
                    signedIn =
                        sessionRepository.session
                            .filterIsInstance<SessionState.Ready>()
                            .first()
                            .isSignedIn
                    val configCall = async { repository.getConfig() }
                    val vocabCall =
                        async {
                            if (mode ==
                                DictationMode.BASIC
                            ) {
                                repository.getCourseVocab(courseId)
                            } else {
                                null
                            }
                        }
                    val stateCall = async { if (signedIn) repository.getLearnerState() else null }
                    val exercises =
                        when (val result = repository.getExercises(level, courseId)) {
                            is AppResult.Success -> result.data
                            is AppResult.Failure -> {
                                _uiState.update { it.copy(isLoading = false, error = result.error) }
                                return@launch
                            }
                        }
                    config =
                        (configCall.await() as? AppResult.Success)?.data ?: DictationConfig.Default
                    val learner = (stateCall.await() as? AppResult.Success)?.data
                    val vocab = (vocabCall.await() as? AppResult.Success)?.data.orEmpty()

                    val list = exercises.exercises
                    val passes = { i: Int ->
                        val e = list[i]
                        if (level < config.cleanPassLevel) e.passed else e.passedClean
                    }
                    val sentences =
                        list.mapIndexed { i, e ->
                            SentenceSlot(
                                id = e.id,
                                number = i + 1,
                                unlocked = e.unlocked || i == 0 || passes(i - 1),
                                done = passes(i),
                                clean = e.passedClean,
                            )
                        }
                    chunks = planVocabChunks(vocab, list.size)
                    val voice =
                        learner?.voice?.takeIf { key -> config.voices.any { it.key == key } }
                            ?: config.defaultVoice
                    todaySecondsBase = learner?.dailySeconds?.get(today()) ?: 0
                    startedAt = clock.nowMillis()
                    savedSeconds = 0
                    replay = sentences.all { it.done }
                    _uiState.update { it.copy(isReplay = replay) }
                    val start =
                        sentences.indexOfFirst { it.unlocked && !it.done }.takeIf { it >= 0 } ?: 0
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            levelName = exercises.levelName,
                            courseTitle = exercises.courseTitle.orEmpty(),
                            isGuest = !exercises.authenticated,
                            voices = config.voices,
                            voice = voice,
                            sentences = sentences,
                            supportGated = level >= config.supportGatedLevel,
                            finished = null,
                        )
                    }
                    if (sentences.isNotEmpty()) openSentence(start)
                }
        }

        private fun openSentence(index: Int) {
            val slot = _uiState.value.sentences.getOrNull(index) ?: return
            audio.stop()
            sentenceJob?.cancel()
            val chunk = chunks.firstOrNull { it.start == index && it.start !in shownChunks }
            _uiState.update {
                it.copy(
                    index = index,
                    skeleton = null,
                    skeletonError = null,
                    typed = "",
                    attempts = 0,
                    hints = 0,
                    phase = SentencePhase.TYPING,
                    checkedWords = emptyList(),
                    correctText = "",
                    needsCleanPass = false,
                    isChecking = false,
                    isHinting = false,
                    interlude = chunk?.words,
                )
            }
            sentenceJob =
                viewModelScope.launch {
                    val state = _uiState.value
                    val next = state.sentences.drop(index + 1).map { it.id }
                    when (val result = repository.getSkeleton(slot.id, state.voice, next)) {
                        is AppResult.Success -> {
                            _uiState.update { it.copy(skeleton = result.data) }
                            if (_uiState.value.interlude == null) play(slow = false)
                        }
                        is AppResult.Failure ->
                            _uiState.update {
                                it.copy(
                                    skeletonError = result.error,
                                )
                            }
                    }
                }
        }

        fun onRetrySentence() = openSentence(_uiState.value.index)

        /** Basic mode: the learner has seen the words, now the sentence. */
        fun onInterludeDone() {
            val index = _uiState.value.index
            chunks.firstOrNull { it.start == index }?.let { shownChunks += it.start }
            _uiState.update { it.copy(interlude = null) }
            if (_uiState.value.skeleton != null) play(slow = false)
        }

        fun onPlay() = play(slow = false)

        fun onPlaySlow() = play(slow = true)

        private fun play(slow: Boolean) {
            val state = _uiState.value
            val slot = state.current ?: return
            playWhenVisible = !isVisible
            if (!isVisible) return
            audio.play(
                url = repository.audioUrl(slot.id, state.voice),
                speed = if (slow) DictationAudio.SLOW_SPEED else DictationAudio.NORMAL_SPEED,
            )
        }

        /** Plays the current sentence in [key] without switching to it. */
        fun onVoicePreview(key: String) {
            val slot = _uiState.value.current ?: return
            audio.play(url = repository.audioUrl(slot.id, key), speed = DictationAudio.NORMAL_SPEED)
        }

        fun onVoiceSelect(key: String) {
            if (key == _uiState.value.voice) return
            _uiState.update { it.copy(voice = key) }
            play(slow = false)
            if (signedIn) appScope.launch { repository.saveLearnerState(voice = key) }
        }

        fun onTypedChange(text: String) {
            if (_uiState.value.phase != SentencePhase.TYPING) return
            _uiState.update { it.copy(typed = text) }
        }

        fun onHint(hintMode: HintMode) {
            val state = _uiState.value
            val slot = state.current ?: return
            if (state.phase != SentencePhase.TYPING || state.isHinting) return
            _uiState.update { it.copy(isHinting = true) }
            viewModelScope.launch {
                when (val result = repository.hint(slot.id, state.typed, hintMode)) {
                    is AppResult.Success ->
                        _uiState.update {
                            it.copy(
                                isHinting = false,
                                hints = it.hints + 1,
                                typed = applyHint(it.typed, result.data),
                            )
                        }
                    is AppResult.Failure -> {
                        _uiState.update { it.copy(isHinting = false) }
                        emit(DictationPlayEvent.ActionFailed(result.error))
                    }
                }
            }
        }

        fun onCheck() {
            val state = _uiState.value
            val slot = state.current ?: return
            if (!state.canCheck) return
            _uiState.update { it.copy(isChecking = true) }
            val assisted = state.hints > 0
            viewModelScope.launch {
                val result =
                    repository.check(slot.id, state.typed, state.voice, state.hints, assisted)
                if (result is AppResult.Failure) {
                    _uiState.update { it.copy(isChecking = false) }
                    emit(DictationPlayEvent.ActionFailed(result.error))
                    return@launch
                }
                val check = (result as AppResult.Success).data
                val attempts = state.attempts + 1
                if (check.isCorrect) {
                    val clean = attempts == 1 && !assisted
                    // Guests: the server saves nothing, so its unlock rule is applied here.
                    val unlocks =
                        if (check.saved) {
                            check.unlocksNext
                        } else {
                            level < config.cleanPassLevel || !assisted
                        }
                    audio.stop()
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            attempts = attempts,
                            phase = SentencePhase.PASSED,
                            checkedWords = check.words,
                            correctText = check.correctText,
                            needsCleanPass = !unlocks,
                            sentences = it.sentences.markPassed(it.index, clean, unlocks),
                        )
                    }
                } else {
                    val reveal = attempts >= mode.revealAfter
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            attempts = attempts,
                            checkedWords = check.words,
                            correctText = check.correctText,
                            phase = if (reveal) SentencePhase.REVEALED else SentencePhase.TYPING,
                        )
                    }
                }
            }
        }

        /** Opens the answer; only after a first check, like the web. */
        fun onReveal() {
            if (!_uiState.value.canReveal) return
            _uiState.update { it.copy(phase = SentencePhase.REVEALED) }
        }

        /** Writes the sentence again (after the answer, or a pass that did not open the next one). */
        fun onWriteAgain() {
            _uiState.update {
                it.copy(
                    phase = SentencePhase.TYPING,
                    typed = "",
                    checkedWords = emptyList(),
                    needsCleanPass = false,
                    // A retyped sentence is never clean, and the answer can open again at once.
                    attempts = it.attempts.coerceAtLeast(1),
                )
            }
            play(slow = false)
        }

        /** The next sentence still to do; finishes the stage when none is left. */
        fun onNext() {
            val state = _uiState.value
            if (replay) {
                if (state.index + 1 <
                    state.sentences.size
                ) {
                    openSentence(state.index + 1)
                } else {
                    finish()
                }
                return
            }
            val next = state.sentences.nextPending(state.index)
            when {
                next >= 0 -> openSentence(next)
                state.sentences.all { it.done } -> finish()
                else -> onWriteAgain()
            }
        }

        fun onSentenceSelect(index: Int) {
            val slot = _uiState.value.sentences.getOrNull(index) ?: return
            if (slot.unlocked && index != _uiState.value.index) openSentence(index)
        }

        /** Plays the stage again from the first sentence after the finish screen. */
        fun onPlayAgain() {
            replay = true
            _uiState.update { it.copy(finished = null, isReplay = true) }
            todaySecondsBase += elapsedSeconds()
            startedAt = clock.nowMillis()
            savedSeconds = 0
            openSentence(0)
        }

        private fun finish() {
            audio.stop()
            val sentences = _uiState.value.sentences
            val clean = sentences.count { it.clean }
            val stars = starsFor(clean, sentences.size)
            val seconds = elapsedSeconds()
            _uiState.update {
                it.copy(
                    finished =
                        DictationFinish(
                            stars = stars,
                            cleanCount = clean,
                            total = sentences.size,
                            minutes = (seconds + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE,
                        ),
                )
            }
            if (signedIn) {
                val key = dictationStageKey(level, stage, courseId)
                saveProgress(stars = mapOf(key to stars))
            }
        }

        private fun elapsedSeconds(): Int =
            if (startedAt ==
                0L
            ) {
                0
            } else {
                ((clock.nowMillis() - startedAt) / MILLIS_PER_SECOND).toInt()
            }

        /** Sends today's study time (and [stars]) once, merged by max on the server. */
        private fun saveProgress(stars: Map<String, Int> = emptyMap()) {
            val seconds = elapsedSeconds()
            if (stars.isEmpty() && seconds <= savedSeconds) return
            savedSeconds = seconds
            val daily = mapOf(today() to todaySecondsBase + seconds)
            appScope.launch { repository.saveLearnerState(stars = stars, dailySeconds = daily) }
        }

        private fun today(): String =
            DayFormat.format(Instant.ofEpochMilli(clock.nowMillis()).atZone(ZoneId.systemDefault()))

        override fun onCleared() {
            if (signedIn && startedAt != 0L) saveProgress()
            audio.release()
        }

        private companion object {
            const val SECONDS_PER_MINUTE = 60
            const val MILLIS_PER_SECOND = 1000L
            val DayFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        }
    }

private fun List<SentenceSlot>.markPassed(
    index: Int,
    clean: Boolean,
    unlocks: Boolean,
): List<SentenceSlot> =
    mapIndexed { i, slot ->
        when {
            i == index -> slot.copy(done = slot.done || unlocks, clean = slot.clean || clean)
            i == index + 1 && unlocks -> slot.copy(unlocked = true)
            else -> slot
        }
    }

/** First open sentence not done after [from], wrapping around; -1 when there is none. */
internal fun List<SentenceSlot>.nextPending(from: Int): Int {
    val order = (from + 1 until size) + (0..from.coerceAtMost(lastIndex))
    return order.firstOrNull { this[it].unlocked && !this[it].done } ?: -1
}
