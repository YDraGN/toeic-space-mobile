package com.toeicspace.android.feature.video.presentation.catalog

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.oceanBackground
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.PearlPaper
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.core.ui.theme.softShadow
import com.toeicspace.android.feature.video.domain.CatalogTopic
import com.toeicspace.android.feature.video.domain.CatalogVideo
import com.toeicspace.android.feature.video.domain.VideoTrack
import com.toeicspace.android.feature.video.presentation.components.TrackTag
import com.toeicspace.android.feature.video.presentation.components.VideoTag
import com.toeicspace.android.feature.video.presentation.components.VideoThumbnail
import com.toeicspace.android.feature.video.presentation.components.tone

private val CardWidth = 232.dp
private val RetryLabel = R.string.common_action_retry
private val MoreLabel = R.string.video_action_more
private val ListMaxWidth = 1040.dp

/** Start the next page when this many cards or fewer are left to the right of the screen. */
private const val LOAD_MORE_THRESHOLD = 3

data class VideoCatalogActions(
    val onBackClick: () -> Unit = {},
    val onVideoClick: (videoId: String, title: String) -> Unit = { _, _ -> },
    val onMyVideosClick: () -> Unit = {},
    val onPathClick: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onLoadMore: (slug: String) -> Unit = {},
)

@Composable
internal fun VideoCatalogRoute(
    onBackClick: () -> Unit,
    onVideoClick: (videoId: String, title: String) -> Unit,
    onMyVideosClick: () -> Unit,
    onPathClick: () -> Unit,
    viewModel: VideoCatalogViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    VideoCatalogScreen(
        state = state,
        actions =
            VideoCatalogActions(
                onBackClick = onBackClick,
                onVideoClick = onVideoClick,
                onMyVideosClick = onMyVideosClick,
                onPathClick = onPathClick,
                onRetry = viewModel::onRetry,
                onRefresh = viewModel::onRefresh,
                onLoadMore = viewModel::onLoadMore,
            ),
    )
}

/** The catalog: one horizontal row per topic, open to guests (watching asks them to sign in). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VideoCatalogScreen(
    state: VideoCatalogUiState,
    actions: VideoCatalogActions,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.oceanBackground(),
        containerColor = Color.Transparent,
        topBar = {
            AppTopBar(
                leadingContent = {
                    ToeicIconButton(
                        onClick = actions.onBackClick,
                        contentDescription = stringResource(R.string.common_action_back),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_left),
                            contentDescription = null,
                        )
                    }
                    Text(
                        text = stringResource(R.string.video_title_catalog),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f).padding(start = Spacing.smd),
                    )
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(
                        innerPadding,
                    ).consumeWindowInsets(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val error = state.error
            when {
                state.isLoading -> LoadingState()
                error != null ->
                    ErrorState(
                        error = error,
                        onRetry = actions.onRetry,
                        title = stringResource(R.string.video_title_error),
                    )
                state.isEmpty ->
                    EmptyState(
                        title = stringResource(R.string.video_title_empty),
                        body = stringResource(R.string.video_body_empty),
                        actionText = stringResource(R.string.video_title_mine),
                        onAction = actions.onMyVideosClick,
                    )
                else ->
                    PullToRefreshBox(
                        isRefreshing = state.isRefreshing,
                        onRefresh = actions.onRefresh,
                        modifier = Modifier.widthIn(max = ListMaxWidth).fillMaxSize(),
                    ) {
                        CatalogList(state = state, actions = actions)
                    }
            }
        }
    }
}

@Composable
private fun CatalogList(
    state: VideoCatalogUiState,
    actions: VideoCatalogActions,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        item(key = "intro") {
            Column(
                modifier = Modifier.padding(horizontal = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.video_body_catalog),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                EntryButtons(actions)
                state.refreshError?.let { OfflineBanner(error = it, onRetry = actions.onRefresh) }
            }
        }
        items(state.topics.filter { it.videos.isNotEmpty() }, key = { it.slug }) { topic ->
            TopicRow(
                topic = topic,
                isLoadingMore = topic.slug in state.loadingMore,
                loadMoreFailed = topic.slug in state.loadMoreFailed,
                actions = actions,
            )
        }
    }
}

/** The listening path and the learner's own videos; both load only once opened. */
@Composable
private fun EntryButtons(actions: VideoCatalogActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        SecondaryButton(
            text = stringResource(R.string.video_title_path),
            onClick = actions.onPathClick,
            modifier = Modifier.weight(1f),
            leadingIcon = { EntryIcon(R.drawable.ic_headphones) },
        )
        SecondaryButton(
            text = stringResource(R.string.video_title_mine),
            onClick = actions.onMyVideosClick,
            modifier = Modifier.weight(1f),
            leadingIcon = { EntryIcon(R.drawable.ic_video) },
        )
    }
}

@Composable
private fun EntryIcon(
    @DrawableRes iconRes: Int,
) = Icon(
    painter = painterResource(iconRes),
    contentDescription = null,
    modifier = Modifier.size(Dimens.iconSm),
)

@Composable
private fun TopicRow(
    topic: CatalogTopic,
    isLoadingMore: Boolean,
    loadMoreFailed: Boolean,
    actions: VideoCatalogActions,
) {
    val rowState = rememberLazyListState()
    val currentTopic by rememberUpdatedState(topic)
    val nearEnd by remember {
        derivedStateOf {
            val last =
                rowState.layoutInfo.visibleItemsInfo
                    .lastOrNull()
                    ?.index ?: 0
            last >= rowState.layoutInfo.totalItemsCount - 1 - LOAD_MORE_THRESHOLD
        }
    }
    LaunchedEffect(nearEnd, topic.videos.size) {
        if (nearEnd &&
            currentTopic.hasMore &&
            !loadMoreFailed
        ) {
            actions.onLoadMore(currentTopic.slug)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(
                text = topic.title,
                style = AppTextStyles.Editorial,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (topic.totalCount > 0) {
                Text(
                    text = stringResource(R.string.video_label_topic_count, topic.totalCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            items(topic.videos, key = { it.videoId }) { video ->
                VideoCard(
                    video = video,
                    onClick = { actions.onVideoClick(video.videoId, video.title) },
                )
            }
            if (topic.hasMore) {
                item(key = "more") {
                    MoreCard(
                        isLoading = isLoadingMore,
                        failed = loadMoreFailed,
                        onClick = { actions.onLoadMore(topic.slug) },
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoCard(
    video: CatalogVideo,
    onClick: () -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    val description = stringResource(R.string.video_cd_open, video.title)
    Surface(
        onClick = onClick,
        modifier =
            Modifier
                .width(CardWidth)
                .softShadow(shape)
                .semantics { contentDescription = description }
                .testTag(TestTags.VIDEO_CARD),
        shape = shape,
        color = PearlPaper,
        border = BorderStroke(Dimens.borderHairline, CardBorder),
    ) {
        Column {
            VideoThumbnail(
                imageUrl = video.thumbnailUrl,
                durationSeconds = video.durationSeconds,
                seed = video.videoId,
                shape = MaterialTheme.shapes.extraSmall,
                modifier = Modifier.fillMaxWidth(),
            )
            Column(
                modifier = Modifier.padding(Spacing.smd),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = OceanicInk,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = video.channelTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    video.track?.let { TrackTag(it) }
                    if (video.cefr.isNotBlank()) {
                        VideoTag(text = video.cefr, tone = (video.track ?: VideoTrack.MEDIUM).tone)
                    }
                }
            }
        }
    }
}

/** The end of a row: more videos, a spinner while they load, or a retry after a failure. */
@Composable
private fun MoreCard(
    isLoading: Boolean,
    failed: Boolean,
    onClick: () -> Unit,
) {
    val failedDescription = stringResource(R.string.video_cd_more_failed)
    Surface(
        onClick = onClick,
        enabled = !isLoading,
        modifier =
            Modifier
                .width(CardWidth / 2)
                .then(
                    if (failed) {
                        Modifier.semantics {
                            contentDescription = failedDescription
                        }
                    } else {
                        Modifier
                    },
                ),
        shape = MaterialTheme.shapes.medium,
        color = PearlPaper,
        border = BorderStroke(Dimens.borderHairline, CardBorder),
    ) {
        Box(
            modifier = Modifier.padding(vertical = Spacing.xxl),
            contentAlignment = Alignment.Center,
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(Dimens.progressSm),
                    strokeWidth = Dimens.strokeThin,
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Icon(
                        painter =
                            painterResource(
                                if (failed) R.drawable.ic_refresh else R.drawable.ic_chevron_right,
                            ),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(if (failed) RetryLabel else MoreLabel),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

internal val PreviewCatalogTopics =
    listOf(
        CatalogTopic(
            slug = "daily-life",
            title = "Cuộc sống hằng ngày",
            videos =
                listOf(
                    CatalogVideo(
                        "abcdefghijk",
                        "How to order coffee like a local",
                        245,
                        "English Daily",
                        "",
                        "A2",
                        VideoTrack.EASY,
                    ),
                    CatalogVideo(
                        "bcdefghijkl",
                        "A day at the office: small talk",
                        512,
                        "Business English Pod",
                        "",
                        "B1",
                        VideoTrack.MEDIUM,
                    ),
                    CatalogVideo(
                        "cdefghijklm",
                        "Negotiating a contract",
                        1_380,
                        "TOEIC Lab",
                        "",
                        "B2",
                        VideoTrack.HARD,
                    ),
                ),
            hasMore = true,
            nextOffset = 12,
            trackCounts =
                mapOf(
                    VideoTrack.EASY to 40,
                    VideoTrack.MEDIUM to 32,
                    VideoTrack.HARD to 12,
                ),
        ),
        CatalogTopic(
            slug = "travel",
            title = "Du lịch",
            videos =
                listOf(
                    CatalogVideo(
                        "defghijklmn",
                        "At the airport check-in desk",
                        300,
                        "Travel Talk",
                        "",
                        "",
                        null,
                    ),
                ),
            hasMore = false,
            nextOffset = 0,
        ),
    )

@Preview(
    name = "Catalog · phone",
    widthDp = 390,
    heightDp = 800,
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
)
@Composable
private fun VideoCatalogPreview() {
    ToeicSpaceTheme {
        VideoCatalogScreen(
            state =
                VideoCatalogUiState(
                    topics = PreviewCatalogTopics,
                    isLoading = false,
                    loadMoreFailed = setOf("daily-life"),
                ),
            actions = VideoCatalogActions(),
        )
    }
}

@Preview(
    name = "Catalog · loading",
    widthDp = 390,
    heightDp = 800,
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
)
@Composable
private fun VideoCatalogLoadingPreview() {
    ToeicSpaceTheme {
        VideoCatalogScreen(state = VideoCatalogUiState(), actions = VideoCatalogActions())
    }
}

@Preview(
    name = "Catalog · error",
    widthDp = 390,
    heightDp = 800,
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
)
@Composable
private fun VideoCatalogErrorPreview() {
    ToeicSpaceTheme {
        VideoCatalogScreen(
            state = VideoCatalogUiState(isLoading = false, error = AppError.ServerUnreachable),
            actions = VideoCatalogActions(),
        )
    }
}

@Preview(
    name = "Catalog · empty",
    widthDp = 390,
    heightDp = 800,
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
)
@Composable
private fun VideoCatalogEmptyPreview() {
    ToeicSpaceTheme {
        VideoCatalogScreen(
            state = VideoCatalogUiState(isLoading = false),
            actions = VideoCatalogActions(),
        )
    }
}
