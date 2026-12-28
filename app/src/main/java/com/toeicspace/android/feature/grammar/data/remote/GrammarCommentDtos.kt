package com.toeicspace.android.feature.grammar.data.remote

import com.toeicspace.android.feature.classes.data.remote.toInstantOrNull
import com.toeicspace.android.feature.grammar.domain.CommentLike
import com.toeicspace.android.feature.grammar.domain.GrammarComment
import com.toeicspace.android.feature.grammar.domain.GrammarCommentPage
import kotlinx.serialization.Serializable
import java.time.Instant

/** Ids arrive as strings of digits, which also decode as [Long]. */
@Serializable
internal data class CommentPageDto(
    val items: List<CommentDto> = emptyList(),
    val next: Long? = null,
    val total: Int = 0,
)

@Serializable
internal data class CommentDto(
    val id: Long,
    val parentId: Long? = null,
    val content: String = "",
    val createdAt: String? = null,
    val likes: Int = 0,
    val liked: Boolean = false,
    val replyCount: Int = 0,
    val author: CommentAuthorDto = CommentAuthorDto(),
    val mine: Boolean = false,
    val replies: List<CommentDto>? = null,
)

@Serializable
internal data class CommentAuthorDto(
    val name: String = "",
)

@Serializable
internal data class CommentLikeDto(
    val liked: Boolean,
    val likes: Int,
)

@Serializable
internal data class CreateCommentRequest(
    val target: String,
    val content: String,
    val parentId: Long?,
    val authorName: String,
)

@Serializable
internal data class LikeCommentRequest(
    val liked: Boolean,
)

internal fun CommentPageDto.toDomain() =
    GrammarCommentPage(items = items.map { it.toDomain() }, next = next, total = total)

internal fun CommentDto.toDomain(): GrammarComment =
    GrammarComment(
        id = id,
        parentId = parentId,
        content = content,
        createdAt = createdAt.toInstantOrNull() ?: Instant.EPOCH,
        likes = likes,
        isLiked = liked,
        replyCount = replyCount,
        authorName = author.name,
        isMine = mine,
        replies = replies.orEmpty().map { it.toDomain() },
    )

internal fun CommentLikeDto.toDomain() = CommentLike(isLiked = liked, likes = likes)
