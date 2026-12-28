package com.toeicspace.android.feature.classes.presentation.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.ScrollToTopButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicSectionHeader
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.classes.domain.AssignmentKind
import com.toeicspace.android.feature.classes.domain.AssignmentResult
import com.toeicspace.android.feature.classes.domain.AttemptRecord
import com.toeicspace.android.feature.classes.domain.ClassResults
import com.toeicspace.android.feature.classes.domain.ResultScore
import com.toeicspace.android.feature.classes.domain.ResultStatus
import com.toeicspace.android.feature.classes.domain.ScorePoint
import com.toeicspace.android.feature.classes.presentation.assignment.AssignmentMaxWidth
import com.toeicspace.android.feature.classes.presentation.assignment.labelRes
import com.toeicspace.android.feature.classes.presentation.assignment.momentText
import com.toeicspace.android.feature.classes.presentation.components.ClassesPageBackground
import com.toeicspace.android.feature.classes.presentation.components.ClassesTopBar
import com.toeicspace.android.feature.classes.presentation.components.TonePill
import com.toeicspace.android.feature.classes.presentation.components.classMessageRes
import com.toeicspace.android.feature.classes.presentation.components.isNotFound
import com.toeicspace.android.feature.classes.presentation.components.staleBannerError
import java.time.Instant

private const val HISTORY_FOLDED = 5
private const val HTTP_UNAVAILABLE = 503

data class ClassResultsActions(
    val onBackClick: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onAssignmentClick: (assignmentId: String) -> Unit = {},
    val onToggleHistory: () -> Unit = {},
)

@Composable
internal fun ClassResultsRoute(
    onBackClick: () -> Unit,
    onAssignmentClick: (assignmentId: String) -> Unit,
    viewModel: ClassResultsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ClassResultsScreen(
        state = state,
        actions =
            ClassResultsActions(
                onBackClick = onBackClick,
                onRefresh = viewModel::onRefresh,
                onRetry = viewModel::onRetry,
                onAssignmentClick = onAssignmentClick,
                onToggleHistory = viewModel::onToggleHistory,
            ),
    )
}

/** The student's own standing in one class: averages, score over time, each assignment, attempts. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClassResultsScreen(
    state: ClassResultsUiState,
    actions: ClassResultsActions,
    modifier: Modifier = Modifier,
) {
    ClassesPageBackground(modifier = modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                ClassesTopBar(
                    title = stringResource(R.string.result_title),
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
                val results = state.results
                val error = state.error
                when {
                    results != null ->
                        ResultsContent(results = results, state = state, actions = actions)
                    error != null && !state.isLoading ->
                        ErrorState(
                            error = error,
                            onRetry = actions.onRetry.takeUnless { error.isNotFound },
                            title = stringResource(R.string.result_title_error),
                            body = stringResource(error.resultMessageRes()),
                        )
                    else -> LoadingState(message = stringResource(R.string.result_label_loading))
                }
            }
        }
    }
}

/** Scores of tests come from another service, which can be down on its own. */
private fun AppError.resultMessageRes(): Int =
    if ((this as? AppError.Server)?.status == HTTP_UNAVAILABLE) {
        R.string.result_error_unavailable
    } else {
        classMessageRes()
    }

@Composable
private fun ResultsContent(
    results: ClassResults,
    state: ClassResultsUiState,
    actions: ClassResultsActions,
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val listState = rememberLazyListState()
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
            state.error?.let { error ->
                item(key = "stale") {
                    OfflineBanner(error = error.staleBannerError, onRetry = actions.onRetry)
                }
            }
            item(key = "summary") { SummaryCard(results = results) }
            if (results.trend.size > 1) {
                item(key = "trend") { TrendCard(points = results.trend) }
            }
            item(key = "assignments-title") {
                ToeicSectionHeader(
                    title = stringResource(R.string.result_section_assignments),
                    iconRes = R.drawable.ic_file_text,
                    tone = PeachTone,
                )
            }
            if (results.assignments.isEmpty()) {
                item(key = "assignments-empty") {
                    EmptyState(
                        title = stringResource(R.string.assignment_title_empty),
                        body = stringResource(R.string.assignment_body_empty),
                        fullScreen = false,
                        mascotResId = R.drawable.oy2_waiting,
                    )
                }
            }
            items(items = results.assignments, key = { "a-${it.assignmentId}" }) { result ->
                AssignmentResultCard(
                    result = result,
                    onClick = { actions.onAssignmentClick(result.assignmentId) },
                )
            }
            historyItems(results = results, state = state, actions = actions)
        }
        ScrollToTopButton(state = listState)
    }
}

private fun LazyListScope.historyItems(
    results: ClassResults,
    state: ClassResultsUiState,
    actions: ClassResultsActions,
) {
    val history = results.history
    if (history.isEmpty()) return
    item(key = "history-title") {
        ToeicSectionHeader(
            title = stringResource(R.string.result_section_history, history.size),
            iconRes = R.drawable.ic_clock,
        )
    }
    val shown = if (state.showAllHistory) history else history.take(HISTORY_FOLDED)
    items(items = shown, key = { "h-${it.attemptId}" }) { AttemptCard(attempt = it) }
    if (history.size > HISTORY_FOLDED) {
        item(key = "history-toggle") {
            TextButton(onClick = actions.onToggleHistory, modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(
                        if (state.showAllHistory) {
                            R.string.result_action_less
                        } else {
                            R.string.result_action_all
                        },
                    ),
                )
            }
        }
    }
}

/** What was asked, whether it was done, and the published score. Tapping opens the assignment. */
@Composable
private fun AssignmentResultCard(
    result: AssignmentResult,
    onClick: () -> Unit,
) {
    ToeicCard(
        modifier = Modifier.fillMaxWidth().testTag(TestTags.RESULT_CARD),
        itemSpacing = Spacing.sm,
        onClick = onClick,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                result.kind?.let { MutedText(stringResource(it.labelRes)) }
            }
            ScoreText(score = result.score)
        }
        TonePill(text = stringResource(result.status.labelRes), tone = result.status.tone)
        MutedText(
            result.dueAt?.let { stringResource(R.string.assignment_value_due, it.momentText()) }
                ?: stringResource(R.string.assignment_value_no_due),
        )
        result.submittedAt?.let {
            MutedText(
                stringResource(R.string.result_label_submitted, it.momentText(), result.turnCount),
            )
        }
    }
}

@Composable
private fun AttemptCard(attempt: AttemptRecord) {
    ToeicCard(modifier = Modifier.fillMaxWidth(), itemSpacing = Spacing.sm) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = attempt.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                MutedText(
                    listOfNotNull(
                        attempt.submittedAt.momentText(),
                        durationText(attempt.durationSeconds),
                    ).joinToString(" · "),
                )
            }
            if (attempt.score != null) {
                ScoreText(score = attempt.score)
            } else {
                TonePill(
                    text = stringResource(ResultStatus.PENDING.labelRes),
                    tone = ResultStatus.PENDING.tone,
                )
            }
        }
        if (attempt.isLate) {
            TonePill(
                text = stringResource(ResultStatus.LATE.labelRes),
                tone = ResultStatus.LATE.tone,
            )
        }
    }
}

@Composable
private fun ScoreText(score: ResultScore?) {
    if (score == null) return
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = percentText(score.percent),
            style = AppTextStyles.CourseTitle,
            color = MaterialTheme.colorScheme.primary,
        )
        score.detailText()?.let { MutedText(it) }
    }
}

@Composable
internal fun MutedText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = AppTextStyles.Caption,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

private fun previewResult(
    id: String,
    title: String,
    status: ResultStatus,
    score: ResultScore? = null,
) = AssignmentResult(
    assignmentId = id,
    title = title,
    kind = if (score?.points != null) AssignmentKind.FILE else AssignmentKind.PRACTICE_SET,
    dueAt = Instant.parse("2026-12-20T10:00:00Z"),
    status = status,
    score = score,
    submittedAt = Instant.parse("2026-12-19T10:00:00Z").takeIf { score != null },
    turnCount = 1,
)

@Preview(showBackground = true, widthDp = 360, heightDp = 1200)
@Composable
private fun ClassResultsScreenPreview() {
    val start = Instant.parse("2026-12-01T10:00:00Z")
    ToeicSpaceTheme {
        ClassResultsScreen(
            state =
                ClassResultsUiState(
                    isLoading = false,
                    results =
                        ClassResults(
                            averagePercent = 78.5,
                            assigned = 6,
                            completed = 4,
                            overdue = 1,
                            attendancePercent = 90.0,
                            assignments =
                                listOf(
                                    previewResult(
                                        "a1",
                                        "Part 5 tuần 3",
                                        ResultStatus.COMPLETED,
                                        ResultScore(80.0, correct = 24, total = 30),
                                    ),
                                    previewResult(
                                        "a2",
                                        "Viết email",
                                        ResultStatus.LATE,
                                        ResultScore(75.0, points = 7.5, maxPoints = 10.0),
                                    ),
                                    previewResult("a3", "Đề giữa khóa", ResultStatus.PENDING),
                                ),
                            history =
                                listOf(
                                    AttemptRecord(
                                        attemptId = "h1",
                                        assignmentId = "a1",
                                        title = "Part 5 tuần 3",
                                        submittedAt = start,
                                        isLate = true,
                                        score = ResultScore(80.0, correct = 24, total = 30),
                                        durationSeconds = 1_500,
                                    ),
                                ),
                            trend =
                                listOf(52.0, 61.5, 58.0, 80.0).mapIndexed { index, percent ->
                                    ScorePoint(start.plusSeconds(index * 172_800L), percent)
                                },
                        ),
                ),
            actions = ClassResultsActions(),
        )
    }
}
