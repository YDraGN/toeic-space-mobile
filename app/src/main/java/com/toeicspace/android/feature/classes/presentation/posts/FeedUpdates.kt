package com.toeicspace.android.feature.classes.presentation.posts

import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.classes.domain.ClassPostRepository
import com.toeicspace.android.feature.classes.domain.FeedSignal
import com.toeicspace.android.feature.classes.domain.PostPage
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.produceIn
import kotlin.time.Duration.Companion.milliseconds

/** The same window as the web app. */
private val BURST_WINDOW = 300.milliseconds

/**
 * Collects signals that come close together, each kind once, so a burst costs one reread. What comes
 * while the last burst is being handled waits for the next one.
 */
internal fun Flow<FeedSignal>.inBursts(): Flow<Set<FeedSignal>> =
    flow {
        coroutineScope {
            val signals = this@inBursts.produceIn(this)
            for (first in signals) {
                val burst = linkedSetOf(first)
                delay(BURST_WINDOW)
                while (true) burst += signals.tryReceive().getOrNull() ?: break
                emit(burst)
            }
        }
    }

/**
 * Reads the pages behind [known] again. New items push old ones to the next page, so one more page
 * is read when something is missing, or when [known] was the whole list.
 */
internal suspend fun <T> rereadPages(
    known: List<T>,
    hadMore: Boolean,
    id: (T) -> String,
    read: suspend (page: Int) -> AppResult<PostPage<T>>,
): AppResult<PostPage<T>> {
    val size = ClassPostRepository.PAGE_SIZE
    val pages = ((known.size + size - 1) / size).coerceAtLeast(1)
    val missing = known.mapTo(mutableSetOf(), id)
    var items = emptyList<T>()
    var page = 1
    while (true) {
        when (val result = read(page)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> {
                items = (items + result.data.items).distinctBy(id)
                missing -= result.data.items.mapTo(mutableSetOf(), id)
                val needsMore = page < pages || page == pages && (!hadMore || missing.isNotEmpty())
                if (!result.data.hasMore || !needsMore) {
                    return AppResult.Success(PostPage(items, result.data.hasMore))
                }
                page++
            }
        }
    }
}
