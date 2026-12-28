package com.toeicspace.android.feature.classes.presentation.overview

import androidx.annotation.StringRes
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicSectionHeader
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.classes.domain.AssignmentKind
import com.toeicspace.android.feature.classes.domain.AttendanceSummary
import com.toeicspace.android.feature.classes.domain.ClassSession
import com.toeicspace.android.feature.classes.domain.SessionMode
import com.toeicspace.android.feature.classes.domain.SessionStatus
import com.toeicspace.android.feature.classes.domain.StudyOverview
import com.toeicspace.android.feature.classes.presentation.assignment.AssignmentCard
import com.toeicspace.android.feature.classes.presentation.assignment.AssignmentMaxWidth
import com.toeicspace.android.feature.classes.presentation.assignment.PreviewAssignmentNow
import com.toeicspace.android.feature.classes.presentation.assignment.previewAssignment
import com.toeicspace.android.feature.classes.presentation.components.AttendanceCard
import com.toeicspace.android.feature.classes.presentation.components.ClassesPageBackground
import com.toeicspace.android.feature.classes.presentation.components.ClassesTopBar
import com.toeicspace.android.feature.classes.presentation.components.PreviewClasses
import com.toeicspace.android.feature.classes.presentation.components.TonePill
import com.toeicspace.android.feature.classes.presentation.components.classMessageRes
import com.toeicspace.android.feature.classes.presentation.components.placeText
import com.toeicspace.android.feature.classes.presentation.components.sessionDayText
import com.toeicspace.android.feature.classes.presentation.components.staleBannerError
import com.toeicspace.android.feature.classes.presentation.components.timeRangeText
import com.toeicspace.android.feature.classes.presentation.components.titleText
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Enough to plan the next days without pushing the work off the screen. */
private const val SESSIONS_FOLDED = 3
private const val TODO_FOLDED = 5

data class StudyOverviewActions(
    val onBackClick: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onClassClick: (classId: String) -> Unit = {},
    val onAssignmentClick: (classId: String, assignmentId: String) -> Unit = { _, _ -> },
    val onShowAllSessions: () -> Unit = {},
    val onShowAllTodo: () -> Unit = {},
)

@Composable
internal fun StudyOverviewRoute(
    onBackClick: () -> Unit,
    onClassClick: (classId: String) -> Unit,
    onAssignmentClick: (classId: String, assignmentId: String) -> Unit,
    viewModel: StudyOverviewViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    StudyOverviewScreen(
        state = state,
        actions =
            StudyOverviewActions(
                onBackClick = onBackClick,
                onRefresh = viewModel::onRefresh,
                onRetry = viewModel::onRetry,
                onClassClick = onClassClick,
                onAssignmentClick = onAssignmentClick,
                onShowAllSessions = viewModel::onShowAllSessions,
                onShowAllTodo = viewModel::onShowAllTodo,
            ),
    )
}

/** All the student's classes at once: the next sessions, the work still open, the attendance. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StudyOverviewScreen(
    state: StudyOverviewUiState,
    actions: StudyOverviewActions,
    modifier: Modifier = Modifier,
) {
    ClassesPageBackground(modifier = modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                ClassesTopBar(
                    title = stringResource(R.string.overview_title),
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
                val overview = state.overview
                val error = state.error
                when {
                    overview != null ->
                        OverviewContent(overview = overview, state = state, actions = actions)
                    error != null && !state.isLoading ->
                        ErrorState(
                            error = error,
                            onRetry = actions.onRetry,
                            title = stringResource(R.string.overview_title_error),
                            body = stringResource(error.classMessageRes()),
                        )
                    else -> LoadingState(message = stringResource(R.string.overview_label_loading))
                }
            }
        }
    }
}

@Composable
private fun OverviewContent(
    overview: StudyOverview,
    state: StudyOverviewUiState,
    actions: StudyOverviewActions,
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = AssignmentMaxWidth).fillMaxSize(),
            contentPadding =
                PaddingValues(
                    start = Spacing.md,
                    end = Spacing.md,
                    top = Spacing.sm,
                    bottom = Spacing.xl,
                ),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            state.error?.let { error ->
                item(key = "stale") {
                    OfflineBanner(error = error.staleBannerError, onRetry = actions.onRetry)
                }
            }
            if (overview.classes.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        title = stringResource(R.string.my_classes_title_empty),
                        body = stringResource(R.string.my_classes_body_empty),
                        fullScreen = false,
                    )
                }
            } else {
                sessionItems(overview = overview, state = state, actions = actions)
                todoItems(state = state, actions = actions)
            }
            if (overview.classes.isNotEmpty() || overview.attendance.recorded > 0) {
                item(key = "attendance") {
                    AttendanceCard(
                        summary = overview.attendance,
                        records = emptyList(),
                        hasError = false,
                    )
                }
            }
        }
    }
}

private fun LazyListScope.sessionItems(
    overview: StudyOverview,
    state: StudyOverviewUiState,
    actions: StudyOverviewActions,
) {
    val sessions = overview.sessions
    item(key = "sessions-title") {
        ToeicSectionHeader(
            title = stringResource(R.string.sessions_section_upcoming),
            iconRes = R.drawable.ic_calendar,
            tone = LilacTone,
        )
    }
    if (sessions.isEmpty()) {
        item(key = "sessions-empty") { NoteCard(R.string.overview_body_no_sessions) }
        return
    }
    val classNames = overview.classes.associate { it.id to it.name }
    val shown = if (state.showAllSessions) sessions else sessions.take(SESSIONS_FOLDED)
    items(items = shown, key = { "s-${it.id}" }) { session ->
        SessionCard(
            session = session,
            className = classNames[session.classId],
            now = state.now,
            onClick = { actions.onClassClick(session.classId) },
        )
    }
    if (sessions.size > shown.size) {
        item(key = "sessions-more") {
            MoreButton(count = sessions.size - shown.size, onClick = actions.onShowAllSessions)
        }
    }
}

private fun LazyListScope.todoItems(
    state: StudyOverviewUiState,
    actions: StudyOverviewActions,
) {
    val todo = state.todo
    item(key = "todo-title") {
        ToeicSectionHeader(
            title = stringResource(R.string.overview_section_todo),
            iconRes = R.drawable.ic_file_text,
            tone = PeachTone,
        )
    }
    if (state.isTodoIncomplete) {
        item(key = "todo-incomplete") {
            Text(
                text = stringResource(R.string.overview_error_todo),
                style = AppTextStyles.Caption,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
    if (todo.isNullOrEmpty()) {
        if (todo == null) {
            item(key = "todo-loading") { NoteCard(R.string.assignment_label_loading) }
        } else if (!state.isTodoIncomplete) {
            item(key = "todo-empty") { NoteCard(R.string.overview_body_no_todo) }
        }
        return
    }
    val shown = if (state.showAllTodo) todo else todo.take(TODO_FOLDED)
    items(items = shown, key = { "t-${it.classId}-${it.assignment.id}" }) { item ->
        AssignmentCard(
            assignment = item.assignment,
            now = state.now,
            onClick = { actions.onAssignmentClick(item.classId, item.assignment.id) },
            className = item.className,
        )
    }
    if (todo.size > shown.size) {
        item(key = "todo-more") {
            MoreButton(count = todo.size - shown.size, onClick = actions.onShowAllTodo)
        }
    }
}

@Composable
private fun NoteCard(
    @StringRes textRes: Int,
) {
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(textRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MoreButton(
    count: Int,
    onClick: () -> Unit,
) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.overview_action_more, count))
    }
}

/** When, what and where. Tapping opens the class, where an online session can be joined. */
@Composable
private fun SessionCard(
    session: ClassSession,
    className: String?,
    now: Instant,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    ToeicCard(
        modifier = Modifier.fillMaxWidth().testTag(TestTags.OVERVIEW_SESSION),
        itemSpacing = Spacing.xs,
        onClick = onClick,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.startAt.sessionDayText(),
                    style = AppTextStyles.Caption,
                    color = colors.primary,
                )
                Text(
                    text = session.titleText(),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            when (session.startAt.daysFrom(now)) {
                0L -> TonePill(stringResource(R.string.overview_label_today), MintTone)
                1L -> TonePill(stringResource(R.string.overview_label_tomorrow), LilacTone)
            }
        }
        listOfNotNull(className, "${session.timeRangeText()} · ${session.placeText()}").forEach {
            Text(text = it, style = AppTextStyles.Caption, color = colors.onSurfaceVariant)
        }
    }
}

/** Calendar days, so that 1:00 tomorrow is "tomorrow" even when it is two hours away. */
internal fun Instant.daysFrom(
    now: Instant,
    zone: ZoneId = ZoneId.systemDefault(),
): Long = ChronoUnit.DAYS.between(now.atZone(zone).toLocalDate(), atZone(zone).toLocalDate())

private fun previewSession(
    id: String,
    title: String,
    inDays: Long,
    mode: SessionMode,
): ClassSession {
    val start = PreviewAssignmentNow.plus(Duration.ofDays(inDays)).plus(Duration.ofHours(2))
    return ClassSession(
        id = id,
        classId = "c1",
        teacherId = null,
        title = title,
        description = null,
        isMakeup = false,
        startAt = start,
        endAt = start.plus(Duration.ofMinutes(90)),
        mode = mode,
        roomName = "P.201",
        centerName = null,
        status = SessionStatus.SCHEDULED,
        cancellationReason = null,
    )
}

internal val PreviewStudyOverview =
    StudyOverviewUiState(
        isLoading = false,
        now = PreviewAssignmentNow,
        overview =
            StudyOverview(
                classes = PreviewClasses,
                sessions =
                    listOf(
                        previewSession("s1", "Part 3: Hội thoại ngắn", 0, SessionMode.ONLINE),
                        previewSession("s2", "Part 5: Từ loại", 1, SessionMode.OFFLINE),
                        previewSession("s3", "Ôn tập giữa khóa", 4, SessionMode.OFFLINE),
                        previewSession("s4", "Thi thử số 2", 7, SessionMode.OFFLINE),
                    ),
                attendance = AttendanceSummary(present = 9, late = 2, absent = 1, excused = 1),
            ),
        todo =
            listOf(
                TodoItem(
                    "c1",
                    PreviewClasses.first().name,
                    previewAssignment("a1", "Viết email xin nghỉ phép", AssignmentKind.FILE, -1),
                ),
                TodoItem(
                    "c1",
                    PreviewClasses.first().name,
                    previewAssignment("a2", "Luyện Part 5 tuần 3", AssignmentKind.PRACTICE_SET),
                ),
            ),
    )

@Preview(widthDp = 390, heightDp = 1100)
@Composable
private fun StudyOverviewPreview() {
    ToeicSpaceTheme {
        StudyOverviewScreen(state = PreviewStudyOverview, actions = StudyOverviewActions())
    }
}

@Preview(widthDp = 390, heightDp = 800)
@Composable
private fun StudyOverviewNothingToDoPreview() {
    ToeicSpaceTheme {
        StudyOverviewScreen(
            state =
                PreviewStudyOverview.copy(
                    overview =
                        StudyOverview(
                            classes = PreviewClasses,
                            sessions = emptyList(),
                            attendance = AttendanceSummary(),
                        ),
                    todo = emptyList(),
                ),
            actions = StudyOverviewActions(),
        )
    }
}
