package com.toeicspace.android.feature.grammar.domain

import java.text.Normalizer
import java.time.Instant

/** A comment on the theory of a topic, or a reply to one: replies go one level deep. */
data class GrammarComment(
    val id: Long,
    /** The comment this one answers; null for a comment of its own. */
    val parentId: Long?,
    val content: String,
    val createdAt: Instant,
    val likes: Int,
    val isLiked: Boolean,
    val replyCount: Int,
    val authorName: String,
    val isMine: Boolean,
    /** Oldest first; a page only brings the first three. */
    val replies: List<GrammarComment> = emptyList(),
    /** [replies] holds all the server gives, even when it counts more. */
    val hasAllReplies: Boolean = false,
) {
    val hiddenReplies: Int
        get() = if (hasAllReplies) 0 else (replyCount - replies.size).coerceAtLeast(0)
}

data class GrammarCommentPage(
    val items: List<GrammarComment>,
    /** Where the older comments start; null when there are none. */
    val next: Long?,
    /** Comments and replies of the topic together. */
    val total: Int,
)

data class CommentLike(
    val isLiked: Boolean,
    val likes: Int,
)

object GrammarCommentRules {
    const val MAX_LENGTH = 1_500

    /** The text as the server stores and counts it. */
    fun normalize(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFC).trim()
}
