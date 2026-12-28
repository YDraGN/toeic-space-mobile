package com.toeicspace.android.feature.studytools.presentation.entry

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.PillButton
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.feature.studytools.domain.StudyTimer
import com.toeicspace.android.feature.studytools.navigation.StudyToolsEntry
import com.toeicspace.android.feature.studytools.presentation.components.ContentText
import com.toeicspace.android.feature.studytools.presentation.components.rememberTimeLeft
import com.toeicspace.android.feature.studytools.presentation.content.PickerHeader
import com.toeicspace.android.feature.studytools.presentation.countdownText
import com.toeicspace.android.feature.studytools.presentation.durationText
import com.toeicspace.android.feature.studytools.presentation.momentText

private val MenuWidth = 380.dp
private val MenuTop = 72.dp
private val ToolRowHeight = 66.dp

/**
 * "Đặt giờ học" in the header of every tab: opens the menu of the two tools. While the timer runs
 * it shows the time left instead and leads straight to the timer.
 */
@Composable
internal fun StudyToolsKey(
    entry: StudyToolsEntry,
    viewModel: StudyToolsKeyViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isMenuOpen by rememberSaveable { mutableStateOf(false) }
    val timer = uiState.timer
    if (timer != null) {
        RunningKey(timer = timer, onClick = entry.onTimerClick)
    } else {
        ToeicIconButton(
            onClick = {
                viewModel.onMenuOpen()
                isMenuOpen = true
            },
            contentDescription = stringResource(R.string.study_title_tools),
        ) {
            Icon(painter = painterResource(R.drawable.ic_calendar_clock), contentDescription = null)
        }
    }
    if (isMenuOpen) {
        ToolMenuDialog(
            uiState = uiState,
            onRemindersClick = {
                isMenuOpen = false
                entry.onRemindersClick()
            },
            onTimerClick = {
                isMenuOpen = false
                entry.onTimerClick()
            },
            onDismiss = { isMenuOpen = false },
        )
    }
}

@Composable
private fun RunningKey(
    timer: StudyTimer,
    onClick: () -> Unit,
) {
    val left = countdownText(rememberTimeLeft(timer))
    val description = stringResource(R.string.timer_cd_mini, left)
    PillButton(
        text = left,
        onClick = onClick,
        isPrimary = true,
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_timer),
                contentDescription = null,
                modifier = Modifier.size(Dimens.iconSm),
            )
        },
        modifier = Modifier.semantics { contentDescription = description },
    )
}

/** Sits under the header it was opened from, not in the middle of the screen. */
@Composable
private fun ToolMenuDialog(
    uiState: StudyToolsKeyUiState,
    onRemindersClick: () -> Unit,
    onTimerClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val alignment =
            if (currentWindowWidth().isAtLeastMedium) Alignment.TopEnd else Alignment.TopCenter
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .clickable(interactionSource = null, indication = null, onClick = onDismiss)
                    .padding(
                        start = Spacing.md,
                        end = Spacing.md,
                        top = MenuTop,
                        bottom = Spacing.md,
                    ),
            contentAlignment = alignment,
        ) {
            ToolMenu(
                uiState = uiState,
                onRemindersClick = onRemindersClick,
                onTimerClick = onTimerClick,
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
private fun ToolMenu(
    uiState: StudyToolsKeyUiState,
    onRemindersClick: () -> Unit,
    onTimerClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val resources = LocalResources.current
    val shape = MaterialTheme.shapes.large
    Column(
        modifier =
            Modifier
                .widthIn(max = MenuWidth)
                .fillMaxWidth()
                .clip(shape)
                .background(CardSurface)
                .border(Dimens.strokeThin, CardBorder, shape)
                // A tap on the card beside its rows is not a tap outside.
                .clickable(interactionSource = null, indication = null, onClick = {})
                .verticalScroll(rememberScrollState())
                .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        PickerHeader(title = stringResource(R.string.study_title_tools), onCloseClick = onDismiss)
        ToolRow(
            iconRes = R.drawable.ic_calendar_clock,
            tone = SkyTone,
            title = stringResource(R.string.reminder_title),
            body =
                when {
                    uiState.isGuest -> stringResource(R.string.reminder_label_guest)
                    uiState.nextRing == null -> stringResource(R.string.reminder_label_none)
                    else ->
                        stringResource(
                            R.string.reminder_label_next_at,
                            momentText(resources, uiState.nextRing, uiState.now, uiState.zone),
                        )
                },
            onClick = onRemindersClick,
        )
        ToolRow(
            iconRes = R.drawable.ic_timer,
            tone = PeachTone,
            title = stringResource(R.string.timer_title),
            body =
                stringResource(
                    R.string.timer_label_focus,
                    durationText(resources, uiState.timerLength),
                ),
            onClick = onTimerClick,
        )
    }
}

@Composable
private fun ToolRow(
    @DrawableRes iconRes: Int,
    tone: TagTone,
    title: String,
    body: String,
    onClick: () -> Unit,
) {
    val shape = MaterialTheme.shapes.small
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = ToolRowHeight)
                .clip(shape)
                .background(tone.container)
                .border(Dimens.strokeThin, CardBorder, shape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = Spacing.md, vertical = Spacing.smd),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tone.content,
            modifier = Modifier.size(Dimens.iconMd),
        )
        ContentText(
            title = title,
            body = body,
            titleColor = tone.content,
            bodyColor = tone.content,
            modifier = Modifier.weight(1f),
        )
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = tone.content,
            modifier = Modifier.size(Dimens.iconSm),
        )
    }
}

@ThemePreviews
@Composable
private fun ToolMenuPreview() {
    PreviewTheme {
        Box(modifier = Modifier.padding(Spacing.md)) {
            ToolMenu(
                uiState = StudyToolsKeyUiState(),
                onRemindersClick = {},
                onTimerClick = {},
                onDismiss = {},
            )
        }
    }
}
