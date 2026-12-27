package com.toeicspace.android.core.data

import android.database.SQLException
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.Loaded
import com.toeicspace.android.core.common.map
import com.toeicspace.android.core.common.toStaleError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

private val GoneStatuses = setOf(403, 404, 410)

/** The server answered that the content is no longer there for this reader. */
private val AppError.isGone: Boolean
    get() = this is AppError.Server && status in GoneStatuses

/**
 * Emits the copy on this device at once, when there is one, then the server's answer:
 * - success: the new data, after [save];
 * - content removed (403, 404, 410): the failure, after [discard], so a copy never outlives it;
 * - any other failure: the copy again, marked stale, or the failure when there is no copy.
 *
 * A broken or full database only costs the offline copy, never the online screen.
 */
internal fun <T : Any> offlineFirst(
    read: suspend () -> T?,
    fetch: suspend () -> AppResult<T>,
    save: suspend (T) -> Unit,
    discard: suspend () -> Unit,
): Flow<AppResult<Loaded<T>>> =
    flow {
        val saved = ignoringDatabaseErrors { read() }
        if (saved != null) emit(AppResult.Success(Loaded(saved, isRefreshing = true)))
        when (val result = fetch()) {
            is AppResult.Success -> {
                ignoringDatabaseErrors { save(result.data) }
                emit(AppResult.Success(Loaded(result.data)))
            }
            is AppResult.Failure ->
                when {
                    result.error.isGone -> {
                        ignoringDatabaseErrors { discard() }
                        emit(result)
                    }
                    saved != null ->
                        emit(
                            AppResult.Success(
                                Loaded(saved, staleError = result.error.toStaleError()),
                            ),
                        )
                    else -> emit(result)
                }
        }
    }

/** Maps the data of every emission of [offlineFirst]. */
internal fun <T, R> Flow<AppResult<Loaded<T>>>.mapData(
    transform: (T) -> R,
): Flow<AppResult<Loaded<R>>> = map { result -> result.map { it.map(transform) } }

/** Null when the database cannot be used right now: disk full, file damaged. */
internal suspend fun <T> ignoringDatabaseErrors(block: suspend () -> T): T? =
    try {
        block()
    } catch (_: SQLException) {
        null
    }
