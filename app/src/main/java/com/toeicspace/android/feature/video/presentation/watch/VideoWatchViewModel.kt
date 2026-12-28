package com.toeicspace.android.feature.video.presentation.watch

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.di.ApplicationScope
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.video.domain.ClozeTurn
import com.toeicspace.android.feature.video.domain.OpenedVideo
import com.toeicspace.android.feature.video.domain.RewriteTurn
import com.toeicspace.android.feature.video.domain.SubtitleFetch
import com.toeicspace.android.feature.video.domain.TranscriptLine
import com.toeicspace.android.feature.video.domain.VIETNAMESE_CODE
import com.toeicspace.android.feature.video.domain.VideoRepository
import com.toeicspace.android.feature.video.domain.VideoWordInfo
import com.toeicspace.android.feature.video.domain.activeIndexAt
import com.toeicspace.android.feature.video.domain.buildTranscript
import com.toeicspace.android.feature.video.domain.phraseAt
import com.toeicspace.android.feature.video.domain.resumeSeconds
import com.toeicspace.android.feature.video.domain.sourceLanguage
import com.toeicspace.android.feature.video.domain.spokenWords
import com.toeicspace.android.feature.video.domain.stopSecondsAt
import com.toeicspace.android.feature.video.domain.tapWord
import com.toeicspace.android.feature.video.navigation.VideoWatchDestination
import com.toeicspace.android.feature.vocabulary.domain.LookedUpWord
import com.toeicspace.android.feature.vocabulary.domain.WordOrigin
import com.toeicspace.android.feature.vocabulary.domain.WordSaveState
import com.toeicspace.android.feature.vocabulary.domain.WordSaver
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.abs

/** Subtitles still preparing after this long are given up on, like the web (2 minutes). */
internal const val SUBTITLES_MAX_WAIT_MILLIS = 120_000L

/** The web's polling backoff while the server prepares subtitles. */
internal val SubtitlePollDelaysMillis = listOf(3_000L, 5_000L, 8_000L)

/** Save the position after this many seconds of new playback, and on pause and leave. */
internal const val PROGRESS_SAVE_STEP_SECONDS = 15.0

/** Error codes the screen shows its own message for (the backend's, upper-cased, plus the client timeout). */
internal const val CODE_NO_ENGLISH = "NO_ENGLISH"
internal const val CODE_VIDEO_UNAVAILABLE = "VIDEO_UNAVAILABLE"
internal const val CODE_SUBTITLES_TIMEOUT = "SUBS_TIMEOUT"
internal const val CODE_QUOTA_EXCEEDED = "VIDEO_QUOTA_EXCEEDED"
internal const val CODE_UPSTREAM_UNAVAILABLE = "UPSTREAM_UNAVAILABLE"

/** IFrame codes for a removed video and one that may not be embedded; other codes are the player's own. */
private val UnplayableCodes = setOf(100, 101, 150)

/** Choosing a phrase takes several taps: only the finished one is looked up. */
internal const val PHRASE_LOOKUP_DELAY_MILLIS = 500L

/** "Replay" jumps back to the start of the line only when this far into it; earlier, to the line before. */
private const val REPLAY_GRACE_SECONDS = 1.5

sealed interface VideoLoad {
    data object Loading : VideoLoad

    /** Every video endpoint needs an account, like the web. */
    data object SignInRequired : VideoLoad

    data class Failed(
        val error: AppError,
    ) : VideoLoad

    data class Ready(
        val video: OpenedVideo,
        val startSeconds: Int,
    ) : VideoLoad
}

sealed interface SubtitleLoad {
    data object Loading : SubtitleLoad

    /** The server is preparing the tracks in the background; the video can already play. */
    data object Preparing : SubtitleLoad

    data class Failed(
        val error: AppError,
    ) : SubtitleLoad

    data object Ready : SubtitleLoad
}

data class WordCardState(
    /** The word or phrase looked up, without punctuation. */
    val word: String,
    val isLoading: Boolean = true,
    val info: VideoWordInfo? = null,
    /** The word is known but not its Vietnamese meaning, which is still being asked for. */
    val isMeaningLoading: Boolean = false,
    /** The sentence it was tapped in, to pick the words around it. */
    val line: TranscriptLine? = null,
    val selection: IntRange = IntRange.EMPTY,
    val error: AppError? = null,
    val save: WordSaveState = WordSaveState.IDLE,
)

data class VideoWatchUiState(
    val title: String = "",
    val video: VideoLoad = VideoLoad.Loading,
    val subtitles: SubtitleLoad = SubtitleLoad.Loading,
    val lines: List<TranscriptLine> = emptyList(),
    val activeIndex: Int = -1,
    val isPlaying: Boolean = false,
    val showTranslation: Boolean = true,
    /** The video has no Vietnamese track, so the translation switch is hidden. */
    val hasTranslation: Boolean = false,
    /** A seek for the player to carry out; cleared once it has. */
    val pendingSeekSeconds: Double? = null,
    /** To play or pause after seeking; cleared together with [pendingSeekSeconds]. */
    val pendingCue: PlayerCue? = null,
    val exercise: ExerciseState = ExerciseState(),
    val wordCard: WordCardState? = null,
    /** YouTube refused to play the video in the app (IFrame error code). */
    val playerErrorCode: Int? = null,
)

@HiltViewModel
class VideoWatchViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val videoRepository: VideoRepository,
        private val sessionRepository: SessionRepository,
        private val wordSaver: WordSaver,
        @param:ApplicationScope private val applicationScope: CoroutineScope,
    ) : ViewModel() {
        private val videoId: String =
            checkNotNull(savedStateHandle[VideoWatchDestination.ARG_VIDEO_ID])

        private val _uiState =
            MutableStateFlow(
                VideoWatchUiState(
                    title =
                        savedStateHandle[VideoWatchDestination.ARG_TITLE] ?: "",
                ),
            )
        val uiState: StateFlow<VideoWatchUiState> = _uiState.asStateFlow()

        private var subtitleJob: Job? = null
        private var wordJob: Job? = null
        private var sourceCode: String? = null

        private var positionSeconds = 0.0
        private var durationSeconds = 0.0
        private var lastSavedPosition = -1.0

        private var wordLevels: Map<String, String> = emptyMap()

        /** The practised sentence is being heard, so the player has to stop at its end. */
        private var isStopArmed = false

        /** The line being heard slowly while reading; the next one goes back to the normal speed. */
        private var slowLineIndex: Int? = null

        init {
            load()
        }

        fun onRetry() = load()

        fun onRetrySubtitles() {
            val code = sourceCode ?: return load()
            loadSubtitles(code)
        }

        fun onToggleTranslation() =
            _uiState.update { it.copy(showTranslation = !it.showTranslation) }

        /** The player's clock, a few times a second while it plays. */
        fun onPlaybackTime(
            position: Double,
            duration: Double,
        ) {
            positionSeconds = position
            if (duration > 0) durationSeconds = duration
            val state = _uiState.value
            val index = state.lines.activeIndexAt(position)
            if (index != state.activeIndex) _uiState.update { it.copy(activeIndex = index) }
            if (state.isPlaying) stopAtSentenceEnd(state, position)
            slowLineIndex?.let { if (index > it) endSlowLine(state.isPlaying) }
            if (state.isPlaying &&
                abs(position - lastSavedPosition) >= PROGRESS_SAVE_STEP_SECONDS
            ) {
                saveProgress()
            }
        }

        fun onPlayingChange(playing: Boolean) {
            if (_uiState.value.isPlaying == playing) return
            _uiState.update { it.copy(isPlaying = playing) }
            if (!playing) saveProgress()
        }

        fun onPlayerError(code: Int) {
            if (_uiState.value.playerErrorCode == null && code in UnplayableCodes) {
                viewModelScope.launch { videoRepository.reportUnplayable(videoId, code) }
            }
            _uiState.update {
                // Nothing to listen to: only the transcript is left.
                it.copy(
                    playerErrorCode = code,
                    isPlaying = false,
                    exercise = it.exercise.copy(mode = ReaderMode.READ),
                )
            }
        }

        fun onLineClick(index: Int) {
            val line = _uiState.value.lines.getOrNull(index) ?: return
            seekTo(line.start)
        }

        /** Back to the start of the current line, or to the line before when it has only just started. */
        fun onReplayLine() {
            val state = _uiState.value
            val line =
                state.lines.getOrNull(state.activeIndex) ?: state.lines.firstOrNull() ?: return
            val target =
                if (positionSeconds - line.start < REPLAY_GRACE_SECONDS) {
                    state.lines.getOrNull(line.index - 1) ?: line
                } else {
                    line
                }
            seekTo(target.start)
            if (slowLineIndex != null) endSlowLine(state.isPlaying)
        }

        /** The current line again from its start, slowly. */
        fun onSlowLine() {
            val state = _uiState.value
            val line =
                state.lines.getOrNull(state.activeIndex) ?: state.lines.firstOrNull() ?: return
            slowLineIndex = line.index
            seekTo(line.start)
            cue(PlayerCue(play = true, rate = SLOW_RATE))
        }

        private fun endSlowLine(isPlaying: Boolean) {
            slowLineIndex = null
            cue(PlayerCue(play = isPlaying))
        }

        fun onNextLine() {
            val state = _uiState.value
            state.lines.getOrNull(state.activeIndex + 1)?.let { seekTo(it.start) }
        }

        fun onSeekHandled() =
            _uiState.update {
                it.copy(pendingSeekSeconds = null, pendingCue = null)
            }

        fun onModeSelect(mode: ReaderMode) {
            val state = _uiState.value
            if (mode == state.exercise.mode) return
            slowLineIndex = null
            val exercise =
                state.exercise.start(mode, state.lines, wordLevels, state.activeIndex)
            _uiState.update { it.copy(exercise = exercise) }
            if (exercise.isActive) onListen() else cue(PlayerCue(play = state.isPlaying))
        }

        /** Plays the practised sentence from its start; the player stops at its end. */
        fun onListen(slow: Boolean = false) {
            val state = _uiState.value
            val line = state.lines.getOrNull(state.exercise.index) ?: return
            isStopArmed = false
            seekTo(line.start)
            cue(PlayerCue(play = true, rate = if (slow) SLOW_RATE else 1.0))
        }

        fun onPreviousSentence() = goToSentence(_uiState.value.exercise.previousIndex)

        fun onNextSentence() = goToSentence(_uiState.value.exercise.nextIndex)

        fun onBlankChange(
            blank: Int,
            text: String,
        ) = updateExercise { it.withClozeTurn(it.clozeTurn.type(blank, text)) }

        fun onRewriteChange(text: String) =
            updateExercise { it.withRewriteTurn(it.rewriteTurn.copy(typed = text)) }

        fun onCheck() =
            updateExercise { exercise ->
                val line = _uiState.value.lines[exercise.index]
                when (exercise.mode) {
                    ReaderMode.READ -> exercise
                    ReaderMode.CLOZE ->
                        exercise.withClozeTurn(
                            exercise.clozeTurn.check(line, exercise.currentBlanks),
                        )
                    ReaderMode.REWRITE ->
                        exercise.withRewriteTurn(exercise.rewriteTurn.check(line.spokenWords()))
                }
            }

        /** Shows one more word of the sentence to write. */
        fun onHint() =
            updateExercise {
                val answer = _uiState.value.lines[it.index].spokenWords()
                it.withRewriteTurn(it.rewriteTurn.hint(answer))
            }

        fun onReveal() =
            updateExercise {
                when (it.mode) {
                    ReaderMode.READ -> it
                    ReaderMode.CLOZE -> it.withClozeTurn(it.clozeTurn.reveal(it.currentBlanks))
                    ReaderMode.REWRITE -> it.withRewriteTurn(it.rewriteTurn.reveal())
                }
            }

        fun onRetrySentence() {
            updateExercise {
                when (it.mode) {
                    ReaderMode.READ -> it
                    ReaderMode.CLOZE ->
                        it.withClozeTurn(ClozeTurn(round = it.clozeTurn.round + 1))
                    ReaderMode.REWRITE ->
                        it.withRewriteTurn(RewriteTurn(round = it.rewriteTurn.round + 1))
                }
            }
            onListen()
        }

        fun onWordClick(
            lineIndex: Int,
            position: Int,
        ) {
            val line = _uiState.value.lines.getOrNull(lineIndex) ?: return
            lookUp(line, position..position)
        }

        /** Another word of the sentence was tapped in the card: neighbours are looked up as one phrase. */
        fun onCardWordClick(position: Int) {
            val card = _uiState.value.wordCard ?: return
            val line = card.line ?: return
            val selection = card.selection.tapWord(position)
            if (selection != card.selection) lookUp(line, selection)
        }

        fun onRetryWord() {
            val card = _uiState.value.wordCard ?: return
            card.line?.let { lookUp(it, card.selection) }
        }

        /** Puts the word or phrase of the card into the learner's word book. */
        fun onSaveWord() {
            val card = _uiState.value.wordCard ?: return
            val info = card.info ?: return
            if (card.save == WordSaveState.SAVING || card.save == WordSaveState.SAVED) return
            updateWordCard { it.copy(save = WordSaveState.SAVING) }
            viewModelScope.launch {
                val isSaved =
                    wordSaver.save(
                        LookedUpWord(
                            word = info.word.ifBlank { card.word },
                            phonetic = info.ipa.ifBlank { null },
                            meaningVi = info.meaning,
                            definitionEn = info.definitions.firstOrNull()?.definition,
                            example = card.line?.words?.joinToString(" "),
                        ),
                        WordOrigin.VIDEO,
                    )
                updateWordCard {
                    when {
                        it.word != card.word -> it
                        isSaved -> it.copy(save = WordSaveState.SAVED)
                        else -> it.copy(save = WordSaveState.FAILED)
                    }
                }
            }
        }

        fun onWordCardDismiss() {
            wordJob?.cancel()
            _uiState.update { it.copy(wordCard = null) }
        }

        /** Leaving the screen: the last position is saved even though this view model is going away. */
        override fun onCleared() {
            if (_uiState.value.video is VideoLoad.Ready && durationSeconds > 0) {
                val position = positionSeconds
                val duration = durationSeconds
                applicationScope.launch {
                    videoRepository.saveWatchProgress(
                        videoId,
                        position,
                        duration,
                    )
                }
            }
            super.onCleared()
        }

        private fun lookUp(
            line: TranscriptLine,
            selection: IntRange,
        ) {
            val text = line.phraseAt(selection)
            if (text.isEmpty()) return
            wordJob?.cancel()
            _uiState.update {
                it.copy(
                    wordCard = WordCardState(word = text, line = line, selection = selection),
                )
            }
            wordJob =
                viewModelScope.launch {
                    if (' ' in text) {
                        delay(PHRASE_LOOKUP_DELAY_MILLIS)
                        showLookup(videoRepository.getPhraseInfo(text))
                    } else {
                        lookUpWord(text)
                    }
                }
        }

        private suspend fun lookUpWord(word: String) {
            val result = videoRepository.getWordInfo(word)
            val needsMeaning = result is AppResult.Success && result.data.meaning.isBlank()
            showLookup(result, isMeaningLoading = needsMeaning)
            if (!needsMeaning) return
            // The free dictionaries have no meaning: ask once more with AI, like the web.
            val gloss = (videoRepository.getPhraseInfo(word) as? AppResult.Success)?.data
            updateWordCard { card ->
                card.copy(
                    isMeaningLoading = false,
                    info = card.info?.copy(meaning = gloss?.meaning.orEmpty()),
                )
            }
        }

        private fun showLookup(
            result: AppResult<VideoWordInfo>,
            isMeaningLoading: Boolean = false,
        ) = updateWordCard { card ->
            when (result) {
                is AppResult.Success ->
                    card.copy(
                        isLoading = false,
                        info = result.data,
                        isMeaningLoading = isMeaningLoading,
                    )
                is AppResult.Failure -> card.copy(isLoading = false, error = result.error)
            }
        }

        private fun updateWordCard(change: (WordCardState) -> WordCardState) =
            _uiState.update { it.copy(wordCard = it.wordCard?.let(change)) }

        private fun updateExercise(change: (ExerciseState) -> ExerciseState) {
            val state = _uiState.value
            if (!state.exercise.isActive || state.exercise.index !in state.lines.indices) return
            _uiState.update { it.copy(exercise = change(it.exercise)) }
        }

        private fun goToSentence(index: Int?) {
            if (index == null) return
            updateExercise { it.copy(index = index) }
            onListen()
        }

        private fun cue(cue: PlayerCue) = _uiState.update { it.copy(pendingCue = cue) }

        /** Right after a replay the player may still report its old position, past the end: that is ignored. */
        private fun stopAtSentenceEnd(
            state: VideoWatchUiState,
            position: Double,
        ) {
            val index = state.exercise.index
            if (!state.exercise.isActive || index !in state.lines.indices) return
            if (position < state.lines.stopSecondsAt(index)) {
                isStopArmed = true
            } else if (isStopArmed) {
                isStopArmed = false
                cue(PlayerCue(play = false))
            }
        }

        private fun seekTo(seconds: Double) {
            positionSeconds = seconds
            _uiState.update {
                it.copy(pendingSeekSeconds = seconds, activeIndex = it.lines.activeIndexAt(seconds))
            }
        }

        private fun saveProgress() {
            if (_uiState.value.video !is VideoLoad.Ready || durationSeconds <= 0) return
            if (abs(positionSeconds - lastSavedPosition) < 1.0) return
            lastSavedPosition = positionSeconds
            val position = positionSeconds
            val duration = durationSeconds
            viewModelScope.launch { videoRepository.saveWatchProgress(videoId, position, duration) }
        }

        private fun load() {
            subtitleJob?.cancel()
            _uiState.update {
                it.copy(
                    video = VideoLoad.Loading,
                    subtitles = SubtitleLoad.Loading,
                    playerErrorCode = null,
                )
            }
            viewModelScope.launch {
                val session =
                    sessionRepository.session
                        .filterIsInstance<SessionState.Ready>()
                        .first()
                if (!session.isSignedIn) {
                    _uiState.update { it.copy(video = VideoLoad.SignInRequired) }
                    return@launch
                }
                val progress = async { videoRepository.getWatchProgress() }
                when (val opened = videoRepository.openVideo(videoId)) {
                    is AppResult.Failure ->
                        _uiState.update {
                            it.copy(
                                video = VideoLoad.Failed(opened.error),
                            )
                        }
                    is AppResult.Success -> {
                        val video = opened.data
                        // Progress is a nicety: without it the video simply starts from the beginning.
                        val saved =
                            (progress.await() as? AppResult.Success)?.data?.firstOrNull {
                                it.videoId ==
                                    video.videoId
                            }
                        val start = saved.resumeSeconds()
                        positionSeconds = start.toDouble()
                        lastSavedPosition = positionSeconds
                        durationSeconds = video.durationSeconds.toDouble()
                        _uiState.update {
                            it.copy(
                                title = video.title.ifBlank { it.title },
                                video = VideoLoad.Ready(video, start),
                            )
                        }
                        val code = video.sourceLanguage()
                        sourceCode = code
                        if (code == null) {
                            _uiState.update {
                                it.copy(
                                    subtitles =
                                        SubtitleLoad.Failed(
                                            AppError.Server(CODE_NO_ENGLISH, status = 404),
                                        ),
                                )
                            }
                        } else {
                            loadSubtitles(code)
                        }
                    }
                }
            }
        }

        private fun loadSubtitles(code: String) {
            subtitleJob?.cancel()
            _uiState.update { it.copy(subtitles = SubtitleLoad.Loading) }
            subtitleJob =
                viewModelScope.launch {
                    var waited = 0L
                    var attempt = 0
                    while (true) {
                        when (
                            val result =
                                videoRepository.getSubtitles(
                                    videoId,
                                    listOf(code, VIETNAMESE_CODE),
                                )
                        ) {
                            is AppResult.Failure -> {
                                _uiState.update {
                                    it.copy(
                                        subtitles = SubtitleLoad.Failed(result.error),
                                    )
                                }
                                return@launch
                            }
                            is AppResult.Success ->
                                when (val fetch = result.data) {
                                    is SubtitleFetch.Ready -> {
                                        val source = fetch.subtitles.cues[code].orEmpty()
                                        val translation =
                                            fetch.subtitles.cues[VIETNAMESE_CODE]
                                                .orEmpty()
                                        val lines = buildTranscript(source, translation)
                                        wordLevels = fetch.subtitles.levels
                                        _uiState.update {
                                            it.copy(
                                                subtitles = SubtitleLoad.Ready,
                                                lines = lines,
                                                exercise = ExerciseState(),
                                                hasTranslation =
                                                    lines.any { line ->
                                                        line.translation !=
                                                            null
                                                    },
                                                activeIndex =
                                                    lines.activeIndexAt(
                                                        positionSeconds,
                                                    ),
                                            )
                                        }
                                        return@launch
                                    }
                                    is SubtitleFetch.Processing -> {
                                        _uiState.update {
                                            it.copy(
                                                subtitles = SubtitleLoad.Preparing,
                                            )
                                        }
                                        val pause =
                                            maxOf(
                                                fetch.retryAfterSeconds * MILLIS_PER_SECOND,
                                                SubtitlePollDelaysMillis[
                                                    minOf(
                                                        attempt,
                                                        SubtitlePollDelaysMillis.lastIndex,
                                                    ),
                                                ],
                                            )
                                        if (waited + pause > SUBTITLES_MAX_WAIT_MILLIS) {
                                            _uiState.update {
                                                it.copy(
                                                    subtitles =
                                                        SubtitleLoad.Failed(
                                                            AppError.Server(
                                                                CODE_SUBTITLES_TIMEOUT,
                                                                status = 0,
                                                            ),
                                                        ),
                                                )
                                            }
                                            return@launch
                                        }
                                        delay(pause)
                                        waited += pause
                                        attempt++
                                    }
                                }
                        }
                    }
                }
        }

        private companion object {
            const val MILLIS_PER_SECOND = 1_000L
            const val SLOW_RATE = 0.75
        }
    }
