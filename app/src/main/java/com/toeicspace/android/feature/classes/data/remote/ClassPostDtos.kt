package com.toeicspace.android.feature.classes.data.remote

import com.toeicspace.android.feature.classes.domain.AssignmentFile
import com.toeicspace.android.feature.classes.domain.ClassPost
import com.toeicspace.android.feature.classes.domain.PostPage
import com.toeicspace.android.feature.classes.domain.PostReply
import com.toeicspace.android.feature.classes.domain.PostType
import kotlinx.serialization.Serializable
import java.time.Duration
import java.time.Instant

@Serializable
internal data class ClassPostPageDto(
    val items: List<ClassPostDto> = emptyList(),
    val page: Int,
    val pageSize: Int,
    val totalCount: Int,
)

@Serializable
internal data class ClassPostDto(
    val id: String,
    val classId: String,
    val postType: String,
    val authorId: String? = null,
    val authorName: String? = null,
    val avatarUrl: String? = null,
    val title: String? = null,
    val content: String = "",
    val createdAt: String,
    val updatedAt: String? = null,
    val isPinned: Boolean = false,
    val allowReplies: Boolean = true,
    val referenceId: String? = null,
    val replyCount: Int = 0,
    val heartCount: Int = 0,
    val isHeartedByMe: Boolean = false,
    val attachments: List<PostFileDto> = emptyList(),
    val resource: PostResourceDto? = null,
)

@Serializable
internal data class PostResourceDto(
    val dueAt: String? = null,
)

@Serializable
internal data class PostFileDto(
    val id: String,
    val fileName: String,
    val sizeBytes: Long = 0,
)

@Serializable
internal data class PostReplyPageDto(
    val items: List<PostReplyDto> = emptyList(),
    val page: Int,
    val pageSize: Int,
    val totalCount: Int,
)

@Serializable
internal data class PostReplyDto(
    val id: String,
    val authorId: String,
    val authorName: String? = null,
    val avatarUrl: String? = null,
    val content: String,
    val createdAt: String,
    val updatedAt: String? = null,
)

@Serializable
internal data class PostHeartDto(
    val heartCount: Int,
    val isHeartedByMe: Boolean,
)

@Serializable
internal data class CreatePostRequestDto(
    val postType: String,
    val title: String?,
    val content: String,
    val attachmentIds: List<String>,
)

@Serializable
internal data class UpdatePostRequestDto(
    val title: String?,
    val content: String,
)

@Serializable
internal data class PostReplyRequestDto(
    val content: String,
)

@Serializable
internal data class CreatedPostDto(
    val id: String,
)

@Serializable
internal data class PostFileUrlDto(
    val url: String,
)

/** What the server writes when it has no name. */
private val NamelessAuthors = setOf("", "System", "Unknown")

/** Saving takes a moment, so the two times of an untouched text are not always equal. */
private val EditTolerance: Duration = Duration.ofSeconds(1)

private fun String?.authorNameOrNull(): String? = this?.trim()?.takeUnless { it in NamelessAuthors }

private fun isEdited(
    createdAt: String,
    updatedAt: String?,
): Boolean {
    val created = createdAt.toInstantOrNull() ?: return false
    val updated = updatedAt.toInstantOrNull() ?: return false
    return Duration.between(created, updated) > EditTolerance
}

internal fun ClassPostPageDto.toDomain() =
    PostPage(
        items = items.mapNotNull { it.toDomain() },
        hasMore = page.toLong() * pageSize < totalCount,
    )

internal fun PostReplyPageDto.toDomain() =
    PostPage(
        items = items.map { it.toDomain() },
        hasMore = page.toLong() * pageSize < totalCount,
    )

/** Null for a type this version does not know. */
internal fun ClassPostDto.toDomain(): ClassPost? {
    val type =
        when (postType) {
            "Announcement" -> PostType.ANNOUNCEMENT
            "Discussion" -> PostType.DISCUSSION
            "Assignment" -> PostType.ASSIGNMENT
            "Material" -> PostType.MATERIAL
            "Session" -> PostType.SESSION
            else -> return null
        }
    return ClassPost(
        id = id,
        classId = classId,
        type = type,
        authorId = authorId,
        authorName = authorName.authorNameOrNull(),
        avatarUrl = avatarUrl,
        title = title?.trim()?.ifEmpty { null },
        content = content.trim(),
        createdAt = createdAt.toInstantOrNull() ?: Instant.EPOCH,
        isEdited = isEdited(createdAt, updatedAt),
        isPinned = isPinned,
        allowReplies = allowReplies,
        replyCount = replyCount,
        heartCount = heartCount,
        isHearted = isHeartedByMe,
        attachments = attachments.map { it.toDomain() },
        assignmentId = referenceId.takeIf { type == PostType.ASSIGNMENT },
        dueAt = resource?.dueAt.toInstantOrNull(),
    )
}

internal fun PostFileDto.toDomain() = AssignmentFile(id, fileName, sizeBytes)

internal fun PostReplyDto.toDomain() =
    PostReply(
        id = id,
        authorId = authorId,
        authorName = authorName.authorNameOrNull(),
        avatarUrl = avatarUrl,
        content = content,
        createdAt = createdAt.toInstantOrNull() ?: Instant.EPOCH,
        isEdited = isEdited(createdAt, updatedAt),
    )
