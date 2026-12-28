package com.toeicspace.android.feature.classes.presentation.posts

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.feature.classes.domain.FileProblem
import com.toeicspace.android.feature.classes.domain.PostType
import com.toeicspace.android.feature.classes.presentation.components.classMessageRes

private const val HTTP_FORBIDDEN = 403
private const val HTTP_NOT_FOUND = 404
private const val HTTP_TOO_LARGE = 413

/** One-shot texts for the snackbar. */
sealed interface PostMessage {
    data object UnreadableFile : PostMessage

    data object CannotOpenFile : PostMessage

    data class InvalidFile(
        val problem: FileProblem,
    ) : PostMessage

    data class Failed(
        val error: AppError,
    ) : PostMessage
}

/** Finds the page after the loaded items when pages shift between two requests. */
internal class PostPaging(
    private val pageSize: Int,
) {
    /** The page that brought nothing new, so the next request goes past it. */
    private var emptyHandedPage = 0

    fun reset() {
        emptyHandedPage = 0
    }

    fun next(loaded: Int): Int =
        if (emptyHandedPage > 0) emptyHandedPage + 1 else loaded / pageSize + 1

    fun onLoaded(
        page: Int,
        broughtNew: Boolean,
    ) {
        emptyHandedPage = if (broughtNew) 0 else page
    }
}

@get:StringRes
internal val PostType.labelRes: Int
    get() =
        when (this) {
            PostType.ANNOUNCEMENT -> R.string.post_type_announcement
            PostType.DISCUSSION -> R.string.post_type_discussion
            PostType.ASSIGNMENT -> R.string.post_type_assignment
            PostType.MATERIAL -> R.string.post_type_material
            PostType.SESSION -> R.string.post_type_session
        }

internal val PostType.tone: TagTone
    @Composable @ReadOnlyComposable
    get() =
        when (this) {
            PostType.ANNOUNCEMENT -> PeachTone
            PostType.DISCUSSION, PostType.ASSIGNMENT -> SkyTone
            PostType.MATERIAL -> MintTone
            PostType.SESSION -> LilacTone
        }

@get:DrawableRes
internal val PostType.iconRes: Int
    get() =
        when (this) {
            PostType.ANNOUNCEMENT, PostType.DISCUSSION -> R.drawable.ic_message
            PostType.ASSIGNMENT -> R.drawable.ic_file_text
            PostType.MATERIAL -> R.drawable.ic_paperclip
            PostType.SESSION -> R.drawable.ic_calendar
        }

/**
 * Outside its development environments the backend leaves the whole feature out, so the address
 * itself is unknown; a missing class or post comes with a code.
 */
internal val AppError.isFeedClosed: Boolean
    get() = this is AppError.Server && status == HTTP_NOT_FOUND && code.isNullOrBlank()

internal val AppError.isPostGone: Boolean
    get() = this is AppError.Server && status == HTTP_NOT_FOUND

/** The class or the post was closed to this user, so a quiet reread must not hide it. */
internal val AppError.isAccessLost: Boolean
    get() = this is AppError.Server && (status == HTTP_NOT_FOUND || status == HTTP_FORBIDDEN)

@StringRes
internal fun PostMessage.textRes(): Int =
    when (this) {
        PostMessage.UnreadableFile -> R.string.assignment_error_file_unreadable
        PostMessage.CannotOpenFile -> R.string.assignment_error_no_viewer
        is PostMessage.InvalidFile ->
            when (problem) {
                FileProblem.UNSUPPORTED -> R.string.post_error_file_type
                FileProblem.EMPTY -> R.string.assignment_error_file_empty
                FileProblem.TOO_LARGE -> R.string.post_error_file_size
            }
        is PostMessage.Failed -> error.postMessageRes()
    }

/** Wording follows the web app; codes come from Classroom, in upper case. */
@StringRes
internal fun AppError.postMessageRes(): Int =
    when (this) {
        is AppError.Server ->
            when (code) {
                "CLASS_NOT_FOUND", "FORBIDDEN_CLASS" -> R.string.my_classes_error_forbidden
                "REPLIES_DISABLED" -> R.string.post_error_replies_off
                "INVALID_ATTACHMENT" -> R.string.post_error_attachment
                "EMPTY_POST" -> R.string.post_error_empty
                "CONCURRENCY_CONFLICT" -> R.string.post_error_conflict
                "POST_NOT_FOUND" -> R.string.post_error_gone
                "FORBIDDEN_POST" -> R.string.post_error_forbidden
                else ->
                    when (status) {
                        HTTP_NOT_FOUND -> R.string.post_error_gone
                        HTTP_TOO_LARGE -> R.string.post_error_file_size
                        else -> R.string.assignment_error_action
                    }
            }
        is AppError.Validation -> R.string.post_error_text
        AppError.Unknown -> R.string.assignment_error_action
        else -> classMessageRes()
    }
