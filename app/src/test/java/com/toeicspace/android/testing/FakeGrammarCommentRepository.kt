package com.toeicspace.android.testing

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.grammar.domain.CommentLike
import com.toeicspace.android.feature.grammar.domain.GrammarComment
import com.toeicspace.android.feature.grammar.domain.GrammarCommentPage
import com.toeicspace.android.feature.grammar.domain.GrammarCommentRepository
import kotlinx.coroutines.CompletableDeferred
import java.time.Instant

/** Answers with what a test puts in; it keeps no comments of its own. */
class FakeGrammarCommentRepository : GrammarCommentRepository {
    var firstPage = GrammarCommentPage(emptyList(), next = null, total = 0)
    var olderPage = GrammarCommentPage(emptyList(), next = null, total = 0)
    var replies = listOf<GrammarComment>()

    /** Every call fails with it while it is set. */
    var error: AppError? = null

    /** Holds the next reads of a list back until completed. */
    var listGate: CompletableDeferred<Unit>? = null

    /** Holds the other calls back until completed. */
    var gate: CompletableDeferred<Unit>? = null
    val calls = mutableListOf<String>()
    private var nextId = 100L

    private fun <T> answer(value: () -> T): AppResult<T> =
        error?.let { AppResult.Failure(it) } ?: AppResult.Success(value())

    override suspend fun getComments(
        topic: Int,
        before: Long?,
    ): AppResult<GrammarCommentPage> {
        calls += "list $topic $before"
        val page = if (before == null) firstPage else olderPage
        listGate?.await()
        return answer { page }
    }

    override suspend fun getReplies(commentId: Long): AppResult<List<GrammarComment>> {
        calls += "replies $commentId"
        val answered = replies
        gate?.await()
        return answer { answered }
    }

    override suspend fun addComment(
        topic: Int,
        content: String,
        parentId: Long?,
        authorName: String,
    ): AppResult<GrammarComment> {
        calls += "add $topic $parentId $authorName: $content"
        return answer {
            testComment(nextId++, parentId = parentId, isMine = true)
                .copy(content = content, authorName = authorName)
        }
    }

    override suspend fun deleteComment(commentId: Long): AppResult<Unit> {
        calls += "delete $commentId"
        return answer { }
    }

    override suspend fun setLike(
        commentId: Long,
        liked: Boolean,
    ): AppResult<CommentLike> {
        calls += "like $commentId $liked"
        gate?.await()
        return answer { CommentLike(liked, likes = 7) }
    }
}

fun testComment(
    id: Long,
    parentId: Long? = null,
    replyCount: Int = 0,
    replies: List<GrammarComment> = emptyList(),
    isMine: Boolean = false,
) = GrammarComment(
    id = id,
    parentId = parentId,
    content = "Bình luận $id",
    createdAt = Instant.EPOCH,
    likes = 2,
    isLiked = false,
    replyCount = replyCount,
    authorName = "Lan $id",
    isMine = isMine,
    replies = replies,
)
