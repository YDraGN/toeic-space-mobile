package com.toeicspace.android.feature.classes.presentation.posts

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.PillButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicSnackbarHost
import com.toeicspace.android.core.ui.markdown.markdownExcerpt
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.classes.domain.ClassPost
import com.toeicspace.android.feature.classes.domain.PostType
import com.toeicspace.android.feature.classes.presentation.assignment.AssignmentMaxWidth
import com.toeicspace.android.feature.classes.presentation.components.ClassesPageBackground
import com.toeicspace.android.feature.classes.presentation.components.ClassesTopBar
import com.toeicspace.android.feature.classes.presentation.components.classMessageRes
import com.toeicspace.android.feature.classes.presentation.components.staleBannerError
import kotlinx.coroutines.launch

private const val EXCERPT_LINES = 6
private val WriteAvatarSize = 40.dp

data class ClassPostsActions(
    val onBackClick: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onWriteClick: () -> Unit = {},
    val onPostClick: (postId: String) -> Unit = {},
    val onHeartClick: (postId: String) -> Unit = {},
    val onAssignmentClick: (assignmentId: String) -> Unit = {},
    val onMaterialsClick: () -> Unit = {},
    val onLoadMore: () -> Unit = {},
    val onShowNewPosts: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

@Composable
internal fun ClassPostsRoute(
    onBackClick: () -> Unit,
    onPostClick: (postId: String) -> Unit,
    onWriteClick: () -> Unit,
    onAssignmentClick: (assignmentId: String) -> Unit,
    onMaterialsClick: () -> Unit,
    viewModel: ClassPostsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.followUpdates() }
    }
    ClassPostsScreen(
        state = state,
        actions =
            ClassPostsActions(
                onBackClick = onBackClick,
                onRefresh = viewModel::onRefresh,
                onRetry = viewModel::onRetry,
                onWriteClick = onWriteClick,
                onPostClick = onPostClick,
                onHeartClick = viewModel::onHeartClick,
                onAssignmentClick = onAssignmentClick,
                onMaterialsClick = onMaterialsClick,
                onLoadMore = viewModel::onLoadMore,
                onShowNewPosts = viewModel::onShowNewPosts,
                onMessageShown = viewModel::onMessageShown,
            ),
    )
}

/** Everything posted in the class: pinned first, then the newest. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClassPostsScreen(
    state: ClassPostsUiState,
    actions: ClassPostsActions,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    PostMessageEffect(state.message, snackbarHostState, actions.onMessageShown)
    ClassesPageBackground(modifier = modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { ToeicSnackbarHost(snackbarHostState) },
            topBar = {
                ClassesTopBar(
                    title = stringResource(R.string.post_title_feed),
                    onBackClick = actions.onBackClick,
                )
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
                ClassPostsBody(state = state, actions = actions)
            }
        }
    }
}

/** Shows each one-shot message once. */
@Composable
internal fun PostMessageEffect(
    message: PostMessage?,
    snackbarHostState: SnackbarHostState,
    onShown: () -> Unit,
) {
    val text = message?.let { stringResource(it.textRes()) }
    LaunchedEffect(message) {
        if (text == null) return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        onShown()
    }
}

@Composable
private fun ClassPostsBody(
    state: ClassPostsUiState,
    actions: ClassPostsActions,
) {
    val posts = state.visiblePosts
    val error = state.error
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    when {
        posts != null ->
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
                    postItems(posts = posts, state = state, actions = actions)
                }
                if (state.newPostCount > 0) {
                    NewPostsButton(
                        count = state.newPostCount,
                        onClick = {
                            actions.onShowNewPosts()
                            scope.launch { listState.scrollToItem(0) }
                        },
                        modifier = Modifier.padding(top = Spacing.sm),
                    )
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
                onRetry = actions.onRetry,
                title = stringResource(R.string.post_title_error),
                body = stringResource(error.classMessageRes()),
            )
        else -> LoadingState(message = stringResource(R.string.post_label_loading))
    }
}

private fun LazyListScope.postItems(
    posts: List<ClassPost>,
    state: ClassPostsUiState,
    actions: ClassPostsActions,
) {
    state.error?.let { error ->
        item(key = "stale") {
            OfflineBanner(error = error.staleBannerError, onRetry = actions.onRetry)
        }
    }
    item(key = "write") { WriteCard(onClick = actions.onWriteClick) }
    if (posts.isEmpty()) {
        item(key = "empty") {
            EmptyState(
                title = stringResource(R.string.post_title_empty),
                body = stringResource(R.string.post_body_empty),
                fullScreen = false,
                mascotResId = R.drawable.oy2_hello,
            )
        }
    }
    items(items = posts, key = { "post-${it.id}" }) { post ->
        PostCard(post = post, actions = actions)
    }
    if (!state.hasMore) return
    item(key = "more") {
        if (state.loadMoreFailed) {
            TextButton(onClick = actions.onLoadMore, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.post_action_load_again))
            }
        } else {
            // Runs again after each page for as long as the end of the list is on screen.
            LaunchedEffect(state.isLoadingMore) {
                if (!state.isLoadingMore) actions.onLoadMore()
            }
            LoadingState(fullScreen = false, skeletonRows = 0)
        }
    }
}

/** Lies over the feed, so what is being read stays where it is. */
@Composable
private fun NewPostsButton(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PillButton(
        text = pluralStringResource(R.plurals.post_action_show_new, count, count),
        onClick = onClick,
        modifier =
            modifier
                .testTag(TestTags.POST_SHOW_NEW)
                .semantics { liveRegion = LiveRegionMode.Polite },
        isPrimary = true,
    )
}

@Composable
private fun WriteCard(onClick: () -> Unit) {
    ToeicCard(
        modifier = Modifier.fillMaxWidth().testTag(TestTags.POST_WRITE),
        onClick = onClick,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(R.drawable.oy2_hello),
                contentDescription = null,
                modifier =
                    Modifier
                        .size(WriteAvatarSize)
                        .clip(CircleShape)
                        .background(PeachTone.container)
                        .border(Dimens.strokeThin, CardBorder, CircleShape),
            )
            Text(
                text = stringResource(R.string.post_action_write),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painter = painterResource(R.drawable.ic_pencil),
                contentDescription = null,
                tint = OceanicInk,
                modifier = Modifier.size(Dimens.iconSm),
            )
        }
    }
}

@Composable
private fun PostCard(
    post: ClassPost,
    actions: ClassPostsActions,
) {
    ToeicCard(modifier = Modifier.fillMaxWidth(), onClick = { actions.onPostClick(post.id) }) {
        PostHeader(post = post)
        PostTags(post = post)
        PostTitle(post = post)
        val excerpt = remember(post.content) { markdownExcerpt(post.content) }
        if (post.type != PostType.ASSIGNMENT && excerpt.isNotBlank()) {
            Text(
                text = excerpt,
                style = AppTextStyles.ReadingBody,
                color = InkSoft,
                maxLines = EXCERPT_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AssignmentLink(post = post, onAssignmentClick = actions.onAssignmentClick)
        MaterialsLink(post = post, onMaterialsClick = actions.onMaterialsClick)
        if (post.attachments.isNotEmpty()) FileCount(count = post.attachments.size)
        Row {
            HeartButton(post = post, onClick = { actions.onHeartClick(post.id) })
            ReplyCount(count = post.replyCount, onClick = { actions.onPostClick(post.id) })
        }
    }
}

@Composable
private fun FileCount(count: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_paperclip),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(Dimens.iconSm),
        )
        Text(
            text = stringResource(R.string.post_label_files, count),
            style = AppTextStyles.Caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 900)
@Composable
private fun ClassPostsScreenPreview() {
    ToeicSpaceTheme {
        ClassPostsScreen(
            state =
                ClassPostsUiState(
                    isLoading = false,
                    posts =
                        listOf(
                            previewPost("p1", PostType.ANNOUNCEMENT, title = "Nghỉ thứ Sáu"),
                            previewPost("p2"),
                            previewPost("p3", PostType.ASSIGNMENT, title = "Part 5 tuần 3"),
                            previewPost("p4"),
                        ),
                    unseenIds = setOf("p4"),
                ),
            actions = ClassPostsActions(),
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ClassPostsClosedPreview() {
    ToeicSpaceTheme {
        ClassPostsScreen(
            state =
                ClassPostsUiState(
                    isLoading = false,
                    error = AppError.Server(code = null, status = 404),
                ),
            actions = ClassPostsActions(),
        )
    }
}
