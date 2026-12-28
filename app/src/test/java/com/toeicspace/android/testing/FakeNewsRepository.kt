package com.toeicspace.android.testing

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.Loaded
import com.toeicspace.android.core.common.map
import com.toeicspace.android.feature.news.domain.LocalReaderMode
import com.toeicspace.android.feature.news.domain.NewsArticle
import com.toeicspace.android.feature.news.domain.NewsArticleSummary
import com.toeicspace.android.feature.news.domain.NewsDictationGrade
import com.toeicspace.android.feature.news.domain.NewsDictationRecord
import com.toeicspace.android.feature.news.domain.NewsFilter
import com.toeicspace.android.feature.news.domain.NewsMergeResult
import com.toeicspace.android.feature.news.domain.NewsPage
import com.toeicspace.android.feature.news.domain.NewsParagraph
import com.toeicspace.android.feature.news.domain.NewsProgress
import com.toeicspace.android.feature.news.domain.NewsReaderSettings
import com.toeicspace.android.feature.news.domain.NewsReadingMode
import com.toeicspace.android.feature.news.domain.NewsReadingState
import com.toeicspace.android.feature.news.domain.NewsRepository
import com.toeicspace.android.feature.news.domain.NewsSentence
import com.toeicspace.android.feature.news.domain.NewsVocabularyItem
import com.toeicspace.android.feature.news.domain.ReaderLook
import com.toeicspace.android.feature.news.domain.WordLookup
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow

fun testNewsSummary(slug: String) =
    NewsArticleSummary(
        slug = slug,
        titleEn = "Title $slug",
        titleVi = "Tiêu đề $slug",
        summaryVi = null,
        sourceName = "VOA",
        publishedAt = null,
        stage = null,
        topic = null,
        minutes = 2,
        wordCount = 300,
        coverUrl = null,
        coverAlt = null,
        featured = false,
        done = false,
        readingSeconds = null,
    )

fun testNewsArticle(slug: String) =
    NewsArticle(
        slug = slug,
        titleEn = "Title $slug",
        titleVi = "Tiêu đề $slug",
        summaryVi = null,
        stage = null,
        topic = null,
        minutes = 2,
        wordCount = 300,
        sourceName = "VOA",
        sourceUrl = "https://example.org",
        author = null,
        publishedAt = null,
        attribution = "",
        coverUrl = null,
        coverAlt = null,
        coverCredit = null,
        paragraphs =
            listOf(
                NewsParagraph(
                    "p1",
                    listOf(NewsSentence("p1s1", "Workers rest.", "Công nhân nghỉ.")),
                ),
            ),
        vocabulary =
            listOf(
                NewsVocabularyItem("workers", "/ˈwɜːkərz/", "n", "công nhân", "easy"),
            ),
    )

fun testReadingState(
    slug: String,
    done: Boolean = false,
    readingSeconds: Int = 0,
    settings: NewsReaderSettings? = null,
    settingsUpdatedAt: java.time.Instant? = null,
) = NewsReadingState(slug, done, readingSeconds, settings, settingsUpdatedAt)

/** Serves [articles] in pages of [pageSize] and records every signed-in call. */
class FakeNewsRepository(
    var articles: List<NewsArticleSummary> = (1..5).map { testNewsSummary("a$it") },
    private val pageSize: Int = 2,
) : NewsRepository {
    override val progressChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    var failure: AppError? = null
    var failOnPage: Int? = null
    var article: AppResult<NewsArticle> = AppResult.Success(testNewsArticle("a1"))

    /** Copies on the device: the open article, and the ones the list falls back to. */
    var savedArticle: NewsArticle? = null
    var opened: List<NewsArticleSummary> = emptyList()
    var lookup: AppResult<WordLookup> =
        AppResult.Success(
            WordLookup("workers", "worker", "/ˈwɜːkər/", null, "công nhân", null, null, null),
        )
    var openResult: AppResult<NewsReadingState> = AppResult.Success(testReadingState("a1"))
    var completeResult: AppResult<NewsReadingState> =
        AppResult.Success(
            testReadingState("a1", done = true),
        )
    var progress: Map<String, NewsProgress> = emptyMap()
    var localMode: LocalReaderMode? = null

    val requestedFilters = mutableListOf<NewsFilter>()
    val requestedPages = mutableListOf<Int>()
    val lookups = mutableListOf<Pair<String, String?>>()
    val stateUpdates = mutableListOf<Pair<Int?, NewsReaderSettings?>>()
    val guestRecords = mutableListOf<Triple<String, Int, Boolean>>()

    /** Grades served in order; the last one repeats. */
    val grades = mutableListOf<AppResult<NewsDictationGrade>>()
    val checks = mutableListOf<Triple<String, String, Boolean>>()
    var guestDictation: Map<String, NewsDictationRecord> = emptyMap()
    var saveDictationResult: AppResult<NewsReadingState> = AppResult.Success(testReadingState("a1"))
    val savedDictations = mutableListOf<Pair<Map<String, NewsDictationRecord>, Boolean>>()
    val savedKnownWords = mutableListOf<Set<String>>()
    var stateFailure: AppError? = null
    var openCount = 0
    var completeCount = 0
    var mergeCount = 0

    override suspend fun getArticles(
        filter: NewsFilter,
        page: Int,
        pageSize: Int,
    ): AppResult<NewsPage> {
        requestedFilters += filter
        requestedPages += page
        failure?.let { return AppResult.Failure(it) }
        if (failOnPage == page) return AppResult.Failure(AppError.Network)
        val size = this.pageSize
        val items = articles.drop((page - 1) * size).take(size)
        return AppResult.Success(
            NewsPage(
                items = items,
                total = articles.size,
                page = page,
                pageSize = size,
                doneCount = 1,
                readingCount = 0,
            ),
        )
    }

    override fun getArticle(slug: String): Flow<AppResult<Loaded<NewsArticle>>> =
        flow {
            savedArticle?.let { emit(AppResult.Success(Loaded(it, isRefreshing = true))) }
            val stale = savedArticle?.takeIf { article == AppResult.Failure(AppError.Network) }
            emit(
                if (stale != null) {
                    AppResult.Success(Loaded(stale, staleError = AppError.Network))
                } else {
                    article.map { Loaded(it) }
                },
            )
        }

    override suspend fun openedArticles(filter: NewsFilter): List<NewsArticleSummary> = opened

    override suspend fun lookupWord(
        text: String,
        context: String?,
    ): AppResult<WordLookup> {
        lookups += text to context
        return lookup
    }

    override suspend fun openArticle(slug: String): AppResult<NewsReadingState> {
        openCount++
        return openResult
    }

    override suspend fun completeArticle(slug: String): AppResult<NewsReadingState> {
        completeCount++
        return completeResult
    }

    override suspend fun updateReadingState(
        slug: String,
        readingSeconds: Int?,
        settings: NewsReaderSettings?,
        knownWords: Set<String>?,
    ): AppResult<NewsReadingState> {
        stateFailure?.let { return AppResult.Failure(it) }
        knownWords?.let { savedKnownWords += it }
        stateUpdates += readingSeconds to settings
        return AppResult.Success(
            testReadingState(slug, readingSeconds = readingSeconds ?: 0, settings = settings),
        )
    }

    override suspend fun knownProgress(): Map<String, NewsProgress> = progress

    override suspend fun recordGuestReading(
        slug: String,
        readingSeconds: Int,
        completed: Boolean,
    ) {
        guestRecords += Triple(slug, readingSeconds, completed)
    }

    override suspend fun checkDictation(
        slug: String,
        sentenceId: String,
        text: String,
        revealed: Boolean,
    ): AppResult<NewsDictationGrade> {
        checks += Triple(sentenceId, text, revealed)
        return if (grades.size > 1) grades.removeAt(0) else grades.first()
    }

    override suspend fun saveDictation(
        slug: String,
        records: Map<String, NewsDictationRecord>,
        reset: Boolean,
    ): AppResult<NewsReadingState> {
        savedDictations += records to reset
        return saveDictationResult
    }

    override suspend fun guestDictation(slug: String): Map<String, NewsDictationRecord> =
        guestDictation

    override suspend fun saveGuestDictation(
        slug: String,
        records: Map<String, NewsDictationRecord>,
    ) {
        guestDictation = records
    }

    override fun speechUrl(text: String): String? =
        "https://speech.test/$text".takeIf { text.length <= 200 }

    override suspend fun mergeGuestReadings(): AppResult<NewsMergeResult?> {
        mergeCount++
        return AppResult.Success(null)
    }

    override suspend fun localReaderMode(): LocalReaderMode? = localMode

    override suspend fun setLocalReaderMode(mode: NewsReadingMode) {
        localMode =
            LocalReaderMode(mode, updatedAtMillis = 1, look = localMode?.look ?: ReaderLook())
    }

    override suspend fun setLocalReaderLook(look: ReaderLook) {
        localMode =
            LocalReaderMode(
                mode = localMode?.mode ?: NewsReadingMode.BILINGUAL,
                updatedAtMillis = 1,
                look = look,
            )
    }
}
