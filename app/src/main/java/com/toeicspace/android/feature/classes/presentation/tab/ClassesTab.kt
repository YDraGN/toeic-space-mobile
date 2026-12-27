package com.toeicspace.android.feature.classes.presentation.tab

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.DashedCard
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.HeroButton
import com.toeicspace.android.core.ui.components.HeroCard
import com.toeicspace.android.core.ui.components.HeroOutlineButton
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.SectionLink
import com.toeicspace.android.core.ui.components.TaskRow
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.components.ToeicSectionHeader
import com.toeicspace.android.core.ui.components.ToneLabel
import com.toeicspace.android.core.ui.theme.HeroBrushes
import com.toeicspace.android.core.ui.theme.HeroInks
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SunlitOnHero
import com.toeicspace.android.feature.classes.domain.AssignmentKind
import com.toeicspace.android.feature.classes.domain.ClassSession
import com.toeicspace.android.feature.classes.domain.StudentClass
import com.toeicspace.android.feature.classes.navigation.ClassesTabEntry
import com.toeicspace.android.feature.classes.presentation.assignment.deadlineText
import com.toeicspace.android.feature.classes.presentation.assignment.formatText
import com.toeicspace.android.feature.classes.presentation.components.ClassCard
import com.toeicspace.android.feature.classes.presentation.components.placeText
import com.toeicspace.android.feature.classes.presentation.components.sessionDayText
import com.toeicspace.android.feature.classes.presentation.components.sessionTimeText
import com.toeicspace.android.feature.classes.presentation.overview.PreviewStudyOverview
import com.toeicspace.android.feature.classes.presentation.overview.StudyOverviewUiState
import com.toeicspace.android.feature.classes.presentation.overview.StudyOverviewViewModel
import com.toeicspace.android.feature.classes.presentation.overview.TodoItem
import com.toeicspace.android.feature.classes.presentation.overview.daysFrom
import com.toeicspace.android.feature.course.presentation.featured.FeaturedCourses
import com.toeicspace.android.feature.enrollment.presentation.RecentCourses
import com.toeicspace.android.feature.main.presentation.MainTabChrome
import com.toeicspace.android.feature.main.presentation.MainTabPage
import com.toeicspace.android.feature.main.presentation.PreviewMember
import com.toeicspace.android.feature.main.presentation.Viewer
import java.time.Instant

private const val MAX_TODO = 3
private const val MAX_CLASSES = 3
private val SessionMascotSize = 96.dp
private val MessageMascotSize = 120.dp
private val HeroIconSize = 18.dp

/**
 * The "Lớp học" tab. Member: the next session, the open assignments, the classes and the learner's
 * own courses. Guest: why to sign in, and a look at the courses.
 */
@Composable
internal fun ClassesTab(
    chrome: MainTabChrome,
    entry: ClassesTabEntry,
    onCourseClick: (courseId: String) -> Unit,
    onMyCoursesClick: () -> Unit,
    onCourseListClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (chrome.viewer) {
        Viewer.Guest ->
            GuestClasses(chrome = chrome, modifier = modifier) {
                FeaturedCourses(onCourseClick = onCourseClick, onAllClick = onCourseListClick)
            }
        is Viewer.Member -> {
            val viewModel: StudyOverviewViewModel = hiltViewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
            MemberClasses(
                chrome = chrome,
                state = state,
                entry = entry,
                onRefresh = viewModel::onRefresh,
                onRetry = viewModel::onRetry,
                modifier = modifier,
            ) {
                RecentCourses(
                    onCourseClick = onCourseClick,
                    onAllClick = onMyCoursesClick,
                    onFindClick = onCourseListClick,
                )
            }
        }
    }
}

@Composable
private fun GuestClasses(
    chrome: MainTabChrome,
    modifier: Modifier = Modifier,
    courses: @Composable () -> Unit,
) {
    MainTabPage(
        chrome = chrome,
        scene = ToeicScene.VILLAGE,
        title = stringResource(R.string.common_label_tab_classes),
        note = stringResource(R.string.classes_tab_note_guest),
        modifier = modifier,
    ) {
        ClassesColumn {
            MessageHero(
                brush = HeroBrushes.Blue,
                mascotRes = R.drawable.oy2_locked,
                title = stringResource(R.string.classes_tab_title_guest),
                body = stringResource(R.string.classes_tab_body_guest),
            ) {
                HeroButton(
                    text = stringResource(R.string.auth_action_go_to_sign_in),
                    onClick = chrome.onSignInClick,
                    contentColor = HeroInks.Blue,
                    modifier = Modifier.fillMaxWidth(),
                )
                HeroOutlineButton(
                    text = stringResource(R.string.classes_tab_action_sign_up),
                    onClick = chrome.onSignUpClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            courses()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemberClasses(
    chrome: MainTabChrome,
    state: StudyOverviewUiState,
    entry: ClassesTabEntry,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    courses: @Composable () -> Unit,
) {
    MainTabPage(
        chrome = chrome,
        scene = ToeicScene.VILLAGE,
        title = stringResource(R.string.classes_tab_title),
        note = state.noteText(),
        modifier = modifier,
    ) {
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            val overview = state.overview
            val error = state.error
            if (overview == null && state.isLoading) {
                LoadingState()
            } else {
                ClassesColumn {
                    when {
                        // The courses below come from another service, so they still show.
                        overview == null && error != null ->
                            ErrorState(
                                error = error,
                                onRetry = onRetry,
                                fullScreen = false,
                                onSignInClick = chrome.onSignInClick,
                            )
                        overview != null && overview.classes.isEmpty() ->
                            NoClasses(onRefresh = onRefresh)
                        overview != null -> ClassSections(state = state, entry = entry)
                    }
                    courses()
                }
            }
        }
    }
}

@Composable
private fun StudyOverviewUiState.noteText(): String? =
    when {
        overview == null -> null
        overview.classes.isEmpty() -> stringResource(R.string.classes_tab_note_empty)
        todo == null -> null
        todo.isEmpty() -> stringResource(R.string.classes_tab_note_no_todo)
        else -> stringResource(R.string.classes_tab_note_todo, todo.size)
    }

@Composable
private fun ClassesColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        content = content,
    )
}

@Composable
private fun ClassSections(
    state: StudyOverviewUiState,
    entry: ClassesTabEntry,
) {
    val overview = state.overview ?: return
    val classNames = overview.classes.associate { it.id to it.name }
    val next = overview.sessions.firstOrNull()
    if (next == null) {
        QuietNote(text = stringResource(R.string.overview_body_no_sessions))
    } else {
        NextSession(
            session = next,
            className = classNames[next.classId],
            now = state.now,
            onClick = { entry.onClassClick(next.classId) },
        )
    }
    TodoSection(state = state, entry = entry)
    ClassList(
        classes = overview.classes,
        nextSessions = overview.nextSessionByClass,
        entry = entry,
    )
}

@Composable
private fun NextSession(
    session: ClassSession,
    className: String?,
    now: Instant,
    onClick: () -> Unit,
) {
    HeroCard(brush = HeroBrushes.Teal) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = stringResource(R.string.classes_tab_label_next_session),
                    style = MaterialTheme.typography.labelSmall,
                    color = SunlitOnHero,
                )
                Text(
                    text =
                        stringResource(
                            R.string.classes_tab_value_session_start,
                            session.startAt.dayText(now),
                            session.startAt.sessionTimeText(),
                        ),
                    style = MaterialTheme.typography.headlineSmall,
                )
                className?.let { HeroLine(iconRes = R.drawable.ic_graduation_cap, text = it) }
                HeroLine(
                    iconRes = if (session.isOnline) R.drawable.ic_video else R.drawable.ic_map_pin,
                    text =
                        stringResource(
                            R.string.classes_tab_value_session_until,
                            session.placeText(),
                            session.endAt.sessionTimeText(),
                        ),
                )
            }
            MascotView(
                mascotResId = R.drawable.oy2_teamwork,
                size = SessionMascotSize,
                isFloating = false,
            )
        }
        HeroButton(
            text = stringResource(R.string.classes_tab_action_open_session),
            onClick = onClick,
            contentColor = HeroInks.Teal,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Instant.dayText(now: Instant): String =
    when (daysFrom(now)) {
        0L -> stringResource(R.string.overview_label_today)
        1L -> stringResource(R.string.overview_label_tomorrow)
        else -> sessionDayText()
    }

@Composable
private fun HeroLine(
    @DrawableRes iconRes: Int,
    text: String,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = SunlitOnHero,
            modifier = Modifier.size(HeroIconSize),
        )
        Text(text = text, style = MaterialTheme.typography.bodySmall)
    }
}

/** The nearest deadlines; the overview page has the rest. */
@Composable
private fun TodoSection(
    state: StudyOverviewUiState,
    entry: ClassesTabEntry,
) {
    val todo = state.todo ?: return
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
        ToeicSectionHeader(
            title = stringResource(R.string.classes_tab_section_todo),
            iconRes = R.drawable.ic_file_text,
            tone = PeachTone,
        ) {
            if (todo.isNotEmpty()) {
                ToneLabel(
                    text = stringResource(R.string.classes_tab_label_todo, todo.size),
                    tone = PeachTone,
                )
            }
        }
        todo.take(MAX_TODO).forEach { item ->
            TodoRow(
                item = item,
                onClick = { entry.onAssignmentClick(item.classId, item.assignment.id) },
            )
        }
        if (state.isTodoIncomplete) {
            QuietNote(text = stringResource(R.string.overview_error_todo))
        } else if (todo.isEmpty()) {
            QuietNote(text = stringResource(R.string.overview_body_no_todo))
        }
        SecondaryButton(
            text = stringResource(R.string.overview_title),
            onClick = entry.onOverviewClick,
            compact = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun TodoRow(
    item: TodoItem,
    onClick: () -> Unit,
) {
    val assignment = item.assignment
    val isFile = assignment.kind == AssignmentKind.FILE
    TaskRow(
        title = assignment.title,
        body =
            stringResource(
                R.string.classes_tab_value_todo,
                assignment.formatText(),
                assignment.deadlineText(),
            ),
        iconRes = if (isFile) R.drawable.ic_pencil else R.drawable.ic_file_text,
        tone = if (isFile) LilacTone else SkyTone,
        actionText =
            stringResource(
                if (isFile) R.string.assignment_action_submit else R.string.classes_tab_action_do,
            ),
        onClick = onClick,
    )
}

/** Classes still running; when all of them have ended, the ended ones. */
@Composable
private fun ClassList(
    classes: List<StudentClass>,
    nextSessions: Map<String, ClassSession>,
    entry: ClassesTabEntry,
) {
    val shown = classes.filterNot { it.isReadOnly }.ifEmpty { classes }.take(MAX_CLASSES)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
        ToeicSectionHeader(
            title = stringResource(R.string.home_title_my_classes),
            iconRes = R.drawable.ic_users,
            tone = MintTone,
        ) {
            SectionLink(
                text = stringResource(R.string.common_action_see_all_count, classes.size),
                onClick = entry.onAllClassesClick,
            )
        }
        shown.forEach { studentClass ->
            ClassCard(
                studentClass = studentClass,
                nextSessionAt = nextSessions[studentClass.id]?.startAt,
                onClick = { entry.onClassClick(studentClass.id) },
            )
        }
    }
}

@Composable
private fun NoClasses(onRefresh: () -> Unit) {
    MessageHero(
        brush = HeroBrushes.Purple,
        mascotRes = R.drawable.oy2_search,
        title = stringResource(R.string.classes_tab_title_empty),
        body = stringResource(R.string.classes_tab_body_empty),
    ) {
        HeroButton(
            text = stringResource(R.string.classes_tab_action_refresh),
            onClick = onRefresh,
            contentColor = HeroInks.Purple,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_refresh),
                    contentDescription = null,
                    modifier = Modifier.size(HeroIconSize),
                )
            },
        )
    }
}

/** A message in place of the classes: mascot, title and body in the middle, then [actions]. */
@Composable
private fun MessageHero(
    brush: Brush,
    @DrawableRes mascotRes: Int,
    title: String,
    body: String,
    actions: @Composable ColumnScope.() -> Unit,
) {
    HeroCard(brush = brush) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            MascotView(mascotResId = mascotRes, size = MessageMascotSize, isFloating = false)
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }
        actions()
    }
}

@Composable
private fun QuietNote(text: String) {
    DashedCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = LocalToeicColors.current.inkSoft,
        )
    }
}

@Composable
private fun PreviewMemberClasses(state: StudyOverviewUiState) {
    PreviewTheme {
        MemberClasses(
            chrome = MainTabChrome(viewer = PreviewMember, unreadCount = 3),
            state = state,
            entry = ClassesTabEntry(),
            onRefresh = {},
            onRetry = {},
        ) {}
    }
}

@ScreenPreviews
@Composable
private fun MemberClassesPreview() = PreviewMemberClasses(state = PreviewStudyOverview)

@ScreenPreviews
@Composable
private fun NoClassesPreview() =
    PreviewMemberClasses(
        state =
            PreviewStudyOverview.copy(
                overview =
                    PreviewStudyOverview.overview?.copy(
                        classes = emptyList(),
                        sessions = emptyList(),
                    ),
                todo = emptyList(),
            ),
    )

@ScreenPreviews
@Composable
private fun GuestClassesPreview() {
    PreviewTheme { GuestClasses(chrome = MainTabChrome(viewer = Viewer.Guest)) {} }
}
