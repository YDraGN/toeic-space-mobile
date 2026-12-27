package com.toeicspace.android.feature.classes.presentation.detail

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.WindowWidth
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.HeroButton
import com.toeicspace.android.core.ui.components.HeroCard
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicListDivider
import com.toeicspace.android.core.ui.components.ToeicListRow
import com.toeicspace.android.core.ui.components.ToeicListSection
import com.toeicspace.android.core.ui.components.ToeicSectionHeader
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HeroBrushes
import com.toeicspace.android.core.ui.theme.HeroInks
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SunlitOnHero
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.classes.domain.ClassSession
import com.toeicspace.android.feature.classes.domain.MeetState
import com.toeicspace.android.feature.classes.domain.MeetStatus
import com.toeicspace.android.feature.classes.domain.SessionMode
import com.toeicspace.android.feature.classes.domain.StudentClass
import com.toeicspace.android.feature.classes.domain.StudentClassStatus
import com.toeicspace.android.feature.classes.presentation.components.AttendanceCard
import com.toeicspace.android.feature.classes.presentation.components.ClassEntryTile
import com.toeicspace.android.feature.classes.presentation.components.ClassStatusNote
import com.toeicspace.android.feature.classes.presentation.components.ClassStatusTag
import com.toeicspace.android.feature.classes.presentation.components.ClassesPageBackground
import com.toeicspace.android.feature.classes.presentation.components.ClassesTopBar
import com.toeicspace.android.feature.classes.presentation.components.InstantMeetingCard
import com.toeicspace.android.feature.classes.presentation.components.PreviewAttendance
import com.toeicspace.android.feature.classes.presentation.components.PreviewClasses
import com.toeicspace.android.feature.classes.presentation.components.PreviewConflicts
import com.toeicspace.android.feature.classes.presentation.components.PreviewInstantMeeting
import com.toeicspace.android.feature.classes.presentation.components.PreviewNow
import com.toeicspace.android.feature.classes.presentation.components.PreviewSessions
import com.toeicspace.android.feature.classes.presentation.components.ScheduleConflictNotice
import com.toeicspace.android.feature.classes.presentation.components.SessionCard
import com.toeicspace.android.feature.classes.presentation.components.SessionCardActions
import com.toeicspace.android.feature.classes.presentation.components.SessionCardState
import com.toeicspace.android.feature.classes.presentation.components.TonePill
import com.toeicspace.android.feature.classes.presentation.components.classDateText
import com.toeicspace.android.feature.classes.presentation.components.classMessageRes
import com.toeicspace.android.feature.classes.presentation.components.mascotRes
import com.toeicspace.android.feature.classes.presentation.components.noteRes
import com.toeicspace.android.feature.classes.presentation.components.placeText
import com.toeicspace.android.feature.classes.presentation.components.sessionMessageRes
import com.toeicspace.android.feature.classes.presentation.components.sessionShortDayText
import com.toeicspace.android.feature.classes.presentation.components.staleBannerError
import com.toeicspace.android.feature.classes.presentation.components.teacherText
import com.toeicspace.android.feature.classes.presentation.components.timeRangeText

private val SidePaneWidth = 360.dp
private val HeroIconSize = 18.dp
private const val PAST_SESSIONS_FOLDED = 3

data class MyClassDetailActions(
    val onBackClick: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onPostsClick: () -> Unit = {},
    val onMaterialsClick: () -> Unit = {},
    val onResultsClick: () -> Unit = {},
    val onAssignmentsClick: () -> Unit = {},
    // region Class sessions (SESSIONS)
    val onRetrySessions: () -> Unit = {},
    val onSessionClick: (sessionId: String) -> Unit = {},
    val onTogglePastSessions: () -> Unit = {},
    val onJoinMeet: () -> Unit = {},
    val onCheckMeet: () -> Unit = {},
    val onJoinInstantMeeting: () -> Unit = {},
    val onCheckInstantMeeting: () -> Unit = {},
    // endregion
)

@Composable
internal fun MyClassDetailRoute(
    onBackClick: () -> Unit,
    onPostsClick: () -> Unit,
    onMaterialsClick: () -> Unit,
    onResultsClick: () -> Unit,
    onAssignmentsClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MyClassDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.watchInstantMeeting()
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is MyClassDetailEvent.OpenMeet ->
                    if (!context.openMeet(event.url)) viewModel.onMeetLinkNotOpened()
                is MyClassDetailEvent.OpenInstantMeeting ->
                    if (!context.openMeet(event.url)) viewModel.onInstantMeetingNotOpened()
            }
        }
    }
    MyClassDetailScreen(
        state = state,
        actions =
            MyClassDetailActions(
                onBackClick = onBackClick,
                onRefresh = viewModel::onRefresh,
                onRetry = viewModel::onRetry,
                onPostsClick = onPostsClick,
                onMaterialsClick = onMaterialsClick,
                onResultsClick = onResultsClick,
                onAssignmentsClick = onAssignmentsClick,
                onRetrySessions = viewModel::onRetrySessions,
                onSessionClick = viewModel::onSessionClick,
                onTogglePastSessions = viewModel::onTogglePastSessions,
                onJoinMeet = viewModel::onJoinMeet,
                onCheckMeet = viewModel::onCheckMeet,
                onJoinInstantMeeting = viewModel::onJoinInstantMeeting,
                onCheckInstantMeeting = viewModel::onCheckInstantMeeting,
            ),
        windowWidth = currentWindowWidth(),
        modifier = modifier,
    )
}

/** The Meet app takes the link when installed, the browser otherwise; false when neither can. */
private fun Context.openMeet(url: String): Boolean =
    try {
        startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

/**
 * One class: code, name and status on top, then its sessions (the next one highlighted, with the
 * Google Meet room of an online session), the student's attendance, the teacher and dates and the
 * description. Tablets in landscape put the facts and attendance in a side column.
 */
@Composable
internal fun MyClassDetailScreen(
    state: MyClassDetailUiState,
    actions: MyClassDetailActions,
    windowWidth: WindowWidth,
    modifier: Modifier = Modifier,
) {
    ClassesPageBackground(modifier = modifier) {
        MyClassDetailScaffold(state = state, actions = actions, windowWidth = windowWidth)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyClassDetailScaffold(
    state: MyClassDetailUiState,
    actions: MyClassDetailActions,
    windowWidth: WindowWidth,
) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            // The paused page has no card with the name on it.
            val pausedName =
                state.studentClass?.takeIf { it.status == StudentClassStatus.PAUSED }?.name
            ClassesTopBar(
                title = pausedName ?: stringResource(R.string.my_classes_title_detail),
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
            val studentClass = state.studentClass
            val error = state.error
            when {
                studentClass != null && windowWidth == WindowWidth.EXPANDED ->
                    TwoPaneContent(studentClass = studentClass, state = state, actions = actions)
                studentClass != null ->
                    SinglePaneContent(
                        studentClass = studentClass,
                        state = state,
                        actions = actions,
                    )
                state.isLoading ->
                    LoadingState(message = stringResource(R.string.my_classes_label_loading))
                error != null && state.isNotFound ->
                    ErrorState(
                        error = error,
                        onRetry = null,
                        title = stringResource(R.string.my_classes_title_not_found),
                        body = stringResource(error.classMessageRes()),
                    ) {
                        SecondaryButton(
                            text = stringResource(R.string.my_classes_action_back_to_list),
                            onClick = actions.onBackClick,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                error != null ->
                    ErrorState(
                        error = error,
                        onRetry = actions.onRetry,
                        title = stringResource(R.string.my_classes_title_error),
                        body = stringResource(error.classMessageRes()),
                    )
            }
        }
    }
}

@Composable
private fun SinglePaneContent(
    studentClass: StudentClass,
    state: MyClassDetailUiState,
    actions: MyClassDetailActions,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                start = Spacing.md,
                end = Spacing.md,
                top = Spacing.sm,
                bottom = Spacing.xl,
            ),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        staleBanner(state = state, onRetry = actions.onRetry)
        instantMeetingItem(state = state, actions = actions)
        if (studentClass.status == StudentClassStatus.PAUSED) {
            pausedItems(actions = actions)
        } else {
            item(key = "hero") {
                ClassHero(studentClass = studentClass, state = state, onJoin = actions.onJoinMeet)
            }
            statusNoteItem(studentClass)
            entryItems(actions = actions)
        }
        sessionItems(state = state, actions = actions)
        attendanceItem(state = state)
        item(key = "facts") { FactsSection(studentClass = studentClass) }
        item(key = "description") { DescriptionCard(description = studentClass.description) }
    }
}

/** A paused class: what is still open to read, then the work that waits for the class to go on. */
private fun LazyListScope.pausedItems(actions: MyClassDetailActions) {
    item(key = "paused") {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MascotView(mascotResId = R.drawable.oy2_tired, size = Dimens.mascotMd)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                TonePill(text = stringResource(R.string.my_classes_status_paused), tone = PeachTone)
                Text(
                    text = stringResource(R.string.my_classes_title_paused),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.my_classes_body_paused),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    item(key = "paused-open") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
            ToeicSectionHeader(
                title = stringResource(R.string.my_classes_section_still_open),
                iconRes = R.drawable.ic_notepad,
            )
            ToeicListSection {
                EntryListRow(
                    iconRes = R.drawable.ic_notepad,
                    title = stringResource(R.string.material_title_list),
                    body = stringResource(R.string.material_label_entry),
                    tone = SkyTone,
                    onClick = actions.onMaterialsClick,
                )
                ToeicListDivider()
                EntryListRow(
                    iconRes = R.drawable.ic_message,
                    title = stringResource(R.string.post_title_feed),
                    body = stringResource(R.string.post_label_entry),
                    tone = LilacTone,
                    onClick = actions.onPostsClick,
                )
                ToeicListDivider()
                EntryListRow(
                    iconRes = R.drawable.ic_check,
                    title = stringResource(R.string.result_title),
                    body = stringResource(R.string.result_label_entry),
                    tone = MintTone,
                    onClick = actions.onResultsClick,
                )
            }
        }
    }
    item(key = "paused-locked") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
            ToeicSectionHeader(
                title = stringResource(R.string.my_classes_section_locked),
                iconRes = R.drawable.ic_lock,
                tone = PeachTone,
            )
            // Still opens: what was handed in and its marks can be read.
            ToeicListSection {
                EntryListRow(
                    iconRes = R.drawable.ic_file_text,
                    title = stringResource(R.string.assignment_title_list),
                    body = stringResource(R.string.my_classes_body_assignments_paused),
                    tone = PeachTone,
                    onClick = actions.onAssignmentsClick,
                )
            }
        }
    }
}

@Composable
private fun EntryListRow(
    @DrawableRes iconRes: Int,
    title: String,
    body: String,
    tone: TagTone,
    onClick: () -> Unit,
) {
    ToeicListRow(
        iconRes = iconRes,
        iconBackground = tone.container,
        iconTint = tone.content,
        label = title,
        supportingText = body,
        onClick = onClick,
    )
}

/** Tablets in landscape: the class and its sessions on the left, facts and attendance on the right. */
@Composable
private fun TwoPaneContent(
    studentClass: StudentClass,
    state: MyClassDetailUiState,
    actions: MyClassDetailActions,
) {
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            contentPadding = PaddingValues(top = Spacing.sm, bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            staleBanner(state = state, onRetry = actions.onRetry)
            item(key = "hero") {
                ClassHero(studentClass = studentClass, state = state, onJoin = actions.onJoinMeet)
            }
            statusNoteItem(studentClass)
            instantMeetingItem(state = state, actions = actions)
            entryItems(actions = actions)
            sessionItems(state = state, actions = actions)
        }
        LazyColumn(
            modifier = Modifier.width(SidePaneWidth).fillMaxHeight(),
            contentPadding = PaddingValues(top = Spacing.sm, bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            item(key = "facts") { FactsSection(studentClass = studentClass) }
            attendanceItem(state = state)
            item(key = "description") { DescriptionCard(description = studentClass.description) }
        }
    }
}

private fun LazyListScope.instantMeetingItem(
    state: MyClassDetailUiState,
    actions: MyClassDetailActions,
) {
    val instant = state.instantMeeting
    // While the whole page is stale its own banner already tells that nothing could be loaded.
    val shown = if (state.isStale) instant.copy(error = null) else instant
    if (shown.meeting == null && shown.error == null) return
    item(key = "instant-meeting") {
        InstantMeetingCard(
            state = shown,
            onJoin = actions.onJoinInstantMeeting,
            onCheckAgain = actions.onCheckInstantMeeting,
        )
    }
}

private fun LazyListScope.statusNoteItem(studentClass: StudentClass) {
    val status = studentClass.status ?: return
    if (status.noteRes != null) item(key = "status") { ClassStatusNote(status = status) }
}

/** The four rooms of the class, two by two. */
private fun LazyListScope.entryItems(actions: MyClassDetailActions) {
    item(key = "entries") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
            EntryRow {
                ClassEntryTile(
                    iconRes = R.drawable.ic_file_text,
                    title = stringResource(R.string.assignment_title_list),
                    body = stringResource(R.string.assignment_label_entry),
                    tone = PeachTone,
                    onClick = actions.onAssignmentsClick,
                )
                ClassEntryTile(
                    iconRes = R.drawable.ic_notepad,
                    title = stringResource(R.string.material_title_list),
                    body = stringResource(R.string.material_label_entry),
                    tone = SkyTone,
                    onClick = actions.onMaterialsClick,
                )
            }
            EntryRow {
                ClassEntryTile(
                    iconRes = R.drawable.ic_message,
                    title = stringResource(R.string.post_title_feed),
                    body = stringResource(R.string.post_label_entry),
                    tone = LilacTone,
                    onClick = actions.onPostsClick,
                )
                ClassEntryTile(
                    iconRes = R.drawable.ic_check,
                    title = stringResource(R.string.result_title),
                    body = stringResource(R.string.result_label_entry),
                    tone = MintTone,
                    onClick = actions.onResultsClick,
                )
            }
        }
    }
}

@Composable
private fun EntryRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        content = content,
    )
}

private fun LazyListScope.staleBanner(
    state: MyClassDetailUiState,
    onRetry: () -> Unit,
) {
    val error = state.error
    if (state.isStale && error != null) {
        item(key = "stale") { OfflineBanner(error = error.staleBannerError, onRetry = onRetry) }
    }
}

// region Class sessions (SESSIONS)

/** Conflict notice, then upcoming sessions (earliest first) and past ones (latest first, folded). */
private fun LazyListScope.sessionItems(
    state: MyClassDetailUiState,
    actions: MyClassDetailActions,
) {
    val classConflicts = state.classConflicts
    if (classConflicts.isNotEmpty()) {
        item(key = "conflicts") { ScheduleConflictNotice(conflicts = classConflicts) }
    }
    val sessions = state.sessions
    val sessionsError = state.sessionsError
    when {
        sessions == null && sessionsError != null ->
            item(key = "sessions-error") {
                ErrorState(
                    error = sessionsError,
                    onRetry = actions.onRetrySessions,
                    fullScreen = false,
                    title = stringResource(R.string.sessions_title_error),
                    body = stringResource(sessionsError.sessionMessageRes()),
                )
            }
        sessions == null ->
            item(key = "sessions-loading") {
                LoadingState(
                    message = stringResource(R.string.sessions_label_loading),
                    fullScreen = false,
                )
            }
        else -> {
            // The class itself already shows a banner when the whole page is stale.
            if (sessionsError != null && !state.isStale) {
                item(key = "sessions-stale") {
                    OfflineBanner(
                        error = sessionsError.staleBannerError,
                        onRetry = actions.onRetrySessions,
                    )
                }
            }
            if (sessions.isEmpty()) {
                item(key = "sessions-empty") {
                    EmptyState(
                        title = stringResource(R.string.sessions_title_empty),
                        body = stringResource(R.string.sessions_body_empty),
                        fullScreen = false,
                        mascotResId = R.drawable.oy2_waiting,
                    )
                }
            } else {
                sessionList(state = state, actions = actions)
            }
        }
    }
}

private fun LazyListScope.sessionList(
    state: MyClassDetailUiState,
    actions: MyClassDetailActions,
) {
    val upcoming = state.upcomingSessions
    val past = state.pastSessions
    val nextId = state.nextSession?.id
    val attendance = state.attendanceBySession
    val conflictIds = state.classConflicts.map { it.sessionId }.toSet()
    val cardState = { session: ClassSession ->
        SessionCardState(
            session = session,
            now = state.now,
            attendance = attendance[session.id],
            isNext = session.id == nextId,
            isSelected = session.id == state.selectedSessionId,
            hasConflict = session.id in conflictIds,
            meet = state.meet?.takeIf { it.sessionId == session.id },
        )
    }
    val cardActions = { session: ClassSession ->
        SessionCardActions(
            onClick = { actions.onSessionClick(session.id) },
            onJoinMeet = actions.onJoinMeet,
            onCheckMeet = actions.onCheckMeet,
        )
    }
    item(key = "upcoming-title") {
        ToeicSectionHeader(
            title = stringResource(R.string.sessions_section_upcoming),
            iconRes = R.drawable.ic_clock,
        )
    }
    if (upcoming.isEmpty()) {
        item(key = "upcoming-empty") {
            Text(
                text = stringResource(R.string.sessions_body_no_upcoming),
                style = AppTextStyles.Caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = Spacing.xs),
            )
        }
    }
    items(items = upcoming, key = { "session-${it.id}" }) { session ->
        SessionCard(state = cardState(session), actions = cardActions(session))
    }
    if (past.isEmpty()) return
    item(key = "past-title") {
        ToeicSectionHeader(
            title = stringResource(R.string.sessions_section_past),
            iconRes = R.drawable.ic_check,
            tone = MintTone,
        )
    }
    val shown = if (state.showAllPast) past else past.take(PAST_SESSIONS_FOLDED)
    items(items = shown, key = { "session-${it.id}" }) { session ->
        SessionCard(state = cardState(session), actions = cardActions(session))
    }
    if (past.size > PAST_SESSIONS_FOLDED) {
        item(key = "past-toggle") {
            TextButton(onClick = actions.onTogglePastSessions, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text =
                        if (state.showAllPast) {
                            stringResource(R.string.sessions_action_show_less_past)
                        } else {
                            stringResource(R.string.sessions_action_show_all_past, past.size)
                        },
                )
            }
        }
    }
}

/** Shown once the sessions are in: records can only be matched to this class through them. */
private fun LazyListScope.attendanceItem(state: MyClassDetailUiState) {
    val sessions = state.sessions ?: return
    if (sessions.isEmpty()) return
    val byId = sessions.associateBy { it.id }
    val records =
        state.attendanceBySession.values
            .mapNotNull { record -> byId[record.sessionId]?.let { record to it } }
            .sortedByDescending { (_, session) -> session.startAt }
    item(key = "attendance") {
        AttendanceCard(
            summary = state.attendanceSummary,
            records = records,
            hasError = state.attendanceError != null,
        )
    }
}

// endregion

/** The class and its next session; the way in shows once the online room is open. */
@Composable
private fun ClassHero(
    studentClass: StudentClass,
    state: MyClassDetailUiState,
    onJoin: () -> Unit,
) {
    val next = state.nextSession
    val meet = state.meet?.takeIf { it.sessionId == next?.id }
    HeroCard(brush = HeroBrushes.Teal) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                studentClass.status?.let { ClassStatusTag(status = it) }
                Text(text = studentClass.name, style = MaterialTheme.typography.headlineSmall)
                HeroFact(iconRes = R.drawable.ic_graduation_cap, text = studentClass.code)
                if (next != null) {
                    Text(
                        text = stringResource(R.string.sessions_label_next).uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = SunlitOnHero,
                    )
                    HeroFact(
                        iconRes = R.drawable.ic_clock,
                        text = "${next.startAt.sessionShortDayText()} · ${next.timeRangeText()}",
                    )
                    HeroFact(
                        iconRes =
                            if (next.mode == SessionMode.ONLINE) {
                                R.drawable.ic_video
                            } else {
                                R.drawable.ic_map_pin
                            },
                        text = next.placeText(),
                    )
                }
            }
            MascotView(mascotResId = studentClass.status.mascotRes, size = Dimens.mascotSm)
        }
        if (meet?.status?.canJoin == true) {
            HeroButton(
                text = stringResource(R.string.sessions_meet_action_join),
                onClick = { if (!meet.isJoining && !meet.isChecking) onJoin() },
                contentColor = HeroInks.Teal,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun HeroFact(
    @DrawableRes iconRes: Int,
    text: String,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = SunlitOnHero,
            modifier = Modifier.size(HeroIconSize),
        )
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun FactsSection(studentClass: StudentClass) {
    ToeicListSection(title = stringResource(R.string.my_classes_section_info)) {
        ToeicListRow(
            iconRes = R.drawable.ic_account,
            overline = stringResource(R.string.my_classes_label_teacher),
            label = studentClass.teacherText(),
        )
        ToeicListDivider()
        ToeicListRow(
            iconRes = R.drawable.ic_calendar,
            overline = stringResource(R.string.my_classes_label_start),
            label = studentClass.startDate.classDateText(),
            iconBackground = MintTone.container,
            iconTint = MintTone.content,
        )
        ToeicListDivider()
        ToeicListRow(
            iconRes = R.drawable.ic_clock,
            overline = stringResource(R.string.my_classes_label_end),
            label = studentClass.endDate.classDateText(),
            iconBackground = BlushTone.container,
            iconTint = BlushTone.content,
        )
    }
}

@Composable
private fun DescriptionCard(description: String?) {
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.my_classes_label_description),
            style = AppTextStyles.SectionTitle,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = description ?: stringResource(R.string.my_classes_value_no_description),
            style = AppTextStyles.ReadingBody,
            color =
                if (description != null) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
        )
    }
}

private val LoadedState =
    MyClassDetailUiState(
        studentClass = PreviewClasses.first(),
        isLoading = false,
        now = PreviewNow,
        sessions = PreviewSessions,
        allAttendance = PreviewAttendance,
        conflicts = PreviewConflicts,
        selectedSessionId = "s3",
        instantMeeting = InstantMeetingUiState(PreviewInstantMeeting),
        meet =
            MeetUiState(
                sessionId = "s3",
                status = MeetStatus(MeetState.READY, canJoin = true),
                isChecking = false,
            ),
    )

private val PausedState =
    MyClassDetailUiState(
        studentClass = PreviewClasses.last(),
        isLoading = false,
        now = PreviewNow,
        sessions = PreviewSessions.take(2),
    )

private val SessionsLoadingState =
    MyClassDetailUiState(
        studentClass = PreviewClasses.first(),
        isLoading = false,
        now = PreviewNow,
        isSessionsLoading = true,
    )

private val SessionsErrorState =
    SessionsLoadingState.copy(isSessionsLoading = false, sessionsError = AppError.ServerUnreachable)

private val SessionsEmptyState =
    SessionsLoadingState.copy(
        isSessionsLoading = false,
        sessions = emptyList(),
    )

private val CompletedState =
    MyClassDetailUiState(
        studentClass = PreviewClasses[2],
        isLoading = false,
        error = AppError.Network,
        now = PreviewNow,
        sessions = PreviewSessions.take(2),
        allAttendance = PreviewAttendance,
    )

private val NotFoundState =
    MyClassDetailUiState(
        isLoading = false,
        error = AppError.Server(code = "CLASS_NOT_FOUND", status = 404),
    )

@Preview(widthDp = 390, heightDp = 860)
@Composable
private fun MyClassDetailPhonePreview() {
    ToeicSpaceTheme {
        MyClassDetailScreen(LoadedState, MyClassDetailActions(), WindowWidth.COMPACT)
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun MyClassDetailTabletPreview() {
    ToeicSpaceTheme {
        MyClassDetailScreen(LoadedState, MyClassDetailActions(), WindowWidth.EXPANDED)
    }
}

@Preview(widthDp = 390, heightDp = 860)
@Composable
private fun MyClassDetailPausedPhonePreview() {
    ToeicSpaceTheme {
        MyClassDetailScreen(PausedState, MyClassDetailActions(), WindowWidth.COMPACT)
    }
}

@Preview(widthDp = 390, heightDp = 860)
@Composable
private fun MyClassDetailOfflinePhonePreview() {
    ToeicSpaceTheme {
        MyClassDetailScreen(CompletedState, MyClassDetailActions(), WindowWidth.COMPACT)
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun MyClassDetailOfflineTabletPreview() {
    ToeicSpaceTheme {
        MyClassDetailScreen(CompletedState, MyClassDetailActions(), WindowWidth.EXPANDED)
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun MyClassDetailLoadingPhonePreview() {
    ToeicSpaceTheme {
        MyClassDetailScreen(MyClassDetailUiState(), MyClassDetailActions(), WindowWidth.COMPACT)
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun MyClassDetailLoadingTabletPreview() {
    ToeicSpaceTheme {
        MyClassDetailScreen(MyClassDetailUiState(), MyClassDetailActions(), WindowWidth.EXPANDED)
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun MyClassDetailNotFoundPhonePreview() {
    ToeicSpaceTheme {
        MyClassDetailScreen(NotFoundState, MyClassDetailActions(), WindowWidth.COMPACT)
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun MyClassDetailErrorTabletPreview() {
    ToeicSpaceTheme {
        MyClassDetailScreen(
            MyClassDetailUiState(isLoading = false, error = AppError.ServerUnreachable),
            MyClassDetailActions(),
            WindowWidth.EXPANDED,
        )
    }
}

@Preview(widthDp = 390, heightDp = 860)
@Composable
private fun MyClassDetailSessionsLoadingPhonePreview() {
    ToeicSpaceTheme {
        MyClassDetailScreen(SessionsLoadingState, MyClassDetailActions(), WindowWidth.COMPACT)
    }
}

@Preview(widthDp = 390, heightDp = 860)
@Composable
private fun MyClassDetailSessionsErrorPhonePreview() {
    ToeicSpaceTheme {
        MyClassDetailScreen(SessionsErrorState, MyClassDetailActions(), WindowWidth.COMPACT)
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun MyClassDetailSessionsEmptyTabletPreview() {
    ToeicSpaceTheme {
        MyClassDetailScreen(SessionsEmptyState, MyClassDetailActions(), WindowWidth.EXPANDED)
    }
}
