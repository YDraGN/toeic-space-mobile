package com.toeicspace.android.feature.video.presentation

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.video.presentation.catalog.VideoCatalogViewModel
import com.toeicspace.android.testing.FakeVideoRepository
import com.toeicspace.android.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VideoCatalogViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val repository = FakeVideoRepository()

    private fun TestScope.started() = VideoCatalogViewModel(repository).also { runCurrent() }

    @Test
    fun `loads the topic rows`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val state = started().uiState.value

            assertFalse(state.isLoading)
            assertEquals(listOf("daily", "travel"), state.topics.map { it.slug })
        }

    @Test
    fun `a failed first load shows the error, retry loads again`() =
        runTest(mainDispatcherRule.testDispatcher) {
            repository.catalogResult = FakeVideoRepository.Offline
            val viewModel = started()
            assertEquals(AppError.Network, viewModel.uiState.value.error)

            repository.catalogResult = FakeVideoRepository().catalogResult
            viewModel.onRetry()
            runCurrent()

            assertEquals(null, viewModel.uiState.value.error)
            assertEquals(2, repository.catalogCalls)
        }

    @Test
    fun `a failed refresh keeps the rows on screen`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            repository.catalogResult = FakeVideoRepository.Offline

            viewModel.onRefresh()
            runCurrent()

            val state = viewModel.uiState.value
            assertEquals(2, state.topics.size)
            assertEquals(AppError.Network, state.refreshError)
            assertFalse(state.isRefreshing)
        }

    @Test
    fun `load more appends the next page without duplicates`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()

            viewModel.onLoadMore("daily")
            runCurrent()

            val daily =
                viewModel.uiState.value.topics
                    .first { it.slug == "daily" }
            assertEquals(listOf("daily" to 2), repository.pageRequests)
            assertEquals(listOf("a", "b", "d"), daily.videos.map { it.videoId })
            assertFalse(daily.hasMore)
        }

    @Test
    fun `rows without more pages never ask, a failed page offers a retry`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = started()
            viewModel.onLoadMore("travel")
            runCurrent()
            assertTrue(repository.pageRequests.isEmpty())

            repository.pageResult = AppResult.Failure(AppError.ServerUnreachable)
            viewModel.onLoadMore("daily")
            runCurrent()

            val state = viewModel.uiState.value
            assertTrue("daily" in state.loadMoreFailed)
            assertTrue(state.loadingMore.isEmpty())
        }
}
