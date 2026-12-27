package com.toeicspace.android.core.common

/**
 * Data from an offline-first read. It is one of three things:
 * - fresh from the server: both flags are off;
 * - the copy on this device, while the server is still being asked: [isRefreshing];
 * - the copy on this device, because the server could not answer: [staleError].
 */
data class Loaded<out T>(
    val data: T,
    val isRefreshing: Boolean = false,
    /** Only [AppError.Network] or [AppError.ServerUnreachable], the two the offline banner knows. */
    val staleError: AppError? = null,
)

inline fun <T, R> Loaded<T>.map(transform: (T) -> R): Loaded<R> =
    Loaded(transform(data), isRefreshing, staleError)

/** Why a saved copy is on screen: no connection, or a server that did not give an answer. */
fun AppError.toStaleError(): AppError =
    if (this == AppError.Network) this else AppError.ServerUnreachable
