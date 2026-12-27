package com.toeicspace.android.feature.video.presentation.path

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicFilterChip
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.video.domain.CatalogVideo
import com.toeicspace.android.feature.video.domain.LearningPath
import com.toeicspace.android.feature.video.domain.PathStep
import com.toeicspace.android.feature.video.domain.VideoTrack
import com.toeicspace.android.feature.video.domain.WatchProgress
import com.toeicspace.android.feature.video.presentation.components.ProgressMissingNotice
import com.toeicspace.android.feature.video.presentation.components.VideoRow
import com.toeicspace.android.feature.video.presentation.components.VideoScaffold
import com.toeicspace.android.feature.video.presentation.components.VideoTag
import com.toeicspace.android.feature.video.presentation.components.labelRes
import com.toeicspace.android.feature.video.presentation.components.tone

private val ListMaxWidth = 600.dp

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
        LazyColumn(
            modifier = Modifier.widthIn(max = ListMaxWidth).fillMaxSize(),
            contentPadding =
                PaddingValues(start = Spacing.md, end = Spacing.md, bottom = Spacing.lg),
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
                        VideoRow(
                            videoId = step.video.videoId,
                            title = step.video.title,
                            thumbnailUrl = step.video.thumbnailUrl,
                            durationSeconds = step.video.durationSeconds,
                            progress = state.progress?.get(step.video.videoId),
                            onClick = {
                                actions.onVideoClick(step.video.videoId, step.video.title)
                            },
                            modifier = Modifier.testTag(TestTags.VIDEO_CARD),
                            details = { StepDetails(step, number = hiddenCount + index + 1) },
                        )
                    }
                }
            }
        }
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

@Composable
private fun NextCard(
    state: LearningPathUiState,
    onVideoClick: (videoId: String, title: String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val steps = state.path?.steps.orEmpty()
    val total = maxOf(state.trackCounts[state.track] ?: 0, steps.size)
    val next = state.nextIndex?.let { steps.getOrNull(it) }
    ToeicCard(modifier = Modifier.fillMaxWidth(), itemSpacing = Spacing.sm) {
        Text(
            text = stringResource(R.string.video_label_path_progress, state.watchedCount, total),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceVariant,
        )
        LinearProgressIndicator(
            progress = { state.watchedCount.toFloat() / total.coerceAtLeast(1) },
            // The line above already says it.
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics { },
        )
        if (next == null) {
            Text(
                text = stringResource(R.string.video_body_path_done),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface,
            )
        } else {
            Text(
                text = next.video.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            PrimaryButton(
                text =
                    stringResource(
                        if (state.progress.isNullOrEmpty()) {
                            R.string.video_action_path_start
                        } else {
                            R.string.video_action_path_continue
                        },
                    ),
                onClick = { onVideoClick(next.video.videoId, next.video.title) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepDetails(
    step: PathStep,
    number: Int,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        VideoTag(text = stringResource(R.string.video_label_step, number), tone = LilacTone)
        if (step.video.cefr.isNotBlank()) {
            VideoTag(
                text =
                    if (step.isLevelEstimated) {
                        stringResource(R.string.video_label_level_estimated, step.video.cefr)
                    } else {
                        step.video.cefr
                    },
                tone = (step.video.track ?: VideoTrack.MEDIUM).tone,
            )
        }
    }
    if (step.topicTitle.isNotBlank()) {
        Text(
            text = step.topicTitle,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
