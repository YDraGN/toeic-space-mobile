package com.toeicspace.android.feature.classes.data.repository

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * How long a class screen waits for one load before it gives up. OkHttp only bounds each connect
 * and read, so a host that never answers (a stopped gateway behind a firewall, a wrong LAN address)
 * could keep the spinner going for a minute or more across retries and pages.
 */
internal val CLASS_LOAD_TIMEOUT: Duration = 15.seconds

/**
 * Runs [block] and fails with [AppError.ServerUnreachable] when it takes longer than [timeout]. The
 * timeout cancels the coroutine, which cancels the Retrofit call underneath. It counts wall-clock
 * time on the IO dispatcher, so a test's virtual clock cannot end a real request early.
 */
internal suspend fun <T> withLoadTimeout(
    timeout: Duration,
    block: suspend () -> AppResult<T>,
): AppResult<T> =
    withContext(Dispatchers.IO) { withTimeoutOrNull(timeout) { block() } }
        ?: AppResult.Failure(AppError.ServerUnreachable)
