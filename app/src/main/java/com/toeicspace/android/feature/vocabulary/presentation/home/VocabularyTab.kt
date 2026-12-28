package com.toeicspace.android.feature.vocabulary.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.WindowWidth
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.ScrollToTopButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicProgressBar
import com.toeicspace.android.core.ui.components.ToeicSectionHeader
import com.toeicspace.android.core.ui.components.stageTone
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.HintText
import com.toeicspace.android.core.ui.theme.MapStageColors
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.feature.vocabulary.domain.SetProgress
import com.toeicspace.android.feature.vocabulary.domain.StageProgress
import com.toeicspace.android.feature.vocabulary.domain.VocabularySet
import com.toeicspace.android.feature.vocabulary.domain.VocabularyStage
import com.toeicspace.android.feature.vocabulary.presentation.components.VocabErrorState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private val StageSignWidth = 84.dp
private val StageCardMinHeight = 78.dp
private val StripeStep = 24.dp

/** The road of stages moves this far to the side at each card. */
private val RoadStep = 7.dp
private const val ROAD_PERIOD = 4

/** The header and the title of the roadmap. */
private const val ITEMS_ABOVE_STAGES = 2
private const val SETS_WAIT_MILLIS = 600L
private val StagePaneWidth = 320.dp
private val MinSetCardWidth = 320.dp
private val SetNumberSize = 48.dp

data class VocabularyHomeActions(
    val onRetry: () -> Unit,
    val onRefresh: () -> Unit,
    val onStageSelect: (stageId: String) -> Unit,
    val onRetrySets: () -> Unit,
    val onSetClick: (setId: String) -> Unit,
)

/**
 * The "Từ vựng" tab: the roadmap stages, then the sets of the chosen stage with their word count
 * and, for a signed-in learner, how many words they have learned. [header] sits above the roadmap
 * (the review card); it gets the window width so it can lay itself out.
 */
@Composable
fun VocabularyTab(
    onSetClick: (setId: String) -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable (WindowWidth) -> Unit = {},
    viewModel: VocabularyHomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    VocabularyHomeContent(
        state = state,
        actions =
            VocabularyHomeActions(
                onRetry = viewModel::onRetry,
                onRefresh = viewModel::onRefresh,
                onStageSelect = viewModel::onStageSelect,
                onRetrySets = viewModel::onRetrySets,
                onSetClick = onSetClick,
            ),
        windowWidth = currentWindowWidth(),
        header = header,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VocabularyHomeContent(
    state: VocabularyHomeUiState,
    actions: VocabularyHomeActions,
    windowWidth: WindowWidth,
    modifier: Modifier = Modifier,
    header: @Composable (WindowWidth) -> Unit = {},
) {
    val error = state.error
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = actions.onRefresh,
        modifier = modifier.fillMaxSize(),
    ) {
        when {
            state.stages.isEmpty() && state.isLoading -> LoadingState()
            state.stages.isEmpty() && error != null ->
                VocabErrorState(error = error, onRetry = actions.onRetry)
            state.stages.isEmpty() ->
                EmptyState(
                    title = stringResource(R.string.vocab_title_empty_roadmap),
                    body = stringResource(R.string.vocab_body_empty_roadmap),
                    mascotResId = R.drawable.oy2_waiting,
                )
            windowWidth == WindowWidth.EXPANDED -> TwoPaneRoadmap(state, actions, header)
            else -> SingleColumnRoadmap(state, actions, windowWidth, header)
        }
    }
}

@Composable
private fun BoxScope.SingleColumnRoadmap(
    state: VocabularyHomeUiState,
    actions: VocabularyHomeActions,
    windowWidth: WindowWidth,
    header: @Composable (WindowWidth) -> Unit,
) {
    val gridState = rememberLazyGridState()
    var tap by remember { mutableStateOf<StageTap?>(null) }
    ScrollToTappedStageSets(tap = tap, state = state, gridState = gridState)
    LazyVerticalGrid(
        state = gridState,
        columns =
            if (windowWidth.isAtLeastMedium) {
                GridCells.Adaptive(
                    MinSetCardWidth,
                )
            } else {
                GridCells.Fixed(1)
            },
        contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.smd),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        modifier = Modifier.fillMaxSize(),
    ) {
        fullWidthItem("header") { header(windowWidth) }
        fullWidthItem("title") { RoadmapTitle() }
        state.staleError?.let { error ->
            fullWidthItem("offline") {
                OfflineBanner(error = error, onRetry = actions.onRefresh)
            }
        }
        itemsIndexed(
            items = state.stages,
            key = { _, stage -> "road-${stage.id}" },
            span = { _, _ -> GridItemSpan(maxLineSpan) },
        ) { index, stage ->
            StageCard(
                stage = stage,
                selected = stage.id == state.selectedStageId,
                progress = state.stageProgress[stage.id]?.takeIf { state.isSignedIn },
                onClick = {
                    actions.onStageSelect(stage.id)
                    tap = StageTap(stage.id)
                },
                // The cards wind a little to one side and back, like a road.
                modifier = Modifier.padding(start = roadBend(index)),
            )
        }
        setsBody(state = state, actions = actions)
    }
    ScrollToTopButton(state = gridState)
}

/** Tablets in landscape: stages in a side column, the chosen stage's sets in a grid beside it. */
@Composable
private fun TwoPaneRoadmap(
    state: VocabularyHomeUiState,
    actions: VocabularyHomeActions,
    header: @Composable (WindowWidth) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = Spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        val paneState = rememberLazyListState()
        val setsState = rememberLazyGridState()
        val scope = rememberCoroutineScope()
        ScrollToSelectedStage(
            state = state,
            listState = paneState,
            itemsBefore = ITEMS_ABOVE_STAGES,
        )
        LazyColumn(
            state = paneState,
            modifier = Modifier.width(StagePaneWidth).fillMaxHeight(),
            contentPadding = PaddingValues(vertical = Spacing.smd),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            item(key = "header") { header(WindowWidth.EXPANDED) }
            item(key = "title") { RoadmapTitle() }
            items(items = state.stages, key = { it.id }) { stage ->
                StageCard(
                    stage = stage,
                    selected = stage.id == state.selectedStageId,
                    progress = state.stageProgress[stage.id]?.takeIf { state.isSignedIn },
                    onClick = {
                        actions.onStageSelect(stage.id)
                        // The sets of another stage start at their top.
                        scope.launch { setsState.scrollToItem(0) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        LazyVerticalGrid(
            state = setsState,
            columns = GridCells.Adaptive(MinSetCardWidth),
            contentPadding = PaddingValues(vertical = Spacing.smd),
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
            modifier = Modifier.weight(1f).fillMaxHeight(),
        ) {
            state.staleError?.let { error ->
                fullWidthItem("offline") {
                    OfflineBanner(error = error, onRetry = actions.onRefresh)
                }
            }
            setsBody(state = state, actions = actions)
        }
    }
}

/** One tap on a stage card. Not a data class: a second tap on the same card counts as well. */
private class StageTap(
    val stageId: String,
)

/**
 * Glides down to the sets of the stage just tapped: they change below the fold, where the learner
 * would not notice. It waits a moment for sets that still load, so the list is long enough to bring
 * their heading to the top.
 */
@Composable
private fun ScrollToTappedStageSets(
    tap: StageTap?,
    state: VocabularyHomeUiState,
    gridState: LazyGridState,
) {
    val latest by rememberUpdatedState(state)
    LaunchedEffect(tap) {
        if (tap == null) return@LaunchedEffect
        withTimeoutOrNull(SETS_WAIT_MILLIS) {
            snapshotFlow { latest.showsSetsOf(tap.stageId) }.first { it }
        }
        // The heading follows the header, the title, the offline banner if any, and the stages.
        val banner = if (latest.staleError != null) 1 else 0
        gridState.animateScrollToItem(ITEMS_ABOVE_STAGES + banner + latest.stages.size)
    }
}

private fun VocabularyHomeUiState.showsSetsOf(stageId: String): Boolean {
    val sets = selectedSets ?: return false
    return selectedStageId == stageId && (sets.sets.isNotEmpty() || !sets.isLoading)
}

/**
 * Brings the chosen stage card into view, also when coming back to the tab. On the first frame it
 * jumps; later choices glide. [itemsBefore] counts the list items above the first stage.
 */
@Composable
private fun ScrollToSelectedStage(
    state: VocabularyHomeUiState,
    listState: LazyListState,
    itemsBefore: Int,
) {
    val index = state.stages.indexOfFirst { it.id == state.selectedStageId }
    LaunchedEffect(index) {
        if (index < 0) return@LaunchedEffect
        val target = index + itemsBefore
        val visible = listState.layoutInfo.visibleItemsInfo
        val fullyVisible =
            visible.any {
                it.index == target &&
                    it.offset >= listState.layoutInfo.viewportStartOffset &&
                    it.offset + it.size <= listState.layoutInfo.viewportEndOffset
            }
        when {
            fullyVisible -> Unit
            visible.isEmpty() -> listState.scrollToItem(target)
            else -> listState.animateScrollToItem(target)
        }
    }
}

private fun LazyGridScope.fullWidthItem(
    key: String,
    content: @Composable () -> Unit,
) = item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }

private fun LazyGridScope.setsBody(
    state: VocabularyHomeUiState,
    actions: VocabularyHomeActions,
) {
    val stage = state.selectedStage ?: return
    fullWidthItem("stage-${stage.id}") { StageIntro(stage = stage) }
    val sets = state.selectedSets ?: StageSetsState()
    val error = sets.error
    when {
        sets.sets.isEmpty() && sets.isLoading ->
            fullWidthItem("sets-loading") {
                LoadingState(fullScreen = false)
            }
        sets.sets.isEmpty() && error != null ->
            fullWidthItem("sets-error") {
                VocabErrorState(error = error, onRetry = actions.onRetrySets, fullScreen = false)
            }
        sets.sets.isEmpty() ->
            fullWidthItem("sets-empty") {
                EmptyState(
                    title = stringResource(R.string.vocab_title_empty_stage),
                    body = stringResource(R.string.vocab_body_empty_stage),
                    fullScreen = false,
                )
            }
        else ->
            items(items = sets.sets, key = { it.id }) { set ->
                SetCard(
                    set = set,
                    tone = stageTone(stage.order),
                    progress = state.progress[set.id],
                    showProgress = state.isSignedIn,
                    onClick = { actions.onSetClick(set.id) },
                )
            }
    }
}

@Composable
private fun RoadmapTitle() {
    ToeicSectionHeader(
        title = stringResource(R.string.vocab_title_roadmap),
        iconRes = R.drawable.ic_map,
        tone = MintTone,
        modifier = Modifier.padding(top = Spacing.xs),
    )
}

/** How far the card at [index] stands from the left edge: out over four cards and back. */
private fun roadBend(index: Int): Dp {
    val step = index % ROAD_PERIOD
    return RoadStep * if (step <= ROAD_PERIOD / 2) step else ROAD_PERIOD - step
}

/**
 * One roadmap stage: a striped sign in the stage's color with its number and TOEIC target, then
 * its name and size. A signed-in learner also sees how far they are.
 */
@Composable
private fun StageCard(
    stage: VocabularyStage,
    selected: Boolean,
    progress: StageProgress?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = MapStageColors[Math.floorMod(stage.order - 1, MapStageColors.size)]
    ToeicCard(
        modifier = modifier.fillMaxWidth().semantics { this.selected = selected },
        containerColor =
            if (selected) SkyTone.container else MaterialTheme.colorScheme.surface,
        contentPadding = PaddingValues(),
        onClick = onClick,
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Column(
                modifier =
                    Modifier
                        .width(StageSignWidth)
                        .fillMaxHeight()
                        .background(color)
                        .stripes()
                        .padding(horizontal = Spacing.xs, vertical = Spacing.smd),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.vocab_label_stage_number, stage.order),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = OnHero,
                    textAlign = TextAlign.Center,
                )
                stage.toeicTarget?.let {
                    Text(
                        text = stringResource(R.string.vocab_label_stage_score, it),
                        style = MaterialTheme.typography.titleLarge,
                        color = OnHero,
                    )
                }
            }
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = StageCardMinHeight)
                        .padding(horizontal = Spacing.smd, vertical = Spacing.sm),
                verticalArrangement =
                    Arrangement.spacedBy(
                        Spacing.space2,
                        Alignment.CenterVertically,
                    ),
            ) {
                Text(
                    text = stage.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text =
                        stringResource(
                            R.string.vocab_label_stage_counts,
                            stage.setCount,
                            stage.wordCount,
                        ),
                    style = AppTextStyles.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                progress?.let { StageProgressRow(progress = it, color = color) }
            }
        }
    }
}

/** Soft diagonal stripes, as on a painted wooden sign. */
private fun Modifier.stripes(): Modifier =
    drawBehind {
        val step = StripeStep.toPx()
        val width = step / 2
        var x = -size.height
        clipRect {
            while (x < size.width + size.height) {
                drawLine(
                    color = OnHero.copy(alpha = 0.1f),
                    start = Offset(x, size.height + width),
                    end = Offset(x + size.height + width * 2, -width),
                    strokeWidth = width,
                )
                x += step
            }
        }
    }

/** The share of a stage's lessons where every word has been studied at least once. */
@Composable
private fun StageProgressRow(
    progress: StageProgress,
    color: Color,
) {
    val label =
        stringResource(
            R.string.vocab_label_stage_sets_done,
            progress.setsCompleted,
            progress.setCount,
        )
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToeicProgressBar(
            progress = progress.fraction,
            brush = SolidColor(color),
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(R.string.common_label_percent, (progress.fraction * 100).toInt()),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun StageIntro(stage: VocabularyStage) {
    Column(
        modifier = Modifier.padding(top = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        ToeicSectionHeader(
            title = stringResource(R.string.vocab_title_stage_sets, stage.order, stage.title),
            iconRes = R.drawable.ic_layers,
            tone = stageTone(stage.order),
        )
        stage.description?.let {
            Text(
                text = it,
                style = AppTextStyles.ReadingBody,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SetCard(
    set: VocabularySet,
    tone: TagTone,
    progress: SetProgress?,
    showProgress: Boolean,
    onClick: () -> Unit,
) {
    val learned = progress?.learned ?: 0
    val total = progress?.wordCount?.takeIf { it > 0 } ?: set.wordCount
    val description =
        if (showProgress) {
            stringResource(R.string.vocab_cd_set_progress, set.title, set.wordCount, learned)
        } else {
            stringResource(R.string.vocab_cd_set, set.title, set.wordCount)
        }
    ToeicCard(
        modifier =
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
                contentDescription = description
                role = Role.Button
            },
        onClick = onClick,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(SetNumberSize)
                        .background(tone.container, MaterialTheme.shapes.small),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.vocab_label_set_number, set.order),
                    style = MaterialTheme.typography.titleMedium,
                    color = tone.content,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.space2),
            ) {
                Text(
                    text = set.title,
                    style = AppTextStyles.ListItemTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_layers),
                        contentDescription = null,
                        tint = tone.content,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.vocab_label_word_count, set.wordCount),
                        style = AppTextStyles.Caption,
                        color = tone.content,
                    )
                }
                set.previewText()?.let {
                    Text(
                        text = it,
                        style = AppTextStyles.HelperText,
                        color = HintText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (showProgress) {
            SetProgressRow(learned = learned, total = total, tone = tone)
        }
    }
}

@Composable
private fun SetProgressRow(
    learned: Int,
    total: Int,
    tone: TagTone,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToeicProgressBar(
            progress = if (total == 0) 0f else learned.toFloat() / total,
            brush = SolidColor(tone.content),
            modifier = Modifier.weight(1f),
        )
        Text(
            text =
                if (learned == 0) {
                    stringResource(R.string.vocab_label_not_started)
                } else {
                    stringResource(R.string.vocab_label_learned_count, learned, total)
                },
            style = AppTextStyles.HelperText,
            color = if (learned == 0) HintText else tone.content,
        )
    }
}

/** "abandon → zone", the web's "first → last" line, or the first words when there is no last. */
@Composable
private fun VocabularySet.previewText(): String? {
    val first = previewWords.firstOrNull() ?: return null
    val last = lastWord
    return if (last != null && last != first) {
        stringResource(R.string.vocab_label_set_range, first, last)
    } else {
        previewWords.joinToString(separator = ", ")
    }
}

internal val PreviewStages =
    listOf(
        VocabularyStage("s1", "Khởi động", "Từ nền tảng cho người mới bắt đầu.", 1, 250, 18, 900),
        VocabularyStage("s2", "Phản xạ", null, 2, 450, 16, 800),
        VocabularyStage("s3", "Tăng tốc", null, 3, 650, 14, 700),
        VocabularyStage("s4", "Bứt phá", null, 4, 800, 26, 1300),
        VocabularyStage("s5", "Về đích", null, 5, 990, 26, 1254),
    )

internal val PreviewSets =
    (1..6).map { order ->
        VocabularySet(
            id = "set$order",
            stageId = "s1",
            title = "Bài 0$order",
            order = order,
            wordCount = 50,
            previewWords = listOf("agenda", "attend", "budget"),
            lastWord = "venue",
        )
    }

private val PreviewActions =
    VocabularyHomeActions(onRetry = {
    }, onRefresh = {}, onStageSelect = {}, onRetrySets = {}, onSetClick = {})

private val PreviewState =
    VocabularyHomeUiState(
        isLoading = false,
        stages = PreviewStages,
        selectedStageId = "s1",
        stageSets = mapOf("s1" to StageSetsState(isLoading = false, sets = PreviewSets)),
        progress =
            mapOf(
                "set1" to SetProgress("set1", 50, 20, 30, 4),
                "set2" to SetProgress("set2", 50, 12, 0, 0),
            ),
        stageProgress =
            mapOf(
                "s1" to StageProgress("s1", 900, 120, 80, 18, 5),
                "s2" to StageProgress("s2", 800, 10, 0, 16, 0),
            ),
        isSignedIn = true,
    )

@ScreenPreviews
@Composable
private fun VocabularyHomePhonePreview() {
    PreviewTheme {
        VocabularyHomeContent(
            state = PreviewState,
            actions = PreviewActions,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
private fun VocabularyHomeTabletPreview() {
    PreviewTheme {
        VocabularyHomeContent(
            state = PreviewState,
            actions = PreviewActions,
            windowWidth = WindowWidth.EXPANDED,
        )
    }
}

@Preview(widthDp = 390, heightDp = 700, showBackground = true)
@Composable
private fun VocabularyHomeGuestOfflinePreview() {
    PreviewTheme {
        VocabularyHomeContent(
            state =
                PreviewState.copy(
                    isSignedIn = false,
                    progress = emptyMap(),
                    stagesStaleError = AppError.Network,
                ),
            actions = PreviewActions,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(widthDp = 390, heightDp = 700, showBackground = true)
@Composable
private fun VocabularyHomeLoadingPreview() {
    PreviewTheme {
        VocabularyHomeContent(
            state = VocabularyHomeUiState(),
            actions = PreviewActions,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(widthDp = 390, heightDp = 700, showBackground = true)
@Composable
private fun VocabularyHomeErrorPreview() {
    PreviewTheme {
        VocabularyHomeContent(
            state = VocabularyHomeUiState(isLoading = false, error = AppError.Network),
            actions = PreviewActions,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(widthDp = 900, heightDp = 700, showBackground = true)
@Composable
private fun VocabularyHomeEmptyTabletPreview() {
    PreviewTheme {
        VocabularyHomeContent(
            state = VocabularyHomeUiState(isLoading = false),
            actions = PreviewActions,
            windowWidth = WindowWidth.MEDIUM,
        )
    }
}
