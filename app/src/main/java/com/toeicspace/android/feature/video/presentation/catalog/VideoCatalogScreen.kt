package com.toeicspace.android.feature.video.presentation.catalog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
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
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.HeroButton
import com.toeicspace.android.core.ui.components.HeroCard
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.SceneAppBar
import com.toeicspace.android.core.ui.components.ScrollToTopButton
import com.toeicspace.android.core.ui.components.SearchToggleKey
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicFilterChip
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.components.ToeicSearchField
import com.toeicspace.android.core.ui.components.ToeicSectionHeader
import com.toeicspace.android.core.ui.components.pageBackground
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HeroBrushes
import com.toeicspace.android.core.ui.theme.HeroInks
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.core.ui.theme.hardShadow
import com.toeicspace.android.feature.video.domain.CatalogTopic
import com.toeicspace.android.feature.video.domain.CatalogVideo
import com.toeicspace.android.feature.video.domain.VideoTrack
import com.toeicspace.android.feature.video.domain.searchVideos
import com.toeicspace.android.feature.video.presentation.components.NoVideoFound
import com.toeicspace.android.feature.video.presentation.components.PlayBadge
import com.toeicspace.android.feature.video.presentation.components.VideoThumbnail
import com.toeicspace.android.feature.video.presentation.components.videoFacts

private val CardWidth = 232.dp
private val RetryLabel = R.string.common_action_retry
private val MoreLabel = R.string.video_action_more
private val ListMaxWidth = 1040.dp

/** Start the next page when this many cards or fewer are left to the right of the screen. */
private const val LOAD_MORE_THRESHOLD = 3
private const val TITLE_LINES = 3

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
    // Null while the search box is closed.
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    Scaffold(
        modifier = modifier.pageBackground(),
        containerColor = Color.Transparent,
        topBar = {
            SceneAppBar(
                title = stringResource(R.string.video_title_catalog),
                onBackClick = actions.onBackClick,
                scene = ToeicScene.LIGHTHOUSE_MORNING,
            ) {
                if (!state.isLoading && state.error == null && !state.isEmpty) {
                    SearchToggleKey(
                        isOpen = query != null,
                        onToggle = { query = if (query == null) "" else null },
                        contentDescription = stringResource(R.string.video_cd_search),
                    )
                }
                SecondaryButton(
                    text = stringResource(R.string.video_action_mine),
                    onClick = actions.onMyVideosClick,
                    compact = true,
                )
            }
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
                        val search = query
                        if (search == null) {
                            CatalogList(state = state, actions = actions)
                        } else {
                            CatalogSearch(
                                query = search,
                                onQueryChange = { query = it },
                                state = state,
                                actions = actions,
                            )
                        }
                    }
            }
        }
    }
}

/**
 * The videos on this device that hold the typed words. The server has no search for videos, so the
 * button at the end brings the next page of every topic to look further.
 */
@Composable
private fun CatalogSearch(
    query: String,
    onQueryChange: (String) -> Unit,
    state: VideoCatalogUiState,
    actions: VideoCatalogActions,
) {
    val found =
        remember(query, state.topics) {
            if (query.isBlank()) emptyList() else state.topics.searchVideos(query)
        }
    val unfinished = state.topics.filter { it.hasMore }
    val gridState = rememberLazyGridState()
    Column(modifier = Modifier.fillMaxSize()) {
        ToeicSearchField(
            query = query,
            onQueryChange = onQueryChange,
            placeholder = stringResource(R.string.video_hint_search),
            autoFocus = true,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = Spacing.md, end = Spacing.md, top = Spacing.md),
        )
        if (query.isBlank()) return@Column
        Box(modifier = Modifier.weight(1f)) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(CardWidth),
                state = gridState,
                modifier = Modifier.fillMaxSize().imePadding(),
                contentPadding = PaddingValues(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                item(key = "count", span = { GridItemSpan(maxLineSpan) }) {
                    if (found.isEmpty()) {
                        NoVideoFound()
                    } else {
                        Text(
                            text = stringResource(R.string.video_label_search_count, found.size),
                            style = AppTextStyles.Caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(found, key = { it.videoId }) { video ->
                    VideoCard(
                        video = video,
                        onClick = { actions.onVideoClick(video.videoId, video.title) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (unfinished.isNotEmpty()) {
                    item(key = "more", span = { GridItemSpan(maxLineSpan) }) {
                        SearchMore(
                            isLoading = state.loadingMore.isNotEmpty(),
                            onClick = { unfinished.forEach { actions.onLoadMore(it.slug) } },
                        )
                    }
                }
            }
            ScrollToTopButton(state = gridState)
        }
    }
}

@Composable
private fun SearchMore(
    isLoading: Boolean,
    onClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            text = stringResource(R.string.video_body_search_more),
            style = AppTextStyles.Caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SecondaryButton(
            text = stringResource(R.string.video_action_search_more),
            onClick = onClick,
            isLoading = isLoading,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun BoxScope.CatalogList(
    state: VideoCatalogUiState,
    actions: VideoCatalogActions,
) {
    val topics = state.topics.filter { it.videos.isNotEmpty() }
    // Null shows every topic as a row; a chosen one fills the page with large cards.
    var selectedSlug by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = topics.find { it.slug == selectedSlug }
    val listState = rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        // The header ends in round corners: without this the first chips lie under them.
        contentPadding = PaddingValues(top = Spacing.md, bottom = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        state.refreshError?.let { error ->
            item(key = "stale") {
                OfflineBanner(
                    error = error,
                    onRetry = actions.onRefresh,
                    modifier = Modifier.padding(horizontal = Spacing.md),
                )
            }
        }
        item(key = "topics") {
            TopicChips(topics = topics, selected = selected?.slug, onSelect = { selectedSlug = it })
        }
        if (selected == null) {
            item(key = "path") {
                PathHero(
                    onClick = actions.onPathClick,
                    modifier = Modifier.padding(horizontal = Spacing.md),
                )
            }
            items(topics, key = { it.slug }) { topic ->
                TopicRow(
                    topic = topic,
                    isLoadingMore = topic.slug in state.loadingMore,
                    loadMoreFailed = topic.slug in state.loadMoreFailed,
                    actions = actions,
                )
            }
        } else {
            items(selected.videos, key = { it.videoId }) { video ->
                VideoCard(
                    video = video,
                    onClick = { actions.onVideoClick(video.videoId, video.title) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.md),
                )
            }
            if (selected.hasMore) {
                item(key = "more") {
                    val isLoading = selected.slug in state.loadingMore
                    val failed = selected.slug in state.loadMoreFailed
                    SecondaryButton(
                        text = stringResource(if (failed) RetryLabel else MoreLabel),
                        onClick = { actions.onLoadMore(selected.slug) },
                        isLoading = isLoading,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.md),
                    )
                }
            }
        }
    }
    ScrollToTopButton(state = listState)
}

@Composable
private fun TopicChips(
    topics: List<CatalogTopic>,
    selected: String?,
    onSelect: (String?) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        item(key = "all") {
            ToeicFilterChip(
                text = stringResource(R.string.video_label_all),
                selected = selected == null,
                onClick = { onSelect(null) },
            )
        }
        items(topics, key = { it.slug }) { topic ->
            ToeicFilterChip(
                text = topic.title,
                selected = topic.slug == selected,
                onClick = { onSelect(topic.slug) },
            )
        }
    }
}

/** The listening path, from easy to hard; it loads only once opened. */
@Composable
private fun PathHero(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HeroCard(brush = HeroBrushes.Teal, modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.video_title_path),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = stringResource(R.string.video_body_catalog),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            MascotView(mascotResId = R.drawable.oy2_listening, size = Dimens.mascotSm)
        }
        HeroButton(
            text = stringResource(R.string.video_action_open_path),
            onClick = onClick,
            contentColor = HeroInks.Teal,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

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
        ToeicSectionHeader(
            title = topic.title,
            iconRes = R.drawable.ic_video,
            modifier = Modifier.padding(horizontal = Spacing.md),
        ) {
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
                    modifier = Modifier.width(CardWidth),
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

/** The picture on top, then the title and how long and how hard the video is. */
@Composable
private fun VideoCard(
    video: CatalogVideo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.medium
    val description = stringResource(R.string.video_cd_open, video.title)
    Surface(
        onClick = onClick,
        modifier =
            modifier
                .hardShadow(shape)
                .semantics { contentDescription = description }
                .testTag(TestTags.VIDEO_CARD),
        shape = shape,
        color = CardSurface,
        border = BorderStroke(Dimens.strokeThin, CardBorder),
    ) {
        Column {
            Box(contentAlignment = Alignment.BottomStart) {
                VideoThumbnail(
                    imageUrl = video.thumbnailUrl,
                    durationSeconds = video.durationSeconds,
                    seed = video.videoId,
                    shape = RectangleShape,
                    modifier = Modifier.fillMaxWidth(),
                )
                PlayBadge(modifier = Modifier.padding(Spacing.smd))
            }
            HorizontalDivider(thickness = Dimens.strokeThin, color = CardBorder)
            Column(
                modifier = Modifier.padding(Spacing.smd),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = OceanicInk,
                    // Always three lines tall, so the cards of a row end at the same height.
                    minLines = TITLE_LINES,
                    maxLines = TITLE_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = videoFacts(video.durationSeconds, video.track, video.cefr),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSoft,
                    minLines = 1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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
        color = CardSurface,
        border = BorderStroke(Dimens.strokeThin, CardBorder),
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
