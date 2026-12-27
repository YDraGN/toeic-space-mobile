package com.toeicspace.android.feature.classes.presentation

import androidx.lifecycle.SavedStateHandle
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.feature.classes.domain.ClassPost
import com.toeicspace.android.feature.classes.domain.FeedEvent
import com.toeicspace.android.feature.classes.domain.FeedSignal
import com.toeicspace.android.feature.classes.presentation.posts.ClassPostsViewModel
import com.toeicspace.android.feature.classes.presentation.posts.PostDetailViewModel
import com.toeicspace.android.testing.FakeClassFeedUpdates
import com.toeicspace.android.testing.FakeClassPostRepository
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.TestUser
import com.toeicspace.android.testing.testPost
import com.toeicspace.android.testing.testReply
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ClassFeedLiveTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeClassPostRepository()
    private val updates = FakeClassFeedUpdates()

    private fun TestScope.feed(): ClassPostsViewModel {
        val handle = SavedStateHandle(mapOf("classId" to "c1"))
        val viewModel = ClassPostsViewModel(handle, repository, updates)
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.followUpdates() }
        repository.calls.clear()
        return viewModel
    }

    private fun TestScope.detail(): PostDetailViewModel {
        val handle = SavedStateHandle(mapOf("classId" to "c1", "postId" to "p1"))
        val session = FakeSessionRepository(user = TestUser)
        val viewModel = PostDetailViewModel(handle, repository, updates, session)
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.followUpdates() }
        repository.calls.clear()
        return viewModel
    }

    private fun live(test: suspend TestScope.() -> Unit) =
        runTest(mainDispatcherRule.testDispatcher) { test() }

    private fun TestScope.settle() = advanceTimeBy(1_000)

    private fun posts(range: IntRange) = range.map { testPost("p$it") }

    private val List<ClassPost>?.ids get() = orEmpty().map { it.id }

    // region Feed

    @Test
    fun `a burst of events costs one read`() =
        live {
            repository.posts = posts(1..3)
            feed()
            repeat(10) { updates.send(FeedEvent.HEART_CHANGED) }
            updates.send(FeedEvent.REPLY_CREATED)
            settle()
            assertEquals(listOf("post p1"), repository.calls)
        }

    @Test
    fun `a new post waits behind the button and the list stays put`() =
        live {
            repository.posts = posts(1..45)
            val viewModel = feed()
            viewModel.onLoadMore()
            val before = viewModel.uiState.value.visiblePosts.ids

            repository.posts = listOf(testPost("new")) + repository.posts
            updates.send(FeedEvent.POST_CREATED, "new")
            settle()

            val state = viewModel.uiState.value
            assertEquals(1, state.newPostCount)
            assertEquals(before, state.visiblePosts.ids.take(before.size))
            assertFalse("new" in state.visiblePosts.ids)

            viewModel.onShowNewPosts()
            assertEquals(
                "new",
                viewModel.uiState.value.visiblePosts.ids
                    .first(),
            )
            assertEquals(0, viewModel.uiState.value.newPostCount)
            viewModel.onLoadMore()
            assertEquals(
                46,
                viewModel.uiState.value.posts
                    ?.size,
            )
        }

    @Test
    fun `the first post of a class shows at once`() =
        live {
            val viewModel = feed()
            repository.posts = posts(1..1)
            updates.send(FeedEvent.POST_CREATED)
            settle()
            assertEquals(listOf("p1"), viewModel.uiState.value.visiblePosts.ids)
        }

    @Test
    fun `a deleted post goes without a read and a hidden one after it`() =
        live {
            repository.posts = posts(1..3)
            val viewModel = feed()
            updates.send(FeedEvent.POST_DELETED, "p1")
            settle()
            assertEquals(listOf("p2", "p3"), viewModel.uiState.value.visiblePosts.ids)
            assertTrue(repository.calls.isEmpty())

            repository.posts = posts(3..3)
            updates.send(FeedEvent.VISIBILITY_CHANGED, "p2")
            settle()
            assertEquals(listOf("p3"), viewModel.uiState.value.visiblePosts.ids)
        }

    @Test
    fun `joining again reads the loaded pages again`() =
        live {
            repository.posts = posts(1..45)
            val viewModel = feed()
            viewModel.onLoadMore()
            repository.calls.clear()
            repository.posts = repository.posts.map { it.copy(replyCount = 7) }

            updates.signals.tryEmit(FeedSignal.Joined)
            settle()

            assertEquals(listOf("posts 1", "posts 2"), repository.calls)
            val posts =
                viewModel.uiState.value.visiblePosts
                    .orEmpty()
            assertEquals(40, posts.size)
            assertTrue(posts.all { it.replyCount == 7 })
        }

    @Test
    fun `a quiet read that fails changes nothing, lost access is shown`() =
        live {
            repository.posts = posts(1..3)
            val viewModel = feed()
            val before = viewModel.uiState.value
            repository.error = AppError.ServerUnreachable
            updates.send(FeedEvent.POST_CREATED, "p9")
            settle()
            assertEquals(before, viewModel.uiState.value)

            val denied = AppError.Server("FORBIDDEN_CLASS", 403)
            repository.error = denied
            updates.signals.tryEmit(FeedSignal.Denied)
            settle()
            assertEquals(denied, viewModel.uiState.value.error)
        }

    @Test
    fun `without live updates the feed still refreshes`() =
        live {
            repository.posts = posts(1..1)
            val viewModel = feed()
            repository.posts = posts(1..2)
            viewModel.onRefresh()
            assertEquals(listOf("p1", "p2"), viewModel.uiState.value.visiblePosts.ids)
            assertFalse(viewModel.uiState.value.isRefreshing)
        }

    // endregion

    // region One post

    @Test
    fun `a new reply is added and the unsent one is kept`() =
        live {
            repository.posts = posts(1..1)
            repository.replies = (1..20).map { testReply("r$it") }
            val viewModel = detail()
            viewModel.onDraftChange("Đang viết")
            repository.replies = repository.replies + testReply("r21")

            updates.send(FeedEvent.REPLY_CREATED)
            updates.send(FeedEvent.REPLY_CREATED, "other")
            settle()

            val state = viewModel.uiState.value
            assertEquals("r21", state.replies?.last()?.id)
            assertEquals(21, state.replies?.size)
            assertEquals("Đang viết", state.draft)
            assertEquals(listOf("post p1", "replies 2"), repository.calls)
        }

    @Test
    fun `events of other posts are ignored`() =
        live {
            repository.posts = posts(1..2)
            detail()
            updates.send(FeedEvent.POST_UPDATED, "p2")
            settle()
            assertTrue(repository.calls.isEmpty())
        }

    @Test
    fun `a removed reply goes, and replies turned off close the field`() =
        live {
            repository.posts = posts(1..1)
            repository.replies = (1..25).map { testReply("r$it") }
            val viewModel = detail()
            repository.replies = repository.replies.drop(1)
            repository.posts = listOf(testPost("p1", allowReplies = false))

            updates.send(FeedEvent.REPLY_DELETED)
            updates.send(FeedEvent.REPLY_PERMISSION_CHANGED)
            settle()

            val state = viewModel.uiState.value
            assertEquals("r2", state.replies?.first()?.id)
            assertTrue(state.replies.orEmpty().size >= 20)
            assertFalse(state.canWrite)
        }

    @Test
    fun `a post deleted by someone else is said to be gone`() =
        live {
            repository.posts = posts(1..1)
            val viewModel = detail()
            repository.posts = emptyList()
            updates.send(FeedEvent.POST_DELETED)
            settle()
            assertNull(viewModel.uiState.value.post)
            assertNotNull(viewModel.uiState.value.error)
        }

    @Test
    fun `joining after a failed load loads the post`() =
        live {
            repository.posts = posts(1..1)
            repository.error = AppError.ServerUnreachable
            val viewModel = detail()
            assertNull(viewModel.uiState.value.post)

            repository.error = null
            updates.signals.tryEmit(FeedSignal.Joined)
            settle()
            assertNotNull(viewModel.uiState.value.post)
        }

    // endregion
}
