package com.toeicspace.android.feature.classes.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.feature.classes.domain.FileProblem
import com.toeicspace.android.feature.classes.domain.PickedFile
import com.toeicspace.android.feature.classes.domain.PostType
import com.toeicspace.android.feature.classes.presentation.posts.ClassPostsViewModel
import com.toeicspace.android.feature.classes.presentation.posts.PostDetailEvent
import com.toeicspace.android.feature.classes.presentation.posts.PostDetailViewModel
import com.toeicspace.android.feature.classes.presentation.posts.PostEditorViewModel
import com.toeicspace.android.feature.classes.presentation.posts.PostMessage
import com.toeicspace.android.feature.classes.presentation.posts.PostRemoval
import com.toeicspace.android.testing.FakeClassFeedUpdates
import com.toeicspace.android.testing.FakeClassPostRepository
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.TestUser
import com.toeicspace.android.testing.testPost
import com.toeicspace.android.testing.testReply
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ClassPostViewModelsTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeClassPostRepository()

    private fun handle(postId: String? = null) =
        SavedStateHandle(mapOf("classId" to "c1", "postId" to postId))

    private fun feed() = ClassPostsViewModel(handle(), repository, FakeClassFeedUpdates())

    private fun detail(userId: String = "u1") =
        PostDetailViewModel(
            handle("p1"),
            repository,
            FakeClassFeedUpdates(),
            FakeSessionRepository(user = TestUser.copy(id = userId)),
        )

    private fun editor(postId: String? = null) = PostEditorViewModel(handle(postId), repository)

    // region Feed

    @Test
    fun `the feed loads page after page without repeating a post`() {
        repository.posts = (1..45).map { testPost("p$it") }
        val viewModel = feed()
        assertEquals(
            20,
            viewModel.uiState.value.posts
                ?.size,
        )

        // A post written meanwhile pushes the others down one place.
        repository.posts = listOf(testPost("p0")) + repository.posts
        viewModel.onLoadMore()
        viewModel.onLoadMore()
        viewModel.onLoadMore()

        val ids =
            viewModel.uiState.value.posts
                .orEmpty()
                .map { it.id }
        assertEquals(ids.distinct(), ids)
        assertEquals("p45", ids.last())
        assertFalse(viewModel.uiState.value.hasMore)
    }

    @Test
    fun `a heart shows at once, is sent once, and goes back when it fails`() {
        repository.posts = listOf(testPost("p1"))
        val viewModel = feed()

        fun post() =
            viewModel.uiState.value.posts!!
                .single()
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate

        viewModel.onHeartClick("p1")
        viewModel.onHeartClick("p1")
        assertTrue(post().isHearted)
        assertEquals(3, post().heartCount)

        repository.error = AppError.Network
        gate.complete(Unit)

        assertEquals(1, repository.calls.count { it.startsWith("heart") })
        assertFalse(post().isHearted)
        assertEquals(2, post().heartCount)
        assertEquals(PostMessage.Failed(AppError.Network), viewModel.uiState.value.message)
    }

    @Test
    fun `the feed follows what other screens change`() =
        runTest {
            repository.posts = listOf(testPost("p1"), testPost("p2"))
            val viewModel = feed()

            repository.deletePost("c1", "p1")
            assertEquals(
                listOf("p2"),
                viewModel.uiState.value.posts
                    ?.map { it.id },
            )

            repository.posts = listOf(testPost("p3"), testPost("p2"))
            repository.createPost("c1", "", "Chào", emptyList())
            assertEquals(
                listOf("p3", "p2"),
                viewModel.uiState.value.posts
                    ?.map { it.id },
            )
        }

    // endregion

    // region One post

    @Test
    fun `a reply is sent, loaded up to the end and shown`() =
        runTest {
            repository.posts = listOf(testPost("p1"))
            repository.replies = (1..25).map { testReply("r$it") }
            val viewModel = detail()
            assertEquals(
                20,
                viewModel.uiState.value.replies
                    ?.size,
            )

            viewModel.onDraftChange("  Cảm ơn  ")
            viewModel.onSend()

            val state = viewModel.uiState.value
            assertEquals("new", state.replies?.last()?.id)
            assertEquals("", state.draft)
            assertTrue("reply Cảm ơn" in repository.calls)
            assertEquals(PostDetailEvent.ShowLastReply, viewModel.events.first())
        }

    @Test
    fun `a reply that fails keeps the draft`() {
        repository.posts = listOf(testPost("p1"))
        val viewModel = detail()
        viewModel.onDraftChange("Cảm ơn")
        repository.error = AppError.Network

        viewModel.onSend()

        assertEquals("Cảm ơn", viewModel.uiState.value.draft)
        assertNotNull(viewModel.uiState.value.post)
        assertFalse(viewModel.uiState.value.isSending)
    }

    @Test
    fun `with replies off only an old reply can be corrected`() {
        repository.posts = listOf(testPost("p1", allowReplies = false))
        repository.replies = listOf(testReply("r1"))
        val viewModel = detail()
        assertFalse(viewModel.uiState.value.canWrite)

        viewModel.onReplyEdit("r1")
        assertTrue(viewModel.uiState.value.canWrite)
        viewModel.onDraftChange("Đã sửa")
        viewModel.onSend()

        val reply =
            viewModel.uiState.value.replies!!
                .single()
        assertEquals("Đã sửa", reply.content)
        assertTrue(reply.isEdited)
        assertFalse(viewModel.uiState.value.canWrite)
    }

    @Test
    fun `text the server refuses cannot be sent`() {
        repository.posts = listOf(testPost("p1"))
        val viewModel = detail()

        viewModel.onDraftChange("a < b")
        assertFalse(viewModel.uiState.value.canSend)
        viewModel.onDraftChange("a".repeat(3_001))
        assertFalse(viewModel.uiState.value.canSend)
        viewModel.onDraftChange("a\nb")
        assertTrue(viewModel.uiState.value.canSend)
    }

    @Test
    fun `deleting the post asks first, then closes the page`() =
        runTest {
            repository.posts = listOf(testPost("p1"))
            val viewModel = detail()

            viewModel.onRemoveClick(PostRemoval.Post)
            assertFalse("delete p1" in repository.calls)
            viewModel.onRemoveConfirm()

            assertTrue("delete p1" in repository.calls)
            assertEquals(PostDetailEvent.Close, viewModel.events.first())
        }

    @Test
    fun `only an own discussion can be changed`() {
        repository.posts = listOf(testPost("p1"))
        assertTrue(detail(userId = "u1").uiState.value.isOwnPost)
        assertFalse(detail(userId = "u2").uiState.value.isOwnPost)
        repository.posts = listOf(testPost("p1", PostType.ANNOUNCEMENT))
        assertFalse(detail(userId = "u1").uiState.value.isOwnPost)
    }

    @Test
    fun `a post taken down meanwhile leaves the screen`() {
        repository.posts = listOf(testPost("p1"))
        val viewModel = detail()
        repository.posts = emptyList()

        viewModel.onRefresh()

        assertNull(viewModel.uiState.value.post)
        assertNotNull(viewModel.uiState.value.error)
    }

    // endregion

    // region Writing

    @Test
    fun `a post with a file only can be published`() =
        runTest {
            val viewModel = editor()
            assertFalse(viewModel.uiState.value.canSave)

            viewModel.onFilePicked("content://f")
            viewModel.onSave()

            assertTrue("create ||[f1]" in repository.calls)
            viewModel.closed.first()
        }

    @Test
    fun `a file the server refuses is not uploaded`() {
        val viewModel = editor()
        repository.pickedFile = PickedFile("content://f", "phim.mp4", 51L * 1024 * 1024)

        viewModel.onFilePicked("content://f")

        val expected = PostMessage.InvalidFile(FileProblem.TOO_LARGE)
        assertEquals(expected, viewModel.uiState.value.message)
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun `an upload blocks publishing until it is cancelled`() {
        val viewModel = editor()
        viewModel.onContentChange("Chào")
        repository.gate = CompletableDeferred()

        viewModel.onFilePicked("content://f")
        assertEquals(
            0.5f,
            viewModel.uiState.value.upload
                ?.progress,
        )
        assertFalse(viewModel.uiState.value.canSave)

        viewModel.onUploadCancel()
        assertTrue(viewModel.uiState.value.canSave)
        assertTrue(
            viewModel.uiState.value.files
                .isEmpty(),
        )
    }

    @Test
    fun `editing starts from the post and saves only a change`() {
        repository.posts = listOf(testPost("p1"))
        val viewModel = editor(postId = "p1")
        assertEquals("Nội dung p1", viewModel.uiState.value.content)
        assertFalse(viewModel.uiState.value.canSave)

        viewModel.onContentChange("Nội dung mới")
        viewModel.onSave()

        assertTrue("update p1 Bài p1|Nội dung mới" in repository.calls)
    }

    @Test
    fun `leaving with unsaved words asks first`() =
        runTest {
            val viewModel = editor()
            viewModel.onContentChange("Chào")

            viewModel.onCloseClick()
            assertTrue(viewModel.uiState.value.isConfirmingDiscard)
            viewModel.onDiscardConfirm()

            viewModel.closed.first()
        }

    // endregion
}
