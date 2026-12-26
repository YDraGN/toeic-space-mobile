package com.toeicspace.android.testing

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.classes.domain.AssignmentFile
import com.toeicspace.android.feature.classes.domain.ClassPost
import com.toeicspace.android.feature.classes.domain.ClassPostRepository
import com.toeicspace.android.feature.classes.domain.PickedFile
import com.toeicspace.android.feature.classes.domain.PostChange
import com.toeicspace.android.feature.classes.domain.PostPage
import com.toeicspace.android.feature.classes.domain.PostReply
import com.toeicspace.android.feature.classes.domain.PostType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableSharedFlow
import java.time.Instant

/** A small feed kept in memory, paged like the server's. */
class FakeClassPostRepository : ClassPostRepository {
    override val changes = MutableSharedFlow<PostChange>(extraBufferCapacity = 16)

    var posts = listOf<ClassPost>()
    var replies = listOf<PostReply>()

    /** Every call fails with it while it is set. */
    var error: AppError? = null

    /** Holds hearts and uploads back until completed. */
    var gate: CompletableDeferred<Unit>? = null
    var pickedFile: PickedFile? = PickedFile("content://f", "de.pdf", 100)
    val calls = mutableListOf<String>()

    private fun <T> answer(
        call: String,
        value: () -> T,
    ): AppResult<T> {
        calls += call
        return error?.let { AppResult.Failure(it) } ?: AppResult.Success(value())
    }

    private fun <T> List<T>.page(page: Int): PostPage<T> {
        val from = (page - 1) * ClassPostRepository.PAGE_SIZE
        val to = from + ClassPostRepository.PAGE_SIZE
        return PostPage(drop(from).take(ClassPostRepository.PAGE_SIZE), hasMore = to < size)
    }

    private fun announce(change: PostChange) {
        changes.tryEmit(change)
    }

    override suspend fun getPosts(
        classId: String,
        page: Int,
    ) = answer("posts $page") { posts.page(page) }

    override suspend fun getPost(
        classId: String,
        postId: String,
    ): AppResult<ClassPost> {
        calls += "post $postId"
        error?.let { return AppResult.Failure(it) }
        val post =
            posts.firstOrNull { it.id == postId }
                ?: return AppResult.Failure(AppError.Server("POST_NOT_FOUND", 404))
        announce(PostChange.Updated(post))
        return AppResult.Success(post)
    }

    override suspend fun createPost(
        classId: String,
        title: String,
        content: String,
        fileIds: List<String>,
    ) = answer("create $title|$content|$fileIds") { announce(PostChange.Created) }

    override suspend fun updatePost(
        classId: String,
        postId: String,
        title: String,
        content: String,
    ) = answer("update $postId $title|$content") { }

    override suspend fun deletePost(
        classId: String,
        postId: String,
    ) = answer("delete $postId") { announce(PostChange.Removed(postId)) }

    override suspend fun setHeart(
        classId: String,
        postId: String,
        hearted: Boolean,
    ): AppResult<Unit> {
        gate?.await()
        return answer("heart $postId $hearted") {
            val post = posts.first { it.id == postId }.withHeart(hearted)
            announce(PostChange.Hearted(postId, post.heartCount, post.isHearted))
        }
    }

    override suspend fun getReplies(
        classId: String,
        postId: String,
        page: Int,
    ) = answer("replies $page") { replies.page(page) }

    override suspend fun addReply(
        classId: String,
        postId: String,
        content: String,
    ) = answer("reply $content") { replies = replies + testReply("new", content = content) }

    override suspend fun updateReply(
        classId: String,
        postId: String,
        replyId: String,
        content: String,
    ) = answer("update reply $replyId $content") { }

    override suspend fun deleteReply(
        classId: String,
        postId: String,
        replyId: String,
    ) = answer("delete reply $replyId") { replies = replies.filterNot { it.id == replyId } }

    override suspend fun describeFile(uri: String) = pickedFile

    override suspend fun uploadFile(
        classId: String,
        file: PickedFile,
        onProgress: (Float) -> Unit,
    ): AppResult<AssignmentFile> {
        onProgress(0.5f)
        gate?.await()
        return answer("upload ${file.name}") { AssignmentFile("f1", file.name, file.sizeBytes) }
    }

    override suspend fun discardFile(
        classId: String,
        fileId: String,
    ) = answer("discard $fileId") { }

    override suspend fun getDownloadUrl(
        classId: String,
        postId: String,
        fileId: String,
    ) = answer("open $fileId") { "https://files.test/$fileId" }
}

fun testPost(
    id: String,
    type: PostType = PostType.DISCUSSION,
    authorId: String = "u1",
    allowReplies: Boolean = true,
) = ClassPost(
    id = id,
    classId = "c1",
    type = type,
    authorId = authorId,
    authorName = "Minh Anh",
    avatarUrl = null,
    title = "Bài $id",
    content = "Nội dung $id",
    createdAt = Instant.EPOCH,
    isEdited = false,
    isPinned = false,
    allowReplies = allowReplies,
    replyCount = 0,
    heartCount = 2,
    isHearted = false,
    attachments = emptyList(),
    assignmentId = null,
    dueAt = null,
)

fun testReply(
    id: String,
    authorId: String = "u1",
    content: String = "Trả lời $id",
) = PostReply(
    id = id,
    authorId = authorId,
    authorName = "Minh Anh",
    avatarUrl = null,
    content = content,
    createdAt = Instant.EPOCH,
    isEdited = false,
)
