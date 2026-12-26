package com.toeicspace.android.feature.grammar.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.Clock
import com.toeicspace.android.feature.grammar.domain.GrammarComment
import com.toeicspace.android.feature.grammar.domain.GrammarCommentPage
import com.toeicspace.android.feature.grammar.navigation.GrammarCommentsDestination
import com.toeicspace.android.feature.grammar.presentation.comments.GrammarCommentsViewModel
import com.toeicspace.android.feature.grammar.presentation.comments.ReplyTarget
import com.toeicspace.android.testing.FakeGrammarCommentRepository
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.TestUser
import com.toeicspace.android.testing.testComment
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class GrammarCommentsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeGrammarCommentRepository()
    private val signedIn = FakeSessionRepository(user = TestUser)
    private val guest = FakeSessionRepository(isGuest = true)
    private val handle = SavedStateHandle(mapOf(GrammarCommentsDestination.ARG_TOPIC to 4))

    private fun viewModel(session: FakeSessionRepository = signedIn) =
        GrammarCommentsViewModel(handle, repository, Clock { 0 }, session)

    private fun show(
        vararg comments: GrammarComment,
        next: Long? = null,
        total: Int = comments.sumOf { 1 + it.replyCount },
    ) {
        repository.firstPage = GrammarCommentPage(comments.toList(), next, total)
    }

    private val GrammarCommentsViewModel.state get() = uiState.value
    private val GrammarCommentsViewModel.ids get() = state.comments.orEmpty().map { it.id }

    // region Reading

    @Test
    fun `older comments follow the first page, and a failure keeps the way to them`() {
        show(testComment(30), testComment(20), next = 20, total = 3)
        repository.olderPage = GrammarCommentPage(listOf(testComment(10)), next = null, total = 3)
        val viewModel = viewModel()

        repository.error = AppError.Network
        viewModel.onLoadMore()
        assertTrue(viewModel.state.hasMoreFailed)
        assertEquals(20L, viewModel.state.next)
        assertNull(viewModel.state.error)

        repository.error = null
        viewModel.onLoadMore()

        assertEquals("list 4 20", repository.calls.last())
        assertEquals(listOf(30L, 20L, 10L), viewModel.ids)
        assertNull(viewModel.state.next)
        assertFalse(viewModel.state.hasMoreFailed)
    }

    @Test
    fun `a failed first load is an error, and a failed refresh keeps the comments`() {
        repository.error = AppError.ServerUnreachable
        val viewModel = viewModel()
        assertNull(viewModel.state.comments)
        assertEquals(AppError.ServerUnreachable, viewModel.state.error)

        repository.error = null
        show(testComment(1))
        viewModel.onRetry()
        assertNull(viewModel.state.error)

        repository.error = AppError.Network
        viewModel.onRefresh()

        assertEquals(listOf(1L), viewModel.ids)
        assertEquals(AppError.Network, viewModel.state.error)
        assertFalse(viewModel.state.isRefreshing)
    }

    @Test
    fun `hidden replies are loaded without losing one sent meanwhile`() {
        val shown = (2L..4L).map { testComment(it, parentId = 1) }
        show(testComment(1, replyCount = 5, replies = shown))
        repository.replies = (2L..6L).map { testComment(it, parentId = 1) }
        val viewModel = viewModel()
        assertEquals(
            2,
            viewModel.state.comments!!
                .single()
                .hiddenReplies,
        )
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate

        viewModel.onLoadReplies(1)
        assertEquals(setOf(1L), viewModel.state.loadingReplies)
        viewModel.onReplyClick(shown.first())
        viewModel.onDraftChange("Mình cũng vậy")
        viewModel.onSend()
        gate.complete(Unit)

        val root = viewModel.state.comments!!.single()
        assertEquals(listOf(2L, 3L, 4L, 5L, 6L, 100L), root.replies.map { it.id })
        assertEquals(0, root.hiddenReplies)
        assertTrue(viewModel.state.loadingReplies.isEmpty())
    }

    @Test
    fun `replies that do not load leave their button and say so`() {
        show(testComment(1, replyCount = 2))
        val viewModel = viewModel()
        repository.error = AppError.Server(code = null, status = 500)

        viewModel.onLoadReplies(1)

        assertEquals(
            2,
            viewModel.state.comments!!
                .single()
                .hiddenReplies,
        )
        assertEquals(R.string.grammar_error_comment_replies, viewModel.state.messageRes)
    }

    // endregion

    // region Writing

    @Test
    fun `a comment goes to the top with the name of the account`() =
        runTest {
            show(testComment(1))
            val viewModel = viewModel()

            viewModel.onDraftChange("  Cho mình hỏi  ")
            viewModel.onSend()

            assertEquals("add 4 null Oysteic: Cho mình hỏi", repository.calls.last())
            assertEquals(listOf(100L, 1L), viewModel.ids)
            assertEquals(2, viewModel.state.total)
            assertEquals("", viewModel.state.draft)
            assertEquals(100L, viewModel.sent.first())
        }

    @Test
    fun `an answer to a reply goes under the comment both belong to`() {
        val reply = testComment(2, parentId = 1)
        show(testComment(1, replyCount = 1, replies = listOf(reply)))
        val viewModel = viewModel()

        viewModel.onReplyClick(reply)
        assertEquals(ReplyTarget(1, "Lan 1"), viewModel.state.replyTo)
        viewModel.onDraftChange("Đúng rồi")
        viewModel.onSend()

        assertEquals("add 4 1 Oysteic: Đúng rồi", repository.calls.last())
        val root = viewModel.state.comments!!.single()
        assertEquals(listOf(2L, 100L), root.replies.map { it.id })
        assertEquals(2, root.replyCount)
        assertNull(viewModel.state.replyTo)
    }

    @Test
    fun `text that was not sent stays, even after the page is rebuilt`() {
        show(testComment(1))
        val viewModel = viewModel()
        viewModel.onReplyClick(testComment(1))
        viewModel.onDraftChange("Cảm ơn bạn")
        repository.error = AppError.Server(code = "VALIDATION_ERROR", status = 400)

        viewModel.onSend()

        assertEquals("Cảm ơn bạn", viewModel.state.draft)
        assertFalse(viewModel.state.isSending)
        assertEquals(R.string.grammar_error_comment_too_soon, viewModel.state.messageRes)
        val rebuilt = viewModel()
        assertEquals("Cảm ơn bạn", rebuilt.state.draft)
        assertEquals(ReplyTarget(1, "Lan 1"), rebuilt.state.replyTo)
    }

    @Test
    fun `blank and too long texts cannot be sent`() {
        val viewModel = viewModel()
        viewModel.onDraftChange(" \n ")
        assertFalse(viewModel.state.canSend)

        // Counted as the server does: without the spaces around it.
        viewModel.onDraftChange(" " + "a".repeat(1_500) + " ")
        assertTrue(viewModel.state.canSend)

        viewModel.onDraftChange("a".repeat(1_501))
        assertTrue(viewModel.state.isDraftTooLong)
        viewModel.onSend()
        assertTrue(repository.calls.none { it.startsWith("add") })
    }

    @Test
    fun `a refresh started before the comment was stored does not hide it`() {
        val viewModel = viewModel()
        val gate = CompletableDeferred<Unit>()
        repository.listGate = gate
        viewModel.onRefresh()

        // The refresh above still answers with the empty list it was asked for.
        show(testComment(100, isMine = true))
        viewModel.onDraftChange("Chào")
        viewModel.onSend()
        gate.complete(Unit)

        assertEquals(listOf(100L), viewModel.ids)
        assertFalse(viewModel.state.isRefreshing)
    }

    @Test
    fun `a guest reads but cannot write or like, and signing in loads the list again`() {
        show(testComment(1))
        val viewModel = viewModel(guest)
        viewModel.onDraftChange("Chào")
        viewModel.onSend()
        viewModel.onLikeClick(testComment(1))
        viewModel.onReplyClick(testComment(1))
        assertEquals(listOf("list 4 null"), repository.calls)
        assertNull(viewModel.state.replyTo)

        show(testComment(1, isMine = true))
        guest.signIn(TestUser)

        assertTrue(viewModel.state.isSignedIn)
        assertTrue(
            viewModel.state.comments!!
                .single()
                .isMine,
        )
    }

    // endregion

    // region Hearts and deleting

    @Test
    fun `a heart shows at once, is sent once and takes the server's count`() {
        val reply = testComment(2, parentId = 1)
        show(testComment(1, replyCount = 1, replies = listOf(reply)))
        val viewModel = viewModel()

        fun shown() =
            viewModel.state.comments!!
                .single()
                .replies
                .single()
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate

        viewModel.onLikeClick(shown())
        viewModel.onLikeClick(shown())
        assertTrue(shown().isLiked)
        assertEquals(3, shown().likes)
        gate.complete(Unit)

        assertEquals(1, repository.calls.count { it.startsWith("like") })
        assertEquals(7, shown().likes)
    }

    @Test
    fun `a heart that fails goes back`() {
        show(testComment(1))
        val viewModel = viewModel()
        repository.error = AppError.Network

        viewModel.onLikeClick(testComment(1))

        val comment = viewModel.state.comments!!.single()
        assertFalse(comment.isLiked)
        assertEquals(2, comment.likes)
        assertEquals(R.string.common_error_network, viewModel.state.messageRes)
    }

    @Test
    fun `only one's own comment is deleted, after asking, with its replies`() {
        val mine = testComment(1, replyCount = 4, isMine = true)
        val other = testComment(2)
        show(other, mine)
        val viewModel = viewModel()

        viewModel.onRemoveClick(other)
        assertNull(viewModel.state.removal)
        viewModel.onRemoveClick(mine)
        assertTrue(repository.calls.none { it.startsWith("delete") })
        viewModel.onRemoveConfirm()

        assertEquals("delete 1", repository.calls.last())
        assertEquals(listOf(2L), viewModel.ids)
        assertEquals(1, viewModel.state.total)
        assertNull(viewModel.state.removal)
    }

    @Test
    fun `a failed delete keeps the reply, one already gone leaves`() {
        val reply = testComment(2, parentId = 1, isMine = true)
        show(testComment(1, replyCount = 1, replies = listOf(reply)))
        val viewModel = viewModel()

        repository.error = AppError.Network
        viewModel.onRemoveClick(reply)
        viewModel.onRemoveConfirm()
        assertEquals(
            1,
            viewModel.state.comments!!
                .single()
                .replies.size,
        )

        repository.error = AppError.Server("GRAMMAR_COMMENT_NOT_FOUND", 404)
        viewModel.onRemoveClick(reply)
        viewModel.onRemoveConfirm()

        val root = viewModel.state.comments!!.single()
        assertTrue(root.replies.isEmpty())
        assertEquals(0, root.replyCount)
        assertEquals(1, viewModel.state.total)
    }

    // endregion
}
