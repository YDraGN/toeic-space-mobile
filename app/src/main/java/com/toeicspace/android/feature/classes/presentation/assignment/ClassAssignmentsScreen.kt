package com.toeicspace.android.feature.classes.presentation.assignment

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicFilterChip
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.classes.domain.AssignmentAvailability
import com.toeicspace.android.feature.classes.domain.AssignmentKind
import com.toeicspace.android.feature.classes.domain.ClassAssignment
import com.toeicspace.android.feature.classes.presentation.components.ClassesPageBackground
import com.toeicspace.android.feature.classes.presentation.components.ClassesTopBar
import com.toeicspace.android.feature.classes.presentation.components.TonePill
import com.toeicspace.android.feature.classes.presentation.components.classMessageRes
import com.toeicspace.android.feature.classes.presentation.components.staleBannerError
import java.time.Duration
import java.time.Instant

internal val AssignmentMaxWidth = 720.dp

data class ClassAssignmentsActions(
    val onBackClick: () -> Unit = {},
    val onAssignmentClick: (assignmentId: String) -> Unit = {},
    val onFilterSelect: (AssignmentFilter) -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onRetry: () -> Unit = {},
)

@Composable
internal fun ClassAssignmentsRoute(
    onBackClick: () -> Unit,
    onAssignmentClick: (assignmentId: String) -> Unit,
    viewModel: ClassAssignmentsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    ClassAssignmentsScreen(
        state = state,
        actions =
            ClassAssignmentsActions(
                onBackClick = onBackClick,
                onAssignmentClick = onAssignmentClick,
                onFilterSelect = viewModel::onFilterSelect,
                onRefresh = viewModel::onRefresh,
                onRetry = viewModel::onRetry,
            ),
    )
}

/** The work of one class, what to do first on top. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClassAssignmentsScreen(
    state: ClassAssignmentsUiState,
    actions: ClassAssignmentsActions,
    modifier: Modifier = Modifier,
) {
    ClassesPageBackground(modifier = modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                ClassesTopBar(
                    title = stringResource(R.string.assignment_title_list),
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
                val error = state.error
                when {
                    state.assignments != null -> AssignmentList(state = state, actions = actions)
                    error != null && !state.isLoading ->
                        ErrorState(
                            error = error,
                            onRetry = actions.onRetry,
                            title = stringResource(R.string.assignment_title_error),
                            body = stringResource(error.classMessageRes()),
                        )
                    else ->
                        LoadingState(message = stringResource(R.string.assignment_label_loading))
                }
            }
        }
    }
}

@Composable
private fun AssignmentList(
    state: ClassAssignmentsUiState,
    actions: ClassAssignmentsActions,
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = AssignmentMaxWidth).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            state.error?.let { error ->
                item(key = "stale") {
                    OfflineBanner(error = error.staleBannerError, onRetry = actions.onRefresh)
                }
            }
            if (state.assignments.orEmpty().isNotEmpty()) {
                item(key = "filters") {
                    FilterRow(selected = state.filter, onSelect = actions.onFilterSelect)
                }
            }
            if (state.visible.isEmpty()) {
                item(key = "empty") { AssignmentsEmpty(filter = state.filter) }
            }
            items(items = state.visible, key = { it.id }) { assignment ->
                AssignmentCard(
                    assignment = assignment,
                    now = state.now,
                    onClick = { actions.onAssignmentClick(assignment.id) },
                )
            }
        }
    }
}

@Composable
private fun FilterRow(
    selected: AssignmentFilter,
    onSelect: (AssignmentFilter) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        AssignmentFilter.entries.forEach { filter ->
            ToeicFilterChip(
                text =
                    stringResource(
                        when (filter) {
                            AssignmentFilter.ALL -> R.string.assignment_filter_all
                            AssignmentFilter.TODO -> R.string.assignment_filter_todo
                            AssignmentFilter.DONE -> R.string.assignment_filter_done
                        },
                    ),
                selected = filter == selected,
                onClick = { onSelect(filter) },
            )
        }
    }
}

@Composable
private fun AssignmentsEmpty(filter: AssignmentFilter) {
    when (filter) {
        AssignmentFilter.ALL ->
            EmptyState(
                title = stringResource(R.string.assignment_title_empty),
                body = stringResource(R.string.assignment_body_empty),
                mascotResId = R.drawable.oy2_waiting,
                fullScreen = false,
            )
        AssignmentFilter.TODO ->
            EmptyState(
                title = stringResource(R.string.assignment_title_empty_todo),
                body = stringResource(R.string.assignment_body_empty_todo),
                mascotResId = R.drawable.oy2_proud,
                fullScreen = false,
            )
        AssignmentFilter.DONE ->
            EmptyState(
                title = stringResource(R.string.assignment_title_empty_done),
                body = stringResource(R.string.assignment_body_empty_done),
                mascotResId = R.drawable.oy2_determined,
                fullScreen = false,
            )
    }
}

@Composable
private fun AssignmentCard(
    assignment: ClassAssignment,
    now: Instant,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val cardState = assignment.stateAt(now)
    ToeicCard(
        modifier = Modifier.fillMaxWidth().testTag(TestTags.ASSIGNMENT_CARD),
        onClick = onClick,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = assignment.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TonePill(text = stringResource(cardState.labelRes), tone = cardState.tone)
        }
        Text(
            text = assignment.formatText(),
            style = AppTextStyles.Caption,
            color = colors.onSurfaceVariant,
        )
        Text(
            text = assignment.deadlineText(),
            style = AppTextStyles.Caption,
            color =
                if (cardState == AssignmentState.OVERDUE) colors.error else colors.onSurfaceVariant,
        )
    }
}

/** The way into a class's assignments from its page. */
@Composable
internal fun AssignmentsEntryCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    ToeicCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_file_text),
                contentDescription = null,
                tint = colors.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.assignment_title_list),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(R.string.assignment_body_entry),
                    style = AppTextStyles.Caption,
                    color = colors.onSurfaceVariant,
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
            )
        }
    }
}

internal val PreviewAssignmentNow: Instant = Instant.parse("2026-12-25T03:00:00Z")

internal fun previewAssignment(
    id: String,
    title: String,
    kind: AssignmentKind,
    dueInDays: Long = 3,
) = ClassAssignment(
    id = id,
    classId = "c1",
    title = title,
    instructions = "Làm bài nghiêm túc, không dùng từ điển.",
    kind = kind,
    questionCount = 30,
    durationMinutes = 25,
    availableFrom = PreviewAssignmentNow.minus(Duration.ofDays(2)),
    dueAt = PreviewAssignmentNow.plus(Duration.ofDays(dueInDays)),
    closeAt = null,
    availability = AssignmentAvailability.OPEN,
    maxAttempts = 3,
    hasSubmitted = false,
    maxScore = 10.0,
)

private val PreviewList =
    ClassAssignmentsUiState(
        isLoading = false,
        now = PreviewAssignmentNow,
        assignments =
            listOf(
                previewAssignment("a1", "Viết email xin nghỉ phép", AssignmentKind.FILE, -1),
                previewAssignment("a2", "Luyện Part 5 tuần 3", AssignmentKind.PRACTICE_SET),
                previewAssignment("a3", "Đề thi thử số 2", AssignmentKind.TEST)
                    .copy(availability = AssignmentAvailability.NOT_YET_OPEN),
                previewAssignment("a4", "Đề thi thử số 1", AssignmentKind.TEST)
                    .copy(hasSubmitted = true),
            ),
    )

@Preview(widthDp = 390, heightDp = 800)
@Composable
private fun ClassAssignmentsPreview() {
    ToeicSpaceTheme { ClassAssignmentsScreen(PreviewList, ClassAssignmentsActions()) }
}

@Preview(widthDp = 1000, heightDp = 700)
@Composable
private fun ClassAssignmentsTabletPreview() {
    ToeicSpaceTheme {
        ClassAssignmentsScreen(
            PreviewList.copy(error = AppError.Network),
            ClassAssignmentsActions(),
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun ClassAssignmentsEmptyPreview() {
    ToeicSpaceTheme {
        ClassAssignmentsScreen(
            PreviewList.copy(assignments = emptyList()),
            ClassAssignmentsActions(),
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun ClassAssignmentsErrorPreview() {
    ToeicSpaceTheme {
        ClassAssignmentsScreen(
            ClassAssignmentsUiState(isLoading = false, error = AppError.ServerUnreachable),
            ClassAssignmentsActions(),
        )
    }
}

@Preview(widthDp = 390)
@Composable
private fun AssignmentsEntryCardPreview() {
    ToeicSpaceTheme { AssignmentsEntryCard(onClick = {}) }
}
