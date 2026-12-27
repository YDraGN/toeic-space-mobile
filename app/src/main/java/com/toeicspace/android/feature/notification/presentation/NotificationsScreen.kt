package com.toeicspace.android.feature.notification.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.components.AppTopBar
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicFilterChip
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicSnackbarHost
import com.toeicspace.android.core.ui.components.ToeicSnackbarTone
import com.toeicspace.android.core.ui.components.pageBackground
import com.toeicspace.android.core.ui.components.showSnackbar
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.notification.domain.AppNotification
import com.toeicspace.android.feature.notification.domain.NotificationTarget
import com.toeicspace.android.feature.notification.domain.NotificationTopic
import java.time.Duration
import java.time.Instant

private val ListMaxWidth = 720.dp
private val IconBoxSize = 40.dp

/** Start the next page when this many rows or fewer are left below the screen. */
private const val LOAD_MORE_THRESHOLD = 4

data class NotificationsActions(
    val onBackClick: () -> Unit = {},
    val onNotificationClick: (AppNotification) -> Unit = {},
    val onFilterSelect: (unreadOnly: Boolean) -> Unit = {},
    val onMarkAllRead: () -> Unit = {},
    val onMarkAllFailedShown: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLoadMore: () -> Unit = {},
)

@Composable
internal fun NotificationsRoute(
    onBackClick: () -> Unit,
    onOpenTarget: (NotificationTarget) -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    NotificationsScreen(
        state = state,
        actions =
            NotificationsActions(
                onBackClick = onBackClick,
                onNotificationClick = { notification ->
                    viewModel.onOpened(notification)
                    notification.target?.let(onOpenTarget)
                },
                onFilterSelect = viewModel::onFilterSelect,
                onMarkAllRead = viewModel::onMarkAllRead,
                onMarkAllFailedShown = viewModel::onMarkAllFailedShown,
                onRefresh = viewModel::onRefresh,
                onRetry = viewModel::onRetry,
                onLoadMore = viewModel::onLoadMore,
            ),
    )
}

/** Everything the server told this account, newest first. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotificationsScreen(
    state: NotificationsUiState,
    actions: NotificationsActions,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val markAllFailedText = stringResource(R.string.notification_error_mark_all)
    LaunchedEffect(state.markAllFailed) {
        if (!state.markAllFailed) return@LaunchedEffect
        snackbarHostState.showSnackbar(markAllFailedText, ToeicSnackbarTone.ERROR)
        actions.onMarkAllFailedShown()
    }
    Scaffold(
        modifier = modifier.pageBackground(),
        containerColor = Color.Transparent,
        snackbarHost = { ToeicSnackbarHost(snackbarHostState) },
        topBar = { NotificationsTopBar(onBackClick = actions.onBackClick) },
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
            val error = state.error
            if (state.items == null && error != null && !state.isLoading) {
                ErrorState(
                    error = error,
                    onRetry = actions.onRetry,
                    title = stringResource(R.string.notification_title_error),
                )
            } else {
                NotificationList(state = state, actions = actions)
            }
        }
    }
}

@Composable
private fun NotificationsTopBar(onBackClick: () -> Unit) {
    AppTopBar(
        leadingContent = {
            ToeicIconButton(
                onClick = onBackClick,
                contentDescription = stringResource(R.string.common_action_back),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = null,
                )
            }
            Text(
                text = stringResource(R.string.common_cd_notifications),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f).padding(start = Spacing.smd),
            )
        },
    )
}

@Composable
private fun NotificationList(
    state: NotificationsUiState,
    actions: NotificationsActions,
) {
    val listState = rememberLazyListState()
    val nearEnd by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= info.totalItemsCount - 1 - LOAD_MORE_THRESHOLD
        }
    }
    LaunchedEffect(nearEnd, state.items, state.isRefreshing, state.isLoadingMore) {
        if (nearEnd && state.hasMore && !state.loadMoreFailed) actions.onLoadMore()
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier.widthIn(max = ListMaxWidth).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            item(key = "filters") { FilterRow(state = state, actions = actions) }
            state.error?.let { error ->
                item(key = "stale") { OfflineBanner(error = error, onRetry = actions.onRefresh) }
            }
            when {
                state.items == null ->
                    item(key = "loading") {
                        LoadingState(
                            message = stringResource(R.string.notification_label_loading),
                            fullScreen = false,
                        )
                    }
                state.items.isEmpty() ->
                    item(key = "empty") { NotificationsEmpty(unreadOnly = state.unreadOnly) }
                else ->
                    items(items = state.items, key = { it.id }) { notification ->
                        NotificationCard(
                            notification = notification,
                            now = state.now,
                            onClick = { actions.onNotificationClick(notification) },
                        )
                    }
            }
            if (state.hasMore) {
                item(key = "more") { MoreRow(state = state, onRetry = actions.onLoadMore) }
            }
        }
    }
}

@Composable
private fun FilterRow(
    state: NotificationsUiState,
    actions: NotificationsActions,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        ToeicFilterChip(
            text = stringResource(R.string.notification_filter_all),
            selected = !state.unreadOnly,
            onClick = { actions.onFilterSelect(false) },
        )
        ToeicFilterChip(
            text = stringResource(R.string.notification_filter_unread),
            selected = state.unreadOnly,
            onClick = { actions.onFilterSelect(true) },
        )
        TextButton(
            onClick = actions.onMarkAllRead,
            enabled = state.canMarkAll,
            modifier = Modifier.testTag(TestTags.NOTIFICATION_MARK_ALL),
        ) {
            Text(stringResource(R.string.notification_action_mark_all))
        }
    }
}

@Composable
private fun NotificationsEmpty(unreadOnly: Boolean) {
    if (unreadOnly) {
        EmptyState(
            title = stringResource(R.string.notification_title_empty_unread),
            body = stringResource(R.string.notification_body_empty_unread),
            mascotResId = R.drawable.oy2_proud,
            fullScreen = false,
        )
    } else {
        EmptyState(
            title = stringResource(R.string.notification_title_empty),
            body = stringResource(R.string.notification_body_empty),
            mascotResId = R.drawable.oy2_waiting,
            fullScreen = false,
        )
    }
}

@Composable
private fun NotificationCard(
    notification: AppNotification,
    now: Instant,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    ToeicCard(
        modifier = Modifier.fillMaxWidth().testTag(TestTags.NOTIFICATION_CARD),
        onClick = onClick,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.smd)) {
            Box(
                modifier =
                    Modifier
                        .size(IconBoxSize)
                        .background(notification.topic.tone.container, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(notification.topic.iconRes),
                    contentDescription = null,
                    tint = notification.topic.tone.content,
                    modifier = Modifier.size(Dimens.iconSm),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = notification.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight =
                        if (notification.isRead) FontWeight.Medium else FontWeight.Bold,
                    color = colors.onSurface,
                )
                if (notification.body.isNotEmpty()) {
                    Text(
                        text = notification.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                notification.createdAt?.let {
                    Text(
                        text = it.agoText(now),
                        style = AppTextStyles.Caption,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            if (!notification.isRead) UnreadDot()
        }
    }
}

@Composable
private fun UnreadDot() {
    val description = stringResource(R.string.notification_filter_unread)
    Box(
        modifier =
            Modifier
                .padding(top = Spacing.xs)
                .size(Spacing.sm)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
                .semantics { contentDescription = description },
    )
}

@Composable
private fun MoreRow(
    state: NotificationsUiState,
    onRetry: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(Spacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        if (state.loadMoreFailed) {
            TextButton(onClick = onRetry) { Text(stringResource(R.string.common_action_retry)) }
        } else {
            CircularProgressIndicator(
                modifier = Modifier.size(Dimens.progressSm),
                strokeWidth = Dimens.strokeThin,
            )
        }
    }
}

private val PreviewNow: Instant = Instant.parse("2026-12-25T03:00:00Z")

private fun previewNotification(
    id: String,
    title: String,
    body: String,
    topic: NotificationTopic,
    age: Duration,
    isRead: Boolean = false,
) = AppNotification(
    id = id,
    title = title,
    body = body,
    topic = topic,
    createdAt = PreviewNow.minus(age),
    isRead = isRead,
    target = null,
)

private val PreviewState =
    NotificationsUiState(
        isLoading = false,
        now = PreviewNow,
        items =
            listOf(
                previewNotification(
                    "n1",
                    "Lớp có bài tập mới",
                    "Luyện Part 5 tuần 3 · Lớp TOEIC 650",
                    NotificationTopic.ASSIGNMENT,
                    Duration.ofMinutes(5),
                ),
                previewNotification(
                    "n2",
                    "Buổi học đã bị hủy",
                    "Lớp TOEIC 650, 19:00 ngày 26/12.",
                    NotificationTopic.SCHEDULE,
                    Duration.ofHours(3),
                ),
                previewNotification(
                    "n3",
                    "Điểm bài tập đã được công bố",
                    "",
                    NotificationTopic.GRADE,
                    Duration.ofDays(2),
                    isRead = true,
                ),
                previewNotification(
                    "n4",
                    "Thanh toán thành công",
                    "Đơn hàng của bạn đã được xác nhận thanh toán.",
                    NotificationTopic.PAYMENT,
                    Duration.ofDays(20),
                    isRead = true,
                ),
            ),
    )

@Preview(widthDp = 390, heightDp = 800)
@Composable
private fun NotificationsPreview() {
    ToeicSpaceTheme { NotificationsScreen(PreviewState, NotificationsActions()) }
}

@Preview(widthDp = 1000, heightDp = 700, fontScale = 1.5f)
@Composable
private fun NotificationsTabletPreview() {
    ToeicSpaceTheme {
        NotificationsScreen(
            PreviewState.copy(error = AppError.Network, hasMore = true, loadMoreFailed = true),
            NotificationsActions(),
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun NotificationsEmptyPreview() {
    ToeicSpaceTheme {
        NotificationsScreen(PreviewState.copy(items = emptyList()), NotificationsActions())
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun NotificationsLoadingPreview() {
    ToeicSpaceTheme { NotificationsScreen(NotificationsUiState(), NotificationsActions()) }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun NotificationsErrorPreview() {
    ToeicSpaceTheme {
        NotificationsScreen(
            NotificationsUiState(isLoading = false, error = AppError.ServerUnreachable),
            NotificationsActions(),
        )
    }
}
