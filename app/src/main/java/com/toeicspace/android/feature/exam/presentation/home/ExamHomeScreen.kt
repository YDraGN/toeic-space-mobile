package com.toeicspace.android.feature.exam.presentation.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.HeroButton
import com.toeicspace.android.core.ui.components.HeroCard
import com.toeicspace.android.core.ui.components.IconTile
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.SceneAppBar
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.ScrollToTopButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.SignInRequiredState
import com.toeicspace.android.core.ui.components.StatTile
import com.toeicspace.android.core.ui.components.TaskRow
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicFilterChip
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.components.ToeicSectionHeader
import com.toeicspace.android.core.ui.components.pageBackground
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.HeroBrushes
import com.toeicspace.android.core.ui.theme.HeroInks
import com.toeicspace.android.core.ui.theme.HintText
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.exam.domain.AttemptMode
import com.toeicspace.android.feature.exam.domain.AttemptStatus
import com.toeicspace.android.feature.exam.domain.AttemptSummary
import com.toeicspace.android.feature.exam.domain.PracticeSet
import com.toeicspace.android.feature.exam.domain.PracticeSetKind
import com.toeicspace.android.feature.exam.domain.PracticeStats
import com.toeicspace.android.feature.exam.domain.ProgressState
import com.toeicspace.android.feature.exam.domain.TestProgress
import com.toeicspace.android.feature.exam.domain.TestProgressStatus
import com.toeicspace.android.feature.exam.domain.ToeicParts
import com.toeicspace.android.feature.exam.domain.ToeicTest
import com.toeicspace.android.feature.exam.domain.groupTestsBySeries
import com.toeicspace.android.feature.exam.domain.percentOf
import com.toeicspace.android.feature.exam.domain.toItemProgress
import com.toeicspace.android.feature.exam.presentation.components.ExamBadge
import com.toeicspace.android.feature.exam.presentation.components.ExamProgress
import com.toeicspace.android.feature.exam.presentation.components.PartLabel
import com.toeicspace.android.feature.exam.presentation.components.examHeadingStyle
import com.toeicspace.android.feature.exam.presentation.components.partNameRes
import com.toeicspace.android.feature.exam.presentation.components.partTone
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ExamHomeActions(
    val onSegmentSelect: (ExamSegment) -> Unit = {},
    val onPartSelect: (Int) -> Unit = {},
    val onTestClick: (testId: String) -> Unit = {},
    val onSetClick: (setId: String) -> Unit = {},
    val onAttemptClick: (attemptId: String, completed: Boolean) -> Unit = { _, _ -> },
    val onRetryTests: () -> Unit = {},
    val onRetrySets: () -> Unit = {},
    val onRetryHistory: () -> Unit = {},
    val onLoadMoreHistory: () -> Unit = {},
    val onSignInClick: () -> Unit = {},
    val onSignUpClick: () -> Unit = {},
)

/** The practice home inside the Practice tab (the shell owns the top bar). */
@Composable
fun ExamHomeTab(
    onTestClick: (testId: String) -> Unit,
    onSetClick: (setId: String) -> Unit,
    onAttemptClick: (attemptId: String, completed: Boolean) -> Unit,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ExamHomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose {}
    }
    ExamHomeContent(
        state = state,
        actions =
            ExamHomeActions(
                onSegmentSelect = viewModel::onSegmentSelect,
                onPartSelect = viewModel::onPartSelect,
                onTestClick = onTestClick,
                onSetClick = onSetClick,
                onAttemptClick = onAttemptClick,
                onRetryTests = viewModel::onRetryTests,
                onRetrySets = viewModel::onRetrySets,
                onRetryHistory = viewModel::onRetryHistory,
                onLoadMoreHistory = viewModel::onLoadMoreHistory,
                onSignInClick = onSignInClick,
                onSignUpClick = onSignUpClick,
            ),
        modifier = modifier,
    )
}

/** The same home as a full-screen page with a back button (entry from the practice hub). */
@Composable
fun ExamHomeRoute(
    onBackClick: () -> Unit,
    onTestClick: (testId: String) -> Unit,
    onSetClick: (setId: String) -> Unit,
    onAttemptClick: (attemptId: String, completed: Boolean) -> Unit,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
) {
    Scaffold(
        modifier = Modifier.pageBackground(),
        containerColor = Color.Transparent,
        topBar = {
            SceneAppBar(
                title = stringResource(R.string.exam_title_home),
                onBackClick = onBackClick,
                scene = ToeicScene.WINDMILL,
            )
        },
    ) { padding ->
        ExamHomeTab(
            onTestClick = onTestClick,
            onSetClick = onSetClick,
            onAttemptClick = onAttemptClick,
            onSignInClick = onSignInClick,
            onSignUpClick = onSignUpClick,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        )
    }
}

private val CardMinWidth = 300.dp
private val HeroMascot = 96.dp

@Composable
internal fun ExamHomeContent(
    state: ExamHomeUiState,
    actions: ExamHomeActions,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyGridState()
    Box(modifier = modifier.fillMaxSize()) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(CardMinWidth),
            modifier = Modifier.fillMaxSize(),
            contentPadding =
                PaddingValues(
                    start = Spacing.md,
                    end = Spacing.md,
                    top = Spacing.md,
                    bottom = Spacing.xl,
                ),
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            full("segments") { SegmentRow(state.segment, actions.onSegmentSelect) }
            when (state.segment) {
                ExamSegment.EXAM -> examSegment(state, actions)
                ExamSegment.LISTENING, ExamSegment.READING -> partSegment(state, actions)
                ExamSegment.HISTORY -> historySegment(state, actions)
            }
        }
        ScrollToTopButton(state = gridState)
    }
}

private fun LazyGridScope.full(
    key: String,
    content: @Composable () -> Unit,
) = item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }

@Composable
private fun StatsRow(stats: PracticeStats) {
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        val tile = Modifier.weight(1f).fillMaxHeight()
        StatTile(
            value = "${stats.testsCompleted}/${stats.testsTotal}",
            label = stringResource(R.string.exam_stat_tests),
            modifier = tile,
        )
        StatTile(
            value = "${(stats.correctRate * PERCENT).toInt()}%",
            label = stringResource(R.string.exam_stat_correct),
            tone = MintTone,
            modifier = tile,
        )
        stats.scoreTrend.lastOrNull()?.let {
            StatTile(
                value = it.toString(),
                label = stringResource(R.string.exam_stat_last_score),
                tone = LilacTone,
                modifier = tile,
            )
        }
    }
}

private const val PERCENT = 100

/** Three ways in. Listening and reading are one: their parts are the chips below. */
@Composable
private fun SegmentRow(
    selected: ExamSegment,
    onSelect: (ExamSegment) -> Unit,
) {
    val isPart = selected.isPart
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        ToeicFilterChip(
            text = stringResource(R.string.exam_segment_exam),
            selected = selected == ExamSegment.EXAM,
            onClick = { onSelect(ExamSegment.EXAM) },
        )
        ToeicFilterChip(
            text = stringResource(R.string.exam_segment_parts),
            selected = isPart,
            onClick = { if (!isPart) onSelect(ExamSegment.LISTENING) },
        )
        ToeicFilterChip(
            text = stringResource(R.string.exam_segment_history),
            selected = selected == ExamSegment.HISTORY,
            onClick = { onSelect(ExamSegment.HISTORY) },
        )
    }
}

private val ExamSegment.isPart: Boolean
    get() = this == ExamSegment.LISTENING || this == ExamSegment.READING

// ---- Thi thử ----

private fun LazyGridScope.examSegment(
    state: ExamHomeUiState,
    actions: ExamHomeActions,
) {
    val tests = state.tests
    when {
        tests.isLoading && tests.data == null ->
            full(
                "tests-loading",
            ) { LoadingState(fullScreen = false) }
        tests.error != null && tests.data == null ->
            full("tests-error") {
                ErrorState(error = tests.error, onRetry = actions.onRetryTests, fullScreen = false)
            }
        tests.data.isNullOrEmpty() ->
            full("tests-empty") {
                EmptyState(
                    title = stringResource(R.string.exam_title_no_tests),
                    body = stringResource(R.string.exam_body_no_tests),
                    fullScreen = false,
                    mascotResId = R.drawable.oy2_waiting,
                )
            }
        else -> {
            val doing =
                tests.data.firstOrNull { state.testProgress[it.id]?.activeAttemptId != null }
            if (doing != null) {
                full("doing") {
                    DoingCard(
                        test = doing,
                        progress = state.testProgress.getValue(doing.id),
                        onContinue = { actions.onAttemptClick(it, false) },
                    )
                }
            }
            val other = "\u0000other"
            groupTestsBySeries(tests.data, otherLabel = other).forEach { (series, items) ->
                full("series-$series") {
                    ToeicSectionHeader(
                        title =
                            if (series == other) {
                                stringResource(R.string.exam_label_other_series)
                            } else {
                                series
                            },
                        iconRes = R.drawable.ic_file_text,
                        modifier = Modifier.padding(top = Spacing.xs),
                    )
                }
                items(items, key = { "test-${it.id}" }) { test ->
                    TestCard(test = test, state = state, onClick = { actions.onTestClick(test.id) })
                }
            }
        }
    }
}

@Composable
private fun PaperCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    ToeicCard(modifier = modifier.fillMaxWidth(), onClick = onClick) { content() }
}

/** The exam left half way, first on the page. */
@Composable
private fun DoingCard(
    test: ToeicTest,
    progress: TestProgress,
    onContinue: (attemptId: String) -> Unit,
) {
    HeroCard(brush = HeroBrushes.Coral) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.exam_label_doing),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(text = test.title, style = MaterialTheme.typography.headlineSmall)
                Text(
                    text =
                        stringResource(
                            R.string.exam_label_answered_of,
                            progress.answeredCount,
                            progress.totalQuestions,
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Image(
                painter = painterResource(R.drawable.oy2_determined),
                contentDescription = null,
                modifier = Modifier.size(HeroMascot),
            )
        }
        HeroButton(
            text = stringResource(R.string.exam_action_continue),
            onClick = { progress.activeAttemptId?.let(onContinue) },
            contentColor = HeroInks.Coral,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun TestCard(
    test: ToeicTest,
    state: ExamHomeUiState,
    onClick: () -> Unit,
) {
    val progress = state.testProgress[test.id]
    val item = progress.toItemProgress()
    val isDone = item.state == ProgressState.DONE
    TaskRow(
        title = test.title,
        body =
            when (item.state) {
                ProgressState.TODO ->
                    stringResource(
                        R.string.exam_label_test_meta,
                        test.totalQuestions,
                        test.durationMinutes,
                    )
                ProgressState.DOING -> stringResource(R.string.exam_progress_doing, item.percent)
                ProgressState.DONE ->
                    progress?.bestTotalScaled?.let {
                        stringResource(R.string.exam_label_best_score, it)
                    } ?: stringResource(R.string.exam_progress_done)
            },
        iconRes = R.drawable.ic_file_text,
        tone = if (isDone) MintTone else SkyTone,
        actionText =
            stringResource(
                when (item.state) {
                    ProgressState.TODO -> R.string.exam_action_enter
                    ProgressState.DOING -> R.string.exam_action_continue_short
                    ProgressState.DONE -> R.string.exam_action_look_back
                },
            ),
        onClick = onClick,
    )
}

@Composable
private fun ProgressLine(
    state: ProgressState,
    percent: Int,
) {
    val label =
        when (state) {
            ProgressState.TODO -> stringResource(R.string.exam_progress_todo)
            ProgressState.DOING -> stringResource(R.string.exam_progress_doing, percent)
            ProgressState.DONE -> stringResource(R.string.exam_progress_done)
        }
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        modifier = Modifier.padding(top = Spacing.xs),
    ) {
        if (state != ProgressState.TODO) {
            val tone = if (state == ProgressState.DONE) MintTone else SkyTone
            ExamProgress(percent = percent, color = tone.content)
        }
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = InkSoft)
    }
}

// ---- Luyện nghe / Luyện đọc ----

private fun LazyGridScope.partSegment(
    state: ExamHomeUiState,
    actions: ExamHomeActions,
) {
    full("parts") {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            ToeicParts.ALL.forEach { part ->
                ToeicFilterChip(
                    text = stringResource(R.string.exam_label_part, part),
                    selected = part == state.selectedPart,
                    onClick = {
                        val segment =
                            if (ToeicParts.isListening(part)) {
                                ExamSegment.LISTENING
                            } else {
                                ExamSegment.READING
                            }
                        actions.onPartSelect(part)
                        if (segment != state.segment) actions.onSegmentSelect(segment)
                    },
                )
            }
        }
    }
    full("part-intro") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            PartLabel(part = state.selectedPart)
            Text(
                text = stringResource(partBodyRes(state.selectedPart)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    val sets = state.selectedSets
    when {
        sets == null || (sets.isLoading && sets.data == null) ->
            full("sets-loading") {
                LoadingState(fullScreen = false)
            }
        sets.error != null ->
            full("sets-error") {
                ErrorState(error = sets.error, onRetry = actions.onRetrySets, fullScreen = false)
            }
        sets.data.isNullOrEmpty() ->
            full("sets-empty") {
                EmptyState(
                    title = stringResource(R.string.exam_title_no_sets),
                    body = stringResource(R.string.exam_body_no_sets),
                    fullScreen = false,
                    mascotResId = R.drawable.oy2_search,
                )
            }
        else ->
            items(sets.data, key = { "set-${it.id}" }) { set ->
                SetCard(set = set, state = state, onClick = { actions.onSetClick(set.id) })
            }
    }
}

private fun partBodyRes(part: Int): Int =
    when (part) {
        1 -> R.string.exam_body_part_1
        2 -> R.string.exam_body_part_2
        3 -> R.string.exam_body_part_3
        4 -> R.string.exam_body_part_4
        5 -> R.string.exam_body_part_5
        6 -> R.string.exam_body_part_6
        else -> R.string.exam_body_part_7
    }

@Composable
internal fun setHeadline(set: PracticeSet): String =
    when {
        set.kind == PracticeSetKind.LEVEL && set.targetScore != null ->
            stringResource(R.string.exam_label_level_target, set.level ?: 1, set.targetScore)
        set.kind == PracticeSetKind.PART_DRILL ->
            stringResource(
                R.string.exam_label_drill,
                set.questionCount,
            )
        else -> set.title
    }

@Composable
private fun SetCard(
    set: PracticeSet,
    state: ExamHomeUiState,
    onClick: () -> Unit,
) {
    val progress = state.setProgress[set.id]
    val item = progress.toItemProgress(set.questionCount)
    PaperCard(onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = setHeadline(set),
                    style = examHeadingStyle(),
                    modifier = Modifier.weight(1f),
                )
                set.targetScore?.let { ExamBadge(text = "$it+", tone = partTone(set.part)) }
            }
            if (setHeadline(set) != set.title) {
                Text(
                    text = set.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OceanicInk,
                    maxLines = 2,
                )
            }
            Text(
                text =
                    stringResource(
                        R.string.exam_label_set_meta,
                        set.questionCount,
                        stringResource(partNameRes(set.part)),
                    ),
                style = AppTextStyles.Caption,
                color = HintText,
            )
            if (progress != null && progress.wrongQuestions > 0) {
                Text(
                    text = stringResource(R.string.exam_label_wrong_count, progress.wrongQuestions),
                    style = MaterialTheme.typography.labelMedium,
                    color = BlushTone.content,
                )
            }
            ProgressLine(state = item.state, percent = item.percent)
        }
    }
}

// ---- Lịch sử ----

private fun LazyGridScope.historySegment(
    state: ExamHomeUiState,
    actions: ExamHomeActions,
) {
    val history = state.history
    when {
        !state.isSignedIn ->
            full("history-guest") {
                SignInRequiredState(
                    title = stringResource(R.string.exam_title_history_guest),
                    body = stringResource(R.string.exam_body_history_guest),
                    onSignUpClick = actions.onSignUpClick,
                    onSignInClick = actions.onSignInClick,
                    fullScreen = false,
                )
            }
        !history.isLoaded && history.error == null ->
            full("history-loading") {
                LoadingState(fullScreen = false)
            }
        !history.isLoaded && history.error != null ->
            full("history-error") {
                ErrorState(
                    error = history.error,
                    onRetry = actions.onRetryHistory,
                    fullScreen = false,
                    onSignInClick = actions.onSignInClick,
                )
            }
        history.items.isEmpty() ->
            full("history-empty") {
                EmptyState(
                    title = stringResource(R.string.exam_title_history_empty),
                    body = stringResource(R.string.exam_body_history_empty),
                    fullScreen = false,
                    mascotResId = R.drawable.oy2_empty,
                )
            }
        else -> {
            state.stats?.let { stats -> full("stats") { StatsRow(stats) } }
            items(history.items, key = { "attempt-${it.id}" }) { attempt ->
                HistoryCard(attempt) {
                    // An abandoned attempt has nothing left to open.
                    if (attempt.status != AttemptStatus.ABANDONED) {
                        val completed = attempt.status == AttemptStatus.COMPLETED
                        actions.onAttemptClick(attempt.id, completed)
                    }
                }
            }
            if (history.hasNextPage) {
                full("history-more") {
                    SecondaryButton(
                        text = stringResource(R.string.exam_action_load_more),
                        onClick = actions.onLoadMoreHistory,
                        isLoading = history.isLoading,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(
    attempt: AttemptSummary,
    onClick: () -> Unit,
) {
    PaperCard(onClick = onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            IconTile(
                iconRes =
                    if (attempt.mode == AttemptMode.FULL_TEST) {
                        R.drawable.ic_clock
                    } else {
                        R.drawable.ic_target
                    },
                tone = SkyTone,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.space2),
            ) {
                Text(
                    text = attempt.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = OceanicInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                        stringResource(
                            if (attempt.mode ==
                                AttemptMode.FULL_TEST
                            ) {
                                R.string.exam_label_mode_mock
                            } else {
                                R.string.exam_label_mode_practice
                            },
                        ) + " · " + formatDate(attempt.startedAtMillis),
                    style = AppTextStyles.Caption,
                    color = HintText,
                )
                Text(
                    text =
                        when (attempt.status) {
                            AttemptStatus.COMPLETED ->
                                stringResource(
                                    R.string.exam_label_correct_of,
                                    attempt.correct,
                                    attempt.questionCount,
                                )
                            AttemptStatus.IN_PROGRESS ->
                                stringResource(
                                    R.string.exam_label_in_progress_of,
                                    attempt.answered,
                                    attempt.questionCount,
                                )
                            AttemptStatus.ABANDONED -> stringResource(R.string.exam_label_abandoned)
                        },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            when {
                attempt.totalScaled != null ->
                    ExamBadge(
                        text = attempt.totalScaled.toString(),
                        tone = MintTone,
                    )
                attempt.status == AttemptStatus.COMPLETED ->
                    ExamBadge(
                        text = "${percentOf(attempt.correct, attempt.questionCount)}%",
                        tone =
                            partTone(
                                attempt.parts.firstOrNull() ?: 1,
                            ),
                    )
                else ->
                    ExamBadge(
                        text = stringResource(R.string.exam_action_continue_short),
                        tone = PeachTone,
                    )
            }
        }
    }
}

private fun formatDate(millis: Long): String =
    if (millis <=
        0
    ) {
        ""
    } else {
        SimpleDateFormat(
            "dd/MM/yyyy HH:mm",
            Locale.forLanguageTag("vi-VN"),
        ).format(Date(millis))
    }

// ---- Previews ----

internal fun previewTests() =
    listOf(
        ToeicTest("t1", "ETS-2026-TEST-01", "ETS 2026 Test 1", null, "ETS 2026", 2026, 200, 120),
        ToeicTest("t2", "ETS-2026-TEST-02", "ETS 2026 Test 2", null, "ETS 2026", 2026, 200, 120),
        ToeicTest(
            "t3",
            "CRACK-01",
            "Crack TOEIC Vol 1 Test 1",
            null,
            "Crack TOEIC",
            null,
            200,
            120,
        ),
    )

internal fun previewSets() =
    listOf(
        PracticeSet(
            "s1",
            "P5-L1",
            "Part 5 cấp 1",
            null,
            PracticeSetKind.LEVEL,
            5,
            1,
            450,
            10,
            0,
            20,
        ),
        PracticeSet(
            "s2",
            "P5-D",
            "Part 5 thực chiến",
            null,
            PracticeSetKind.PART_DRILL,
            5,
            null,
            null,
            60,
            1,
            200,
        ),
        PracticeSet(
            "s3",
            "P5-T",
            "Thì động từ",
            null,
            PracticeSetKind.TOPIC,
            5,
            null,
            null,
            10,
            2,
            15,
        ),
    )

private val previewState =
    ExamHomeUiState(
        isSignedIn = true,
        tests = Loadable(isLoading = false, data = previewTests()),
        testProgress =
            mapOf(
                "t1" to
                    TestProgress(
                        "t1",
                        TestProgressStatus.COMPLETED,
                        null,
                        null,
                        200,
                        200,
                        1,
                        785,
                        "a1",
                    ),
            ),
        stats = PracticeStats(1, 3, 260, 0.72, emptyList(), listOf(650, 785)),
    )

@ScreenPreviews
@Composable
private fun ExamHomePhonePreview() {
    PreviewTheme { ExamHomeContent(state = previewState, actions = ExamHomeActions()) }
}

@Preview(
    name = "Home · tablet",
    widthDp = 1024,
    heightDp = 768,
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
)
@Composable
private fun ExamHomeTabletPreview() {
    PreviewTheme { ExamHomeContent(state = previewState, actions = ExamHomeActions()) }
}

@Preview(
    name = "Reading sets · phone",
    widthDp = 390,
    heightDp = 860,
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
)
@Composable
private fun ExamHomeSetsPreview() {
    PreviewTheme {
        ExamHomeContent(
            state =
                previewState.copy(
                    segment = ExamSegment.READING,
                    readingPart = 5,
                    sets = mapOf(5 to Loadable(isLoading = false, data = previewSets())),
                ),
            actions = ExamHomeActions(),
        )
    }
}

@Preview(
    name = "History · guest",
    widthDp = 390,
    heightDp = 860,
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
)
@Composable
private fun ExamHomeGuestHistoryPreview() {
    PreviewTheme {
        ExamHomeContent(
            state =
                ExamHomeUiState(
                    segment = ExamSegment.HISTORY,
                    tests = Loadable(false, emptyList()),
                ),
            actions = ExamHomeActions(),
        )
    }
}

@Preview(
    name = "Loading / error · phone",
    widthDp = 390,
    heightDp = 700,
    showBackground = true,
    backgroundColor = 0xFFE7FAFF,
)
@Composable
private fun ExamHomeErrorPreview() {
    PreviewTheme {
        ExamHomeContent(
            state = ExamHomeUiState(tests = Loadable(isLoading = false, error = AppError.Network)),
            actions = ExamHomeActions(),
        )
    }
}
