package com.toeicspace.android.feature.news.domain

import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.Loaded
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow

/**
 * Bilingual news ("Báo song ngữ"). Reading is open to everyone; the signed-in calls ([openArticle],
 * [completeArticle], [updateReadingState], [mergeGuestReadings]) need an account. A guest's progress
 * stays on this device until they sign in.
 */
interface NewsRepository {
    /** [knownProgress] changed: an article was read further or to its end. */
    val progressChanges: SharedFlow<Unit>

    suspend fun getArticles(
        filter: NewsFilter,
        page: Int,
        pageSize: Int = DEFAULT_PAGE_SIZE,
    ): AppResult<NewsPage>

    /**
     * Emits the copy saved on this device at once, when there is one, then the server's answer,
     * and ends. When the server cannot answer it emits the copy again as stale
     * ([Loaded.staleError]), or fails when there is none. An unpublished or unknown slug fails
     * with a 404 server error, and its copy is deleted.
     */
    fun getArticle(slug: String): Flow<AppResult<Loaded<NewsArticle>>>

    /**
     * The articles this reader opened on this device that match [filter], last opened first: what
     * can still be read when the list cannot be loaded.
     */
    suspend fun openedArticles(filter: NewsFilter): List<NewsArticleSummary>

    suspend fun lookupWord(
        text: String,
        context: String?,
    ): AppResult<WordLookup>

    /** Signed in: records the first open and returns the learner's state and settings. */
    suspend fun openArticle(slug: String): AppResult<NewsReadingState>

    /** Signed in: marks the article read (the first completion time is kept). */
    suspend fun completeArticle(slug: String): AppResult<NewsReadingState>

    /** Signed in: the reading clock only grows; [settings] and [knownWords] replace theirs. */
    suspend fun updateReadingState(
        slug: String,
        readingSeconds: Int?,
        settings: NewsReaderSettings?,
        knownWords: Set<String>? = null,
    ): AppResult<NewsReadingState>

    /**
     * Progress this device knows about, by slug: a guest's saved progress plus what the server
     * returned this session (so a list shows an article as read right after finishing it).
     */
    suspend fun knownProgress(): Map<String, NewsProgress>

    /** Guest: keeps the larger reading clock and completion for [slug] on this device. */
    suspend fun recordGuestReading(
        slug: String,
        readingSeconds: Int,
        completed: Boolean,
    )

    /** Grades one sentence on the server; a signed-in learner's attempt is recorded there. */
    suspend fun checkDictation(
        slug: String,
        sentenceId: String,
        text: String,
        revealed: Boolean,
    ): AppResult<NewsDictationGrade>

    /**
     * Signed in: merges [records] (by sentence id) into the stored dictation progress, whose flags
     * only move forward; [reset] forgets the stored progress of the article first.
     */
    suspend fun saveDictation(
        slug: String,
        records: Map<String, NewsDictationRecord>,
        reset: Boolean = false,
    ): AppResult<NewsReadingState>

    /** Guest: the dictation progress of [slug] on this device, by sentence id. */
    suspend fun guestDictation(slug: String): Map<String, NewsDictationRecord>

    /** Guest: replaces the dictation progress of [slug] on this device. */
    suspend fun saveGuestDictation(
        slug: String,
        records: Map<String, NewsDictationRecord>,
    )

    /** The server's neural speech of [text], or null when it is longer than the server reads. */
    fun speechUrl(text: String): String?

    /**
     * Signed in: sends the guest progress of this device to `me/merge` and forgets it locally on
     * success. Nothing to merge is a success with null.
     */
    suspend fun mergeGuestReadings(): AppResult<NewsMergeResult?>

    suspend fun localReaderMode(): LocalReaderMode?

    suspend fun setLocalReaderMode(mode: NewsReadingMode)

    suspend fun setLocalReaderLook(look: ReaderLook)

    companion object {
        const val DEFAULT_PAGE_SIZE = 20

        /** `POST me/merge` takes 1 to 300 articles. */
        const val MAX_MERGE_ITEMS = 300
    }
}
