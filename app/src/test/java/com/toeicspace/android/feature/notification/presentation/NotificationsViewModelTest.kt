package com.toeicspace.android.feature.notification.presentation

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.testing.FakeNotificationRepository
import com.toeicspace.android.testing.MainDispatcherRule
import com.toeicspace.android.testing.testNotification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NotificationsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeNotificationRepository((1..50).map { testNotification("n$it") })

    private fun viewModel() = NotificationsViewModel(repository, clock = { 0L })

    private val NotificationsViewModel.ids get() =
        uiState.value.items
            .orEmpty()
            .map { it.id }

    private fun NotificationsViewModel.item(id: String) =
        uiState.value.items
            .orEmpty()
            .first { it.id == id }

    @Test
    fun `pages follow one another until the end`() {
        val viewModel = viewModel()
        repeat(4) { viewModel.onLoadMore() }

        assertEquals(repository.all.map { it.id }, viewModel.ids)
        assertEquals(listOf(1, 2, 3), repository.requestedPages)
        assertFalse(viewModel.uiState.value.hasMore)
    }

    @Test
    fun `reading under the unread filter does not make later ones skip`() {
        val viewModel = viewModel()
        viewModel.onFilterSelect(unreadOnly = true)
        viewModel.ids.take(5).forEach { viewModel.onOpened(viewModel.item(it)) }
        repeat(4) { viewModel.onLoadMore() }

        assertEquals(repository.all.map { it.id }, viewModel.ids)
        assertTrue(viewModel.item("n1").isRead)
    }

    @Test
    fun `a page pushed down by new arrivals neither repeats nor stalls`() {
        val viewModel = viewModel()
        val old = repository.all
        repository.all = (1..25).map { testNotification("new$it") } + old
        repeat(5) { viewModel.onLoadMore() }

        assertEquals(viewModel.ids.distinct(), viewModel.ids)
        assertTrue(viewModel.ids.containsAll(old.map { it.id }))
        assertFalse(viewModel.uiState.value.hasMore)
    }

    @Test
    fun `opening marks it read once, and takes that back when it fails`() {
        val viewModel = viewModel()
        repeat(2) { viewModel.onOpened(viewModel.item("n1")) }
        assertEquals(listOf("n1"), repository.markedRead)
        assertTrue(viewModel.item("n1").isRead)

        repository.error = AppError.Network
        viewModel.onOpened(viewModel.item("n2"))
        assertFalse(viewModel.item("n2").isRead)
    }

    @Test
    fun `mark all empties the unread list, a failure is said once`() {
        val viewModel = viewModel()
        viewModel.onFilterSelect(unreadOnly = true)
        repository.error = AppError.ServerUnreachable
        viewModel.onMarkAllRead()
        assertTrue(viewModel.uiState.value.markAllFailed)
        assertFalse(viewModel.item("n1").isRead)
        viewModel.onMarkAllFailedShown()

        repository.error = null
        viewModel.onMarkAllRead()
        assertEquals(emptyList<String>(), viewModel.ids)
        assertFalse(viewModel.uiState.value.canMarkAll)
        assertFalse(viewModel.uiState.value.markAllFailed)
    }

    @Test
    fun `a failed refresh or next page keeps the list, a failed first load can be retried`() {
        val loaded = viewModel()
        repository.error = AppError.Network
        loaded.onLoadMore()
        assertTrue(loaded.uiState.value.loadMoreFailed)
        loaded.onRefresh()
        assertEquals(20, loaded.ids.size)
        assertEquals(AppError.Network, loaded.uiState.value.error)

        val empty = viewModel()
        assertNull(empty.uiState.value.items)
        repository.error = null
        empty.onRetry()
        assertEquals(20, empty.ids.size)
        assertNull(empty.uiState.value.error)
    }
}
