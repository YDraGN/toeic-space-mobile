package com.toeicspace.android.feature.news.data.repository

import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.Clock
import com.toeicspace.android.core.common.Loaded
import com.toeicspace.android.core.common.map
import com.toeicspace.android.core.data.ignoringDatabaseErrors
import com.toeicspace.android.core.data.mapData
import com.toeicspace.android.core.data.offlineFirst
import com.toeicspace.android.core.database.NewsDao
import com.toeicspace.android.core.database.OfflineOwner
import com.toeicspace.android.core.network.safeApiCall
import com.toeicspace.android.feature.news.data.local.NewsLocalStore
import com.toeicspace.android.feature.news.data.local.toDto
import com.toeicspace.android.feature.news.data.local.toEntity
import com.toeicspace.android.feature.news.data.remote.CheckDictationRequestDto
import com.toeicspace.android.feature.news.data.remote.MAX_READING_SECONDS
import com.toeicspace.android.feature.news.data.remote.NewsApiService
import com.toeicspace.android.feature.news.data.remote.NewsLookupRequestDto
import com.toeicspace.android.feature.news.data.remote.NewsMergeRequestDto
import com.toeicspace.android.feature.news.data.remote.UpdateReadingStateRequestDto
import com.toeicspace.android.feature.news.data.remote.toDomain
import com.toeicspace.android.feature.news.data.remote.toDto
import com.toeicspace.android.feature.news.domain.GuestReading
import com.toeicspace.android.feature.news.domain.LocalReaderMode
import com.toeicspace.android.feature.news.domain.NewsArticle
import com.toeicspace.android.feature.news.domain.NewsArticleSummary
import com.toeicspace.android.feature.news.domain.NewsDictationGrade
import com.toeicspace.android.feature.news.domain.NewsDictationRecord
import com.toeicspace.android.feature.news.domain.NewsFilter
import com.toeicspace.android.feature.news.domain.NewsMergeResult
import com.toeicspace.android.feature.news.domain.NewsPage
import com.toeicspace.android.feature.news.domain.NewsProgress
import com.toeicspace.android.feature.news.domain.NewsReaderSettings
import com.toeicspace.android.feature.news.domain.NewsReadingMode
import com.toeicspace.android.feature.news.domain.NewsReadingState
import com.toeicspace.android.feature.news.domain.NewsRepository
import com.toeicspace.android.feature.news.domain.ReaderLook
import com.toeicspace.android.feature.news.domain.WordLookup
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Named

/** Backend limits of `POST lookup` (LookupWordQuery). */
private const val LOOKUP_TEXT_MAX = 200
private const val LOOKUP_CONTEXT_MAX = 500

/** Backend limit of `q` (GetNewsArticlesQuery.MaxQueryLength). */
private const val SEARCH_MAX = 80

/** Backend limit of `GET speech` (SpeechVoices.MaxTextLength). */
private const val SPEECH_TEXT_MAX = 200
private const val SPEECH_PATH = "/content/api/v1/speech?text="
private val Whitespace = Regex("\\s+")

/** Articles kept per reader, last opened first; well under 1 MB of text in all. */
internal const val MAX_OPENED_ARTICLES = 50

/** Named binding of the API base URL, so tests can point covers at the mock server. */
const val NEWS_BASE_URL = "news_base_url"

/**
 * Reads the news from the network. Opened articles are saved in [newsDao], per reader, so they can
 * be read again offline; a guest's progress is kept in [localStore].
 */
internal class NewsRepositoryImpl
    @Inject
    constructor(
        private val api: NewsApiService,
        private val localStore: NewsLocalStore,
        private val newsDao: NewsDao,
        private val owner: OfflineOwner,
        private val clock: Clock,
        private val json: Json,
        @param:Named(NEWS_BASE_URL) private val baseUrl: String,
    ) : NewsRepository {
        private val sessionProgress = ConcurrentHashMap<String, NewsProgress>()
        private val _progressChanges =
            MutableSharedFlow<Unit>(
                extraBufferCapacity = 1,
                onBufferOverflow = BufferOverflow.DROP_OLDEST,
            )
        override val progressChanges: SharedFlow<Unit> = _progressChanges.asSharedFlow()
        private val mergeMutex = Mutex()
        private val guestMutex = Mutex()

        override suspend fun getArticles(
            filter: NewsFilter,
            page: Int,
            pageSize: Int,
        ): AppResult<NewsPage> =
            safeApiCall(json) {
                api.getArticles(
                    stage = filter.stage?.apiName,
                    topic = filter.topic?.apiName,
                    query =
                        filter.search
                            .trim()
                            .take(SEARCH_MAX)
                            .ifEmpty { null },
                    page = page,
                    pageSize = pageSize,
                )
            }.map { it.toDomain(baseUrl) }

        override fun getArticle(slug: String): Flow<AppResult<Loaded<NewsArticle>>> =
            flow {
                val ownerId = owner.currentId()
                emitAll(
                    offlineFirst(
                        read = {
                            newsDao.openedArticle(ownerId, slug)?.toDto(json)?.also {
                                newsDao.markArticleOpened(ownerId, slug, clock.nowMillis())
                            }
                        },
                        fetch = { safeApiCall(json) { api.getArticle(slug) } },
                        save = { article ->
                            // Signed out meanwhile: nobody's reading history gets this row.
                            if (owner.currentId() == ownerId) {
                                newsDao.saveOpenedArticle(
                                    article.toEntity(ownerId, clock.nowMillis(), json),
                                    keep = MAX_OPENED_ARTICLES,
                                )
                            }
                        },
                        discard = { newsDao.deleteOpenedArticle(ownerId, slug) },
                    ),
                )
            }.mapData { it.toDomain(baseUrl) }

        override suspend fun openedArticles(filter: NewsFilter): List<NewsArticleSummary> {
            val search = filter.search.trim()
            return ignoringDatabaseErrors { newsDao.openedArticles(owner.currentId()) }
                .orEmpty()
                .map { it.toDto().toDomain(baseUrl) }
                .filter { article ->
                    (filter.stage == null || article.stage == filter.stage) &&
                        (filter.topic == null || article.topic == filter.topic) &&
                        (
                            article.titleEn.contains(search, ignoreCase = true) ||
                                article.titleVi.contains(search, ignoreCase = true)
                        )
                }
        }

        override suspend fun lookupWord(
            text: String,
            context: String?,
        ): AppResult<WordLookup> =
            safeApiCall(json) {
                api.lookup(
                    NewsLookupRequestDto(
                        text = text.trim().take(LOOKUP_TEXT_MAX),
                        context = context?.trim()?.take(LOOKUP_CONTEXT_MAX)?.ifEmpty { null },
                    ),
                )
            }.map { it.toDomain() }

        override suspend fun openArticle(slug: String): AppResult<NewsReadingState> =
            safeApiCall(json) { api.openArticle(slug) }.map { remember(it.toDomain()) }

        override suspend fun completeArticle(slug: String): AppResult<NewsReadingState> =
            safeApiCall(json) { api.completeArticle(slug) }.map { remember(it.toDomain()) }

        override suspend fun updateReadingState(
            slug: String,
            readingSeconds: Int?,
            settings: NewsReaderSettings?,
            knownWords: Set<String>?,
        ): AppResult<NewsReadingState> =
            safeApiCall(json) {
                api.updateState(
                    slug,
                    UpdateReadingStateRequestDto(
                        readingSeconds = readingSeconds?.coerceIn(0, MAX_READING_SECONDS),
                        settings = settings?.toDto(),
                        knownWords = knownWords?.toList(),
                    ),
                )
            }.map { remember(it.toDomain()) }

        override suspend fun knownProgress(): Map<String, NewsProgress> {
            val guest =
                localStore.guestReadings().mapValues { (_, value) ->
                    NewsProgress(done = value.completed, readingSeconds = value.readingSeconds)
                }
            return guest + sessionProgress
        }

        private fun remember(state: NewsReadingState): NewsReadingState =
            state.also {
                sessionProgress[it.slug] =
                    NewsProgress(done = it.done, readingSeconds = it.readingSeconds)
                _progressChanges.tryEmit(Unit)
            }

        override suspend fun recordGuestReading(
            slug: String,
            readingSeconds: Int,
            completed: Boolean,
        ) {
            updateGuestReading(slug) {
                it.copy(
                    readingSeconds = maxOf(readingSeconds, it.readingSeconds),
                    completed = completed || it.completed,
                )
            }
            _progressChanges.tryEmit(Unit)
        }

        /** The reading clock and the dictation of one article are saved at the same moment. */
        private suspend fun updateGuestReading(
            slug: String,
            change: (GuestReading) -> GuestReading,
        ) = guestMutex.withLock {
            val stored =
                localStore.guestReadings()[slug]
                    ?: GuestReading(
                        slug,
                        readingSeconds = 0,
                        completed = false,
                        updatedAtMillis = 0,
                    )
            localStore.saveGuestReading(change(stored).copy(updatedAtMillis = clock.nowMillis()))
        }

        override suspend fun checkDictation(
            slug: String,
            sentenceId: String,
            text: String,
            revealed: Boolean,
        ): AppResult<NewsDictationGrade> =
            safeApiCall(json) {
                api.checkDictation(slug, CheckDictationRequestDto(sentenceId, text, revealed))
            }.map { it.toDomain() }

        override suspend fun saveDictation(
            slug: String,
            records: Map<String, NewsDictationRecord>,
            reset: Boolean,
        ): AppResult<NewsReadingState> =
            safeApiCall(json) {
                api.updateState(
                    slug,
                    UpdateReadingStateRequestDto(
                        dictation =
                            records
                                .takeIf { it.isNotEmpty() }
                                ?.mapValues { (_, record) -> record.toDto() },
                        resetDictation = true.takeIf { reset },
                    ),
                )
            }.map { remember(it.toDomain()) }

        override suspend fun guestDictation(slug: String): Map<String, NewsDictationRecord> =
            localStore.guestReadings()[slug]?.dictation.orEmpty()

        override suspend fun saveGuestDictation(
            slug: String,
            records: Map<String, NewsDictationRecord>,
        ) = updateGuestReading(slug) { it.copy(dictation = records) }

        override fun speechUrl(text: String): String? {
            val cleaned = text.trim().replace(Whitespace, " ")
            if (cleaned.isEmpty() || cleaned.length > SPEECH_TEXT_MAX) return null
            return baseUrl.trimEnd('/') + SPEECH_PATH + URLEncoder.encode(cleaned, "UTF-8")
        }

        override suspend fun mergeGuestReadings(): AppResult<NewsMergeResult?> =
            // The list and the reader can both ask at once after sign-in; one merge is enough.
            mergeMutex.withLock {
                val items =
                    localStore
                        .guestReadings()
                        .values
                        .sortedByDescending { it.updatedAtMillis }
                        .take(NewsRepository.MAX_MERGE_ITEMS)
                if (items.isEmpty()) return@withLock AppResult.Success(null)
                val result =
                    safeApiCall(json) {
                        api.mergeGuestReadings(NewsMergeRequestDto(items.map { it.toDto() }))
                    }.map { it.toDomain() }
                // Skipped slugs (unpublished since) are dropped too: retrying them would never succeed.
                if (result is AppResult.Success) {
                    localStore.removeGuestReadings(
                        items.map { it.slug },
                    )
                }
                result
            }

        override suspend fun localReaderMode(): LocalReaderMode? = localStore.readerMode()

        override suspend fun setLocalReaderMode(mode: NewsReadingMode) {
            saveLocalReader { copy(mode = mode) }
        }

        override suspend fun setLocalReaderLook(look: ReaderLook) {
            saveLocalReader { copy(look = look) }
        }

        private suspend fun saveLocalReader(change: LocalReaderMode.() -> LocalReaderMode) {
            val current = localStore.readerMode() ?: LocalReaderMode(NewsReadingMode.BILINGUAL, 0)
            localStore.saveReaderMode(current.change().copy(updatedAtMillis = clock.nowMillis()))
        }
    }
