package com.toeicspace.android.feature.video.presentation.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.video.domain.CatalogTopic
import com.toeicspace.android.feature.video.domain.VideoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VideoCatalogUiState(
    val topics: List<CatalogTopic> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    /** The catalog failed and there is nothing to show. */
    val error: AppError? = null,
    /** A refresh failed while topics were on screen; they stay, with a banner. */
    val refreshError: AppError? = null,
    /** Topic rows fetching their next page. */
    val loadingMore: Set<String> = emptySet(),
    /** Topic rows whose next page failed; the row offers a retry. */
    val loadMoreFailed: Set<String> = emptySet(),
) {
    val isEmpty: Boolean get() =
        !isLoading &&
            error == null &&
            topics.none { it.videos.isNotEmpty() }
}

/** The public catalog: topic rows with their first page, each row paging on its own. */
@HiltViewModel
class VideoCatalogViewModel
    @Inject
    constructor(
        private val videoRepository: VideoRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(VideoCatalogUiState())
        val uiState: StateFlow<VideoCatalogUiState> = _uiState.asStateFlow()

        private var loadJob: Job? = null

        init {
            load(refreshing = false)
        }

        fun onRetry() = load(refreshing = false)

        fun onRefresh() {
            if (_uiState.value.isLoading) return
            load(refreshing = true)
        }

        /** The end of a topic row came into view, or its retry was tapped. */
        fun onLoadMore(slug: String) {
            val state = _uiState.value
            val topic = state.topics.firstOrNull { it.slug == slug } ?: return
            if (!topic.hasMore || slug in state.loadingMore) return
            _uiState.update {
                it.copy(
                    loadingMore = it.loadingMore + slug,
                    loadMoreFailed =
                        it.loadMoreFailed - slug,
                )
            }
            viewModelScope.launch {
                val result = videoRepository.getCatalogTopicPage(slug, offset = topic.nextOffset)
                _uiState.update { current ->
                    when (result) {
                        is AppResult.Success -> {
                            val page = result.data
                            current.copy(
                                topics =
                                    current.topics.map { row ->
                                        if (row.slug != slug) {
                                            row
                                        } else {
                                            val known = row.videos.map { it.videoId }.toSet()
                                            row.copy(
                                                videos =
                                                    row.videos +
                                                        page.videos.filterNot {
                                                            it.videoId in known
                                                        },
                                                hasMore = page.hasMore,
                                                nextOffset = page.nextOffset,
                                            )
                                        }
                                    },
                                loadingMore = current.loadingMore - slug,
                            )
                        }
                        is AppResult.Failure ->
                            current.copy(
                                loadingMore = current.loadingMore - slug,
                                loadMoreFailed = current.loadMoreFailed + slug,
                            )
                    }
                }
            }
        }

        private fun load(refreshing: Boolean) {
            loadJob?.cancel()
            _uiState.update {
                if (refreshing) {
                    it.copy(isRefreshing = true, refreshError = null)
                } else {
                    it.copy(isLoading = true, error = null, refreshError = null)
                }
            }
            loadJob =
                viewModelScope.launch {
                    when (val result = videoRepository.getCatalog()) {
                        is AppResult.Success ->
                            _uiState.update {
                                it.copy(
                                    topics = result.data,
                                    isLoading = false,
                                    isRefreshing = false,
                                    error = null,
                                    loadingMore = emptySet(),
                                    loadMoreFailed = emptySet(),
                                )
                            }
                        is AppResult.Failure ->
                            _uiState.update {
                                if (refreshing && it.topics.isNotEmpty()) {
                                    it.copy(isRefreshing = false, refreshError = result.error)
                                } else {
                                    it.copy(
                                        isLoading = false,
                                        isRefreshing = false,
                                        error = result.error,
                                    )
                                }
                            }
                    }
                }
        }
    }
