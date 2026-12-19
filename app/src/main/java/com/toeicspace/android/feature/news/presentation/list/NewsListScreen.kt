package com.toeicspace.android.feature.news.presentation.list

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.WindowWidth
import com.toeicspace.android.core.ui.components.AppTopBar
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicFilterChip
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.isConnectivityError
import com.toeicspace.android.core.ui.components.oceanBackground
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.news.domain.NewsFilter
import com.toeicspace.android.feature.news.domain.NewsStage
import com.toeicspace.android.feature.news.domain.NewsTopic
import com.toeicspace.android.feature.news.presentation.components.PreviewNewsSummaries
import com.toeicspace.android.feature.news.presentation.components.nameRes
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

/** Everything the list can ask its host to do. */
data class NewsListActions(
    val onBackClick: () -> Unit = {},
    val onSearchQueryChange: (String) -> Unit = {},
    val onSearchSubmit: () -> Unit = {},
    val onTopicSelect: (NewsTopic?) -> Unit = {},
    val onStageSelect: (NewsStage?) -> Unit = {},
    val onClearFilters: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onLoadMore: () -> Unit = {},
    val onRetryLoadMore: () -> Unit = {},
    val onArticleClick: (String) -> Unit = {},
)

/** The list never gets wider than two comfortable columns. */
private val ListMaxWidth = 1040.dp
private val SearchFieldHeight = 48.dp

/** Start loading the next page when this many items or fewer are left below the screen. */
private const val LOAD_MORE_THRESHOLD = 4

@Composable
internal fun NewsListRoute(
    onBackClick: () -> Unit,
    onArticleClick: (String) -> Unit,
    viewModel: NewsListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onScreenResumed()
        onPauseOrDispose { }
    }
    NewsListScreen(
        state = state,
        actions =
            NewsListActions(
                onBackClick = onBackClick,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onSearchSubmit = viewModel::onSearchSubmit,
                onTopicSelect = viewModel::onTopicSelect,
                onStageSelect = viewModel::onStageSelect,
                onClearFilters = viewModel::onClearFilters,
                onRetry = viewModel::onRetry,
                onRefresh = viewModel::onRefresh,
                onLoadMore = viewModel::onLoadMore,
                onRetryLoadMore = viewModel::onRetryLoadMore,
                onArticleClick = onArticleClick,
            ),
        windowWidth = currentWindowWidth(),
    )
}

/** Phones: one column. Tablets: two columns, centered at a readable width. */
@Composable
internal fun NewsListScreen(
    state: NewsListUiState,
    actions: NewsListActions,
    windowWidth: WindowWidth,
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
                        text = stringResource(R.string.news_title_list),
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
            NewsGrid(
                state = state,
                actions = actions,
                columns = if (windowWidth.isAtLeastMedium) 2 else 1,
                modifier = Modifier.widthIn(max = ListMaxWidth).fillMaxSize(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewsGrid(
    state: NewsListUiState,
    actions: NewsListActions,
    columns: Int,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyGridState()
    val onLoadMore by rememberUpdatedState(actions.onLoadMore)
    LaunchedEffect(gridState) {
        snapshotFlow {
            val info = gridState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - LOAD_MORE_THRESHOLD
        }.distinctUntilChanged()
            .filter { it }
            .collect { onLoadMore() }
    }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = actions.onRefresh,
        modifier = modifier,
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = gridState,
            contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.smd),
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
            modifier = Modifier.fillMaxSize(),
        ) {
            fullWidthItem(key = "header") { NewsLibraryHeader(state = state) }
            fullWidthItem(key = "search") {
                NewsSearchField(
                    query = state.searchQuery,
                    onQueryChange = actions.onSearchQueryChange,
                    onSearch = actions.onSearchSubmit,
                )
            }
            fullWidthItem(key = "topics") {
                ChipRow(
                    options = listOf(null) + NewsTopic.entries,
                    selected = state.filter.topic,
                    label = { topic ->
                        stringResource(topic?.nameRes ?: R.string.news_filter_all_topics)
                    },
                    onSelect = actions.onTopicSelect,
                )
            }
            fullWidthItem(key = "stages") {
                ChipRow(
                    options = listOf(null) + NewsStage.entries,
                    selected = state.filter.stage,
                    label = { stage ->
                        if (stage == null) {
                            stringResource(R.string.news_filter_all_stages)
                        } else {
                            stringResource(
                                R.string.news_stage_full,
                                stage.score,
                                stringResource(stage.nameRes),
                            )
                        }
                    },
                    onSelect = actions.onStageSelect,
                )
            }
            val refreshError = state.refreshError
            if (refreshError != null && refreshError.isConnectivityError) {
                fullWidthItem(
                    key = "offline",
                ) { OfflineBanner(error = refreshError, onRetry = actions.onRefresh) }
            }
            newsBody(state = state, actions = actions)
        }
    }
}

private fun LazyGridScope.fullWidthItem(
    key: String,
    content: @Composable () -> Unit,
) = item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }

private fun LazyGridScope.newsBody(
    state: NewsListUiState,
    actions: NewsListActions,
) {
    val error = state.error
    when {
        state.isLoading ->
            fullWidthItem(key = "loading") {
                LoadingState(
                    message = stringResource(R.string.news_loading_list),
                    fullScreen = false,
                )
            }
        error != null ->
            fullWidthItem(key = "error") {
                ErrorState(
                    error = error,
                    onRetry = actions.onRetry,
                    fullScreen = false,
                    title = stringResource(R.string.news_title_error),
                )
            }
        state.isEmpty && state.hasActiveFilter ->
            fullWidthItem(key = "empty") {
                EmptyState(
                    title = stringResource(R.string.news_title_empty_filtered),
                    body = stringResource(R.string.news_body_empty_filtered),
                    fullScreen = false,
                    mascotResId = R.drawable.oy2_search,
                    actionText = stringResource(R.string.news_action_clear_filters),
                    onAction = actions.onClearFilters,
                )
            }
        state.isEmpty ->
            fullWidthItem(key = "empty") {
                EmptyState(
                    title = stringResource(R.string.news_title_empty),
                    body = stringResource(R.string.news_body_empty),
                    fullScreen = false,
                    mascotResId = R.drawable.oy2_waiting,
                )
            }
        else -> {
            if (state.hasActiveFilter) {
                fullWidthItem(key = "count") {
                    Text(
                        text = stringResource(R.string.news_label_result_count, state.total),
                        style = AppTextStyles.Caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(items = state.articles, key = { it.slug }) { article ->
                NewsArticleCard(
                    article = article,
                    onClick = { actions.onArticleClick(article.slug) },
                )
            }
            fullWidthItem(
                key = "footer",
            ) { ListFooter(state = state, onRetry = actions.onRetryLoadMore) }
        }
    }
}

/** Title of the library and, for a signed-in learner, how much of it they have read. */
@Composable
private fun NewsLibraryHeader(state: NewsListUiState) {
    ToeicCard(modifier = Modifier.fillMaxWidth(), itemSpacing = Spacing.xs) {
        Text(
            text = stringResource(R.string.news_label_kicker),
            style = AppTextStyles.KickerLabel,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.news_list_heading),
            style = AppTextStyles.CourseTitleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text =
                stringResource(
                    R.string.news_list_subtitle,
                    NewsStage.entries.size,
                    NewsTopic.entries.size,
                ),
            style = AppTextStyles.ReadingBody,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.isSignedIn && state.total > 0 && !state.hasActiveFilter) {
            Text(
                text = stringResource(R.string.news_label_progress, state.doneCount, state.total),
                style = AppTextStyles.Caption,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = Spacing.sm),
            )
            LinearProgressIndicator(
                progress = { (state.doneCount.toFloat() / state.total).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun <T> ChipRow(
    options: List<T?>,
    selected: T?,
    label: @Composable (T?) -> String,
    onSelect: (T?) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        items(options) { option ->
            ToeicFilterChip(
                text = label(option),
                selected = option == selected,
                onClick = { onSelect(option) },
            )
        }
    }
}

/** Pill search box; the keyboard's search key searches at once instead of waiting for the debounce. */
@Composable
private fun NewsSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions =
            KeyboardActions(onSearch = {
                onSearch()
                focusManager.clearFocus()
            }),
        modifier = modifier.fillMaxWidth().testTag(TestTags.NEWS_SEARCH),
        decorationBox = { innerTextField ->
            Surface(
                shape = PillShape,
                color = colors.surface,
                modifier = Modifier.border(Dimens.borderHairline, CardBorder, PillShape),
            ) {
                Row(
                    modifier =
                        Modifier
                            .heightIn(
                                min = SearchFieldHeight,
                            ).padding(start = Spacing.md, end = Spacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(Dimens.iconSm),
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.news_search_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        innerTextField()
                    }
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_x),
                                contentDescription = stringResource(R.string.news_cd_clear_search),
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(Dimens.iconSm),
                            )
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun ListFooter(
    state: NewsListUiState,
    onRetry: () -> Unit,
) {
    val loadMoreError = state.loadMoreError
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        when {
            state.isLoadingMore -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(Dimens.progressSm),
                    strokeWidth = Dimens.strokeThin,
                )
                FooterText(stringResource(R.string.news_label_loading_more))
            }
            loadMoreError != null -> {
                FooterText(stringResource(R.string.news_error_load_more))
                SecondaryButton(
                    text = stringResource(R.string.common_action_retry),
                    onClick = onRetry,
                )
            }
            state.endReached -> FooterText(stringResource(R.string.news_label_end))
        }
    }
}

@Composable
private fun FooterText(text: String) {
    Text(
        text = text,
        style = AppTextStyles.Caption,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

private val LoadedState =
    NewsListUiState(
        articles = PreviewNewsSummaries,
        total = 40,
        doneCount = 6,
        isSignedIn = true,
        isLoading = false,
        endReached = true,
    )

@Preview(
    name = "Phone",
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
    widthDp = 360,
    heightDp = 800,
)
@Composable
private fun NewsListPhonePreview() {
    ToeicSpaceTheme { NewsListScreen(LoadedState, NewsListActions(), WindowWidth.COMPACT) }
}

@Preview(
    name = "Tablet",
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
    widthDp = 1000,
    heightDp = 760,
)
@Composable
private fun NewsListTabletPreview() {
    ToeicSpaceTheme { NewsListScreen(LoadedState, NewsListActions(), WindowWidth.EXPANDED) }
}

@Preview(
    name = "Loading - Phone",
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
    widthDp = 360,
    heightDp = 760,
)
@Composable
private fun NewsListLoadingPreview() {
    ToeicSpaceTheme { NewsListScreen(NewsListUiState(), NewsListActions(), WindowWidth.COMPACT) }
}

@Preview(
    name = "Error - Tablet",
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
    widthDp = 840,
    heightDp = 700,
)
@Composable
private fun NewsListErrorPreview() {
    ToeicSpaceTheme {
        NewsListScreen(
            NewsListUiState(isLoading = false, error = AppError.Network),
            NewsListActions(),
            WindowWidth.MEDIUM,
        )
    }
}

@Preview(
    name = "Empty filtered - Phone",
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
    widthDp = 360,
    heightDp = 760,
)
@Composable
private fun NewsListEmptyPreview() {
    ToeicSpaceTheme {
        NewsListScreen(
            NewsListUiState(
                isLoading = false,
                searchQuery = "zzz",
                filter = NewsFilter(search = "zzz"),
            ),
            NewsListActions(),
            WindowWidth.COMPACT,
        )
    }
}

@Preview(
    name = "Offline - Phone",
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
    widthDp = 360,
    heightDp = 760,
)
@Composable
private fun NewsListOfflinePreview() {
    ToeicSpaceTheme {
        NewsListScreen(
            LoadedState.copy(refreshError = AppError.Network),
            NewsListActions(),
            WindowWidth.COMPACT,
        )
    }
}
