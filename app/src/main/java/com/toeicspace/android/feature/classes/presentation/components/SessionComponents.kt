package com.toeicspace.android.feature.classes.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.StatTile
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.ToeicSpaceShapes
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.classes.domain.AttendanceRecord
import com.toeicspace.android.feature.classes.domain.AttendanceStatus
import com.toeicspace.android.feature.classes.domain.AttendanceSummary
import com.toeicspace.android.feature.classes.domain.ClassSession
import com.toeicspace.android.feature.classes.domain.MeetState
import com.toeicspace.android.feature.classes.domain.MeetStatus
import com.toeicspace.android.feature.classes.domain.ScheduleConflict
import com.toeicspace.android.feature.classes.domain.SessionMode
import com.toeicspace.android.feature.classes.domain.SessionStatus
import com.toeicspace.android.feature.classes.presentation.detail.MeetUiState
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

private val SmallIconSize = 16.dp
private val DateTileWidth = 52.dp
private val ChevronRotationOpen = 180f

/** What a session card needs to know about the page around it. */
data class SessionCardState(
    val session: ClassSession,
    val now: Instant,
    val attendance: AttendanceRecord? = null,
    val isNext: Boolean = false,
    val isSelected: Boolean = false,
    /** Overlaps a session of another class of the student. */
    val hasConflict: Boolean = false,
    /** The room of this session when it is the open one. */
    val meet: MeetUiState? = null,
)

data class SessionCardActions(
    val onClick: () -> Unit = {},
    val onJoinMeet: () -> Unit = {},
    val onCheckMeet: () -> Unit = {},
)

@Composable
internal fun TonePill(
    text: String,
    tone: TagTone,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = tone.content,
        maxLines = 2,
        modifier =
            modifier
                .clip(PillShape)
                .background(tone.container)
                .padding(horizontal = Spacing.sm, vertical = Spacing.space2),
    )
}

/**
 * One session: its date, time, place and status, with what the teacher recorded once it is over.
 * Tapping it opens its details and, for a scheduled online session, the Google Meet panel. The next
 * session has a primary outline.
 */
@Composable
internal fun SessionCard(
    state: SessionCardState,
    actions: SessionCardActions,
    modifier: Modifier = Modifier,
) {
    val session = state.session
    val title = session.titleText()
    val day = session.startAt.sessionDayText()
    val time = session.timeRangeText()
    val description = stringResource(R.string.sessions_cd_session, title, day, time)
    ToeicCard(
        modifier =
            modifier
                .fillMaxWidth()
                .then(
                    if (state.isNext) {
                        Modifier.border(
                            Dimens.strokeThin,
                            MaterialTheme.colorScheme.primary,
                            ToeicSpaceShapes.medium,
                        )
                    } else {
                        Modifier
                    },
                ).semantics { contentDescription = description },
        onClick = actions.onClick,
        itemSpacing = Spacing.sm,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.smd)) {
            DateTile(session.startAt)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                SessionCardHeader(state = state)
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "$time · ${session.placeText()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                session.cancellationReason?.let {
                    Text(
                        text = stringResource(R.string.sessions_label_cancel_reason, it),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
        val showAttendance = state.attendance != null || session.status == SessionStatus.COMPLETED
        if (showAttendance) AttendanceLine(record = state.attendance)
        if (state.isSelected) SessionDetails(state = state, actions = actions)
    }
}

/** The day as a tear-off calendar leaf: the month over the date. */
@Composable
private fun DateTile(startAt: Instant) {
    val date = startAt.atZone(ZoneId.systemDefault())
    val shape = MaterialTheme.shapes.small
    Column(
        modifier =
            Modifier
                .widthIn(min = DateTileWidth)
                .width(IntrinsicSize.Min)
                .clip(shape)
                .background(CardSurface)
                .border(Dimens.strokeThin, CardBorder, shape),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.sessions_label_month, date.monthValue),
            style = MaterialTheme.typography.labelMedium,
            color = SkyTone.content,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().background(SkyTone.container),
        )
        Text(
            text = String.format(Locale.ROOT, "%02d", date.dayOfMonth),
            style = MaterialTheme.typography.titleLarge,
            color = OceanicInk,
            modifier = Modifier.padding(horizontal = Spacing.xs),
        )
    }
}

@Composable
private fun SessionCardHeader(state: SessionCardState) {
    val session = state.session
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            session.isRunning(state.now) && session.status == SessionStatus.SCHEDULED ->
                TonePill(text = stringResource(R.string.sessions_label_running), tone = MintTone)
            state.isNext ->
                TonePill(text = stringResource(R.string.sessions_label_next), tone = SkyTone)
        }
        if (session.isMakeup) {
            TonePill(text = stringResource(R.string.sessions_label_makeup), tone = LilacTone)
        }
        Spacer(modifier = Modifier.weight(1f))
        if (state.hasConflict && session.status == SessionStatus.SCHEDULED) {
            TonePill(text = stringResource(R.string.sessions_label_conflict), tone = BlushTone)
        } else {
            session.status?.let { TonePill(text = stringResource(it.labelRes), tone = it.tone) }
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_down),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier =
                Modifier
                    .size(SmallIconSize)
                    .rotate(if (state.isSelected) ChevronRotationOpen else 0f),
        )
    }
}

@Composable
private fun AttendanceLine(record: AttendanceRecord?) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_check),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(SmallIconSize),
        )
        TonePill(text = stringResource(record?.status.labelRes), tone = record?.status.tone)
    }
}

@Composable
private fun SessionDetails(
    state: SessionCardState,
    actions: SessionCardActions,
) {
    val session = state.session
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    session.description?.let {
        Text(
            text = it,
            style = AppTextStyles.ReadingBody,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
    state.attendance?.note?.let {
        Text(
            text = stringResource(R.string.sessions_label_note, it),
            style = AppTextStyles.Caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (session.hasMeet) {
        MeetPanel(
            session = session,
            meet = state.meet,
            now = state.now,
            onJoin = actions.onJoinMeet,
            onCheckAgain = actions.onCheckMeet,
        )
    }
}

/**
 * The Google Meet room of an online session. "Vào lớp" is only enabled when Classroom says the room
 * is open for the student; before that the button says why it is not.
 */
@Composable
internal fun MeetPanel(
    session: ClassSession,
    meet: MeetUiState?,
    now: Instant,
    onJoin: () -> Unit,
    onCheckAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val status = meet?.status
    if (status?.state == MeetState.INACTIVE && meet.error == null) return
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(SkyTone.container, MaterialTheme.shapes.small)
                .padding(Spacing.smd),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_video),
                contentDescription = null,
                tint = SkyTone.content,
                modifier = Modifier.size(SmallIconSize),
            )
            Text(
                text = stringResource(R.string.sessions_meet_title),
                style = AppTextStyles.Caption,
                fontWeight = FontWeight.Bold,
                color = SkyTone.content,
                modifier = Modifier.weight(1f),
            )
            if (meet == null || meet.isChecking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(SmallIconSize),
                    strokeWidth = Dimens.strokeThin,
                    color = SkyTone.content,
                )
            }
        }
        when {
            meet == null || (meet.isChecking && status == null) ->
                MeetMessage(stringResource(R.string.sessions_meet_checking))
            meet.error != null -> {
                MeetMessage(stringResource(R.string.sessions_meet_error_status), isError = true)
                CheckAgainButton(
                    onClick = onCheckAgain,
                    text = stringResource(R.string.common_action_retry),
                )
            }
            status != null -> MeetStatusContent(session, meet, status, now, onJoin, onCheckAgain)
        }
        if (meet?.joinError != null) {
            MeetMessage(stringResource(R.string.sessions_meet_error_link), isError = true)
        }
        if (meet?.cannotOpenLink == true) {
            MeetMessage(stringResource(R.string.sessions_meet_error_no_app), isError = true)
        }
    }
}

@Composable
private fun MeetStatusContent(
    session: ClassSession,
    meet: MeetUiState,
    status: MeetStatus,
    now: Instant,
    onJoin: () -> Unit,
    onCheckAgain: () -> Unit,
) {
    val busy = meet.isChecking || meet.isJoining
    when (status.state) {
        MeetState.READY ->
            if (status.canJoin) {
                MeetMessage(stringResource(R.string.sessions_meet_body_ready))
                PrimaryButton(
                    text = stringResource(R.string.sessions_meet_action_join),
                    onClick = onJoin,
                    enabled = !meet.isChecking,
                    isLoading = meet.isJoining,
                    loadingText = stringResource(R.string.sessions_meet_action_joining),
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_video),
                            contentDescription = null,
                            modifier = Modifier.size(Dimens.iconSm),
                        )
                    },
                )
            } else {
                val over = !session.endAt.isAfter(now)
                MeetMessage(
                    if (over) {
                        stringResource(R.string.sessions_meet_body_closed)
                    } else {
                        stringResource(
                            R.string.sessions_meet_body_not_open,
                            session.startAt.sessionTimeText(),
                        )
                    },
                )
                PrimaryButton(
                    text =
                        stringResource(
                            if (over) {
                                R.string.sessions_meet_action_closed
                            } else {
                                R.string.sessions_meet_action_not_open
                            },
                        ),
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!over) CheckAgainButton(onClick = onCheckAgain, enabled = !busy)
            }
        MeetState.PENDING, MeetState.PROVISIONING -> {
            MeetMessage(
                stringResource(
                    if (status.state == MeetState.PENDING) {
                        R.string.sessions_meet_body_pending
                    } else {
                        R.string.sessions_meet_body_provisioning
                    },
                ),
            )
            CheckAgainButton(onClick = onCheckAgain, enabled = !busy)
        }
        MeetState.FAILED -> MeetMessage(stringResource(R.string.sessions_meet_body_failed))
        MeetState.NEEDS_CONNECTION, MeetState.UNKNOWN -> {
            MeetMessage(stringResource(R.string.sessions_meet_body_unavailable))
            CheckAgainButton(onClick = onCheckAgain, enabled = !busy)
        }
        MeetState.INACTIVE -> Unit
    }
}

@Composable
private fun MeetMessage(
    text: String,
    isError: Boolean = false,
) {
    Text(
        text = text,
        style = AppTextStyles.Caption,
        color = if (isError) MaterialTheme.colorScheme.error else SkyTone.content,
    )
}

@Composable
private fun CheckAgainButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    text: String = stringResource(R.string.sessions_meet_action_check_again),
) {
    SecondaryButton(
        text = text,
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_refresh),
                contentDescription = null,
                modifier = Modifier.size(SmallIconSize),
            )
        },
    )
}

/** Upcoming sessions of this class that overlap another class of the student. */
@Composable
internal fun ScheduleConflictNotice(
    conflicts: List<ScheduleConflict>,
    modifier: Modifier = Modifier,
) {
    val first = conflicts.firstOrNull() ?: return
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(BlushTone.container, MaterialTheme.shapes.medium)
                .border(Dimens.strokeThin, CardBorder, MaterialTheme.shapes.medium)
                .padding(Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_clock),
            contentDescription = null,
            tint = BlushTone.content,
            modifier = Modifier.size(Dimens.iconSm),
        )
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = stringResource(R.string.sessions_conflict_title),
                style = MaterialTheme.typography.titleMedium,
                color = BlushTone.content,
            )
            Text(
                text =
                    pluralStringResource(
                        R.plurals.sessions_conflict_body,
                        conflicts.size,
                        conflicts.size,
                        "${first.overlapStart.sessionTimeText()} ${first.overlapStart.sessionShortDayText()}",
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = BlushTone.content,
            )
        }
    }
}

/**
 * The student's attendance in this class: the count of each status, the share attended (present or
 * late) and the recorded sessions, newest first. Unrecorded sessions are not counted as absent.
 */
@Composable
internal fun AttendanceCard(
    summary: AttendanceSummary,
    records: List<Pair<AttendanceRecord, ClassSession>>,
    hasError: Boolean,
    modifier: Modifier = Modifier,
) {
    ToeicCard(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.sessions_section_attendance),
            style = AppTextStyles.SectionTitle,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (summary.recorded == 0) {
            if (hasError) {
                AttendanceErrorText()
            } else {
                EmptyState(
                    title = stringResource(R.string.sessions_title_attendance_empty),
                    body = stringResource(R.string.sessions_body_attendance_empty),
                    fullScreen = false,
                    mascotResId = R.drawable.oy2_waiting,
                )
            }
            return@ToeicCard
        }
        summary.attendedPercent?.let { percent ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.sessions_attendance_rate, percent),
                    style = AppTextStyles.CourseTitle,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.sessions_attendance_recorded, summary.recorded),
                    style = AppTextStyles.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        SummaryRow(summary = summary)
        Text(
            text = stringResource(R.string.sessions_attendance_note),
            style = AppTextStyles.Caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (hasError) AttendanceErrorText()
        records.forEach { (record, session) ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            AttendanceRow(record = record, session = session)
        }
    }
}

@Composable
private fun AttendanceErrorText() {
    Text(
        text = stringResource(R.string.sessions_attendance_error),
        style = AppTextStyles.Caption,
        color = MaterialTheme.colorScheme.error,
    )
}

@Composable
private fun SummaryRow(summary: AttendanceSummary) {
    val items =
        listOf(
            AttendanceStatus.PRESENT to summary.present,
            AttendanceStatus.LATE to summary.late,
            AttendanceStatus.ABSENT to summary.absent,
            AttendanceStatus.EXCUSED to summary.excused,
        )
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        items.forEach { (status, count) ->
            StatTile(
                value = count.toString(),
                label = stringResource(status.labelRes),
                tone = status.tone,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun AttendanceRow(
    record: AttendanceRecord,
    session: ClassSession,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing.space2),
        ) {
            Text(
                text = session.titleText(),
                style = AppTextStyles.ListItemTitle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${session.startAt.sessionShortDayText()} · ${session.timeRangeText()}",
                style = AppTextStyles.Caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            record.note?.let {
                Text(
                    text = stringResource(R.string.sessions_label_note, it),
                    style = AppTextStyles.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        TonePill(text = stringResource(record.status.labelRes), tone = record.status.tone)
    }
}

// region Preview data

/** Monday 7 December 2026, 18:30 in Viet Nam: one session running, others around it. */
internal val PreviewNow: Instant = Instant.parse("2026-12-07T11:30:00Z")

private fun previewSession(
    id: String,
    title: String,
    daysFromNow: Long,
    mode: SessionMode,
    status: SessionStatus,
    isMakeup: Boolean = false,
    cancellationReason: String? = null,
): ClassSession {
    val start = PreviewNow.plus(Duration.ofDays(daysFromNow)).minus(Duration.ofMinutes(30))
    return ClassSession(
        id = id,
        classId = "c1",
        teacherId = "t1",
        title = title,
        description =
            if (id ==
                "s3"
            ) {
                "Ôn Part 3: hội thoại có ba người nói, luyện bẫy paraphrase."
            } else {
                null
            },
        isMakeup = isMakeup,
        startAt = start,
        endAt = start.plus(Duration.ofMinutes(90)),
        mode = mode,
        roomName = if (mode == SessionMode.OFFLINE) "P.201" else null,
        centerName = if (mode == SessionMode.OFFLINE) "Cơ sở Quận 1" else null,
        status = status,
        cancellationReason = cancellationReason,
    )
}

internal val PreviewSessions =
    listOf(
        previewSession(
            "s1",
            "Buổi 1 · Làm quen đề thi",
            -14,
            SessionMode.OFFLINE,
            SessionStatus.COMPLETED,
        ),
        previewSession(
            "s2",
            "Buổi 2 · Part 1 và Part 2",
            -7,
            SessionMode.ONLINE,
            SessionStatus.COMPLETED,
        ),
        previewSession(
            "s2b",
            "Buổi 3 · Part 5",
            -3,
            SessionMode.OFFLINE,
            SessionStatus.CANCELLED,
            cancellationReason = "Giáo viên ốm",
        ),
        previewSession("s3", "Buổi 4 · Part 3", 1, SessionMode.ONLINE, SessionStatus.SCHEDULED),
        previewSession("s4", "Buổi 5 · Part 4", 8, SessionMode.OFFLINE, SessionStatus.SCHEDULED),
        previewSession(
            "s5",
            "Buổi học bù · Part 5",
            10,
            SessionMode.ONLINE,
            SessionStatus.SCHEDULED,
            true,
        ),
    )

internal val PreviewAttendance =
    listOf(
        AttendanceRecord("a2", "s2", AttendanceStatus.LATE, "Vào lớp trễ 10 phút", PreviewNow),
        AttendanceRecord("a1", "s1", AttendanceStatus.PRESENT, null, PreviewNow),
    )

internal val PreviewConflicts =
    listOf(
        ScheduleConflict(
            classId = "c1",
            sessionId = "s4",
            otherSessionId = "x9",
            otherClassId = "c2",
            overlapStart = PreviewSessions[4].startAt,
            overlapEnd = PreviewSessions[4].endAt,
        ),
    )

// endregion

@Preview(showBackground = true, backgroundColor = 0xFFE7FAFF, widthDp = 390)
@Composable
private fun SessionCardPreview() {
    ToeicSpaceTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            SessionCard(
                state =
                    SessionCardState(
                        session = PreviewSessions[3],
                        now = PreviewNow,
                        isNext = true,
                        isSelected = true,
                        meet =
                            MeetUiState(
                                sessionId = "s3",
                                status = MeetStatus(MeetState.READY, canJoin = false),
                                isChecking = false,
                            ),
                    ),
                actions = SessionCardActions(),
            )
            SessionCard(
                state =
                    SessionCardState(
                        session = PreviewSessions[1],
                        now = PreviewNow,
                        attendance = PreviewAttendance.first(),
                    ),
                actions = SessionCardActions(),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFE7FAFF, widthDp = 390)
@Composable
private fun MeetPanelStatesPreview() {
    ToeicSpaceTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            val session = PreviewSessions[3]
            val states =
                listOf(
                    MeetUiState("s3"),
                    MeetUiState(
                        "s3",
                        MeetStatus(MeetState.READY, canJoin = true),
                        isChecking = false,
                    ),
                    MeetUiState(
                        "s3",
                        MeetStatus(MeetState.READY, canJoin = true),
                        isChecking = false,
                        isJoining = true,
                    ),
                    MeetUiState(
                        "s3",
                        MeetStatus(MeetState.PENDING, canJoin = false),
                        isChecking = false,
                    ),
                    MeetUiState(
                        "s3",
                        MeetStatus(MeetState.READY, canJoin = false),
                        isChecking = false,
                        joinError = AppError.Server("MEET_LINK_UNAVAILABLE", 403),
                    ),
                    MeetUiState("s3", isChecking = false, error = AppError.Network),
                )
            states.forEach { meet ->
                Box { MeetPanel(session, meet, PreviewNow, onJoin = {}, onCheckAgain = {}) }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFE7FAFF, widthDp = 390)
@Composable
private fun AttendanceCardPreview() {
    ToeicSpaceTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            ScheduleConflictNotice(conflicts = PreviewConflicts)
            AttendanceCard(
                summary = AttendanceSummary(present = 9, late = 2, absent = 1, excused = 1),
                records =
                    PreviewAttendance.map { record ->
                        record to
                            PreviewSessions.first { it.id == record.sessionId }
                    },
                hasError = false,
            )
            AttendanceCard(summary = AttendanceSummary(), records = emptyList(), hasError = false)
        }
    }
}
