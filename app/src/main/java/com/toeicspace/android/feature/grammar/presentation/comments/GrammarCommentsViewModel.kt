package com.toeicspace.android.feature.grammar.presentation.comments

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.Clock
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.AuthUser
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.grammar.domain.GrammarComment
import com.toeicspace.android.feature.grammar.domain.GrammarCommentRepository
import com.toeicspace.android.feature.grammar.domain.GrammarCommentRules
import com.toeicspace.android.feature.grammar.navigation.GrammarCommentsDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

private const val HTTP_NOT_FOUND = 404
private const val HTTP_TOO_MANY_REQUESTS = 429
private const val VALIDATION_ERROR = "VALIDATION_ERROR"

private const val KEY_DRAFT = "draft"
private const val KEY_REPLY_ID = "replyToId"
private const val KEY_REPLY_NAME = "replyToName"

/** The comment being answered. */
data class ReplyTarget(
    val commentId: Long,
    val authorName: String,
)

data class GrammarCommentsUiState(
    val topic: Int = 1,
    val isSignedIn: Boolean = false,
    /** Null until the first page answers. */
    val comments: List<GrammarComment>? = null,
    /** Comments and replies together. */
    val total: Int = 0,
    /** Where the older comments start; null when all are shown. */
    val next: Long? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    val isLoadingMore: Boolean = false,
    val hasMoreFailed: Boolean = false,
    /** Comments whose hidden replies are on their way. */
    val loadingReplies: Set<Long> = emptySet(),
    val draft: String = "",
    val replyTo: ReplyTarget? = null,
    val isSending: Boolean = false,
    /** The comment the dialog asks about. */
    val removal: GrammarComment? = null,
    val isRemoving: Boolean = false,
    /** Ages of the comments are counted from here. */
    val now: Instant = Instant.EPOCH,
    @StringRes val messageRes: Int? = null,
) {
    val draftLength: Int get() = GrammarCommentRules.normalize(draft).length

    val isDraftTooLong: Boolean get() = draftLength > GrammarCommentRules.MAX_LENGTH

    val canSend: Boolean get() = isSignedIn && !isSending && draftLength > 0 && !isDraftTooLong
}

/** The comments on the theory of one topic. Guests read them; writing and hearts need an account. */
@HiltViewModel
class GrammarCommentsViewModel
    @Inject
    constructor(
        private val savedStateHandle: SavedStateHandle,
        private val repository: GrammarCommentRepository,
        private val clock: Clock,
        sessionRepository: SessionRepository,
    ) : ViewModel() {
        private val topic: Int = savedStateHandle[GrammarCommentsDestination.ARG_TOPIC] ?: 1

        private val _uiState =
            MutableStateFlow(
                GrammarCommentsUiState(
                    topic = topic,
                    draft = savedStateHandle[KEY_DRAFT] ?: "",
                    replyTo = savedReplyTarget(),
                    now = now(),
                ),
            )
        val uiState: StateFlow<GrammarCommentsUiState> = _uiState.asStateFlow()

        private val _sent = Channel<Long>(Channel.BUFFERED)

        /** The id of a comment just sent, to bring it into view. */
        val sent: Flow<Long> = _sent.receiveAsFlow()

        private var user: AuthUser? = null
        private var loadJob: Job? = null
        private var moreJob: Job? = null
        private val likesInFlight = mutableSetOf<Long>()

        /** An answer already on its way may still hold them. */
        private val removedIds = mutableSetOf<Long>()

        init {
            viewModelScope.launch {
                sessionRepository.session
                    .filterIsInstance<SessionState.Ready>()
                    .distinctUntilChangedBy { it.user?.id }
                    .collect { session ->
                        user = session.user
                        // Hearts and own comments belong to the account that loaded them.
                        _uiState.update {
                            it.copy(
                                isSignedIn = session.isSignedIn,
                                comments = null,
                                isLoading = true,
                                error = null,
                                removal = null,
                            )
                        }
                        load()
                    }
            }
        }

        fun onRefresh() {
            _uiState.update { it.copy(isRefreshing = true) }
            load()
        }

        fun onRetry() {
            _uiState.update { it.copy(isLoading = it.comments == null, error = null) }
            load()
        }

        fun onMessageShown() = _uiState.update { it.copy(messageRes = null) }

        fun onLoadMore() {
            val before = _uiState.value.next ?: return
            if (_uiState.value.isLoadingMore || loadJob?.isActive == true) return
            _uiState.update { it.copy(isLoadingMore = true, hasMoreFailed = false) }
            moreJob =
                viewModelScope.launch {
                    val result = repository.getComments(topic, before)
                    _uiState.update {
                        when (result) {
                            is AppResult.Failure ->
                                it.copy(isLoadingMore = false, hasMoreFailed = true)
                            is AppResult.Success ->
                                it.copy(
                                    isLoadingMore = false,
                                    comments =
                                        (it.comments.orEmpty() + result.data.items.known())
                                            .distinctBy { comment -> comment.id },
                                    next = result.data.next,
                                    now = now(),
                                )
                        }
                    }
                }
        }

        fun onLoadReplies(commentId: Long) {
            if (commentId in _uiState.value.loadingReplies) return
            _uiState.update { it.copy(loadingReplies = it.loadingReplies + commentId) }
            viewModelScope.launch {
                val result = repository.getReplies(commentId)
                _uiState.update { it.copy(loadingReplies = it.loadingReplies - commentId) }
                when (result) {
                    is AppResult.Failure ->
                        fail(result.error, R.string.grammar_error_comment_replies)
                    is AppResult.Success ->
                        updateComment(commentId) { root ->
                            // A reply sent meanwhile may be missing from this answer.
                            val all = result.data.known() + root.replies
                            root.copy(
                                replies = all.distinctBy { it.id }.sortedBy { it.id },
                                hasAllReplies = true,
                            )
                        }
                }
            }
        }

        fun onLikeClick(comment: GrammarComment) {
            if (!_uiState.value.isSignedIn || !likesInFlight.add(comment.id)) return
            val liked = !comment.isLiked
            updateComment(comment.id) { it.withLike(liked) }
            viewModelScope.launch {
                val result = repository.setLike(comment.id, liked)
                likesInFlight -= comment.id
                when (result) {
                    is AppResult.Success ->
                        updateComment(comment.id) {
                            it.copy(isLiked = result.data.isLiked, likes = result.data.likes)
                        }
                    is AppResult.Failure -> {
                        updateComment(comment.id) { it.withLike(!liked) }
                        fail(result.error, R.string.common_error_unknown)
                    }
                }
            }
        }

        // region Writing

        fun onDraftChange(text: String) {
            savedStateHandle[KEY_DRAFT] = text
            _uiState.update { it.copy(draft = text) }
        }

        /** An answer to a reply goes under the same comment, as on the web. */
        fun onReplyClick(comment: GrammarComment) {
            val state = _uiState.value
            if (!state.isSignedIn || state.isSending) return
            val root =
                comment.parentId?.let { id -> state.comments?.firstOrNull { it.id == id } }
                    ?: comment
            setReplyTarget(ReplyTarget(root.id, root.authorName))
        }

        fun onReplyCancel() {
            if (!_uiState.value.isSending) setReplyTarget(null)
        }

        fun onSend() {
            val state = _uiState.value
            val author = user ?: return
            if (!state.canSend) return
            val text = GrammarCommentRules.normalize(state.draft)
            _uiState.update { it.copy(isSending = true) }
            viewModelScope.launch {
                val result =
                    repository.addComment(
                        topic = topic,
                        content = text,
                        parentId = state.replyTo?.commentId,
                        authorName = author.fullName,
                    )
                _uiState.update { it.copy(isSending = false) }
                when (result) {
                    is AppResult.Failure -> fail(result.error, R.string.grammar_error_comment_send)
                    is AppResult.Success -> {
                        onDraftChange("")
                        setReplyTarget(null)
                        // A list requested before the comment was stored would hide it again.
                        val isListOnItsWay = loadJob?.isActive == true
                        _uiState.update { it.withNew(result.data).copy(now = now()) }
                        if (isListOnItsWay) load()
                        _sent.send(result.data.id)
                    }
                }
            }
        }

        // endregion

        // region Deleting

        fun onRemoveClick(comment: GrammarComment) =
            _uiState.update { it.copy(removal = comment.takeIf { c -> c.isMine }) }

        fun onRemoveDismiss() {
            if (!_uiState.value.isRemoving) _uiState.update { it.copy(removal = null) }
        }

        fun onRemoveConfirm() {
            val state = _uiState.value
            val comment = state.removal ?: return
            if (state.isRemoving) return
            _uiState.update { it.copy(isRemoving = true) }
            viewModelScope.launch {
                val result = repository.deleteComment(comment.id)
                _uiState.update { it.copy(isRemoving = false, removal = null) }
                if (result is AppResult.Failure && !result.error.isCommentGone) {
                    fail(result.error, R.string.grammar_error_comment_delete)
                    return@launch
                }
                removedIds += comment.id
                _uiState.update { it.without(comment.id) }
                if (_uiState.value.replyTo?.commentId == comment.id) setReplyTarget(null)
            }
        }

        // endregion

        private fun load() {
            loadJob?.cancel()
            moreJob?.cancel()
            _uiState.update { it.copy(isLoadingMore = false, hasMoreFailed = false) }
            loadJob =
                viewModelScope.launch {
                    val result = repository.getComments(topic)
                    _uiState.update {
                        val loaded = it.copy(isLoading = false, isRefreshing = false)
                        when (result) {
                            is AppResult.Failure -> loaded.copy(error = result.error)
                            is AppResult.Success ->
                                loaded.copy(
                                    comments = result.data.items.known(),
                                    total = result.data.total,
                                    next = result.data.next,
                                    error = null,
                                    now = now(),
                                )
                        }
                    }
                }
        }

        private fun List<GrammarComment>.known() = filterNot { it.id in removedIds }

        private fun updateComment(
            id: Long,
            change: (GrammarComment) -> GrammarComment,
        ) = _uiState.update { state ->
            state.copy(
                comments =
                    state.comments?.map { root ->
                        if (root.id == id) {
                            change(root)
                        } else {
                            root.copy(
                                replies = root.replies.map { if (it.id == id) change(it) else it },
                            )
                        }
                    },
            )
        }

        private fun fail(
            error: AppError,
            @StringRes fallbackRes: Int,
        ) = _uiState.update { it.copy(messageRes = error.commentMessageRes(fallbackRes)) }

        private fun setReplyTarget(target: ReplyTarget?) {
            savedStateHandle[KEY_REPLY_ID] = target?.commentId
            savedStateHandle[KEY_REPLY_NAME] = target?.authorName
            _uiState.update { it.copy(replyTo = target) }
        }

        private fun savedReplyTarget(): ReplyTarget? {
            val id: Long = savedStateHandle[KEY_REPLY_ID] ?: return null
            return ReplyTarget(id, savedStateHandle[KEY_REPLY_NAME] ?: "")
        }

        private fun now(): Instant = Instant.ofEpochMilli(clock.nowMillis())
    }

private fun GrammarComment.withLike(liked: Boolean): GrammarComment =
    if (liked == isLiked) {
        this
    } else {
        copy(isLiked = liked, likes = (likes + if (liked) 1 else -1).coerceAtLeast(0))
    }

/** A comment goes to the top, a reply to the end of its thread. */
private fun GrammarCommentsUiState.withNew(comment: GrammarComment): GrammarCommentsUiState =
    copy(
        total = total + 1,
        comments =
            if (comment.parentId == null) {
                listOf(comment) + comments.orEmpty()
            } else {
                comments?.map {
                    if (it.id == comment.parentId) {
                        it.copy(replyCount = it.replyCount + 1, replies = it.replies + comment)
                    } else {
                        it
                    }
                }
            },
    )

/** Replies leave together with their comment. */
private fun GrammarCommentsUiState.without(id: Long): GrammarCommentsUiState {
    val root = comments?.firstOrNull { it.id == id }
    return copy(
        total = (total - 1 - (root?.replyCount ?: 0)).coerceAtLeast(0),
        comments =
            comments?.filterNot { it.id == id }?.map { comment ->
                if (comment.replies.any { it.id == id }) {
                    comment.copy(
                        replyCount = comment.replyCount - 1,
                        replies = comment.replies.filterNot { it.id == id },
                    )
                } else {
                    comment
                }
            },
    )
}

private val AppError.isCommentGone: Boolean
    get() = this is AppError.Server && status == HTTP_NOT_FOUND

/**
 * Sending too soon after the last comment and sending the same text twice share one code, and the
 * app already refuses an empty or too long text, so one sentence covers both.
 */
@StringRes
private fun AppError.commentMessageRes(
    @StringRes fallbackRes: Int,
): Int =
    when (this) {
        AppError.Network -> R.string.common_error_network
        AppError.ServerUnreachable -> R.string.common_error_server_unreachable
        AppError.Unauthorized -> R.string.my_classes_error_session
        is AppError.Server ->
            when {
                isCommentGone -> R.string.grammar_error_comment_gone
                status == HTTP_TOO_MANY_REQUESTS -> R.string.grammar_msg_rate_limited
                code == VALIDATION_ERROR -> R.string.grammar_error_comment_too_soon
                else -> fallbackRes
            }
        is AppError.Validation, AppError.Unknown -> fallbackRes
    }
