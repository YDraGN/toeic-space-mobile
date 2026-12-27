package com.toeicspace.android.feature.news.presentation.dictation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.di.ApplicationScope
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.dictation.domain.DictationAudio
import com.toeicspace.android.feature.news.domain.DICTATION_INPUT_MAX
import com.toeicspace.android.feature.news.domain.DeviceVoice
import com.toeicspace.android.feature.news.domain.NewsDictationRecord
import com.toeicspace.android.feature.news.domain.NewsRepository
import com.toeicspace.android.feature.news.domain.NewsSentence
import com.toeicspace.android.feature.news.navigation.NewsDictationDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class NewsDictationUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val isSignedIn: Boolean = false,
    val sentences: List<NewsSentence> = emptyList(),
    /** Progress by sentence id. */
    val records: Map<String, NewsDictationRecord> = emptyMap(),
    /** The saved progress did not load; the sentences still work. */
    val progressFailed: Boolean = false,
    val index: Int = 0,
    val typed: String = "",
    val isPlaying: Boolean = false,
    val audioFailed: Boolean = false,
    val isChecking: Boolean = false,
    val checkError: AppError? = null,
    val showSummary: Boolean = false,
    val isRestarting: Boolean = false,
    val restartError: AppError? = null,
) {
    val current: NewsSentence? get() = sentences.getOrNull(index)
    val record: NewsDictationRecord
        get() = current?.let { records[it.id] } ?: NewsDictationRecord()
    val passedCount: Int get() = sentences.count { records[it.id]?.passed == true }
    val unaidedCount: Int
        get() = sentences.count { records[it.id]?.let { r -> r.passed && r.unaided } == true }
    val allPassed: Boolean get() = sentences.isNotEmpty() && passedCount == sentences.size
    val isEmpty: Boolean get() = !isLoading && error == null && sentences.isEmpty()
    val canCheck: Boolean
        get() = current != null && !record.passed && !isChecking && typed.isNotBlank()
}

/**
 * Dictation of one article like the web's "Nghe chép": listen to a sentence, write it, the server
 * grades it. A learner's progress lives on the server, a guest's on this device until they sign in.
 */
@HiltViewModel
class NewsDictationViewModel
    @Inject
    constructor(
        private val savedStateHandle: SavedStateHandle,
        private val newsRepository: NewsRepository,
        private val sessionRepository: SessionRepository,
        audio: DictationAudio,
        voice: DeviceVoice,
        @param:ApplicationScope private val applicationScope: CoroutineScope,
    ) : ViewModel() {
        private val slug: String =
            checkNotNull(savedStateHandle[NewsDictationDestination.ARG_SLUG])

        private val _uiState = MutableStateFlow(NewsDictationUiState())
        val uiState: StateFlow<NewsDictationUiState> = _uiState.asStateFlow()

        private val player =
            NewsSentencePlayer(audio, voice, viewModelScope) {
                _uiState.update { it.copy(audioFailed = true) }
            }

        /** Text not accepted yet, by sentence id. Survives process death. */
        private val drafts: HashMap<String, String> =
            HashMap(savedStateHandle.get<HashMap<String, String>>(KEY_DRAFTS).orEmpty())

        private var isVisible = false

        /** A sentence opened while the screen was away plays when it comes back. */
        private var playWhenVisible = false

        init {
            viewModelScope.launch {
                player.isPlaying.collect { playing ->
                    _uiState.update { it.copy(isPlaying = playing) }
                }
            }
            load()
        }

        fun onRetry() {
            if (!_uiState.value.isLoading) load()
        }

        private fun load() {
            _uiState.update { it.copy(isLoading = true, error = null) }
            viewModelScope.launch {
                val signedIn =
                    sessionRepository.session
                        .filterIsInstance<SessionState.Ready>()
                        .first()
                        .isSignedIn
                val progressCall = async { loadProgress(signedIn) }
                val article =
                    // The last answer only: the sentences must not change under the learner.
                    when (val result = newsRepository.getArticle(slug).last()) {
                        is AppResult.Success -> result.data.data
                        is AppResult.Failure -> {
                            progressCall.cancel()
                            _uiState.update { it.copy(isLoading = false, error = result.error) }
                            return@launch
                        }
                    }
                val progress = progressCall.await()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isSignedIn = signedIn,
                        sentences = article.paragraphs.flatMap { p -> p.sentences },
                        records = progress.orEmpty(),
                        progressFailed = progress == null,
                    )
                }
                openFirst()
            }
        }

        /** Null when a signed-in learner's progress could not be loaded. */
        private suspend fun loadProgress(signedIn: Boolean): Map<String, NewsDictationRecord>? {
            if (!signedIn) return newsRepository.guestDictation(slug)
            newsRepository.mergeGuestReadings()
            return when (val result = newsRepository.openArticle(slug)) {
                is AppResult.Success -> result.data.dictation
                is AppResult.Failure -> null
            }
        }

        /** The sentence open before recreation, else the first one still to write. */
        private fun openFirst() {
            val state = _uiState.value
            if (state.sentences.isEmpty()) return
            val savedId = savedStateHandle.get<String>(KEY_SENTENCE)
            val saved = state.sentences.indexOfFirst { it.id == savedId }
            when {
                saved >= 0 -> openSentence(saved)
                state.allPassed -> _uiState.update { it.copy(showSummary = true) }
                else -> openSentence(state.nextPending(from = -1))
            }
        }

        fun onRetryProgress() {
            _uiState.update { it.copy(progressFailed = false) }
            viewModelScope.launch {
                val loaded = loadProgress(signedIn = _uiState.value.isSignedIn)
                _uiState.update { state ->
                    if (loaded == null) return@update state.copy(progressFailed = true)
                    // What was written meanwhile is newer, but a sentence passed before stays passed.
                    val newer = state.records.filterKeys { loaded[it]?.passed != true }
                    state.copy(records = loaded + newer)
                }
            }
        }

        fun onScreenStarted() {
            isVisible = true
            if (playWhenVisible) play(NORMAL_SPEED)
        }

        fun onScreenStopped() {
            isVisible = false
            player.stop()
        }

        private fun openSentence(index: Int) {
            val sentence = _uiState.value.sentences.getOrNull(index) ?: return
            savedStateHandle[KEY_SENTENCE] = sentence.id
            _uiState.update {
                it.copy(
                    index = index,
                    typed = drafts[sentence.id] ?: it.records[sentence.id]?.input.orEmpty(),
                    checkError = null,
                    showSummary = false,
                )
            }
            play(NORMAL_SPEED)
        }

        fun onPlay() = play(NORMAL_SPEED)

        fun onPlaySlow() = play(SLOW_SPEED)

        private fun play(speed: Float) {
            val sentence = _uiState.value.current ?: return
            playWhenVisible = !isVisible
            if (!isVisible) return
            _uiState.update { it.copy(audioFailed = false) }
            player.play(sentence.text, newsRepository.speechUrl(sentence.text), speed)
        }

        fun onTypedChange(text: String) {
            val state = _uiState.value
            val sentence = state.current ?: return
            if (state.record.passed) return
            val typed = text.take(DICTATION_INPUT_MAX)
            _uiState.update { it.copy(typed = typed) }
            drafts[sentence.id] = typed
            saveDrafts()
        }

        private fun saveDrafts() {
            savedStateHandle[KEY_DRAFTS] = HashMap(drafts)
        }

        fun onCheck() {
            val state = _uiState.value
            val sentence = state.current ?: return
            if (!state.canCheck) return
            val text = state.typed
            _uiState.update { it.copy(isChecking = true, checkError = null) }
            viewModelScope.launch {
                val result =
                    newsRepository.checkDictation(slug, sentence.id, text, state.record.revealed)
                when (result) {
                    is AppResult.Failure ->
                        _uiState.update {
                            it.copy(
                                isChecking = false,
                                // The learner may have moved on to another sentence.
                                checkError = result.error.takeIf { _ -> it.current == sentence },
                            )
                        }
                    is AppResult.Success -> {
                        val grade = result.data
                        val before = _uiState.value.records[sentence.id] ?: NewsDictationRecord()
                        val record = before.afterAttempt(text, grade)
                        _uiState.update {
                            it.copy(
                                isChecking = false,
                                records = it.records + (sentence.id to record),
                            )
                        }
                        if (record.passed) {
                            drafts.remove(sentence.id)
                            saveDrafts()
                        }
                        // An expired token is graded as a guest: save the attempt with a call that
                        // renews the session.
                        if (!state.isSignedIn || !grade.recorded) save(sentence.id, record)
                    }
                }
            }
        }

        /** Opens the answer. The sentence still has to be written, and no longer counts as unaided. */
        fun onReveal() {
            val state = _uiState.value
            val sentence = state.current ?: return
            if (state.record.passed || state.record.revealed || state.isChecking) return
            val record = state.record.copy(revealed = true)
            _uiState.update { it.copy(records = it.records + (sentence.id to record)) }
            save(sentence.id, record)
        }

        private fun save(
            sentenceId: String,
            record: NewsDictationRecord,
        ) {
            if (_uiState.value.isSignedIn) {
                applicationScope.launch {
                    newsRepository.saveDictation(slug, mapOf(sentenceId to record))
                }
            } else {
                saveForGuest(_uiState.value.records)
            }
        }

        private fun saveForGuest(records: Map<String, NewsDictationRecord>) {
            viewModelScope.launch {
                withContext(NonCancellable) { newsRepository.saveGuestDictation(slug, records) }
            }
        }

        fun onPreviousSentence() = openSentence(_uiState.value.index - 1)

        fun onNextSentence() = openSentence(_uiState.value.index + 1)

        /** After a passed sentence: the next one still to write, or the summary. */
        fun onContinue() {
            val state = _uiState.value
            if (state.allPassed) showSummary() else openSentence(state.nextPending(state.index))
        }

        private fun showSummary() {
            player.stop()
            playWhenVisible = false
            savedStateHandle.remove<String>(KEY_SENTENCE)
            _uiState.update { it.copy(showSummary = true, restartError = null) }
        }

        fun onReview() = openSentence(0)

        /** Forgets the article's dictation progress and starts at the first sentence. */
        fun onRestart() {
            val state = _uiState.value
            if (state.isRestarting) return
            _uiState.update { it.copy(isRestarting = true, restartError = null) }
            viewModelScope.launch {
                if (state.isSignedIn) {
                    val result = newsRepository.saveDictation(slug, emptyMap(), reset = true)
                    if (result is AppResult.Failure) {
                        _uiState.update {
                            it.copy(isRestarting = false, restartError = result.error)
                        }
                        return@launch
                    }
                } else {
                    saveForGuest(emptyMap())
                }
                drafts.clear()
                saveDrafts()
                _uiState.update { it.copy(isRestarting = false, records = emptyMap()) }
                openSentence(0)
            }
        }

        override fun onCleared() = player.release()

        internal companion object {
            /** The web's reading speed in this mode, and the slowest one it offers. */
            const val NORMAL_SPEED = 0.9f
            const val SLOW_SPEED = 0.75f

            private const val KEY_SENTENCE = "news_dictation_sentence"
            private const val KEY_DRAFTS = "news_dictation_drafts"
        }
    }

/** The first sentence not passed after [from], wrapping around; 0 when every one is passed. */
private fun NewsDictationUiState.nextPending(from: Int): Int {
    val order = (from + 1..sentences.lastIndex) + (0..from)
    return order.firstOrNull { records[sentences[it].id]?.passed != true } ?: 0
}
