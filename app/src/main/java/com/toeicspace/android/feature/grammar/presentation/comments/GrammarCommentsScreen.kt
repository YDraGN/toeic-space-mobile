package com.toeicspace.android.feature.grammar.presentation.comments

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.components.AskSheet
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.ScrollToTopButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicSnackbarHost
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.classes.presentation.components.RowSpinner
import com.toeicspace.android.feature.classes.presentation.components.staleBannerError
import com.toeicspace.android.feature.classes.presentation.posts.HeartButton
import com.toeicspace.android.feature.grammar.domain.GrammarComment
import com.toeicspace.android.feature.grammar.domain.GrammarCommentRules
import com.toeicspace.android.feature.grammar.domain.topicKey
import com.toeicspace.android.feature.grammar.presentation.components.GrammarBackground
import com.toeicspace.android.feature.grammar.presentation.components.GrammarTopBar
import com.toeicspace.android.feature.notification.presentation.agoText
import java.time.Instant

private val ContentMaxWidth = 720.dp
private val AvatarSize = 36.dp
private const val FIELD_LINES = 5

data class GrammarCommentsActions(
    val onBackClick: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLoadMore: () -> Unit = {},
    val onLoadReplies: (commentId: Long) -> Unit = {},
    val onLikeClick: (GrammarComment) -> Unit = {},
    val onReplyClick: (GrammarComment) -> Unit = {},
    val onReplyCancel: () -> Unit = {},
    val onDraftChange: (String) -> Unit = {},
    val onSend: () -> Unit = {},
    val onRemoveClick: (GrammarComment) -> Unit = {},
    val onRemoveConfirm: () -> Unit = {},
    val onRemoveDismiss: () -> Unit = {},
    val onSignInClick: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

/** One line of the list. Replies are lines of their own, so a long thread stays lazy. */
private sealed interface CommentRow {
    val key: String

    data class Item(
        val comment: GrammarComment,
    ) : CommentRow {
        override val key = "comment-${comment.id}"
    }

    data class HiddenReplies(
        val commentId: Long,
        val count: Int,
    ) : CommentRow {
        override val key = "hidden-$commentId"
    }
}

private fun List<GrammarComment>.toRows(): List<CommentRow> =
    flatMap { root ->
        buildList {
            add(CommentRow.Item(root))
            root.replies.forEach { add(CommentRow.Item(it)) }
            if (root.hiddenReplies > 0) {
                add(CommentRow.HiddenReplies(root.id, root.hiddenReplies))
            }
        }
    }

@Composable
internal fun GrammarCommentsRoute(
    onBackClick: () -> Unit,
    onSignInClick: () -> Unit,
    viewModel: GrammarCommentsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    LaunchedEffect(viewModel) {
        viewModel.sent.collect { id ->
            // The new line is only laid out in the frame after the state that brings it.
            repeat(2) { withFrameNanos { } }
            val current = viewModel.uiState.value
            val index =
                current.comments
                    .orEmpty()
                    .toRows()
                    .indexOfFirst { it is CommentRow.Item && it.comment.id == id }
            val bannerRows = if (current.error != null) 1 else 0
            if (index >= 0) listState.animateScrollToItem(index + bannerRows)
        }
    }
    GrammarCommentsScreen(
        state = state,
        actions =
            GrammarCommentsActions(
                onBackClick = onBackClick,
                onRefresh = viewModel::onRefresh,
                onRetry = viewModel::onRetry,
                onLoadMore = viewModel::onLoadMore,
                onLoadReplies = viewModel::onLoadReplies,
                onLikeClick = viewModel::onLikeClick,
                onReplyClick = viewModel::onReplyClick,
                onReplyCancel = viewModel::onReplyCancel,
                onDraftChange = viewModel::onDraftChange,
                onSend = viewModel::onSend,
                onRemoveClick = viewModel::onRemoveClick,
                onRemoveConfirm = viewModel::onRemoveConfirm,
                onRemoveDismiss = viewModel::onRemoveDismiss,
                onSignInClick = onSignInClick,
                onMessageShown = viewModel::onMessageShown,
            ),
        listState = listState,
    )
}

/** Newest comments first with their replies, and the field to write one at the bottom. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GrammarCommentsScreen(
    state: GrammarCommentsUiState,
    actions: GrammarCommentsActions,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    LaunchedEffect(state.messageRes) {
        val res = state.messageRes ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(resources.getString(res))
        actions.onMessageShown()
    }
    GrammarBackground(modifier = modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { ToeicSnackbarHost(snackbarHostState) },
            topBar = {
                GrammarTopBar(
                    title =
                        if (state.comments == null) {
                            stringResource(R.string.grammar_title_comments)
                        } else {
                            stringResource(R.string.grammar_label_comments_count, state.total)
                        },
                    subtitle =
                        stringResource(R.string.grammar_label_topic_code, topicKey(state.topic)),
                    onBackClick = actions.onBackClick,
                    compact = true,
                )
            },
            bottomBar = {
                if (state.comments != null) {
                    BottomBar { if (state.isSignedIn) Composer(state, actions) else Guest(actions) }
                }
            },
        ) { innerPadding ->
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = actions.onRefresh,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
            ) {
                CommentsBody(state = state, actions = actions, listState = listState)
            }
        }
    }
    state.removal?.let { comment ->
        AskSheet(
            isDestructive = true,
            title = stringResource(R.string.grammar_title_comment_delete),
            body =
                stringResource(
                    if (comment.replyCount > 0) {
                        R.string.grammar_body_comment_delete_thread
                    } else {
                        R.string.grammar_body_comment_delete
                    },
                ),
            confirmText = stringResource(R.string.grammar_action_comment_delete),
            dismissText = stringResource(R.string.grammar_action_comment_keep),
            onConfirm = actions.onRemoveConfirm,
            onDismiss = actions.onRemoveDismiss,
            isBusy = state.isRemoving,
        )
    }
}

@Composable
private fun CommentsBody(
    state: GrammarCommentsUiState,
    actions: GrammarCommentsActions,
    listState: LazyListState,
) {
    val comments = state.comments
    val error = state.error
    when {
        comments != null ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                CommentList(comments, state, actions, listState)
            }
        error != null && !state.isLoading ->
            ErrorState(
                error = error,
                onRetry = actions.onRetry,
                title = stringResource(R.string.grammar_title_comments_error),
                onSignInClick = actions.onSignInClick,
            )
        else -> LoadingState(message = stringResource(R.string.grammar_label_comments_loading))
    }
}

@Composable
private fun BoxScope.CommentList(
    comments: List<GrammarComment>,
    state: GrammarCommentsUiState,
    actions: GrammarCommentsActions,
    listState: LazyListState,
) {
    val rows = remember(comments) { comments.toRows() }
    LazyColumn(
        state = listState,
        modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxSize(),
        contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        state.error?.let { error ->
            item(key = "stale") {
                OfflineBanner(error = error.staleBannerError, onRetry = actions.onRetry)
            }
        }
        if (rows.isEmpty() && state.next == null) {
            item(key = "empty") {
                EmptyState(
                    title = stringResource(R.string.grammar_title_comments_empty),
                    body = stringResource(R.string.grammar_body_comments_empty),
                    fullScreen = false,
                )
            }
        }
        items(items = rows, key = { it.key }, contentType = { it::class }) { row ->
            when (row) {
                is CommentRow.Item -> CommentCard(row.comment, state, actions)
                is CommentRow.HiddenReplies ->
                    HiddenRepliesButton(
                        row = row,
                        isLoading = row.commentId in state.loadingReplies,
                        onClick = { actions.onLoadReplies(row.commentId) },
                    )
            }
        }
        when {
            state.isLoadingMore ->
                item(key = "more-loading") { LoadingState(fullScreen = false, skeletonRows = 0) }
            state.next != null ->
                item(key = "more") {
                    TextButton(onClick = actions.onLoadMore, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            stringResource(
                                if (state.hasMoreFailed) {
                                    R.string.grammar_action_comments_more_retry
                                } else {
                                    R.string.grammar_action_comments_more
                                },
                            ),
                        )
                    }
                }
        }
    }
    ScrollToTopButton(state = listState)
}

@Composable
private fun LazyItemScope.CommentCard(
    comment: GrammarComment,
    state: GrammarCommentsUiState,
    actions: GrammarCommentsActions,
) {
    val isReply = comment.parentId != null
    ToeicCard(
        modifier =
            Modifier
                .animateItem()
                .fillMaxWidth()
                .padding(start = if (isReply) Spacing.xl else Spacing.xs),
        itemSpacing = Spacing.sm,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InitialAvatar(name = comment.authorName, isReply = isReply)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = comment.authorName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = comment.createdAt.agoText(state.now),
                    style = AppTextStyles.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = comment.content,
            style = AppTextStyles.ReadingBody,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            HeartButton(
                isHearted = comment.isLiked,
                count = comment.likes,
                onClick = { actions.onLikeClick(comment) },
                enabled = state.isSignedIn,
            )
            if (state.isSignedIn) {
                TextButton(
                    onClick = { actions.onReplyClick(comment) },
                    enabled = !state.isSending,
                ) {
                    Text(stringResource(R.string.grammar_action_comment_reply))
                }
            }
            if (comment.isMine) {
                TextButton(onClick = { actions.onRemoveClick(comment) }) {
                    Text(stringResource(R.string.grammar_action_comment_delete))
                }
            }
        }
    }
}

/** The server keeps no pictures of the authors, so the first letter stands in, as on the web. */
@Composable
private fun InitialAvatar(
    name: String,
    isReply: Boolean,
) {
    val tone = if (isReply) MintTone else SkyTone
    Box(
        modifier = Modifier.size(AvatarSize).clip(CircleShape).background(tone.container),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name.trim().take(1).uppercase(),
            style = MaterialTheme.typography.titleSmall,
            color = tone.content,
            // The full name is right beside it.
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}

@Composable
private fun HiddenRepliesButton(
    row: CommentRow.HiddenReplies,
    isLoading: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.padding(start = Spacing.xl),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onClick, enabled = !isLoading) {
            Text(stringResource(R.string.grammar_action_comments_replies, row.count))
        }
        if (isLoading) RowSpinner()
    }
}

@Composable
private fun BottomBar(content: @Composable () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            contentAlignment = Alignment.Center,
        ) {
            Box(modifier = Modifier.widthIn(max = ContentMaxWidth)) { content() }
        }
    }
}

@Composable
private fun Guest(actions: GrammarCommentsActions) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Text(
            text = stringResource(R.string.grammar_body_comments_guest),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SecondaryButton(
            text = stringResource(R.string.grammar_action_sign_in),
            onClick = actions.onSignInClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Composer(
    state: GrammarCommentsUiState,
    actions: GrammarCommentsActions,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(state.replyTo) {
        if (state.replyTo != null) focusRequester.requestFocus()
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        state.replyTo?.let { target ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.grammar_label_replying_to, target.authorName),
                    style = AppTextStyles.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                ToeicIconButton(
                    onClick = actions.onReplyCancel,
                    enabled = !state.isSending,
                    contentDescription = stringResource(R.string.grammar_cd_reply_cancel),
                ) {
                    Icon(painterResource(R.drawable.ic_x), contentDescription = null)
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = state.draft,
                onValueChange = actions.onDraftChange,
                modifier = Modifier.weight(1f).focusRequester(focusRequester),
                enabled = !state.isSending,
                textStyle = MaterialTheme.typography.bodyMedium,
                placeholder = {
                    Text(
                        text =
                            stringResource(
                                if (state.replyTo == null) {
                                    R.string.grammar_hint_comment
                                } else {
                                    R.string.grammar_hint_comment_reply
                                },
                            ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                isError = state.isDraftTooLong,
                maxLines = FIELD_LINES,
                shape = MaterialTheme.shapes.medium,
            )
            if (state.isSending) {
                RowSpinner()
            } else {
                ToeicIconButton(
                    onClick = actions.onSend,
                    enabled = state.canSend,
                    contentDescription = stringResource(R.string.grammar_cd_comment_send),
                ) {
                    Icon(painterResource(R.drawable.ic_send), contentDescription = null)
                }
            }
        }
        if (state.isDraftTooLong) {
            Text(
                text =
                    stringResource(
                        R.string.grammar_error_comment_length,
                        state.draftLength,
                        GrammarCommentRules.MAX_LENGTH,
                    ),
                style = AppTextStyles.HelperText,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

// ---- Previews ----

private val PreviewNow: Instant = Instant.parse("2026-12-24T10:00:00Z")

private val PreviewReply =
    GrammarComment(
        id = 2,
        parentId = 1,
        content = "Vì arrive là nội động từ, không cần tân ngữ bạn nhé.",
        createdAt = Instant.parse("2026-12-24T09:30:00Z"),
        likes = 1,
        isLiked = false,
        replyCount = 0,
        authorName = "Minh Anh",
        isMine = true,
    )

private val PreviewComment =
    GrammarComment(
        id = 1,
        parentId = null,
        content = "Sao câu với arrive lại không có tân ngữ vậy mọi người?",
        createdAt = Instant.parse("2026-12-24T08:00:00Z"),
        likes = 3,
        isLiked = true,
        replyCount = 5,
        authorName = "Lan",
        isMine = false,
        replies = listOf(PreviewReply),
    )

private val PreviewState =
    GrammarCommentsUiState(
        isLoading = false,
        isSignedIn = true,
        comments = listOf(PreviewComment),
        total = 6,
        now = PreviewNow,
    )

@Preview(widthDp = 390, heightDp = 800)
@Composable
private fun GrammarCommentsReplyingPreview() {
    ToeicSpaceTheme {
        GrammarCommentsScreen(
            PreviewState.copy(replyTo = ReplyTarget(1, "Lan"), draft = "Cảm ơn bạn"),
            GrammarCommentsActions(),
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun GrammarCommentsGuestPreview() {
    ToeicSpaceTheme {
        GrammarCommentsScreen(PreviewState.copy(isSignedIn = false), GrammarCommentsActions())
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun GrammarCommentsEmptyPreview() {
    ToeicSpaceTheme {
        GrammarCommentsScreen(
            PreviewState.copy(comments = emptyList(), total = 0),
            GrammarCommentsActions(),
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun GrammarCommentsErrorPreview() {
    ToeicSpaceTheme {
        GrammarCommentsScreen(
            GrammarCommentsUiState(isLoading = false, error = AppError.Network),
            GrammarCommentsActions(),
        )
    }
}
