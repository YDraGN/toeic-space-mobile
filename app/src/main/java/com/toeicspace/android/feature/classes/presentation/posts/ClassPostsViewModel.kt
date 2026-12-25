package com.toeicspace.android.feature.classes.presentation.posts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.classes.domain.ClassPost
import com.toeicspace.android.feature.classes.domain.ClassPostRepository
import com.toeicspace.android.feature.classes.domain.PostChange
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
)

@HiltViewModel
class ClassPostsViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val repository: ClassPostRepository,
    ) : ViewModel() {
        private val classId: String =
            checkNotNull(savedStateHandle[ClassPostsDestination.ARG_CLASS_ID])

        private val _uiState = MutableStateFlow(ClassPostsUiState())
        val uiState: StateFlow<ClassPostsUiState> = _uiState.asStateFlow()

        private val paging = PostPaging(ClassPostRepository.PAGE_SIZE)
        private val heartsInFlight = mutableSetOf<String>()
        private var loadJob: Job? = null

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
                                    hasMore = result.data.hasMore,
                                    error = null,
                                )
                            is AppResult.Failure -> loaded.copy(error = result.error)
                        }
                    }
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
