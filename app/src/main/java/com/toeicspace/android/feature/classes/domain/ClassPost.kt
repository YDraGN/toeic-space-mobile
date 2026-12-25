package com.toeicspace.android.feature.classes.domain

import java.time.Instant

/** The first two are written by people; the server posts the others when the class changes. */
enum class PostType {
    ANNOUNCEMENT,
    DISCUSSION,
    ASSIGNMENT,
    MATERIAL,
    SESSION,
}

data class ClassPost(
    val id: String,
    val classId: String,
    val type: PostType,
    val authorId: String?,
    /** Null when the server does not know the name, and for automatic posts. */
    val authorName: String?,
    val avatarUrl: String?,
    val title: String?,
    /** Markdown for posts written by people. */
    val content: String,
    val createdAt: Instant,
    val isEdited: Boolean,
    val isPinned: Boolean,
    val allowReplies: Boolean,
    val replyCount: Int,
    val heartCount: Int,
    val isHearted: Boolean,
    val attachments: List<AssignmentFile>,
    /** The assignment of an [PostType.ASSIGNMENT] post. */
    val assignmentId: String?,
    val dueAt: Instant?,
) {
    val isManual: Boolean get() = type == PostType.ANNOUNCEMENT || type == PostType.DISCUSSION

    /** Students may only change what they wrote themselves, which is always a discussion. */
    fun isOwnedBy(userId: String?): Boolean =
        userId != null && authorId == userId && type == PostType.DISCUSSION

    fun withHeart(hearted: Boolean): ClassPost =
        if (hearted == isHearted) {
            this
        } else {
            copy(
                isHearted = hearted,
                heartCount = (heartCount + if (hearted) 1 else -1).coerceAtLeast(0),
            )
        }
}

data class PostReply(
    val id: String,
    val authorId: String,
    val authorName: String?,
    val avatarUrl: String?,
    val content: String,
    val createdAt: Instant,
    val isEdited: Boolean,
)

data class PostPage<T>(
    val items: List<T>,
    val hasMore: Boolean,
)

/** Told to every open screen, so the feed is right when coming back from a post. */
sealed interface PostChange {
    data object Created : PostChange

    data class Updated(
        val post: ClassPost,
    ) : PostChange

    data class Hearted(
        val postId: String,
        val heartCount: Int,
        val isHearted: Boolean,
    ) : PostChange

    data class Removed(
        val postId: String,
    ) : PostChange
}

/** This post after [change]; null when it is gone. */
fun ClassPost.after(change: PostChange): ClassPost? =
    when (change) {
        PostChange.Created -> this
        is PostChange.Updated -> if (change.post.id == id) change.post else this
        is PostChange.Hearted ->
            if (change.postId == id) {
                copy(heartCount = change.heartCount, isHearted = change.isHearted)
            } else {
                this
            }
        is PostChange.Removed -> takeUnless { change.postId == id }
    }

/** The limits Classroom enforces on posts and replies. */
object PostLimits {
    const val MAX_TITLE = 200
    const val MAX_CONTENT = 10_000
    const val MAX_REPLY = 3_000
    const val MAX_FILES = 10
    const val MAX_FILE_BYTES = 50L * 1024 * 1024

    /** The server compares the declared type with the extension. */
    val MimeTypeByExtension =
        AssignmentLimits.MimeTypeByExtension +
            mapOf("mp4" to "video/mp4", "mov" to "video/quicktime", "webm" to "video/webm")

    /** The server refuses "<" and control characters in any text. */
    fun isAllowedText(text: String): Boolean =
        text.none { it == '<' || (it.isISOControl() && it != '\n' && it != '\r' && it != '\t') }
}

fun PickedFile.postProblem(): FileProblem? =
    problem(PostLimits.MimeTypeByExtension.keys, PostLimits.MAX_FILE_BYTES)
