package com.toeicspace.android.feature.exam.presentation

import androidx.annotation.StringRes
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError

/** True for a server error with this upper-case code (codes are normalised by `safeApiCall`). */
internal fun AppError.isServerCode(code: String): Boolean =
    this is AppError.Server && this.code == code

/**
 * Learner message of an attempt-flow error (codes of the Assessment `ErrorCodes`), or null when the
 * shared error states already say it well.
 */
@StringRes
internal fun AppError.examMessageRes(): Int? {
    val server = this as? AppError.Server ?: return null
    return when (server.code) {
        "ANSWER_LOCKED" -> R.string.exam_error_answer_locked
        "ATTEMPT_TIME_UP" -> R.string.exam_error_time_up
        "ATTEMPT_NOT_ACTIVE" -> R.string.exam_error_not_active
        "ATTEMPT_NOT_COMPLETED" -> R.string.exam_error_not_completed
        "ASSIGNMENT_RETAKE_REQUIRES_LAUNCH" -> R.string.exam_error_assignment_retake
        "CHECK_NOT_ALLOWED" -> R.string.exam_error_check_not_allowed
        "NOTHING_TO_PRACTICE" -> R.string.exam_error_nothing_to_practice
        "STALE_START_GENERATION", "CONCURRENCY_CONFLICT" -> R.string.exam_error_changed
        "ANSWER_REVISION_CONFLICT", "MUTATION_CONFLICT" -> R.string.exam_error_revision
        "MEDIA_PRESERVATION_FAILED" -> R.string.exam_error_media
        "ATTEMPT_UNAVAILABLE" -> R.string.exam_error_unavailable
        "FORBIDDEN" -> R.string.exam_error_forbidden
        else -> null
    }
}

/** Snackbar text of any error: the attempt-flow message, else a generic one per kind. */
@StringRes
internal fun AppError.examSnackbarRes(): Int =
    examMessageRes() ?: when (this) {
        AppError.Network -> R.string.common_error_network
        AppError.ServerUnreachable -> R.string.common_error_server_unreachable
        is AppError.Server -> if (status >= SERVER_ERROR) R.string.common_error_server else UNKNOWN
        else -> UNKNOWN
    }

private val UNKNOWN = R.string.common_error_unknown

private const val SERVER_ERROR = 500
