package com.toeicspace.android.feature.notification.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.Clock
import com.toeicspace.android.feature.notification.domain.AppNotification
import com.toeicspace.android.feature.notification.domain.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

data class NotificationsUiState(
    /** Null until the first page of the current filter answers. */
    val items: List<AppNotification>? = null,
    val unreadOnly: Boolean = false,
    val now: Instant = Instant.EPOCH,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    val hasMore: Boolean = false,
    val isLoadingMore: Boolean = false,
    val loadMoreFailed: Boolean = false,
    val isMarkingAll: Boolean = false,
    /** "Đọc tất cả" failed; shown once. */
    val markAllFailed: Boolean = false,
) {
    /** There may be unread ones on pages that are not loaded yet. */
    val canMarkAll: Boolean
        get() = !isMarkingAll && (hasMore || items.orEmpty().any { !it.isRead })
}

@HiltViewModel
class NotificationsViewModel
    @Inject
    constructor(
        private val repository: NotificationRepository,
        private val clock: Clock,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(NotificationsUiState())
        val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

        private var loadJob: Job? = null

        /** Read here; a page requested just before may still say otherwise. */
        private val readIds = mutableSetOf<String>()

        /** The page that brought nothing new, so the next request goes past it. */
        private var emptyHandedPage = 0

        init {
            load()
        }

        fun onRefresh() {
            _uiState.update { it.copy(isRefreshing = true) }
            load()
        }

        fun onRetry() {
            _uiState.update { it.copy(isLoading = true, error = null) }
            load()
        }

        fun onFilterSelect(unreadOnly: Boolean) {
            if (unreadOnly == _uiState.value.unreadOnly) return
            _uiState.update {
                NotificationsUiState(
                    unreadOnly = unreadOnly,
                    now = it.now,
                    isMarkingAll = it.isMarkingAll,
                )
            }
            load()
        }

        /** Marked at once: the learner is already on the way to what it is about. */
        fun onOpened(notification: AppNotification) {
            if (notification.isRead || !readIds.add(notification.id)) return
            setRead(notification.id, isRead = true)
            viewModelScope.launch {
                if (repository.markRead(notification.id) is AppResult.Failure) {
                    readIds -= notification.id
                    setRead(notification.id, isRead = false)
                }
            }
        }

        fun onMarkAllRead() {
            if (!_uiState.value.canMarkAll) return
            _uiState.update { it.copy(isMarkingAll = true) }
            viewModelScope.launch {
                val succeeded = repository.markAllRead() is AppResult.Success
                _uiState.update {
                    it.copy(
                        isMarkingAll = false,
                        markAllFailed = !succeeded,
                        items =
                            if (succeeded) {
                                it.items?.map { n ->
                                    n.copy(isRead = true)
                                }
                            } else {
                                it.items
                            },
                    )
                }
                // Pages still on their way were read before the change.
                if (succeeded) onRefresh()
            }
        }

        fun onMarkAllFailedShown() = _uiState.update { it.copy(markAllFailed = false) }

        fun onLoadMore() {
            val state = _uiState.value
            if (!state.hasMore || state.isLoadingMore || loadJob?.isActive == true) return
            val page = nextPage(state)
            _uiState.update { it.copy(isLoadingMore = true, loadMoreFailed = false) }
            loadJob =
                viewModelScope.launch {
                    val result = repository.getNotifications(state.unreadOnly, page)
                    _uiState.update { current ->
                        when (result) {
                            is AppResult.Success -> {
                                val known = current.items.orEmpty()
                                val merged = (known + result.data.items).distinctBy { it.id }
                                emptyHandedPage = if (merged.size == known.size) page else 0
                                current.copy(
                                    items = merged.withLocalReads(),
                                    hasMore = result.data.hasNextPage,
                                    isLoadingMore = false,
                                )
                            }
                            is AppResult.Failure ->
                                current.copy(isLoadingMore = false, loadMoreFailed = true)
                        }
                    }
                }
        }

        /**
         * The list moves between requests: new ones push it down, and under "Chưa đọc" everything
         * read here leaves it. So the page follows from how many of the loaded ones the server
         * still has in front, not from a counter; repeats are dropped on arrival.
         */
        private fun nextPage(state: NotificationsUiState): Int {
            if (emptyHandedPage > 0) return emptyHandedPage + 1
            val inFront = state.items.orEmpty().count { !state.unreadOnly || !it.isRead }
            return inFront / NotificationRepository.PAGE_SIZE + 1
        }

        private fun load() {
            loadJob?.cancel()
            emptyHandedPage = 0
            val unreadOnly = _uiState.value.unreadOnly
            loadJob =
                viewModelScope.launch {
                    val result = repository.getNotifications(unreadOnly, page = 1)
                    _uiState.update {
                        val loaded =
                            it.copy(
                                now = Instant.ofEpochMilli(clock.nowMillis()),
                                isLoading = false,
                                isRefreshing = false,
                                isLoadingMore = false,
                                loadMoreFailed = false,
                            )
                        when (result) {
                            is AppResult.Success ->
                                loaded.copy(
                                    items =
                                        result.data.items
                                            .distinctBy { n -> n.id }
                                            .withLocalReads(),
                                    hasMore = result.data.hasNextPage,
                                    error = null,
                                )
                            is AppResult.Failure -> loaded.copy(error = result.error)
                        }
                    }
                }
        }

        private fun List<AppNotification>.withLocalReads() =
            map { if (it.id in readIds) it.copy(isRead = true) else it }

        private fun setRead(
            id: String,
            isRead: Boolean,
        ) = _uiState.update { state ->
            state.copy(
                items = state.items?.map { if (it.id == id) it.copy(isRead = isRead) else it },
            )
        }
    }
