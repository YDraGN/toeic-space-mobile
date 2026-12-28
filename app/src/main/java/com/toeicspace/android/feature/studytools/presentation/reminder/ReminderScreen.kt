package com.toeicspace.android.feature.studytools.presentation.reminder

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.AskSheet
import com.toeicspace.android.core.ui.components.BottomActionBar
import com.toeicspace.android.core.ui.components.DetailScaffold
import com.toeicspace.android.core.ui.components.HeroCard
import com.toeicspace.android.core.ui.components.IconTile
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.MascotMessage
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.PillButton
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.SignInRequiredState
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HeroBrushes
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.QuietFill
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SunlitOnHero
import com.toeicspace.android.feature.notification.presentation.rememberNotificationToggle
import com.toeicspace.android.feature.studytools.domain.RemindBefore
import com.toeicspace.android.feature.studytools.domain.Reminder
import com.toeicspace.android.feature.studytools.domain.ReminderOccurrence
import com.toeicspace.android.feature.studytools.domain.StudyContent
import com.toeicspace.android.feature.studytools.domain.StudyKind
import com.toeicspace.android.feature.studytools.domain.nextToRing
import com.toeicspace.android.feature.studytools.presentation.beforeText
import com.toeicspace.android.feature.studytools.presentation.clockText
import com.toeicspace.android.feature.studytools.presentation.components.ContentText
import com.toeicspace.android.feature.studytools.presentation.components.NotificationAskSheet
import com.toeicspace.android.feature.studytools.presentation.components.PermissionBand
import com.toeicspace.android.feature.studytools.presentation.components.StudySwitch
import com.toeicspace.android.feature.studytools.presentation.components.TabletPreviews
import com.toeicspace.android.feature.studytools.presentation.components.iconRes
import com.toeicspace.android.feature.studytools.presentation.components.tone
import com.toeicspace.android.feature.studytools.presentation.content.ContentPicker
import com.toeicspace.android.feature.studytools.presentation.momentText
import com.toeicspace.android.feature.studytools.presentation.repeatText
import com.toeicspace.android.feature.studytools.presentation.studyContentTitle
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

private const val LIST_WEIGHT = 0.8f
private val PaneMaxWidth = 1240.dp
private val PageMaxWidth = 600.dp
private val ReminderTileSize = 40.dp
private val HeroMascotSize = 92.dp

private val SuggestedTimes =
    listOf(
        R.string.reminder_action_morning to LocalTime.of(7, 15),
        R.string.reminder_action_noon to LocalTime.of(12, 30),
        R.string.reminder_action_evening to DefaultStudyTime,
    )

/** What the page can do; the list and the form share it. */
internal class ReminderActions(
    val onBackClick: () -> Unit = {},
    val onTimerClick: () -> Unit = {},
    val onAddClick: (LocalTime) -> Unit = {},
    val onReminderClick: (String) -> Unit = {},
    val onEnabledChange: (String, Boolean) -> Unit = { _, _ -> },
    val onEditorChange: (ReminderEditor) -> Unit = {},
    val onContentClick: () -> Unit = {},
    val onSaveClick: () -> Unit = {},
    val onDeleteClick: () -> Unit = {},
    val onCloseEditor: () -> Unit = {},
    val onSignUpClick: () -> Unit = {},
    val onSignInClick: () -> Unit = {},
)

@Composable
internal fun ReminderRoute(
    onBack: () -> Unit,
    onOpenTimer: () -> Unit,
    onSignUpClick: () -> Unit,
    onSignInClick: () -> Unit,
    viewModel: ReminderViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose {}
    }
    val editor = uiState.editor
    var isPickingContent by rememberSaveable { mutableStateOf(false) }
    var isDeleting by rememberSaveable { mutableStateOf(false) }
    val notifications = rememberNotificationToggle()
    LaunchedEffect(editor == null) {
        // Nothing left to choose for or to delete, such as after the app was restored.
        if (editor == null) {
            isPickingContent = false
            isDeleting = false
        }
    }
    BackHandler(enabled = editor != null, onBack = viewModel::onCloseEditor)
    ReminderScreen(
        uiState = uiState,
        actions =
            ReminderActions(
                onBackClick = onBack,
                onTimerClick = onOpenTimer,
                onAddClick = viewModel::onAddClick,
                onReminderClick = viewModel::onReminderClick,
                onEnabledChange = viewModel::onEnabledChange,
                onEditorChange = viewModel::onEditorChange,
                onContentClick = { isPickingContent = true },
                onSaveClick = viewModel::onSaveClick,
                onDeleteClick = { isDeleting = true },
                onCloseEditor = viewModel::onCloseEditor,
                onSignUpClick = onSignUpClick,
                onSignInClick = onSignInClick,
            ),
    )
    if (isPickingContent && editor != null) {
        ContentPicker(
            selected = editor.content,
            noneText = stringResource(R.string.reminder_action_time_only),
            onPick = {
                isPickingContent = false
                viewModel.onEditorChange(editor.copy(content = it))
            },
            onDismiss = { isPickingContent = false },
            onSignInClick = {
                isPickingContent = false
                onSignInClick()
            },
        )
    }
    if (isDeleting && editor != null) {
        AskSheet(
            title = stringResource(R.string.reminder_title_delete, editor.savedTime.clockText()),
            body = stringResource(R.string.reminder_body_delete),
            confirmText = stringResource(R.string.reminder_action_delete),
            dismissText = stringResource(R.string.reminder_action_keep),
            isDestructive = true,
            onConfirm = {
                isDeleting = false
                viewModel.onDeleteClick()
            },
            onDismiss = { isDeleting = false },
        )
    }
    if (uiState.isAskingForNotifications) {
        NotificationAskSheet(
            title = stringResource(R.string.reminder_title_ask),
            body = stringResource(R.string.reminder_body_ask),
            onAllow = {
                viewModel.onNotificationsAnswered()
                notifications.onToggle(true)
            },
            onLater = viewModel::onNotificationsAnswered,
        )
    }
}

@Composable
internal fun ReminderScreen(
    uiState: ReminderUiState,
    actions: ReminderActions,
) {
    val isWide = currentWindowWidth().isAtLeastMedium
    val editor = uiState.editor
    when {
        uiState.isGuest -> GuestPage(actions = actions)
        isWide -> WideReminders(uiState = uiState, actions = actions)
        editor != null -> EditorPage(editor = editor, uiState = uiState, actions = actions)
        else -> ListPage(uiState = uiState, actions = actions)
    }
}

/** The timer stays one tap away, because it needs no account. */
@Composable
private fun GuestPage(actions: ReminderActions) {
    DetailScaffold(
        title = stringResource(R.string.reminder_title),
        onBackClick = actions.onBackClick,
        scene = ToeicScene.VILLAGE,
        compact = true,
        actions = { TimerKey(onClick = actions.onTimerClick) },
    ) {
        SignInRequiredState(
            onSignUpClick = actions.onSignUpClick,
            onSignInClick = actions.onSignInClick,
            title = stringResource(R.string.reminder_title_sign_in),
            body = stringResource(R.string.reminder_body_sign_in),
            fullScreen = false,
        )
    }
}

// --- Phone ---

@Composable
private fun ListPage(
    uiState: ReminderUiState,
    actions: ReminderActions,
) {
    DetailScaffold(
        title = stringResource(R.string.reminder_title),
        onBackClick = actions.onBackClick,
        scene = ToeicScene.VILLAGE,
        compact = true,
        itemSpacing = Spacing.md,
        actions = { TimerKey(onClick = actions.onTimerClick) },
        bottomBar = {
            BottomActionBar {
                PrimaryButton(
                    text = stringResource(R.string.reminder_action_add),
                    onClick = { actions.onAddClick(DefaultStudyTime) },
                    leadingIcon = { PlusIcon() },
                    modifier = Modifier.weight(1f),
                )
            }
        },
    ) {
        ReminderList(uiState = uiState, actions = actions)
    }
}

@Composable
private fun EditorPage(
    editor: ReminderEditor,
    uiState: ReminderUiState,
    actions: ReminderActions,
) {
    DetailScaffold(
        title =
            stringResource(
                if (editor.isNew) R.string.reminder_title_new else R.string.reminder_title_edit,
            ),
        onBackClick = actions.onCloseEditor,
        scene = ToeicScene.VILLAGE,
        compact = true,
        bottomBar = {
            BottomActionBar {
                EditorButtons(
                    editor = editor,
                    uiState = uiState,
                    actions = actions,
                    saveTextRes =
                        if (editor.isNew) {
                            R.string.reminder_action_save_new
                        } else {
                            R.string.reminder_action_save
                        },
                )
            }
        },
    ) {
        ReminderForm(
            editor = editor,
            now = uiState.now,
            zone = uiState.zone,
            onChange = actions.onEditorChange,
            onContentClick = actions.onContentClick,
        )
    }
}

@Composable
private fun RowScope.EditorButtons(
    editor: ReminderEditor,
    uiState: ReminderUiState,
    actions: ReminderActions,
    saveTextRes: Int,
) {
    if (editor.isNew) {
        SecondaryButton(
            text = stringResource(R.string.reminder_action_cancel),
            onClick = actions.onCloseEditor,
            modifier = Modifier.weight(1f),
        )
    } else {
        DeleteButton(onClick = actions.onDeleteClick, modifier = Modifier.weight(1f))
    }
    PrimaryButton(
        text = stringResource(saveTextRes),
        onClick = actions.onSaveClick,
        enabled = editor.firstRing(uiState.now, uiState.zone) != null,
        modifier = Modifier.weight(SAVE_WEIGHT),
    )
}

private const val SAVE_WEIGHT = 1.6f

// --- Tablet ---

/** The list beside the form of the reminder being changed. */
@Composable
private fun WideReminders(
    uiState: ReminderUiState,
    actions: ReminderActions,
) {
    val editor = uiState.editor
    val isEmpty = uiState.isLoading || (uiState.reminders.isEmpty() && editor == null)
    DetailScaffold(
        title = stringResource(R.string.reminder_title),
        onBackClick = actions.onBackClick,
        scene = ToeicScene.VILLAGE,
        compact = true,
        maxWidth = if (isEmpty) PageMaxWidth else PaneMaxWidth,
        itemSpacing = Spacing.md,
        actions = {
            TimerKey(onClick = actions.onTimerClick)
            PillButton(
                text = stringResource(R.string.reminder_action_add),
                onClick = { actions.onAddClick(DefaultStudyTime) },
                isPrimary = true,
                leadingIcon = { PlusIcon() },
            )
        },
    ) {
        if (isEmpty) {
            ReminderList(uiState = uiState, actions = actions)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                Column(
                    modifier = Modifier.weight(LIST_WEIGHT),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) { ReminderList(uiState = uiState, actions = actions) }
                if (editor != null) {
                    EditorPane(
                        editor = editor,
                        uiState = uiState,
                        actions = actions,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    MascotMessage(
                        mascotResId = R.drawable.oy2_waiting,
                        title = stringResource(R.string.reminder_title_choose),
                        body = stringResource(R.string.reminder_body_choose),
                        fullScreen = false,
                        framed = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorPane(
    editor: ReminderEditor,
    uiState: ReminderUiState,
    actions: ReminderActions,
    modifier: Modifier = Modifier,
) {
    ToeicCard(modifier = modifier, itemSpacing = Spacing.md) {
        Text(
            text =
                if (editor.isNew) {
                    stringResource(R.string.reminder_title_new)
                } else {
                    stringResource(R.string.reminder_title_edit_time, editor.savedTime.clockText())
                },
            style = MaterialTheme.typography.headlineSmall,
            color = OceanicInk,
            modifier = Modifier.semantics { heading() },
        )
        ReminderForm(
            editor = editor,
            now = uiState.now,
            zone = uiState.zone,
            onChange = actions.onEditorChange,
            onContentClick = actions.onContentClick,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.smd)) {
            EditorButtons(
                editor = editor,
                uiState = uiState,
                actions = actions,
                saveTextRes = R.string.reminder_action_save_short,
            )
        }
    }
}

// --- Parts ---

@Composable
private fun ReminderList(
    uiState: ReminderUiState,
    actions: ReminderActions,
) {
    if (uiState.isLoading) {
        LoadingState(fullScreen = false)
        return
    }
    if (uiState.reminders.isEmpty()) {
        EmptyReminders(onAddClick = actions.onAddClick)
        return
    }
    uiState.next?.let { (reminder, occurrence) ->
        NextReminderCard(reminder, occurrence, now = uiState.now, zone = uiState.zone)
    }
    uiState.notice?.let { PermissionBand(notice = it) }
    uiState.reminders.forEach { reminder ->
        ReminderCard(
            reminder = reminder,
            isSelected = reminder.id == uiState.editor?.id,
            onClick = { actions.onReminderClick(reminder.id) },
            onEnabledChange = { actions.onEnabledChange(reminder.id, it) },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyReminders(onAddClick: (LocalTime) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        MascotMessage(
            mascotResId = R.drawable.oy2_waiting,
            title = stringResource(R.string.reminder_title_empty),
            body = stringResource(R.string.reminder_body_empty),
            fullScreen = false,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            SuggestedTimes.forEach { (textRes, time) ->
                PillButton(
                    text = stringResource(textRes, time.clockText()),
                    onClick = { onAddClick(time) },
                )
            }
        }
    }
}

@Composable
private fun NextReminderCard(
    reminder: Reminder,
    occurrence: ReminderOccurrence,
    now: Instant,
    zone: ZoneId,
) {
    val resources = LocalResources.current
    HeroCard(brush = HeroBrushes.Blue, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.reminder_label_next),
                    style = MaterialTheme.typography.titleSmall,
                    color = OnHero,
                )
                Text(
                    text = momentText(resources, occurrence.ringAt, now, zone),
                    style = MaterialTheme.typography.headlineLarge,
                    color = SunlitOnHero,
                )
                Text(
                    text = reminderTitle(reminder),
                    style = AppTextStyles.Caption,
                    color = OnHero,
                )
            }
            MascotView(
                mascotResId = R.drawable.oy2_reading,
                size = HeroMascotSize,
                isFloating = false,
            )
        }
    }
}

@Composable
private fun reminderTitle(reminder: Reminder): String =
    reminder.content?.let { studyContentTitle(LocalResources.current, it) }
        ?: stringResource(R.string.reminder_label_time_only)

@Composable
private fun ReminderCard(
    reminder: Reminder,
    isSelected: Boolean,
    onClick: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
) {
    val resources = LocalResources.current
    val time = reminder.time.clockText()
    ToeicCard(
        onClick = onClick,
        containerColor = if (isSelected) QuietFill else CardSurface,
        itemSpacing = Spacing.xs,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = time,
                style = AppTextStyles.ScreenTitle,
                color = if (reminder.isEnabled) OceanicInk else InkSoft,
            )
            Text(
                text = repeatText(resources, reminder),
                style = MaterialTheme.typography.labelMedium,
                color = InkSoft,
                modifier = Modifier.weight(1f),
            )
            StudySwitch(
                checked = reminder.isEnabled,
                onCheckedChange = onEnabledChange,
                label = stringResource(R.string.reminder_cd_switch, time),
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(
                iconRes = reminder.content?.kind?.iconRes ?: R.drawable.ic_clock,
                tone = reminder.content?.kind?.tone() ?: SkyTone,
                size = ReminderTileSize,
            )
            ContentText(
                title = reminderTitle(reminder),
                body = beforeText(resources, reminder.before),
                modifier = Modifier.weight(1f),
            )
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = stringResource(R.string.reminder_title_edit),
                tint = OceanicInk,
                modifier = Modifier.size(Dimens.iconSm),
            )
        }
    }
}

@Composable
private fun DeleteButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SecondaryButton(
        text = stringResource(R.string.reminder_action_delete),
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
private fun TimerKey(onClick: () -> Unit) {
    ToeicIconButton(onClick = onClick, contentDescription = stringResource(R.string.timer_title)) {
        Icon(painter = painterResource(R.drawable.ic_timer), contentDescription = null)
    }
}

@Composable
private fun PlusIcon() {
    Icon(
        painter = painterResource(R.drawable.ic_plus),
        contentDescription = null,
        modifier = Modifier.size(Dimens.iconSm),
    )
}

// --- Previews ---

private val PreviewReminders =
    listOf(
        Reminder(
            id = "1",
            content = StudyContent.DueWords,
            startDate = "2026-12-01",
            hour = 7,
            minute = 15,
            repeatDays = DayOfWeek.entries.toSet(),
            before = RemindBefore.ON_TIME,
        ),
        Reminder(
            id = "2",
            content = StudyContent(StudyKind.EXAM, id = "t2", title = "ETS 2026 Test 02"),
            startDate = "2026-12-27",
            hour = 9,
            minute = 0,
            repeatDays = emptySet(),
            before = RemindBefore.DAY_1,
            isEnabled = false,
        ),
        Reminder(
            id = "3",
            content = StudyContent(StudyKind.DICTATION, id = "104", group = "1", order = 4),
            startDate = "2026-12-01",
            hour = 20,
            minute = 0,
            repeatDays = DayOfWeek.entries.filter { it <= DayOfWeek.FRIDAY }.toSet(),
            before = RemindBefore.MINUTES_30,
        ),
    )

private val PreviewState =
    ReminderUiState(
        isLoading = false,
        reminders = PreviewReminders,
        next = PreviewReminders.nextToRing(PreviewNow, PreviewZone),
        now = PreviewNow,
        zone = PreviewZone,
    )

@ScreenPreviews
@Composable
private fun ReminderListPreview() {
    PreviewTheme { ReminderScreen(uiState = PreviewState, actions = ReminderActions()) }
}

@ScreenPreviews
@Composable
private fun ReminderEmptyPreview() {
    PreviewTheme {
        ReminderScreen(
            uiState = PreviewState.copy(reminders = emptyList(), next = null),
            actions = ReminderActions(),
        )
    }
}

@ScreenPreviews
@Composable
private fun ReminderGuestPreview() {
    PreviewTheme {
        ReminderScreen(
            uiState = ReminderUiState(isLoading = false, isGuest = true),
            actions = ReminderActions(),
        )
    }
}

@ScreenPreviews
@Composable
private fun ReminderEditorPreview() {
    PreviewTheme {
        ReminderScreen(
            uiState = PreviewState.copy(editor = ReminderEditor.of(PreviewReminders.last())),
            actions = ReminderActions(),
        )
    }
}

@TabletPreviews
@Composable
private fun WideRemindersPreview() {
    PreviewTheme {
        ReminderScreen(
            uiState = PreviewState.copy(editor = ReminderEditor.of(PreviewReminders.last())),
            actions = ReminderActions(),
        )
    }
}
