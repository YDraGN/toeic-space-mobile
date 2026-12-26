package com.toeicspace.android.feature.grammar.domain

import com.toeicspace.android.core.common.AppResult

/** Comments on the theory of a grammar topic. Everyone reads them; writing needs an account. */
interface GrammarCommentRepository {
    /** Newest first; [before] is [GrammarCommentPage.next] of the page above. */
    suspend fun getComments(
        topic: Int,
        before: Long? = null,
    ): AppResult<GrammarCommentPage>

    /** All replies to a comment, oldest first. */
    suspend fun getReplies(commentId: Long): AppResult<List<GrammarComment>>

    /** [authorName] is stored with the comment: the access token does not carry a name. */
    suspend fun addComment(
        topic: Int,
        content: String,
        parentId: Long?,
        authorName: String,
    ): AppResult<GrammarComment>

    /** Takes the replies to the comment with it. */
    suspend fun deleteComment(commentId: Long): AppResult<Unit>

    suspend fun setLike(
        commentId: Long,
        liked: Boolean,
    ): AppResult<CommentLike>
}
