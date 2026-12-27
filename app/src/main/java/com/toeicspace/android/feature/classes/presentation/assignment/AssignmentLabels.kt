package com.toeicspace.android.feature.classes.presentation.assignment

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.feature.classes.domain.AssignmentAvailability
import com.toeicspace.android.feature.classes.domain.AssignmentKind
import com.toeicspace.android.feature.classes.domain.ClassAssignment
import com.toeicspace.android.feature.classes.domain.FileProblem
import com.toeicspace.android.feature.classes.presentation.components.classMessageRes
import com.toeicspace.android.feature.classes.presentation.components.sessionShortDayText
import com.toeicspace.android.feature.classes.presentation.components.sessionTimeText
import java.text.NumberFormat
import java.time.Instant
import java.util.Locale

private val Vietnamese: Locale = Locale.forLanguageTag("vi-VN")
private const val SCORE_DECIMALS = 2

/** What the student has to know first about an assignment, as one pill. */
internal enum class AssignmentState(
    @param:StringRes val labelRes: Int,
) {
    TODO(R.string.assignment_state_todo),
    OVERDUE(R.string.assignment_state_overdue),
    NOT_YET_OPEN(R.string.assignment_state_not_yet_open),
    CLOSED(R.string.assignment_state_closed),
    SUBMITTED(R.string.assignment_state_submitted),
}

internal val AssignmentState.tone: TagTone
    @Composable @ReadOnlyComposable
    get() =
        when (this) {
            AssignmentState.TODO -> PeachTone
            AssignmentState.OVERDUE, AssignmentState.CLOSED -> BlushTone
            AssignmentState.NOT_YET_OPEN -> SkyTone
            AssignmentState.SUBMITTED -> MintTone
        }

internal fun ClassAssignment.stateAt(now: Instant): AssignmentState =
    when {
        hasSubmitted -> AssignmentState.SUBMITTED
        availability == AssignmentAvailability.CLOSED -> AssignmentState.CLOSED
        availability == AssignmentAvailability.NOT_YET_OPEN -> AssignmentState.NOT_YET_OPEN
        isOverdue(now) -> AssignmentState.OVERDUE
        else -> AssignmentState.TODO
    }

@get:StringRes
internal val AssignmentKind.labelRes: Int
    get() =
        when (this) {
            AssignmentKind.TEST -> R.string.assignment_kind_test
            AssignmentKind.PRACTICE_SET -> R.string.assignment_kind_practice
            AssignmentKind.FILE -> R.string.assignment_kind_file
        }

@get:DrawableRes
internal val AssignmentKind.iconRes: Int
    get() =
        when (this) {
            AssignmentKind.TEST -> R.drawable.ic_file_text
            AssignmentKind.PRACTICE_SET -> R.drawable.ic_target
            AssignmentKind.FILE -> R.drawable.ic_pencil
        }

internal val AssignmentKind.tone: TagTone
    @Composable @ReadOnlyComposable
    get() =
        when (this) {
            AssignmentKind.TEST -> SkyTone
            AssignmentKind.PRACTICE_SET -> MintTone
            AssignmentKind.FILE -> LilacTone
        }

/** "Đề thi · 200 câu · 120 phút", or just "Nộp tệp". */
@Composable
internal fun ClassAssignment.formatText(): String {
    val kindText = stringResource(kind.labelRes)
    return if (kind == AssignmentKind.FILE) {
        kindText
    } else {
        stringResource(
            R.string.assignment_value_assessment,
            kindText,
            questionCount,
            durationMinutes,
        )
    }
}

/** "23:59, 28/12/2026". */
@Composable
internal fun Instant.momentText(): String =
    stringResource(R.string.assignment_value_moment, sessionTimeText(), sessionShortDayText())

@Composable
internal fun ClassAssignment.deadlineText(): String =
    when {
        availability == AssignmentAvailability.NOT_YET_OPEN ->
            stringResource(R.string.assignment_value_opens, availableFrom.momentText())
        dueAt != null -> stringResource(R.string.assignment_value_due, dueAt.momentText())
        else -> stringResource(R.string.assignment_value_no_due)
    }

/** At most two decimals, none when whole: "8,5", "10". */
internal fun Double.scoreText(): String =
    NumberFormat
        .getNumberInstance(Vietnamese)
        .apply { maximumFractionDigits = SCORE_DECIMALS }
        .format(this)

/** "Đã dùng 1 lượt · còn 2 lượt". */
@Composable
internal fun turnsText(
    used: Int,
    remaining: Int?,
): String =
    if (remaining == null) {
        stringResource(R.string.assignment_value_turns_unlimited, used)
    } else {
        stringResource(R.string.assignment_value_turns, used, remaining)
    }

@StringRes
private fun FileProblem.messageRes(): Int =
    when (this) {
        FileProblem.UNSUPPORTED -> R.string.assignment_error_file_type
        FileProblem.EMPTY -> R.string.assignment_error_file_empty
        FileProblem.TOO_LARGE -> R.string.assignment_error_file_size
    }

@StringRes
internal fun AssignmentMessage.textRes(): Int =
    when (this) {
        AssignmentMessage.Uploaded -> R.string.assignment_msg_uploaded
        AssignmentMessage.Submitted -> R.string.assignment_msg_submitted
        AssignmentMessage.UnreadableFile -> R.string.assignment_error_file_unreadable
        AssignmentMessage.CannotOpenFile -> R.string.assignment_error_no_viewer
        is AssignmentMessage.InvalidFile -> problem.messageRes()
        is AssignmentMessage.Failed -> error.assignmentMessageRes()
    }

/** Wording follows the web app; codes come from Classroom, in upper case. */
@StringRes
internal fun AppError.assignmentMessageRes(): Int =
    when (this) {
        is AppError.Server ->
            when (code) {
                "ASSIGNMENT_NOT_FOUND" -> R.string.assignment_error_not_found
                "ASSIGNMENT_NOT_OPEN" -> R.string.assignment_error_not_open
                "ASSIGNMENT_CLOSED" -> R.string.assignment_error_closed
                "ASSIGNMENT_ATTEMPT_LIMIT_REACHED",
                "ASSIGNMENT_SUBMISSION_LIMIT_REACHED",
                -> R.string.assignment_error_no_turns
                "INVALID_ASSIGNMENT_FILE" -> R.string.assignment_error_file_type
                "ASSIGNMENT_FILE_LIMIT" -> R.string.assignment_error_file_limit
                "ASSIGNMENT_FILE_NOT_FOUND" -> R.string.assignment_error_file_missing
                "ASSIGNMENT_SOURCE_UNAVAILABLE" -> R.string.assignment_error_source
                else ->
                    if (status == HTTP_TOO_LARGE) {
                        R.string.assignment_error_file_size
                    } else {
                        R.string.assignment_error_action
                    }
            }
        is AppError.Validation, AppError.Unknown -> R.string.assignment_error_action
        else -> classMessageRes()
    }

private const val HTTP_TOO_LARGE = 413
