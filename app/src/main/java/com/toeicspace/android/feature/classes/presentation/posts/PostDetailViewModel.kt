package com.toeicspace.android.feature.classes.presentation.posts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.classes.domain.ClassPost
import com.toeicspace.android.feature.classes.domain.ClassPostRepository
import com.toeicspace.android.feature.classes.domain.PostLimits
import com.toeicspace.android.feature.classes.domain.PostReply
import com.toeicspace.android.feature.classes.domain.after
import com.toeicspace.android.feature.classes.navigation.PostDetailDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** What the dialog asks about before it is gone for good. */
sealed interface PostRemoval {
    data object Post : PostRemoval

    data class Reply(
        val replyId: String,
    ) : PostRemoval
}

data class PostDetailUiState(
    val post: ClassPost? = null,
    /** Decides which replies can be edited. */
    val userId: String? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    /** Null until the first page answers. */
    val replies: List<PostReply>? = null,
    val repliesError: AppError? = null,
    val hasMoreReplies: Boolean = false,
    val isLoadingReplies: Boolean = false,
    val draft: String = "",
    /** The reply [draft] replaces, or null when it is a new one. */
    val editingReplyId: String? = null,
    val isSending: Boolean = false,
    val removal: PostRemoval? = null,
    val isRemoving: Boolean = false,
    val openingFileId: String? = null,
    val message: PostMessage? = null,
) {
    val isOwnPost: Boolean get() = post?.isOwnedBy(userId) == true

    val isDraftAllowed: Boolean
        get() = draft.length <= PostLimits.MAX_REPLY && PostLimits.isAllowedText(draft)

    val canSend: Boolean get() = !isSending && draft.isNotBlank() && isDraftAllowed

    /** A reply can still be corrected after the teacher turned replies off. */
    val canWrite: Boolean get() = post?.allowReplies == true || editingReplyId != null
}

sealed interface PostDetailEvent {
    data class OpenUrl(
        val url: String,
    ) : PostDetailEvent

    /** The post was deleted here. */
    data object Close : PostDetailEvent

    /** The reply just sent is at the end of the list. */
    data object ShowLastReply : PostDetailEvent
}

@HiltViewModel
class PostDetailViewModel
    @Inject
    constructor(
        private val savedStateHandle: SavedStateHandle,
        private val repository: ClassPostRepository,
        sessionRepository: SessionRepository,
    ) : ViewModel() {
        private val classId: String =
            checkNotNull(savedStateHandle[PostDetailDestination.ARG_CLASS_ID])
        private val postId: String =
            checkNotNull(savedStateHandle[PostDetailDestination.ARG_POST_ID])

        private val _uiState =
            MutableStateFlow(PostDetailUiState(draft = savedStateHandle[KEY_DRAFT] ?: ""))
        val uiState: StateFlow<PostDetailUiState> = _uiState.asStateFlow()

        private val _events = Channel<PostDetailEvent>(Channel.BUFFERED)
        val events: Flow<PostDetailEvent> = _events.receiveAsFlow()

        private val paging = PostPaging(ClassPostRepository.PAGE_SIZE)
        private var loadJob: Job? = null
        private var repliesJob: Job? = null
        private var isHeartInFlight = false

        init {
            viewModelScope.launch {
                sessionRepository.session.collect { session ->
                    val userId = (session as? SessionState.Ready)?.user?.id
                    _uiState.update { it.copy(userId = userId) }
                }
            }
            viewModelScope.launch {
                repository.changes.collect { change ->
                    _uiState.update { state ->
                        // Deleted here: the page closes, so it keeps what it shows.
                        state.copy(post = state.post?.let { it.after(change) ?: it })
                    }
                }
            }
            load()
        }

        fun onRefresh() {
            _uiState.update { it.copy(isRefreshing = true) }
            load()
        }

        fun onRetry() {
            _uiState.update { it.copy(isLoading = it.post == null, error = null) }
            load()
        }

        fun onMessageShown() = _uiState.update { it.copy(message = null) }

        fun onFileNotOpened() = _uiState.update { it.copy(message = PostMessage.CannotOpenFile) }

        fun onHeartClick() {
            val post = _uiState.value.post ?: return
            if (isHeartInFlight) return
            isHeartInFlight = true
            val hearted = !post.isHearted
            _uiState.update { it.copy(post = it.post?.withHeart(hearted)) }
            viewModelScope.launch {
                val result = repository.setHeart(classId, postId, hearted)
                isHeartInFlight = false
                if (result is AppResult.Failure) {
                    _uiState.update { it.copy(post = it.post?.withHeart(!hearted)) }
                    fail(result.error)
                }
            }
        }

        fun onFileOpen(fileId: String) {
            if (_uiState.value.openingFileId != null) return
            _uiState.update { it.copy(openingFileId = fileId) }
            viewModelScope.launch {
                val result = repository.getDownloadUrl(classId, postId, fileId)
                _uiState.update { it.copy(openingFileId = null) }
                when (result) {
                    is AppResult.Success -> _events.send(PostDetailEvent.OpenUrl(result.data))
                    is AppResult.Failure -> fail(result.error)
                }
            }
        }

        // region Replies

        fun onLoadMoreReplies() {
            if (repliesJob?.isActive != true) loadReplies()
        }

        fun onDraftChange(text: String) {
            savedStateHandle[KEY_DRAFT] = text
            _uiState.update { it.copy(draft = text) }
        }

        fun onReplyEdit(replyId: String) {
            val state = _uiState.value
            val reply = state.replies?.firstOrNull { it.id == replyId } ?: return
            if (state.isSending) return
            _uiState.update { it.copy(editingReplyId = replyId) }
            onDraftChange(reply.content)
        }

        fun onReplyEditCancel() {
            _uiState.update { it.copy(editingReplyId = null) }
            onDraftChange("")
        }

        fun onSend() {
            val state = _uiState.value
            if (!state.canSend || !state.canWrite) return
            val editingId = state.editingReplyId
            val text = state.draft.trim()
            _uiState.update { it.copy(isSending = true) }
            viewModelScope.launch {
                val result =
                    if (editingId == null) {
                        repository.addReply(classId, postId, text)
                    } else {
                        repository.updateReply(classId, postId, editingId, text)
                    }
                _uiState.update { it.copy(isSending = false) }
                if (result is AppResult.Failure) {
                    fail(result.error)
                    // Replies may just have been turned off, or the post deleted.
                    repository.getPost(classId, postId)
                    return@launch
                }
                onReplyEditCancel()
                if (editingId == null) {
                    repliesJob?.cancel()
                    loadReplies(untilLast = true)
                    repository.getPost(classId, postId)
                } else {
                    updateReply(editingId) { it.copy(content = text, isEdited = true) }
                }
            }
        }

        // endregion

        // region Deleting

        fun onRemoveClick(removal: PostRemoval) = _uiState.update { it.copy(removal = removal) }

        fun onRemoveDismiss() {
            if (!_uiState.value.isRemoving) _uiState.update { it.copy(removal = null) }
        }

        fun onRemoveConfirm() {
            val state = _uiState.value
            val removal = state.removal ?: return
            if (state.isRemoving) return
            _uiState.update { it.copy(isRemoving = true) }
            viewModelScope.launch {
                val result =
                    when (removal) {
                        PostRemoval.Post -> repository.deletePost(classId, postId)
                        is PostRemoval.Reply ->
                            repository.deleteReply(classId, postId, removal.replyId)
                    }
                _uiState.update { it.copy(isRemoving = false, removal = null) }
                when {
                    result is AppResult.Failure -> fail(result.error)
                    removal is PostRemoval.Reply -> {
                        if (_uiState.value.editingReplyId == removal.replyId) onReplyEditCancel()
                        _uiState.update { current ->
                            current.copy(
                                replies = current.replies?.filterNot { it.id == removal.replyId },
                            )
                        }
                        repository.getPost(classId, postId)
                    }
                    else -> _events.send(PostDetailEvent.Close)
                }
            }
        }

        // endregion

        private fun fail(error: AppError) =
            _uiState.update { it.copy(message = PostMessage.Failed(error)) }

        private fun updateReply(
            replyId: String,
            change: (PostReply) -> PostReply,
        ) = _uiState.update { state ->
            state.copy(replies = state.replies?.map { if (it.id == replyId) change(it) else it })
        }

        private fun load() {
            loadJob?.cancel()
            loadJob =
                viewModelScope.launch {
                    val result = repository.getPost(classId, postId)
                    _uiState.update {
                        val loaded = it.copy(isLoading = false, isRefreshing = false)
                        when (result) {
                            is AppResult.Success -> loaded.copy(post = result.data, error = null)
                            is AppResult.Failure ->
                                loaded.copy(
                                    // A post that was taken down must not stay on screen.
                                    post = it.post.takeUnless { result.error.isPostGone },
                                    error = result.error,
                                )
                        }
                    }
                    if (result is AppResult.Success) {
                        repliesJob?.cancel()
                        loadReplies(fromStart = true)
                    }
                }
        }

        private fun loadReplies(
            fromStart: Boolean = false,
            untilLast: Boolean = false,
        ) {
            if (fromStart) paging.reset()
            _uiState.update { it.copy(isLoadingReplies = true, repliesError = null) }
            repliesJob =
                viewModelScope.launch {
                    var startOver = fromStart
                    do {
                        val isLast = !loadReplyPage(startOver)
                        startOver = false
                    } while (untilLast && !isLast)
                    _uiState.update { it.copy(isLoadingReplies = false) }
                    if (untilLast && _uiState.value.repliesError == null) {
                        _events.send(PostDetailEvent.ShowLastReply)
                    }
                }
        }

        /** True when it worked and there is another page. */
        private suspend fun loadReplyPage(startOver: Boolean): Boolean {
            val page =
                if (startOver) {
                    1
                } else {
                    paging.next(
                        _uiState.value.replies
                            .orEmpty()
                            .size,
                    )
                }
            return when (val result = repository.getReplies(classId, postId, page)) {
                is AppResult.Failure -> {
                    _uiState.update { it.copy(repliesError = result.error) }
                    false
                }
                is AppResult.Success -> {
                    val known = if (startOver) emptyList() else _uiState.value.replies.orEmpty()
                    val merged = (known + result.data.items).distinctBy { it.id }
                    paging.onLoaded(page, broughtNew = merged.size > known.size)
                    _uiState.update {
                        it.copy(replies = merged, hasMoreReplies = result.data.hasMore)
                    }
                    result.data.hasMore
                }
            }
        }

        private companion object {
            const val KEY_DRAFT = "replyDraft"
        }
    }
