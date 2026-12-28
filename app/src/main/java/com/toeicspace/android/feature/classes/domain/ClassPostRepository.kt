package com.toeicspace.android.feature.classes.domain

import com.toeicspace.android.core.common.AppResult
import kotlinx.coroutines.flow.SharedFlow

interface ClassPostRepository {
    /** What was changed here, or found changed while reading. */
    val changes: SharedFlow<PostChange>

    /** Pinned first, then newest first; [page] starts at 1 and holds [PAGE_SIZE] items. */
    suspend fun getPosts(
        classId: String,
        page: Int,
    ): AppResult<PostPage<ClassPost>>

    suspend fun getPost(
        classId: String,
        postId: String,
    ): AppResult<ClassPost>

    suspend fun createPost(
        classId: String,
        title: String,
        content: String,
        fileIds: List<String>,
    ): AppResult<Unit>

    suspend fun updatePost(
        classId: String,
        postId: String,
        title: String,
        content: String,
    ): AppResult<Unit>

    suspend fun deletePost(
        classId: String,
        postId: String,
    ): AppResult<Unit>

    suspend fun setHeart(
        classId: String,
        postId: String,
        hearted: Boolean,
    ): AppResult<Unit>

    /** Oldest first. */
    suspend fun getReplies(
        classId: String,
        postId: String,
        page: Int,
    ): AppResult<PostPage<PostReply>>

    suspend fun addReply(
        classId: String,
        postId: String,
        content: String,
    ): AppResult<Unit>

    suspend fun updateReply(
        classId: String,
        postId: String,
        replyId: String,
        content: String,
    ): AppResult<Unit>

    suspend fun deleteReply(
        classId: String,
        postId: String,
        replyId: String,
    ): AppResult<Unit>

    suspend fun describeFile(uri: String): PickedFile?

    /** The file waits on the server, for a day, until a post takes it. */
    suspend fun uploadFile(
        classId: String,
        file: PickedFile,
        onProgress: (Float) -> Unit,
    ): AppResult<AssignmentFile>

    suspend fun discardFile(
        classId: String,
        fileId: String,
    ): AppResult<Unit>

    /** Only valid for a few minutes. */
    suspend fun getDownloadUrl(
        classId: String,
        postId: String,
        fileId: String,
    ): AppResult<String>

    companion object {
        const val PAGE_SIZE = 20
    }
}
