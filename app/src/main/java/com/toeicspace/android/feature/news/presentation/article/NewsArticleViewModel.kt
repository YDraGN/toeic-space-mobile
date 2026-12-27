package com.toeicspace.android.feature.news.presentation.article

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.di.ApplicationScope
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.news.domain.NewsArticle
import com.toeicspace.android.feature.news.domain.NewsReaderSettings
import com.toeicspace.android.feature.news.domain.NewsReadingMode
import com.toeicspace.android.feature.news.domain.NewsReadingState
import com.toeicspace.android.feature.news.domain.NewsRepository
import com.toeicspace.android.feature.news.domain.NewsVocabularyItem
import com.toeicspace.android.feature.news.domain.ReaderLook
import com.toeicspace.android.feature.news.domain.WordLookup
import com.toeicspace.android.feature.news.navigation.NewsArticleDestination
import com.toeicspace.android.feature.vocabulary.domain.LibraryLimits
import com.toeicspace.android.feature.vocabulary.domain.LibraryLookup
import com.toeicspace.android.feature.vocabulary.domain.LibraryRepository
import com.toeicspace.android.feature.vocabulary.domain.PartOfSpeech
import com.toeicspace.android.feature.vocabulary.domain.WordDraft
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The reading clock is saved this often while reading, and again when the reader leaves. */
internal const val READING_SYNC_EVERY_SECONDS = 30
private const val CODE_WORD_EXISTS = "CUSTOM_WORD_EXISTS"
private const val TICK_MILLIS = 1_000L

/** The bottom sheet of a tapped word. */
data class WordLookupUiState(
    val word: String,
    val context: String?,
    val isLoading: Boolean = true,
    val result: WordLookup? = null,
    /** The article's prepared entry for this word, shown when the lookup has nothing better. */
    val vocabulary: NewsVocabularyItem? = null,
    val error: AppError? = null,
    val save: WordSaveState = WordSaveState.IDLE,
)

/** Putting the looked-up word into the learner's word book. */
enum class WordSaveState { IDLE, SAVING, SAVED, FAILED }

data class NewsArticleUiState(
    val article: NewsArticle? = null,
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val mode: NewsReadingMode = NewsReadingMode.BILINGUAL,
    val look: ReaderLook = ReaderLook(),
    /** Words of the article's list the learner marked as known; they lose their underline. */
    val knownWords: Set<String> = emptySet(),
    val isSignedIn: Boolean = false,
    val done: Boolean = false,
    val readingSeconds: Int = 0,
    /** Marking the article read failed; the end card offers a retry. */
    val completeFailed: Boolean = false,
    val lookup: WordLookupUiState? = null,
)

@HiltViewModel
class NewsArticleViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val newsRepository: NewsRepository,
        private val sessionRepository: SessionRepository,
        private val libraryRepository: LibraryRepository,
        @param:ApplicationScope private val applicationScope: CoroutineScope,
    ) : ViewModel() {
        private val slug: String = checkNotNull(savedStateHandle[NewsArticleDestination.ARG_SLUG])

        private val _uiState = MutableStateFlow(NewsArticleUiState())
        val uiState: StateFlow<NewsArticleUiState> = _uiState.asStateFlow()

        /** The learner's server settings, sent back whole when the mode changes (PUT replaces them). */
        private var serverSettings: NewsReaderSettings? = null

        @Volatile private var syncedSeconds = 0
        private var clockJob: Job? = null
        private var lookupJob: Job? = null
        private var completing = false

        init {
            viewModelScope.launch {
                val session =
                    sessionRepository.session
                        .filterIsInstance<SessionState.Ready>()
                        .first()
                val localMode = newsRepository.localReaderMode()
                _uiState.update {
                    it.copy(
                        isSignedIn = session.isSignedIn,
                        mode = localMode?.mode ?: it.mode,
                        look = localMode?.look ?: it.look,
                    )
                }
                if (session.isSignedIn) {
                    launch { openOnServer(localModeAt = localMode?.updatedAtMillis ?: 0) }
                } else {
                    newsRepository.knownProgress()[slug]?.let { progress ->
                        syncedSeconds = progress.readingSeconds
                        _uiState.update {
                            it.copy(done = progress.done, readingSeconds = progress.readingSeconds)
                        }
                    }
                }
                loadArticle()
            }
        }

        fun onRetry() {
            if (_uiState.value.isLoading) return
            viewModelScope.launch { loadArticle() }
        }

        fun onModeSelect(mode: NewsReadingMode) {
            if (_uiState.value.mode == mode) return
            _uiState.update { it.copy(mode = mode) }
            viewModelScope.launch {
                newsRepository.setLocalReaderMode(mode)
                // Vietnamese only exists in the app; the server keeps the last mode it knows.
                mode.apiName?.let { apiName -> saveSettings { copy(mode = apiName) } }
            }
        }

        fun onLookChange(look: ReaderLook) {
            val previous = _uiState.value.look
            if (previous == look) return
            _uiState.update { it.copy(look = look) }
            viewModelScope.launch {
                newsRepository.setLocalReaderLook(look)
                if (previous.copy(style = look.style) != look) {
                    saveSettings {
                        copy(dark = look.isDark ?: dark, fontSize = look.fontSize)
                    }
                }
            }
        }

        private suspend fun saveSettings(change: NewsReaderSettings.() -> NewsReaderSettings) {
            if (!_uiState.value.isSignedIn) return
            val settings = (serverSettings ?: NewsReaderSettings()).change()
            // Kept before the call, so two quick changes do not undo each other.
            serverSettings = settings
            val result =
                newsRepository.updateReadingState(slug, readingSeconds = null, settings = settings)
            if (result is AppResult.Success && serverSettings == settings) {
                serverSettings = result.data.settings ?: settings
            }
        }

        /** Marks a word of the article's list as known, or takes the mark back. */
        fun onToggleKnown(word: String) {
            if (!_uiState.value.isSignedIn) return
            val before = _uiState.value.knownWords
            val known = if (word in before) before - word else before + word
            _uiState.update { it.copy(knownWords = known) }
            viewModelScope.launch {
                val result =
                    newsRepository.updateReadingState(
                        slug,
                        readingSeconds = null,
                        settings = null,
                        knownWords = known,
                    )
                if (result is AppResult.Failure) {
                    _uiState.update { it.copy(knownWords = before) }
                }
            }
        }

        /** Saves the looked-up word: a roadmap word by its id, any other as a private word. */
        fun onSaveWord() {
            val lookup = _uiState.value.lookup ?: return
            if (lookup.save == WordSaveState.SAVING || lookup.save == WordSaveState.SAVED) return
            updateLookup(lookup.word) { it.copy(save = WordSaveState.SAVING) }
            viewModelScope.launch {
                val found = (libraryRepository.lookup(lookup.word) as? AppResult.Success)?.data
                val officialId = found?.officialWordId
                val result =
                    when {
                        found?.isAlreadySaved == true -> null
                        officialId != null -> libraryRepository.saveWord(officialId)
                        else -> libraryRepository.addCustomWord(lookup.toDraft(found))
                    }
                val exists =
                    ((result as? AppResult.Failure)?.error as? AppError.Server)?.code ==
                        CODE_WORD_EXISTS
                val isSaved = result !is AppResult.Failure || exists
                updateLookup(lookup.word) {
                    it.copy(save = if (isSaved) WordSaveState.SAVED else WordSaveState.FAILED)
                }
            }
        }

        private fun WordLookupUiState.toDraft(found: LibraryLookup?) =
            WordDraft(
                headword = (found?.headword ?: result?.headword ?: word),
                phonetic = found?.phonetic ?: result?.phonetic ?: vocabulary?.ipa,
                partOfSpeech = found?.partOfSpeech ?: PartOfSpeech.OTHER,
                meaningVi =
                    (found?.meaningVi ?: result?.meaningVi ?: vocabulary?.meaning)
                        .orEmpty()
                        .take(LibraryLimits.MEANING),
                definitionEn = found?.definitionEn ?: result?.definitionEn,
                example = (context ?: found?.example)?.take(LibraryLimits.EXAMPLE),
                exampleVi = found?.exampleVi.takeIf { context == null },
                folderId = null,
            )

        private fun updateLookup(
            word: String,
            change: (WordLookupUiState) -> WordLookupUiState,
        ) = _uiState.update { state ->
            state.copy(lookup = state.lookup?.let { if (it.word == word) change(it) else it })
        }

        /** The reader is on screen: the clock runs. */
        fun onReadingResumed() {
            if (clockJob?.isActive == true) return
            clockJob =
                viewModelScope.launch {
                    while (true) {
                        delay(TICK_MILLIS)
                        if (_uiState.value.article == null) continue
                        val seconds = _uiState.value.readingSeconds + 1
                        _uiState.update { it.copy(readingSeconds = seconds) }
                        if (seconds % READING_SYNC_EVERY_SECONDS == 0) saveReadingTime()
                    }
                }
        }

        /**
         * The reader left the screen (another screen, background, back): stop and save the clock.
         * The save outlives this ViewModel, which is cleared right after Back.
         */
        fun onReadingPaused() {
            clockJob?.cancel()
            clockJob = null
            applicationScope.launch { saveReadingTime() }
        }

        /** The end of the article came into view. */
        fun onReachedEnd() {
            val state = _uiState.value
            if (state.article == null || state.done || completing) return
            completing = true
            viewModelScope.launch {
                if (state.isSignedIn) {
                    when (val result = newsRepository.completeArticle(slug)) {
                        is AppResult.Success ->
                            _uiState.update {
                                it.copy(
                                    done = true,
                                    completeFailed = false,
                                )
                            }
                        is AppResult.Failure -> _uiState.update { it.copy(completeFailed = true) }
                    }
                } else {
                    newsRepository.recordGuestReading(
                        slug,
                        _uiState.value.readingSeconds,
                        completed = true,
                    )
                    _uiState.update { it.copy(done = true) }
                }
                completing = false
            }
        }

        fun onRetryComplete() {
            _uiState.update { it.copy(completeFailed = false) }
            onReachedEnd()
        }

        fun onWordClick(
            word: String,
            context: String?,
        ) {
            val cleaned = word.trim().trim('\'', '’', '-')
            if (cleaned.isEmpty()) return
            val vocabulary =
                _uiState.value.article
                    ?.vocabulary
                    ?.firstOrNull { it.word.equals(cleaned, ignoreCase = true) }
            _uiState.update {
                it.copy(
                    lookup =
                        WordLookupUiState(
                            word = cleaned,
                            context = context,
                            vocabulary = vocabulary,
                        ),
                )
            }
            lookUp(cleaned, context)
        }

        fun onLookupRetry() {
            val lookup = _uiState.value.lookup ?: return
            _uiState.update { it.copy(lookup = lookup.copy(isLoading = true, error = null)) }
            lookUp(lookup.word, lookup.context)
        }

        fun onLookupDismiss() {
            lookupJob?.cancel()
            _uiState.update { it.copy(lookup = null) }
        }

        private fun lookUp(
            word: String,
            context: String?,
        ) {
            lookupJob?.cancel()
            lookupJob =
                viewModelScope.launch {
                    val result = newsRepository.lookupWord(word, context)
                    _uiState.update { state ->
                        val lookup = state.lookup?.takeIf { it.word == word } ?: return@update state
                        state.copy(
                            lookup =
                                when (result) {
                                    is AppResult.Success ->
                                        lookup.copy(
                                            isLoading = false,
                                            result = result.data,
                                        )
                                    is AppResult.Failure ->
                                        lookup.copy(
                                            isLoading = false,
                                            error = result.error,
                                        )
                                },
                        )
                    }
                }
        }

        private suspend fun loadArticle() {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = newsRepository.getArticle(slug)) {
                is AppResult.Success ->
                    _uiState.update {
                        it.copy(
                            article = result.data,
                            isLoading = false,
                        )
                    }
                is AppResult.Failure ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = result.error,
                        )
                    }
            }
        }

        /**
         * Signed in: merge what was read as a guest on this device, then record the open. Reading
         * does not wait for this; a failure only means the clock starts from this device's count.
         */
        private suspend fun openOnServer(localModeAt: Long) {
            newsRepository.mergeGuestReadings()
            val result = newsRepository.openArticle(slug)
            if (result is AppResult.Success) applyServerState(result.data, localModeAt)
        }

        private fun applyServerState(
            state: NewsReadingState,
            localModeAt: Long,
        ) {
            serverSettings = state.settings
            syncedSeconds = maxOf(syncedSeconds, state.readingSeconds)
            // The newer choice wins: the web's mode when it was set after this device's.
            val newer =
                state.settings?.takeIf {
                    (state.settingsUpdatedAt?.toEpochMilli() ?: 0) > localModeAt
                }
            _uiState.update {
                it.copy(
                    done = it.done || state.done,
                    readingSeconds = maxOf(it.readingSeconds, state.readingSeconds),
                    mode = NewsReadingMode.fromApi(newer?.mode) ?: it.mode,
                    look =
                        it.look.copy(
                            isDark = newer?.dark ?: it.look.isDark,
                            fontSize = newer?.fontSize ?: it.look.fontSize,
                        ),
                    knownWords = state.knownWords,
                )
            }
        }

        private suspend fun saveReadingTime() {
            val state = _uiState.value
            val seconds = state.readingSeconds
            if (state.article == null || seconds <= syncedSeconds) return
            if (state.isSignedIn) {
                val result =
                    newsRepository.updateReadingState(
                        slug,
                        readingSeconds = seconds,
                        settings = null,
                    )
                if (result is AppResult.Success) {
                    syncedSeconds =
                        maxOf(seconds, result.data.readingSeconds)
                }
            } else {
                newsRepository.recordGuestReading(slug, seconds, completed = state.done)
                syncedSeconds = seconds
            }
        }
    }
