package com.toeicspace.android.feature.news.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.toStaleError
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.news.domain.NewsArticleSummary
import com.toeicspace.android.feature.news.domain.NewsFilter
import com.toeicspace.android.feature.news.domain.NewsProgress
import com.toeicspace.android.feature.news.domain.NewsRepository
import com.toeicspace.android.feature.news.domain.NewsStage
import com.toeicspace.android.feature.news.domain.NewsTopic
import com.toeicspace.android.feature.news.domain.ReaderLook
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Wait this long after the last keystroke before searching (the web waits 300 ms). */
internal const val NEWS_SEARCH_DEBOUNCE_MILLIS = 400L

data class NewsListUiState(
    /** What is in the search box; it reaches [filter] after [NEWS_SEARCH_DEBOUNCE_MILLIS]. */
    val searchQuery: String = "",
    val filter: NewsFilter = NewsFilter(),
    val articles: List<NewsArticleSummary> = emptyList(),
    val total: Int = 0,
    val doneCount: Int = 0,
    val isSignedIn: Boolean = false,
    /** The list is printed on the same paper as the articles. */
    val look: ReaderLook = ReaderLook(),
    /** The first page is loading and there is nothing to show yet. */
    val isLoading: Boolean = true,
    /** Pull to refresh: the current list stays on screen until the new one arrives. */
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    /** The first page failed; the list is replaced by an error. */
    val error: AppError? = null,
    /** A refresh failed while articles were on screen; they stay, with a banner. */
    val refreshError: AppError? = null,
    /** A later page failed; the loaded articles stay and the footer offers a retry. */
    val loadMoreError: AppError? = null,
    val endReached: Boolean = false,
    /** The list could not be loaded: [articles] are the ones opened before on this device. */
    val isShowingOpened: Boolean = false,
) {
    val hasActiveFilter: Boolean get() = filter != NewsFilter()

    val isEmpty: Boolean get() = !isLoading && error == null && articles.isEmpty()
}

@HiltViewModel
class NewsListViewModel
    @Inject
    constructor(
        private val newsRepository: NewsRepository,
        private val sessionRepository: SessionRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(NewsListUiState())
        val uiState: StateFlow<NewsListUiState> = _uiState.asStateFlow()

        private var nextPage = 1
        private var loadJob: Job? = null
        private var searchJob: Job? = null

        init {
            viewModelScope.launch {
                newsRepository.progressChanges.collect { showProgress() }
            }
            viewModelScope.launch {
                loadLook()
                val session =
                    sessionRepository.session
                        .filterIsInstance<SessionState.Ready>()
                        .first()
                _uiState.update { it.copy(isSignedIn = session.isSignedIn) }
                // A guest who just signed in brings the articles read on this device along first,
                // so the first page already counts them.
                if (session.isSignedIn) newsRepository.mergeGuestReadings()
                loadFirstPage()
            }
        }

        private suspend fun loadLook() {
            val look = newsRepository.localReaderMode()?.look ?: return
            _uiState.update { it.copy(look = look) }
        }

        /** The same choice the reader keeps; its next article opens on this paper too. */
        fun onLookChange(look: ReaderLook) {
            if (_uiState.value.look == look) return
            _uiState.update { it.copy(look = look) }
            viewModelScope.launch { newsRepository.setLocalReaderLook(look) }
        }

        fun onSearchQueryChange(query: String) {
            _uiState.update { it.copy(searchQuery = query) }
            searchJob?.cancel()
            searchJob =
                viewModelScope.launch {
                    delay(NEWS_SEARCH_DEBOUNCE_MILLIS)
                    applyFilter { copy(search = query.trim()) }
                }
        }

        /** Search now, without waiting for the debounce (the keyboard's search key). */
        fun onSearchSubmit() {
            searchJob?.cancel()
            val query = _uiState.value.searchQuery
            applyFilter { copy(search = query.trim()) }
        }

        fun onTopicSelect(topic: NewsTopic?) = applyFilter { copy(topic = topic) }

        fun onStageSelect(stage: NewsStage?) = applyFilter { copy(stage = stage) }

        fun onClearFilters() {
            searchJob?.cancel()
            _uiState.update { it.copy(searchQuery = "") }
            applyFilter { NewsFilter() }
        }

        fun onRetry() = loadFirstPage()

        fun onRefresh() {
            if (_uiState.value.isLoading) return
            loadFirstPage(refreshing = true)
        }

        /** Back from an article: show what was read there without reloading the list. */
        fun onScreenResumed() {
            if (_uiState.value.articles.isEmpty()) return
            viewModelScope.launch {
                loadLook()
                showProgress()
            }
        }

        private suspend fun showProgress() {
            val progress = newsRepository.knownProgress()
            _uiState.update { state ->
                val articles = state.articles.withProgress(progress)
                val newlyDone = articles.count { it.done } - state.articles.count { it.done }
                state.copy(articles = articles, doneCount = state.doneCount + newlyDone)
            }
        }

        /** Called when the list nears its end. */
        fun onLoadMore() {
            val state = _uiState.value
            if (state.isLoading || state.isRefreshing || state.isLoadingMore) return
            if (state.endReached || state.error != null || state.loadMoreError != null) return
            loadNextPage()
        }

        fun onRetryLoadMore() {
            if (_uiState.value.isLoadingMore) return
            _uiState.update { it.copy(loadMoreError = null) }
            loadNextPage()
        }

        private fun applyFilter(transform: NewsFilter.() -> NewsFilter) {
            val current = _uiState.value.filter
            val updated = current.transform()
            if (updated == current) return
            _uiState.update { it.copy(filter = updated) }
            loadFirstPage()
        }

        private fun loadFirstPage(refreshing: Boolean = false) {
            // A newer filter wins: the answer to an older request must not land on top of it.
            loadJob?.cancel()
            _uiState.update {
                if (refreshing) {
                    it.copy(isRefreshing = true, loadMoreError = null)
                } else {
                    it.copy(
                        isLoading = true,
                        articles = emptyList(),
                        total = 0,
                        error = null,
                        refreshError = null,
                        loadMoreError = null,
                        isLoadingMore = false,
                        endReached = false,
                        isShowingOpened = false,
                    )
                }
            }
            val filter = _uiState.value.filter
            loadJob =
                viewModelScope.launch {
                    when (val result = newsRepository.getArticles(filter, page = 1)) {
                        is AppResult.Success -> {
                            val page = result.data
                            val progress = newsRepository.knownProgress()
                            nextPage = 2
                            _uiState.update {
                                it.copy(
                                    articles = page.items.withProgress(progress),
                                    total = page.total,
                                    doneCount = page.doneCount,
                                    isLoading = false,
                                    isRefreshing = false,
                                    isLoadingMore = false,
                                    error = null,
                                    refreshError = null,
                                    endReached = !page.hasNextPage,
                                    isShowingOpened = false,
                                )
                            }
                        }
                        is AppResult.Failure -> onFirstPageFailed(result.error, filter, refreshing)
                    }
                }
        }

        /**
         * A failed refresh keeps the list it already has. An empty screen shows the articles
         * opened before, which can still be read, and the error only when there are none.
         */
        private suspend fun onFirstPageFailed(
            error: AppError,
            filter: NewsFilter,
            refreshing: Boolean,
        ) {
            if (refreshing && _uiState.value.articles.isNotEmpty()) {
                _uiState.update { it.copy(isRefreshing = false, refreshError = error) }
                return
            }
            val opened =
                newsRepository.openedArticles(filter).withProgress(newsRepository.knownProgress())
            _uiState.update {
                if (opened.isEmpty()) {
                    it.copy(isLoading = false, isRefreshing = false, error = error)
                } else {
                    it.copy(
                        articles = opened,
                        total = opened.size,
                        isLoading = false,
                        isRefreshing = false,
                        error = null,
                        refreshError = error.toStaleError(),
                        endReached = true,
                        isShowingOpened = true,
                    )
                }
            }
        }

        private fun loadNextPage() {
            _uiState.update { it.copy(isLoadingMore = true) }
            val filter = _uiState.value.filter
            val page = nextPage
            loadJob =
                viewModelScope.launch {
                    when (val result = newsRepository.getArticles(filter, page = page)) {
                        is AppResult.Success -> {
                            nextPage = page + 1
                            val progress = newsRepository.knownProgress()
                            _uiState.update { state ->
                                // An article published between two pages shifts the rest down by one.
                                val known = state.articles.mapTo(HashSet()) { it.slug }
                                state.copy(
                                    articles =
                                        state.articles +
                                            result.data.items
                                                .filterNot { it.slug in known }
                                                .withProgress(progress),
                                    total = result.data.total,
                                    isLoadingMore = false,
                                    endReached = !result.data.hasNextPage,
                                )
                            }
                        }
                        is AppResult.Failure ->
                            _uiState.update {
                                it.copy(
                                    isLoadingMore = false,
                                    loadMoreError = result.error,
                                )
                            }
                    }
                }
        }
    }

/** The server's progress wins when it says more; local progress fills in for guests. */
internal fun List<NewsArticleSummary>.withProgress(
    progress: Map<String, NewsProgress>,
): List<NewsArticleSummary> =
    map { article ->
        val local = progress[article.slug] ?: return@map article
        article.copy(
            done = article.done || local.done,
            readingSeconds = maxOf(article.readingSeconds ?: 0, local.readingSeconds),
        )
    }
