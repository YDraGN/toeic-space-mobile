package com.toeicspace.android.feature.classes.presentation.posts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.classes.domain.ClassFeedUpdates
import com.toeicspace.android.feature.classes.domain.ClassPost
import com.toeicspace.android.feature.classes.domain.ClassPostRepository
import com.toeicspace.android.feature.classes.domain.FeedEvent
import com.toeicspace.android.feature.classes.domain.FeedSignal
import com.toeicspace.android.feature.classes.domain.PostChange
import com.toeicspace.android.feature.classes.domain.PostPage
import com.toeicspace.android.feature.classes.domain.after
import com.toeicspace.android.feature.classes.navigation.ClassPostsDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ClassPostsUiState(
    /** Null until the first page answers. */
    val posts: List<ClassPost>? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    val hasMore: Boolean = false,
    val isLoadingMore: Boolean = false,
    val loadMoreFailed: Boolean = false,
    val message: PostMessage? = null,
    /** Posts that arrived while the feed was being read; they wait behind the "new posts" button. */
    val unseenIds: Set<String> = emptySet(),
) {
    val visiblePosts: List<ClassPost>? =
        if (unseenIds.isEmpty()) posts else posts?.filterNot { it.id in unseenIds }

    val newPostCount: Int = posts.orEmpty().count { it.id in unseenIds }
}

@HiltViewModel
class ClassPostsViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val repository: ClassPostRepository,
        private val updates: ClassFeedUpdates,
    ) : ViewModel() {
        private val classId: String =
            checkNotNull(savedStateHandle[ClassPostsDestination.ARG_CLASS_ID])

        private val _uiState = MutableStateFlow(ClassPostsUiState())
        val uiState: StateFlow<ClassPostsUiState> = _uiState.asStateFlow()

        private val paging = PostPaging(ClassPostRepository.PAGE_SIZE)
        private val heartsInFlight = mutableSetOf<String>()
        private var loadJob: Job? = null

        /** Counts what loading did to the list, so a quiet reread knows when it is outdated. */
        private var listVersion = 0

        init {
            viewModelScope.launch {
                repository.changes.collect { change ->
                    // The server decides where a new post goes, below the pinned ones.
                    if (change == PostChange.Created) load() else apply(change)
                }
            }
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

        /** Runs for as long as the feed is on screen. */
        suspend fun followUpdates() = updates.watch(classId).inBursts().collect(::onSignals)

        fun onShowNewPosts() = _uiState.update { it.copy(unseenIds = emptySet()) }

        fun onMessageShown() = _uiState.update { it.copy(message = null) }

        fun onHeartClick(postId: String) {
            val post = _uiState.value.posts?.firstOrNull { it.id == postId } ?: return
            if (!heartsInFlight.add(postId)) return
            val hearted = !post.isHearted
            setHeart(postId, hearted)
            viewModelScope.launch {
                val result = repository.setHeart(classId, postId, hearted)
                heartsInFlight -= postId
                if (result is AppResult.Failure) {
                    setHeart(postId, !hearted)
                    _uiState.update { it.copy(message = PostMessage.Failed(result.error)) }
                }
            }
        }

        fun onLoadMore() {
            val state = _uiState.value
            if (!state.hasMore || state.isLoadingMore || loadJob?.isActive == true) return
            val page = paging.next(state.posts.orEmpty().size)
            _uiState.update { it.copy(isLoadingMore = true, loadMoreFailed = false) }
            loadJob =
                viewModelScope.launch {
                    when (val result = repository.getPosts(classId, page)) {
                        is AppResult.Success -> {
                            val known = _uiState.value.posts.orEmpty()
                            val merged = (known + result.data.items).distinctBy { it.id }
                            paging.onLoaded(page, broughtNew = merged.size > known.size)
                            listVersion++
                            _uiState.update {
                                it.copy(
                                    posts = merged,
                                    hasMore = result.data.hasMore,
                                    isLoadingMore = false,
                                )
                            }
                        }
                        is AppResult.Failure ->
                            _uiState.update {
                                it.copy(isLoadingMore = false, loadMoreFailed = true)
                            }
                    }
                }
        }

        private fun load() {
            loadJob?.cancel()
            paging.reset()
            loadJob =
                viewModelScope.launch {
                    val result = repository.getPosts(classId, page = 1)
                    listVersion++
                    _uiState.update {
                        val loaded =
                            it.copy(
                                isLoading = false,
                                isRefreshing = false,
                                isLoadingMore = false,
                                loadMoreFailed = false,
                            )
                        when (result) {
                            is AppResult.Success ->
                                loaded.copy(
                                    posts = result.data.items,
                                    unseenIds = emptySet(),
                                    hasMore = result.data.hasMore,
                                    error = null,
                                )
                            is AppResult.Failure -> loaded.copy(error = result.error)
                        }
                    }
                }
        }

        private suspend fun onSignals(signals: Set<FeedSignal>) {
            val rereadIds = linkedSetOf<String>()
            var isListOutdated = false
            signals.forEach { signal ->
                when (signal) {
                    // The answer says why the class is closed to this user.
                    FeedSignal.Denied, FeedSignal.Joined -> isListOutdated = true
                    is FeedSignal.Changed ->
                        when (signal.event) {
                            FeedEvent.POST_CREATED,
                            FeedEvent.PINNED_CHANGED,
                            FeedEvent.VISIBILITY_CHANGED,
                            -> isListOutdated = true
                            FeedEvent.POST_DELETED -> apply(PostChange.Removed(signal.postId))
                            FeedEvent.POST_UPDATED,
                            FeedEvent.REPLY_PERMISSION_CHANGED,
                            FeedEvent.HEART_CHANGED,
                            FeedEvent.REPLY_CREATED,
                            FeedEvent.REPLY_DELETED,
                            -> rereadIds += signal.postId
                            // Replies are not shown here.
                            FeedEvent.REPLY_UPDATED -> Unit
                        }
                }
            }
            if (isListOutdated) {
                rereadList()
            } else {
                // The repository tells every screen what it read.
                rereadIds
                    .filter { id -> _uiState.value.posts?.any { it.id == id } == true }
                    .forEach { repository.getPost(classId, it) }
            }
        }

        /** Brings the loaded pages up to date in place; posts that are new wait to be asked for. */
        private suspend fun rereadList() {
            while (true) {
                loadJob?.join()
                val state = _uiState.value
                val known = state.posts ?: return load()
                val version = listVersion
                val result =
                    rereadPages(known, state.hasMore, ClassPost::id) { page ->
                        repository.getPosts(classId, page)
                    }
                // Loaded more, or everything again, meanwhile: compare with what is there now.
                if (version != listVersion) continue
                when (result) {
                    is AppResult.Success -> showReread(result.data)
                    is AppResult.Failure ->
                        if (result.error.isAccessLost) {
                            _uiState.update { it.copy(error = result.error) }
                        }
                }
                return
            }
        }

        private fun showReread(page: PostPage<ClassPost>) {
            paging.reset()
            _uiState.update { state ->
                val knownIds = state.posts.orEmpty().mapTo(mutableSetOf()) { it.id }
                val lastKnown = page.items.indexOfLast { it.id in knownIds }
                // Those after the last known post only continue the list.
                val arrived = page.items.take(lastKnown + 1).map { it.id } - knownIds
                val ids = page.items.mapTo(mutableSetOf()) { it.id }
                state.copy(
                    posts = page.items,
                    unseenIds = state.unseenIds.intersect(ids) + arrived,
                    hasMore = page.hasMore,
                    error = null,
                )
            }
        }

        private fun apply(change: PostChange) =
            _uiState.update { state ->
                state.copy(posts = state.posts?.mapNotNull { it.after(change) })
            }

        private fun setHeart(
            postId: String,
            hearted: Boolean,
        ) = _uiState.update { state ->
            state.copy(
                posts =
                    state.posts?.map { if (it.id == postId) it.withHeart(hearted) else it },
            )
        }
    }
