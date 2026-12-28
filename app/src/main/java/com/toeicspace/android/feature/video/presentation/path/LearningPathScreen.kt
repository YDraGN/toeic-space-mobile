package com.toeicspace.android.feature.video.presentation.path

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import com.toeicspace.android.core.ui.components.ScrollToTopButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicFilterChip
import com.toeicspace.android.core.ui.components.ToeicProgressBar
import com.toeicspace.android.core.ui.theme.BrandGradientBrush
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HeroBrushes
import com.toeicspace.android.core.ui.theme.HeroInks
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SunlitOnHero
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.video.domain.CatalogVideo
import com.toeicspace.android.feature.video.domain.LearningPath
import com.toeicspace.android.feature.video.domain.PathStep
import com.toeicspace.android.feature.video.domain.VideoTrack
import com.toeicspace.android.feature.video.domain.WatchProgress
import com.toeicspace.android.feature.video.presentation.components.ProgressMissingNotice
import com.toeicspace.android.feature.video.presentation.components.VideoScaffold
import com.toeicspace.android.feature.video.presentation.components.labelRes
import com.toeicspace.android.feature.video.presentation.components.videoFacts

private val ListMaxWidth = 600.dp
private val StepBadgeSize = 44.dp

data class LearningPathActions(
    val onBackClick: () -> Unit = {},
    val onVideoClick: (videoId: String, title: String) -> Unit = { _, _ -> },
    val onTrackSelect: (VideoTrack) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onRetryProgress: () -> Unit = {},
)

@Composable
internal fun LearningPathRoute(
    onBackClick: () -> Unit,
    onVideoClick: (videoId: String, title: String) -> Unit,
    viewModel: LearningPathViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LearningPathScreen(
        state = state,
        actions =
            LearningPathActions(
                onBackClick = onBackClick,
                onVideoClick = onVideoClick,
                onTrackSelect = viewModel::onTrackSelect,
                onRetry = viewModel::onRetry,
                onRetryProgress = viewModel::onRetryProgress,
            ),
    )
}

/** "Lộ trình nghe": three levels, the next video to watch, and the steps from easy to hard. */
@Composable
internal fun LearningPathScreen(
    state: LearningPathUiState,
    actions: LearningPathActions,
    modifier: Modifier = Modifier,
) {
    // Steps already watched stay folded, so the list starts where the learner is.
    var showsEarlier by rememberSaveable(state.track) { mutableStateOf(false) }
    val steps = state.path?.steps.orEmpty()
    val hiddenCount = if (showsEarlier) 0 else ((state.nextIndex ?: 0) - 1).coerceAtLeast(0)
    VideoScaffold(
        title = stringResource(R.string.video_title_path),
        onBackClick = actions.onBackClick,
        modifier = modifier,
    ) {
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier.widthIn(max = ListMaxWidth).fillMaxSize(),
            contentPadding =
                PaddingValues(
                    start = Spacing.md,
                    end = Spacing.md,
                    top = Spacing.md,
                    bottom = Spacing.lg,
                ),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            item(key = "tracks") { TrackChips(state, actions.onTrackSelect) }
            val error = state.error
            when {
                state.isLoading -> item(key = "loading") { LoadingState(fullScreen = false) }
                error != null ->
                    item(key = "error") {
                        ErrorState(
                            error = error,
                            onRetry = actions.onRetry,
                            fullScreen = false,
                            title = stringResource(R.string.video_title_path_error),
                        )
                    }
                steps.isEmpty() ->
                    item(key = "empty") {
                        EmptyState(
                            title = stringResource(R.string.video_title_empty),
                            body = stringResource(R.string.video_body_path_empty),
                            fullScreen = false,
                        )
                    }
                else -> {
                    if (state.isProgressMissing) {
                        item(key = "progress") { ProgressMissingNotice(actions.onRetryProgress) }
                    }
                    if (state.progress != null) {
                        item(key = "next") { NextCard(state, actions.onVideoClick) }
                    }
                    if (hiddenCount > 0) {
                        item(key = "earlier") {
                            SecondaryButton(
                                text = stringResource(R.string.video_action_earlier, hiddenCount),
                                onClick = { showsEarlier = true },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    itemsIndexed(
                        steps.drop(hiddenCount),
                        key = { _, step -> step.video.videoId },
                    ) { index, step ->
                        PathStepRow(
                            step = step,
                            number = hiddenCount + index + 1,
                            progress = state.progress?.get(step.video.videoId),
                            isNext = hiddenCount + index == state.nextIndex,
                            onClick = {
                                actions.onVideoClick(step.video.videoId, step.video.title)
                            },
                        )
                    }
                }
            }
        }
        ScrollToTopButton(state = listState)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrackChips(
    state: LearningPathUiState,
    onTrackSelect: (VideoTrack) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        VideoTrack.entries.forEach { track ->
            val label = stringResource(track.labelRes)
            val count = state.trackCounts[track]
            ToeicFilterChip(
                text = if (count == null) label else "$label · $count",
                selected = track == state.track,
                onClick = { onTrackSelect(track) },
            )
        }
    }
}

/** How far along the level the learner is, and the step to watch now. */
@Composable
private fun NextCard(
    state: LearningPathUiState,
    onVideoClick: (videoId: String, title: String) -> Unit,
) {
    val steps = state.path?.steps.orEmpty()
    val total = maxOf(state.trackCounts[state.track] ?: 0, steps.size)
    val nextIndex = state.nextIndex
    val next = nextIndex?.let { steps.getOrNull(it) }
    HeroCard(brush = HeroBrushes.Teal) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text =
                        stringResource(
                            R.string.video_label_path_progress,
                            state.watchedCount,
                            total,
                        ),
                    style = MaterialTheme.typography.headlineSmall,
                )
                ToeicProgressBar(
                    progress = state.watchedCount.toFloat() / total.coerceAtLeast(1),
                    brush = SolidColor(SunlitOnHero),
                    // The line above already says it.
                    modifier = Modifier.fillMaxWidth().clearAndSetSemantics { },
                )
                if (next == null) {
                    Text(
                        text = stringResource(R.string.video_body_path_done),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            MascotView(mascotResId = R.drawable.oy2_listening, size = Dimens.mascotSm)
        }
        if (next != null) {
            HeroButton(
                text = stringResource(R.string.video_action_path_step, nextIndex + 1),
                onClick = { onVideoClick(next.video.videoId, next.video.title) },
                contentColor = HeroInks.Teal,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** One step: its number (a tick once watched), the title, how long and how hard. */
@Composable
private fun PathStepRow(
    step: PathStep,
    number: Int,
    progress: WatchProgress?,
    isNext: Boolean,
    onClick: () -> Unit,
) {
    val level =
        if (step.isLevelEstimated && step.video.cefr.isNotBlank()) {
            stringResource(R.string.video_label_level_estimated, step.video.cefr)
        } else {
            step.video.cefr
        }
    ToeicCard(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { selected = isNext }
                .testTag(TestTags.VIDEO_CARD),
        contentPadding = PaddingValues(Spacing.smd),
        onClick = onClick,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            StepBadge(number = number, isDone = progress?.completed == true, isNext = isNext)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = step.video.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = OceanicInk,
                )
                Text(
                    text =
                        listOf(
                            videoFacts(step.video.durationSeconds, step.video.track, level),
                            step.topicTitle,
                        ).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSoft,
                )
                if (progress != null && !progress.completed && progress.percent > 0) {
                    Text(
                        text =
                            stringResource(
                                R.string.video_label_watched_percent,
                                progress.percent,
                            ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Icon(
                painter = painterResource(R.drawable.ic_play),
                contentDescription = null,
                tint = OceanicInk,
                modifier = Modifier.size(Dimens.iconSm),
            )
        }
    }
}

@Composable
private fun StepBadge(
    number: Int,
    isDone: Boolean,
    isNext: Boolean,
) {
    val fill =
        when {
            isDone -> Modifier.background(MintTone.container)
            isNext -> Modifier.background(BrandGradientBrush)
            else -> Modifier.background(CardSurface)
        }
    val done = stringResource(R.string.video_label_watched)
    Box(
        modifier =
            Modifier
                .size(StepBadgeSize)
                .clip(CircleShape)
                .then(fill)
                .border(Dimens.strokeThin, CardBorder, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (isDone) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = done,
                tint = MintTone.content,
                modifier = Modifier.size(Dimens.iconSm),
            )
        } else {
            Text(
                text = number.toString(),
                style = MaterialTheme.typography.titleSmall,
                color = if (isNext) OnHero else OceanicInk,
            )
        }
    }
}

private val PreviewSteps =
    listOf("Greetings", "Ordering coffee", "At the hotel", "Small talk").mapIndexed { i, title ->
        PathStep(
            video = CatalogVideo("v$i", title, 200 + i, "", "", "A2", VideoTrack.EASY),
            topicTitle = "Cuộc sống hằng ngày",
            isLevelEstimated = i % 2 == 0,
        )
    }

private val PreviewState =
    LearningPathUiState(
        path = LearningPath(VideoTrack.EASY, PreviewSteps, emptyMap()),
        trackCounts =
            mapOf(VideoTrack.EASY to 420, VideoTrack.MEDIUM to 310, VideoTrack.HARD to 95),
        isLoading = false,
        progress =
            listOf("v0", "v1").associateWith { WatchProgress(it, 200, 200, 100, completed = true) },
    )

@Composable
private fun PreviewScreen(state: LearningPathUiState) {
    ToeicSpaceTheme { LearningPathScreen(state = state, actions = LearningPathActions()) }
}

@Preview(name = "Path", widthDp = 390, heightDp = 820)
@Composable
private fun LearningPathPreview() = PreviewScreen(PreviewState)

@Preview(name = "Path · progress unknown", widthDp = 390, heightDp = 820)
@Composable
private fun LearningPathNoProgressPreview() =
    PreviewScreen(PreviewState.copy(progress = null, isProgressMissing = true))

@Preview(name = "Path · error", widthDp = 390, heightDp = 820)
@Composable
private fun LearningPathErrorPreview() =
    PreviewScreen(LearningPathUiState(isLoading = false, error = AppError.ServerUnreachable))
