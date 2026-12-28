package com.toeicspace.android.feature.classes.data.repository

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.map
import com.toeicspace.android.core.network.safeApiCall
import com.toeicspace.android.feature.classes.data.AssignmentFileReader
import com.toeicspace.android.feature.classes.data.PickedFileBody
import com.toeicspace.android.feature.classes.data.remote.ClassPostApiService
import com.toeicspace.android.feature.classes.data.remote.ClassPostUploadApiService
import com.toeicspace.android.feature.classes.data.remote.CreatePostRequestDto
import com.toeicspace.android.feature.classes.data.remote.PostReplyRequestDto
import com.toeicspace.android.feature.classes.data.remote.UpdatePostRequestDto
import com.toeicspace.android.feature.classes.data.remote.toDomain
import com.toeicspace.android.feature.classes.domain.AssignmentFile
import com.toeicspace.android.feature.classes.domain.ClassPost
import com.toeicspace.android.feature.classes.domain.ClassPostRepository
import com.toeicspace.android.feature.classes.domain.PickedFile
import com.toeicspace.android.feature.classes.domain.PostChange
import com.toeicspace.android.feature.classes.domain.PostLimits
import com.toeicspace.android.feature.classes.domain.PostPage
import com.toeicspace.android.feature.classes.domain.PostReply
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MultipartBody
import javax.inject.Inject

private const val CHANGE_BUFFER = 16

private const val POST_NOT_FOUND = "POST_NOT_FOUND"

/** Students may not write announcements. */
private const val STUDENT_POST_TYPE = "Discussion"

internal class ClassPostRepositoryImpl
    @Inject
    constructor(
        private val api: ClassPostApiService,
        private val uploadApi: ClassPostUploadApiService,
        private val fileReader: AssignmentFileReader,
        private val json: Json,
    ) : ClassPostRepository {
        private val _changes = MutableSharedFlow<PostChange>(extraBufferCapacity = CHANGE_BUFFER)
        override val changes: SharedFlow<PostChange> = _changes.asSharedFlow()

        override suspend fun getPosts(
            classId: String,
            page: Int,
        ): AppResult<PostPage<ClassPost>> =
            load { api.getPosts(classId, page, ClassPostRepository.PAGE_SIZE) }
                .map { it.toDomain() }

        override suspend fun getPost(
            classId: String,
            postId: String,
        ): AppResult<ClassPost> =
            when (val result = load { api.getPost(classId, postId).toDomain() }) {
                is AppResult.Failure -> {
                    val error = result.error
                    if (error is AppError.Server && error.code == POST_NOT_FOUND) {
                        _changes.emit(PostChange.Removed(postId))
                    }
                    result
                }
                is AppResult.Success ->
                    result.data
                        ?.let { post -> AppResult.Success(post).announce(PostChange.Updated(post)) }
                        ?: AppResult.Failure(AppError.Unknown)
            }

        override suspend fun createPost(
            classId: String,
            title: String,
            content: String,
            fileIds: List<String>,
        ): AppResult<Unit> =
            safeApiCall(json) {
                api.createPost(
                    classId,
                    CreatePostRequestDto(
                        postType = STUDENT_POST_TYPE,
                        title = title.trim().ifEmpty { null },
                        content = content.trim(),
                        attachmentIds = fileIds,
                    ),
                )
            }.map { }.announce(PostChange.Created)

        override suspend fun updatePost(
            classId: String,
            postId: String,
            title: String,
            content: String,
        ): AppResult<Unit> {
            val request = UpdatePostRequestDto(title.trim().ifEmpty { null }, content.trim())
            val result = safeApiCall(json) { api.updatePost(classId, postId, request) }
            // Saved either way; without this answer the screens only show it a little later.
            if (result is AppResult.Success) getPost(classId, postId)
            return result
        }

        override suspend fun deletePost(
            classId: String,
            postId: String,
        ): AppResult<Unit> =
            safeApiCall(json) { api.deletePost(classId, postId) }
                .announce(PostChange.Removed(postId))

        override suspend fun setHeart(
            classId: String,
            postId: String,
            hearted: Boolean,
        ): AppResult<Unit> =
            safeApiCall(json) {
                val heart =
                    if (hearted) {
                        api.addHeart(classId, postId)
                    } else {
                        api.removeHeart(classId, postId)
                    }
                _changes.emit(PostChange.Hearted(postId, heart.heartCount, heart.isHeartedByMe))
            }

        override suspend fun getReplies(
            classId: String,
            postId: String,
            page: Int,
        ): AppResult<PostPage<PostReply>> =
            load { api.getReplies(classId, postId, page, ClassPostRepository.PAGE_SIZE) }
                .map { it.toDomain() }

        override suspend fun addReply(
            classId: String,
            postId: String,
            content: String,
        ): AppResult<Unit> =
            safeApiCall(json) {
                api.addReply(classId, postId, PostReplyRequestDto(content.trim()))
            }.map { }

        override suspend fun updateReply(
            classId: String,
            postId: String,
            replyId: String,
            content: String,
        ): AppResult<Unit> =
            safeApiCall(json) {
                api.updateReply(classId, postId, replyId, PostReplyRequestDto(content.trim()))
            }

        override suspend fun deleteReply(
            classId: String,
            postId: String,
            replyId: String,
        ): AppResult<Unit> = safeApiCall(json) { api.deleteReply(classId, postId, replyId) }

        override suspend fun describeFile(uri: String): PickedFile? =
            withContext(Dispatchers.IO) { fileReader.describe(uri) }

        override suspend fun uploadFile(
            classId: String,
            file: PickedFile,
            onProgress: (Float) -> Unit,
        ): AppResult<AssignmentFile> {
            val extension = file.name.substringAfterLast('.', "").lowercase()
            val mimeType =
                PostLimits.MimeTypeByExtension[extension] ?: return AppResult.Failure(
                    AppError.Unknown,
                )
            val body = PickedFileBody(file, fileReader, mimeType, onProgress)
            val part = MultipartBody.Part.createFormData("file", file.name, body)
            return safeApiCall(json) { uploadApi.uploadFile(classId, part).toDomain() }
        }

        override suspend fun discardFile(
            classId: String,
            fileId: String,
        ): AppResult<Unit> = safeApiCall(json) { api.discardFile(classId, fileId) }

        override suspend fun getDownloadUrl(
            classId: String,
            postId: String,
            fileId: String,
        ): AppResult<String> = safeApiCall(json) { api.getDownloadUrl(classId, postId, fileId).url }

        private suspend fun <T> load(call: suspend () -> T): AppResult<T> =
            withLoadTimeout(CLASS_LOAD_TIMEOUT) { safeApiCall(json, call) }

        private suspend fun <T> AppResult<T>.announce(change: PostChange): AppResult<T> =
            also { if (it is AppResult.Success) _changes.emit(change) }
    }
