package com.toeicspace.android.feature.studytools.presentation.timer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.WindowWidth
import com.toeicspace.android.core.ui.components.BottomActionBar
import com.toeicspace.android.core.ui.components.DetailScaffold
import com.toeicspace.android.core.ui.components.EvenButtonRow
import com.toeicspace.android.core.ui.components.PillButton
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BrandBlue
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.notification.presentation.rememberNotificationToggle
import com.toeicspace.android.feature.studytools.domain.StudyContent
import com.toeicspace.android.feature.studytools.domain.StudyKind
import com.toeicspace.android.feature.studytools.domain.StudyTimer
import com.toeicspace.android.feature.studytools.domain.TimerPhase
import com.toeicspace.android.feature.studytools.presentation.clockText
import com.toeicspace.android.feature.studytools.presentation.components.ContentCard
import com.toeicspace.android.feature.studytools.presentation.components.NoteBand
import com.toeicspace.android.feature.studytools.presentation.components.NotificationAskSheet
import com.toeicspace.android.feature.studytools.presentation.components.PermissionBand
import com.toeicspace.android.feature.studytools.presentation.components.StudySwitch
import com.toeicspace.android.feature.studytools.presentation.components.TabletPreviews
import com.toeicspace.android.feature.studytools.presentation.components.WheelColon
import com.toeicspace.android.feature.studytools.presentation.components.WheelFrame
import com.toeicspace.android.feature.studytools.presentation.components.WheelPicker
import com.toeicspace.android.feature.studytools.presentation.components.rememberTimeLeft
import com.toeicspace.android.feature.studytools.presentation.components.twoDigits
import com.toeicspace.android.feature.studytools.presentation.content.ContentPicker
import com.toeicspace.android.feature.studytools.presentation.durationText
import com.toeicspace.android.feature.studytools.presentation.studyContentTitle
import kotlinx.coroutines.delay
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private const val HOURS = 24
private const val SIXTY = 60
private const val MINUTE_MILLIS = 60_000L

private val PhoneRingSize = 294.dp
private val TabletRingSize = 420.dp
private val PageMaxWidth = 600.dp
private val PaneMaxWidth = 1140.dp
private val PaneGap = 56.dp
private val PresetMinHeight = 58.dp

private val Presets: List<Duration> = listOf(15.minutes, 25.minutes, 45.minutes, 2.hours)

internal class TimerActions(
    val onBackClick: () -> Unit = {},
    val onRemindersClick: () -> Unit = {},
    val onLengthChange: (Duration) -> Unit = {},
    val onAlertChange: (Boolean) -> Unit = {},
    val onContentClick: () -> Unit = {},
    val onStartClick: () -> Unit = {},
    val onStudyClick: () -> Unit = {},
    val onPauseClick: () -> Unit = {},
    val onResumeClick: () -> Unit = {},
    val onAddTimeClick: () -> Unit = {},
    val onEndClick: () -> Unit = {},
)

@Composable
internal fun TimerRoute(
    onBack: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenContent: (StudyContent) -> Unit,
    onSignInClick: () -> Unit,
    viewModel: TimerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose {}
    }
    val openContent by rememberUpdatedState(onOpenContent)
    LaunchedEffect(uiState.contentToOpen) {
        uiState.contentToOpen?.let {
            viewModel.onContentOpened()
            openContent(it)
        }
    }
    var isPickingContent by rememberSaveable { mutableStateOf(false) }
    val notifications = rememberNotificationToggle()
    TimerScreen(
        uiState = uiState,
        actions =
            TimerActions(
                onBackClick = onBack,
                onRemindersClick = onOpenReminders,
                onLengthChange = viewModel::onLengthChange,
                onAlertChange = viewModel::onAlertChange,
                onContentClick = {
                    if (uiState.isGuest) onSignInClick() else isPickingContent = true
                },
                onStartClick = viewModel::onStartClick,
                onStudyClick = viewModel::onStudyClick,
                onPauseClick = viewModel::onPauseClick,
                onResumeClick = viewModel::onResumeClick,
                onAddTimeClick = viewModel::onAddTimeClick,
                onEndClick = viewModel::onEndClick,
            ),
    )
    if (isPickingContent && !uiState.isGuest) {
        ContentPicker(
            selected = uiState.content,
            noneText = stringResource(R.string.timer_action_count_only),
            onPick = {
                isPickingContent = false
                viewModel.onContentChange(it)
            },
            onDismiss = { isPickingContent = false },
            onSignInClick = {
                isPickingContent = false
                onSignInClick()
            },
        )
    }
    if (uiState.isAskingForNotifications) {
        NotificationAskSheet(
            title = stringResource(R.string.timer_title_ask),
            body = stringResource(R.string.timer_body_ask),
            onAllow = {
                viewModel.onNotificationsAnswered(isAllowed = true)
                notifications.onToggle(true)
            },
            onLater = { viewModel.onNotificationsAnswered(isAllowed = false) },
        )
    }
}

@Composable
internal fun TimerScreen(
    uiState: TimerUiState,
    actions: TimerActions,
) {
    val width = currentWindowWidth()
    val timer = uiState.timer
    val buttons: @Composable RowScope.() -> Unit = {
        if (timer == null) {
            StartButton(uiState = uiState, onClick = actions.onStartClick)
        } else {
            EvenButtonRow(modifier = Modifier.weight(1f)) {
                RunningButtons(timer = timer, actions = actions)
            }
        }
    }
    val isTwoPane = width == WindowWidth.EXPANDED
    DetailScaffold(
        title = stringResource(R.string.timer_title),
        onBackClick = actions.onBackClick,
        scene = ToeicScene.WINDMILL,
        compact = true,
        maxWidth = if (isTwoPane) PaneMaxWidth else PageMaxWidth,
        itemSpacing = Spacing.md,
        actions = {
            RemindersKey(hasLabel = width.isAtLeastMedium, onClick = actions.onRemindersClick)
        },
        bottomBar = { if (!width.isAtLeastMedium) BottomActionBar(content = buttons) },
    ) {
        if (isTwoPane) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(PaneGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) { TimerFace(uiState = uiState, actions = actions, ringSize = TabletRingSize) }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    TimerDetails(uiState = uiState, actions = actions)
                    ButtonRow(content = buttons)
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                val ringSize = if (width.isAtLeastMedium) TabletRingSize else PhoneRingSize
                TimerFace(uiState = uiState, actions = actions, ringSize = ringSize)
                TimerDetails(uiState = uiState, actions = actions)
                if (width.isAtLeastMedium) ButtonRow(content = buttons)
            }
        }
    }
}

@Composable
private fun ButtonRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        content = content,
    )
}

/** The wheels and the usual lengths, or the ring once it counts. */
@Composable
private fun TimerFace(
    uiState: TimerUiState,
    actions: TimerActions,
    ringSize: Dp,
) {
    val timer = uiState.timer
    if (timer == null) {
        LengthWheels(length = uiState.length, onChange = actions.onLengthChange)
        PresetRow(length = uiState.length, onChange = actions.onLengthChange)
    } else {
        TimerRing(
            left = rememberTimeLeft(timer),
            total = timer.total,
            isPaused = timer.phase == TimerPhase.PAUSED,
            isBreak = timer.isBreak,
            size = ringSize,
        )
    }
}

@Composable
private fun TimerDetails(
    uiState: TimerUiState,
    actions: TimerActions,
) {
    val timer = uiState.timer
    if (timer != null) {
        RunningDetails(timer = timer, uiState = uiState, onStudyClick = actions.onStudyClick)
        return
    }
    val now by rememberWallClock()
    TimeStrip(
        start = clockText(now),
        end = clockText(now + uiState.length.inWholeMilliseconds),
    )
    ContentCard(
        content = uiState.content,
        emptyTitle = stringResource(R.string.timer_label_no_content),
        body =
            stringResource(
                when {
                    uiState.isGuest -> R.string.timer_body_guest
                    uiState.content == null -> R.string.timer_body_no_content
                    else -> R.string.timer_body_content
                },
            ),
        emptyAction =
            stringResource(
                if (uiState.isGuest) R.string.auth_action_sign_in else R.string.study_action_choose,
            ),
        onClick = actions.onContentClick,
        raised = false,
    )
    AlertRow(hasAlert = uiState.hasAlert, onChange = actions.onAlertChange)
    if (uiState.hasAlert) uiState.notice?.let { PermissionBand(notice = it) }
}

@Composable
private fun RunningDetails(
    timer: StudyTimer,
    uiState: TimerUiState,
    onStudyClick: () -> Unit,
) {
    val isPaused = timer.phase == TimerPhase.PAUSED
    TimeStrip(
        start = clockText(timer.startedAt, withSeconds = true),
        end =
            if (isPaused) {
                stringResource(R.string.timer_value_waiting)
            } else {
                clockText(timer.endsAt, withSeconds = true)
            },
    )
    if (isPaused) {
        Text(
            text = stringResource(R.string.timer_body_paused),
            style = MaterialTheme.typography.bodyMedium,
            color = InkSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        return
    }
    timer.content?.takeUnless { timer.isBreak }?.let { content ->
        PrimaryButton(
            text =
                stringResource(
                    R.string.timer_action_open_content,
                    studyContentTitle(LocalResources.current, content),
                ),
            onClick = onStudyClick,
            leadingIcon = { ButtonIcon(R.drawable.ic_play) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (uiState.notice != null && timer.hasAlert) {
        PermissionBand(notice = uiState.notice)
    } else {
        NoteBand(
            text =
                stringResource(
                    if (timer.isBreak) R.string.timer_note_break else R.string.timer_note_running,
                ),
            tone = SkyTone,
        )
    }
}

/** The clock on the wall, to the minute the strip shows. */
@Composable
private fun rememberWallClock() =
    produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(MINUTE_MILLIS - value % MINUTE_MILLIS)
        }
    }

@Composable
private fun LengthWheels(
    length: Duration,
    onChange: (Duration) -> Unit,
) {
    val current by rememberUpdatedState(length)
    val (hour, minute, second) =
        length.toComponents { h, m, s, _ -> Triple(h.toInt(), m, s) }
    ToeicCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.smd),
        itemSpacing = Spacing.xs,
    ) {
        Row(modifier = Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            listOf(
                R.string.timer_label_hours,
                R.string.timer_label_minutes,
                R.string.timer_label_seconds,
            ).forEach {
                Text(
                    text = stringResource(it),
                    style = MaterialTheme.typography.titleSmall,
                    color = InkSoft,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        WheelFrame {
            WheelPicker(
                count = HOURS,
                selected = hour,
                onSelect = { onChange(current + (it - current.part(0)).hours) },
                label = stringResource(R.string.timer_label_hours),
                text = ::twoDigits,
                modifier = Modifier.weight(1f),
            )
            WheelColon()
            WheelPicker(
                count = SIXTY,
                selected = minute,
                onSelect = { onChange(current + (it - current.part(1)).minutes) },
                label = stringResource(R.string.timer_label_minutes),
                text = ::twoDigits,
                modifier = Modifier.weight(1f),
            )
            WheelColon()
            WheelPicker(
                count = SIXTY,
                selected = second,
                onSelect = { onChange(current + (it - current.part(2)).seconds) },
                label = stringResource(R.string.timer_label_seconds),
                text = ::twoDigits,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Hours, minutes or seconds of a length, by [index]. */
private fun Duration.part(index: Int): Int =
    toComponents { hours, minutes, seconds, _ -> listOf(hours.toInt(), minutes, seconds)[index] }

@Composable
private fun PresetRow(
    length: Duration,
    onChange: (Duration) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Presets.forEach { preset ->
            val isSelected = preset == length
            val shape = MaterialTheme.shapes.small
            val hours = preset.inWholeHours.toInt()
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = PresetMinHeight)
                        .clip(shape)
                        .background(if (isSelected) BrandBlue else CardSurface)
                        .border(Dimens.strokeThin, if (isSelected) BrandBlue else CardBorder, shape)
                        .selectable(isSelected, role = Role.RadioButton) { onChange(preset) }
                        .padding(vertical = Spacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val color = if (isSelected) OnHero else OceanicInk
                Text(
                    text = "${if (hours > 0) hours else preset.inWholeMinutes}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = color,
                )
                Text(
                    text =
                        stringResource(
                            if (hours >
                                0
                            ) {
                                R.string.timer_label_hours
                            } else {
                                R.string.timer_label_minutes
                            },
                        ),
                    style = AppTextStyles.Caption,
                    color = color,
                )
            }
        }
    }
}

@Composable
private fun TimeStrip(
    start: String,
    end: String,
) {
    val shape = MaterialTheme.shapes.small
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .clip(shape)
                .background(CardSurface)
                .border(Dimens.strokeThin, CardBorder, shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TimeCell(label = stringResource(R.string.timer_label_start), value = start)
        Box(Modifier.width(Dimens.strokeThin).fillMaxHeight().background(CardBorder))
        TimeCell(label = stringResource(R.string.timer_label_end), value = end)
    }
}

@Composable
private fun RowScope.TimeCell(
    label: String,
    value: String,
) {
    Column(
        modifier =
            Modifier
                .weight(1f)
                .padding(horizontal = Spacing.xs, vertical = Spacing.sm)
                .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = label, style = MaterialTheme.typography.titleSmall, color = InkSoft)
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = OceanicInk,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AlertRow(
    hasAlert: Boolean,
    onChange: (Boolean) -> Unit,
) {
    ToeicCard(
        modifier = Modifier.fillMaxWidth(),
        raised = false,
        contentPadding = PaddingValues(horizontal = Spacing.smd, vertical = Spacing.xs),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val label = stringResource(R.string.timer_label_alert)
            Icon(
                painter = painterResource(R.drawable.ic_bell),
                contentDescription = null,
                tint = AccentBlue,
                modifier = Modifier.size(Dimens.iconSm),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = OceanicInk,
                modifier = Modifier.weight(1f).clearAndSetSemantics {},
            )
            StudySwitch(checked = hasAlert, onCheckedChange = onChange, label = label)
        }
    }
}

@Composable
private fun RowScope.StartButton(
    uiState: TimerUiState,
    onClick: () -> Unit,
) {
    PrimaryButton(
        text =
            if (uiState.canStart) {
                stringResource(
                    R.string.timer_action_start,
                    durationText(LocalResources.current, uiState.length),
                )
            } else {
                stringResource(R.string.timer_action_choose_length)
            },
        onClick = onClick,
        enabled = uiState.canStart,
        leadingIcon = { ButtonIcon(R.drawable.ic_play) },
        modifier = Modifier.weight(1f),
    )
}

@Composable
private fun RunningButtons(
    timer: StudyTimer,
    actions: TimerActions,
) {
    SecondaryButton(
        text = stringResource(R.string.timer_action_end),
        onClick = actions.onEndClick,
        dense = true,
    )
    SecondaryButton(
        text = stringResource(R.string.timer_action_add_short),
        onClick = actions.onAddTimeClick,
        dense = true,
        leadingIcon = { ButtonIcon(R.drawable.ic_plus) },
    )
    val isPaused = timer.phase == TimerPhase.PAUSED
    PrimaryButton(
        text =
            stringResource(
                if (isPaused) R.string.timer_action_resume else R.string.timer_action_pause,
            ),
        onClick = if (isPaused) actions.onResumeClick else actions.onPauseClick,
        leadingIcon = { ButtonIcon(if (isPaused) R.drawable.ic_play else R.drawable.ic_pause) },
        dense = true,
    )
}

@Composable
private fun RemindersKey(
    hasLabel: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(R.string.reminder_title)
    if (hasLabel) {
        PillButton(
            text = label,
            onClick = onClick,
            leadingIcon = { ButtonIcon(R.drawable.ic_calendar_clock) },
        )
    } else {
        ToeicIconButton(onClick = onClick, contentDescription = label) {
            Icon(painter = painterResource(R.drawable.ic_calendar_clock), contentDescription = null)
        }
    }
}

@Composable
private fun ButtonIcon(iconRes: Int) {
    Icon(
        painter = painterResource(iconRes),
        contentDescription = null,
        modifier = Modifier.size(Dimens.iconSm),
    )
}

// --- Previews ---

private val PreviewContent =
    StudyContent(StudyKind.DICTATION, id = "104", group = "1", order = 4)

/** Paused, so that the previews do not depend on the clock. */
private val PreviewTimer =
    StudyTimer(
        phase = TimerPhase.PAUSED,
        totalMillis = 25.minutes.inWholeMilliseconds,
        startedAt = 1_798_288_320_000,
        endsAt = 1_798_289_820_000,
        endsAtElapsed = 0,
        bootCount = 0,
        pausedLeftMillis = (18.minutes + 42.seconds).inWholeMilliseconds,
        content = PreviewContent,
    )

@ScreenPreviews
@Composable
private fun TimerSetPreview() {
    PreviewTheme {
        TimerScreen(uiState = TimerUiState(content = PreviewContent), actions = TimerActions())
    }
}

@ScreenPreviews
@Composable
private fun TimerGuestPreview() {
    PreviewTheme {
        TimerScreen(uiState = TimerUiState(isGuest = true), actions = TimerActions())
    }
}

@ScreenPreviews
@Composable
private fun TimerPausedPreview() {
    PreviewTheme {
        TimerScreen(uiState = TimerUiState(timer = PreviewTimer), actions = TimerActions())
    }
}

@TabletPreviews
@Composable
private fun WideTimerSetPreview() {
    PreviewTheme {
        TimerScreen(uiState = TimerUiState(content = PreviewContent), actions = TimerActions())
    }
}

@TabletPreviews
@Composable
private fun WideTimerPausedPreview() {
    PreviewTheme {
        TimerScreen(uiState = TimerUiState(timer = PreviewTimer), actions = TimerActions())
    }
}
