package com.toeicspace.android.feature.news.presentation

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.feature.news.domain.NewsProgress
import com.toeicspace.android.feature.news.domain.NewsStage
import com.toeicspace.android.feature.news.domain.NewsTopic
import com.toeicspace.android.feature.news.domain.ReaderLook
import com.toeicspace.android.feature.news.domain.ReaderStyle
import com.toeicspace.android.feature.news.presentation.list.NEWS_SEARCH_DEBOUNCE_MILLIS
import com.toeicspace.android.feature.news.presentation.list.NewsListViewModel
import com.toeicspace.android.testing.FakeNewsRepository
import com.toeicspace.android.testing.FakeSessionRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.TestUser
import com.toeicspace.android.testing.testNewsSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NewsListViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val repository = FakeNewsRepository()

    private fun TestScope.started(signedIn: Boolean = false): NewsListViewModel =
        NewsListViewModel(
            newsRepository = repository,
            sessionRepository =
                FakeSessionRepository(
                    isOnboardingCompleted = true,
                    user = if (signedIn) TestUser else null,
                    isGuest = !signedIn,
                ),
        ).also { runCurrent() }

    @Test
    fun `loads the first page`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()

            val state = viewModel.uiState.value
            assertFalse(state.isLoading)
            assertEquals(listOf("a1", "a2"), state.articles.map { it.slug })
            assertEquals(5, state.total)
            assertFalse(state.endReached)
            assertFalse(state.isSignedIn)
        }

    @Test
    fun `guests never merge, members merge before the first page`() =
        runTest(mainDispatcherRule.testDispatcher) {
            started()
            assertEquals(0, repository.mergeCount)

            val member = started(signedIn = true)
            assertEquals(1, repository.mergeCount)
            assertTrue(member.uiState.value.isSignedIn)
        }

    @Test
    fun `load more appends pages until the end`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()

            viewModel.onLoadMore()
            runCurrent()
            viewModel.onLoadMore()
            runCurrent()

            val state = viewModel.uiState.value
            assertEquals((1..5).map { "a$it" }, state.articles.map { it.slug })
            assertTrue(state.endReached)
            assertEquals(listOf(1, 2, 3), repository.requestedPages)
        }

    @Test
    fun `failed later page keeps the list and retries`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            repository.failOnPage = 2

            viewModel.onLoadMore()
            runCurrent()
            assertEquals(AppError.Network, viewModel.uiState.value.loadMoreError)
            assertEquals(2, viewModel.uiState.value.articles.size)

            repository.failOnPage = null
            viewModel.onRetryLoadMore()
            runCurrent()
            assertNull(viewModel.uiState.value.loadMoreError)
            assertEquals(4, viewModel.uiState.value.articles.size)
        }

    @Test
    fun `search waits for typing to stop`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()

            viewModel.onSearchQueryChange("wo")
            viewModel.onSearchQueryChange("work ")
            advanceTimeBy(NEWS_SEARCH_DEBOUNCE_MILLIS + 1)
            runCurrent()

            assertEquals("work", viewModel.uiState.value.filter.search)
            assertEquals(listOf("", "work"), repository.requestedFilters.map { it.search })
        }

    @Test
    fun `topic and stage filters reload from the first page and clear resets them`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()

            viewModel.onTopicSelect(NewsTopic.TRAVEL)
            runCurrent()
            viewModel.onStageSelect(NewsStage.C2)
            runCurrent()

            val filter = repository.requestedFilters.last()
            assertEquals(NewsTopic.TRAVEL, filter.topic)
            assertEquals(NewsStage.C2, filter.stage)
            assertTrue(viewModel.uiState.value.hasActiveFilter)

            viewModel.onClearFilters()
            runCurrent()
            assertFalse(viewModel.uiState.value.hasActiveFilter)
            assertEquals(listOf(1, 1, 1, 1), repository.requestedPages)
        }

    @Test
    fun `first page failure shows the error, retry recovers`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.failure = AppError.ServerUnreachable
            val viewModel = started()
            assertEquals(AppError.ServerUnreachable, viewModel.uiState.value.error)

            repository.failure = null
            viewModel.onRetry()
            runCurrent()
            assertNull(viewModel.uiState.value.error)
            assertEquals(2, viewModel.uiState.value.articles.size)
        }

    @Test
    fun `offline, the articles opened before take the place of the list`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.failure = AppError.Network
            repository.opened = listOf(testNewsSummary("read1"))
            val viewModel = started()

            var state = viewModel.uiState.value
            assertEquals(listOf("read1"), state.articles.map { it.slug })
            assertEquals(AppError.Network, state.refreshError)
            assertTrue(state.isShowingOpened)
            assertNull(state.error)
            viewModel.onLoadMore()
            runCurrent()
            assertEquals(listOf(1), repository.requestedPages)

            repository.failure = null
            viewModel.onRefresh()
            runCurrent()
            state = viewModel.uiState.value
            assertEquals(listOf("a1", "a2"), state.articles.map { it.slug })
            assertFalse(state.isShowingOpened)
            assertNull(state.refreshError)
        }

    @Test
    fun `offline refresh keeps the articles with a refresh error`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            repository.failure = AppError.Network

            viewModel.onRefresh()
            runCurrent()

            val state = viewModel.uiState.value
            assertFalse(state.isRefreshing)
            assertEquals(AppError.Network, state.refreshError)
            assertEquals(2, state.articles.size)
            assertNull(state.error)
        }

    @Test
    fun `empty result is empty, not loading`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.articles = emptyList()
            val viewModel = started()

            assertTrue(viewModel.uiState.value.isEmpty)
        }

    @Test
    fun `local progress marks cards read after coming back`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            repository.progress = mapOf("a2" to NewsProgress(done = true, readingSeconds = 300))

            viewModel.onScreenResumed()
            runCurrent()

            val (first, second) = viewModel.uiState.value.articles
            assertFalse(first.done)
            assertTrue(second.done)
            assertEquals(300, second.readingSeconds)
        }

    @Test
    fun `an article finished in the reader is ticked and counted`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started(signedIn = true)
            val before = viewModel.uiState.value.doneCount
            repository.progress = mapOf("a1" to NewsProgress(done = true, readingSeconds = 90))

            repository.progressChanges.tryEmit(Unit)
            runCurrent()

            val state = viewModel.uiState.value
            assertTrue(state.articles.first { it.slug == "a1" }.done)
            assertEquals(before + 1, state.doneCount)

            viewModel.onScreenResumed()
            runCurrent()
            assertEquals(before + 1, viewModel.uiState.value.doneCount)
        }

    @Test
    fun `the paper picked on the list is kept for the reader`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            val look = ReaderLook(style = ReaderStyle.MODERN, isDark = true)

            viewModel.onLookChange(look)
            runCurrent()

            assertEquals(look, viewModel.uiState.value.look)
            assertEquals(look, repository.localReaderMode()?.look)
        }
}
