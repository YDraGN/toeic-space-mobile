package com.toeicspace.android.feature.classes.presentation.posts

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.components.AskSheet
import com.toeicspace.android.core.ui.components.BottomActionBar
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicSnackbarHost
import com.toeicspace.android.core.ui.markdown.MarkdownText
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.classes.domain.ClassPost
import com.toeicspace.android.feature.classes.domain.PostLimits
import com.toeicspace.android.feature.classes.domain.PostReply
import com.toeicspace.android.feature.classes.domain.PostType
import com.toeicspace.android.feature.classes.presentation.assignment.AssignmentMaxWidth
import com.toeicspace.android.feature.classes.presentation.components.ClassesPageBackground
import com.toeicspace.android.feature.classes.presentation.components.ClassesTopBar
import com.toeicspace.android.feature.classes.presentation.components.OpenableFileRow
import com.toeicspace.android.feature.classes.presentation.components.RowSpinner
import com.toeicspace.android.feature.classes.presentation.components.staleBannerError
import java.time.Instant

private const val REPLY_FIELD_LINES = 5

data class PostDetailActions(
    val onBackClick: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onHeartClick: () -> Unit = {},
    val onFileOpen: (fileId: String) -> Unit = {},
    val onAssignmentClick: (assignmentId: String) -> Unit = {},
    val onMaterialsClick: () -> Unit = {},
    val onEditClick: () -> Unit = {},
    val onRemoveClick: (PostRemoval) -> Unit = {},
    val onRemoveConfirm: () -> Unit = {},
    val onRemoveDismiss: () -> Unit = {},
    val onLoadMoreReplies: () -> Unit = {},
    val onDraftChange: (String) -> Unit = {},
    val onSend: () -> Unit = {},
    val onReplyEdit: (replyId: String) -> Unit = {},
    val onReplyEditCancel: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

@Composable
internal fun PostDetailRoute(
    onBackClick: () -> Unit,
    onEditClick: () -> Unit,
    onAssignmentClick: (assignmentId: String) -> Unit,
    onMaterialsClick: () -> Unit,
    viewModel: PostDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.followUpdates() }
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is PostDetailEvent.OpenUrl ->
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, event.url.toUri()))
                    } catch (_: ActivityNotFoundException) {
                        viewModel.onFileNotOpened()
                    }
                PostDetailEvent.Close -> onBackClick()
                PostDetailEvent.ShowLastReply -> listState.showEnd()
            }
        }
    }
    PostDetailScreen(
        state = state,
        actions =
            PostDetailActions(
                onBackClick = onBackClick,
                onRefresh = viewModel::onRefresh,
                onRetry = viewModel::onRetry,
                onHeartClick = viewModel::onHeartClick,
                onFileOpen = viewModel::onFileOpen,
                onAssignmentClick = onAssignmentClick,
                onMaterialsClick = onMaterialsClick,
                onEditClick = onEditClick,
                onRemoveClick = viewModel::onRemoveClick,
                onRemoveConfirm = viewModel::onRemoveConfirm,
                onRemoveDismiss = viewModel::onRemoveDismiss,
                onLoadMoreReplies = viewModel::onLoadMoreReplies,
                onDraftChange = viewModel::onDraftChange,
                onSend = viewModel::onSend,
                onReplyEdit = viewModel::onReplyEdit,
                onReplyEditCancel = viewModel::onReplyEditCancel,
                onMessageShown = viewModel::onMessageShown,
            ),
        listState = listState,
    )
}

/** The new reply is only laid out in the frame after the state that brings it. */
private suspend fun LazyListState.showEnd() {
    repeat(2) { withFrameNanos { } }
    val last = layoutInfo.totalItemsCount - 1
    if (last >= 0) animateScrollToItem(last)
}

/** One post in full, the replies under it and the field to write one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PostDetailScreen(
    state: PostDetailUiState,
    actions: PostDetailActions,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    PostMessageEffect(state.message, snackbarHostState, actions.onMessageShown)
    ClassesPageBackground(modifier = modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { ToeicSnackbarHost(snackbarHostState) },
            topBar = {
                ClassesTopBar(
                    title = stringResource(R.string.post_title_detail),
                    onBackClick = actions.onBackClick,
                )
            },
            bottomBar = {
                if (state.post != null && state.canWrite) ReplyBar(state, actions)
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
                PostDetailBody(state = state, actions = actions, listState = listState)
            }
        }
    }
    state.removal?.let { RemovalDialog(removal = it, state = state, actions = actions) }
}

@Composable
private fun RemovalDialog(
    removal: PostRemoval,
    state: PostDetailUiState,
    actions: PostDetailActions,
) {
    val isPost = removal == PostRemoval.Post
    AskSheet(
        isDestructive = true,
        title =
            stringResource(
                if (isPost) {
                    R.string.post_dialog_delete_title
                } else {
                    R.string.post_dialog_delete_reply_title
                },
            ),
        body =
            stringResource(
                if (isPost) {
                    R.string.post_dialog_delete_body
                } else {
                    R.string.post_dialog_delete_reply_body
                },
            ),
        confirmText = stringResource(R.string.post_action_delete),
        dismissText = stringResource(R.string.assignment_action_cancel),
        onConfirm = actions.onRemoveConfirm,
        onDismiss = actions.onRemoveDismiss,
        isBusy = state.isRemoving,
    )
}

@Composable
private fun PostDetailBody(
    state: PostDetailUiState,
    actions: PostDetailActions,
    listState: LazyListState,
) {
    val post = state.post
    val error = state.error
    when {
        post != null ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.widthIn(max = AssignmentMaxWidth).fillMaxSize(),
                    contentPadding =
                        PaddingValues(
                            start = Spacing.md,
                            end = Spacing.md,
                            top = Spacing.sm,
                            bottom = Spacing.xl,
                        ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    if (error != null) {
                        item(key = "stale") {
                            OfflineBanner(
                                error = error.staleBannerError,
                                onRetry = actions.onRetry,
                            )
                        }
                    }
                    item(key = "post") {
                        PostCard(post = post, state = state, actions = actions)
                    }
                    replyItems(post = post, state = state, actions = actions)
                }
            }
        error != null && error.isFeedClosed && !state.isLoading ->
            EmptyState(
                title = stringResource(R.string.post_title_closed),
                body = stringResource(R.string.post_body_closed),
                mascotResId = R.drawable.oy2_waiting,
            )
        error != null && !state.isLoading ->
            ErrorState(
                error = error,
                onRetry = actions.onRetry.takeUnless { error.isPostGone },
                title =
                    stringResource(
                        if (error.isPostGone) {
                            R.string.post_title_gone
                        } else {
                            R.string.post_title_post_error
                        },
                    ),
                body = stringResource(error.postMessageRes()),
            )
        else -> LoadingState(message = stringResource(R.string.post_label_loading_post))
    }
}

@Composable
private fun PostCard(
    post: ClassPost,
    state: PostDetailUiState,
    actions: PostDetailActions,
) {
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        PostHeader(post = post) {
            if (state.isOwnPost) {
                ToeicIconButton(
                    onClick = actions.onEditClick,
                    contentDescription = stringResource(R.string.post_cd_edit),
                ) {
                    Icon(painterResource(R.drawable.ic_pencil), contentDescription = null)
                }
                ToeicIconButton(
                    onClick = { actions.onRemoveClick(PostRemoval.Post) },
                    contentDescription = stringResource(R.string.post_cd_delete),
                ) {
                    Icon(painterResource(R.drawable.ic_trash), contentDescription = null)
                }
            }
        }
        PostTags(post = post)
        PostTitle(post = post)
        if (post.type != PostType.ASSIGNMENT && post.content.isNotBlank()) {
            MarkdownText(markdown = post.content, keepLineBreaks = true)
        }
        AssignmentLink(post = post, onAssignmentClick = actions.onAssignmentClick)
        MaterialsLink(post = post, onMaterialsClick = actions.onMaterialsClick)
        post.attachments.forEach { file ->
            OpenableFileRow(file, state.openingFileId, onOpen = actions.onFileOpen)
        }
        HeartButton(post = post, onClick = actions.onHeartClick)
    }
}

private fun LazyListScope.replyItems(
    post: ClassPost,
    state: PostDetailUiState,
    actions: PostDetailActions,
) {
    val replies = state.replies
    item(key = "replies-title") {
        Text(
            text = stringResource(R.string.post_label_replies, post.replyCount),
            style = AppTextStyles.SectionTitle,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
    if (!post.allowReplies) {
        item(key = "replies-off") {
            MutedText(stringResource(R.string.post_body_replies_off))
        }
    } else if (replies != null && replies.isEmpty()) {
        item(key = "replies-empty") {
            MutedText(stringResource(R.string.post_body_no_replies))
        }
    }
    items(items = replies.orEmpty(), key = { "reply-${it.id}" }) { reply ->
        ReplyCard(
            reply = reply,
            isOwn = state.userId != null && reply.authorId == state.userId,
            actions = actions,
        )
    }
    when {
        state.isLoadingReplies ->
            item(key = "replies-loading") { LoadingState(fullScreen = false) }
        state.repliesError != null ->
            item(key = "replies-error") {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    MutedText(stringResource(R.string.post_body_replies_error))
                    TextButton(
                        onClick = actions.onLoadMoreReplies,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.post_action_load_again))
                    }
                }
            }
        state.hasMoreReplies ->
            item(key = "replies-more") {
                TextButton(
                    onClick = actions.onLoadMoreReplies,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.post_action_more_replies))
                }
            }
    }
}

@Composable
private fun MutedText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Replies are plain text, unlike posts. */
@Composable
private fun ReplyCard(
    reply: PostReply,
    isOwn: Boolean,
    actions: PostDetailActions,
) {
    ToeicCard(modifier = Modifier.fillMaxWidth(), itemSpacing = Spacing.sm) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PostAvatar(imageUrl = reply.avatarUrl)
            AuthorLines(
                name = reply.authorName,
                createdAt = reply.createdAt,
                isEdited = reply.isEdited,
                modifier = Modifier.weight(1f),
            )
        }
        Text(text = reply.content, style = AppTextStyles.ReadingBody, color = InkSoft)
        if (isOwn) {
            Row {
                TextButton(onClick = { actions.onReplyEdit(reply.id) }) {
                    Text(stringResource(R.string.post_action_edit))
                }
                TextButton(onClick = { actions.onRemoveClick(PostRemoval.Reply(reply.id)) }) {
                    Text(stringResource(R.string.post_action_delete))
                }
            }
        }
    }
}

@Composable
private fun ReplyBar(
    state: PostDetailUiState,
    actions: PostDetailActions,
) {
    BottomActionBar {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .imePadding(),
        ) {
            if (state.editingReplyId != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.post_label_editing_reply),
                        style = AppTextStyles.Caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = actions.onReplyEditCancel, enabled = !state.isSending) {
                        Text(stringResource(R.string.assignment_action_cancel))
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
                    modifier = Modifier.weight(1f).testTag(TestTags.POST_REPLY_FIELD),
                    enabled = !state.isSending,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.post_field_reply),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    isError = !state.isDraftAllowed,
                    maxLines = REPLY_FIELD_LINES,
                    shape = MaterialTheme.shapes.medium,
                )
                if (state.isSending) {
                    RowSpinner()
                } else {
                    ToeicIconButton(
                        onClick = actions.onSend,
                        enabled = state.canSend,
                        contentDescription = stringResource(R.string.post_cd_send),
                    ) {
                        Icon(painterResource(R.drawable.ic_send), contentDescription = null)
                    }
                }
            }
            if (!state.isDraftAllowed) {
                Text(
                    text = textProblem(state.draft, PostLimits.MAX_REPLY).orEmpty(),
                    style = AppTextStyles.HelperText,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

/** Null when Classroom takes the text. */
@Composable
internal fun textProblem(
    text: String,
    maxLength: Int,
): String? =
    when {
        text.length > maxLength ->
            stringResource(R.string.post_label_length, text.length, maxLength)
        !PostLimits.isAllowedText(text) -> stringResource(R.string.post_error_symbol)
        else -> null
    }

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun PostDetailScreenPreview() {
    ToeicSpaceTheme {
        PostDetailScreen(
            state =
                PostDetailUiState(
                    isLoading = false,
                    userId = "u1",
                    post = previewPost("p1", title = "Xin ghi chú"),
                    replies =
                        listOf(
                            PostReply(
                                id = "r1",
                                authorId = "u1",
                                authorName = "Minh Anh",
                                avatarUrl = null,
                                content = "Mình gửi ở trên rồi nhé.",
                                createdAt = Instant.parse("2026-12-24T04:00:00Z"),
                                isEdited = true,
                            ),
                        ),
                    draft = "Cảm ơn bạn",
                ),
            actions = PostDetailActions(),
        )
    }
}
