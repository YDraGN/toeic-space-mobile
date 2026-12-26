package com.toeicspace.android.feature.grammar.data.repository

import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.map
import com.toeicspace.android.core.network.safeApiCall
import com.toeicspace.android.feature.grammar.data.remote.CreateCommentRequest
import com.toeicspace.android.feature.grammar.data.remote.GrammarCommentApiService
import com.toeicspace.android.feature.grammar.data.remote.LikeCommentRequest
import com.toeicspace.android.feature.grammar.data.remote.toDomain
import com.toeicspace.android.feature.grammar.domain.CommentLike
import com.toeicspace.android.feature.grammar.domain.GrammarComment
import com.toeicspace.android.feature.grammar.domain.GrammarCommentPage
import com.toeicspace.android.feature.grammar.domain.GrammarCommentRepository
import com.toeicspace.android.feature.grammar.domain.topicKey
import kotlinx.serialization.json.Json
import javax.inject.Inject

/** The server only takes comments on the theory of a topic, which it calls its document. */
private fun commentTarget(topic: Int) = "topic-${topicKey(topic)}:document"

internal class GrammarCommentRepositoryImpl
    @Inject
    constructor(
        private val api: GrammarCommentApiService,
        private val json: Json,
    ) : GrammarCommentRepository {
        override suspend fun getComments(
            topic: Int,
            before: Long?,
        ): AppResult<GrammarCommentPage> =
            safeApiCall(json) { api.getComments(commentTarget(topic), before) }
                .map { it.toDomain() }

        override suspend fun getReplies(commentId: Long): AppResult<List<GrammarComment>> =
            safeApiCall(json) { api.getReplies(commentId) }
                .map { replies -> replies.map { it.toDomain() } }

        override suspend fun addComment(
            topic: Int,
            content: String,
            parentId: Long?,
            authorName: String,
        ): AppResult<GrammarComment> =
            safeApiCall(json) {
                api.addComment(
                    CreateCommentRequest(commentTarget(topic), content, parentId, authorName),
                )
            }.map { it.toDomain() }

        override suspend fun deleteComment(commentId: Long): AppResult<Unit> =
            safeApiCall(json) { api.deleteComment(commentId) }

        override suspend fun setLike(
            commentId: Long,
            liked: Boolean,
        ): AppResult<CommentLike> =
            safeApiCall(json) { api.setLike(commentId, LikeCommentRequest(liked)) }
                .map { it.toDomain() }
    }
