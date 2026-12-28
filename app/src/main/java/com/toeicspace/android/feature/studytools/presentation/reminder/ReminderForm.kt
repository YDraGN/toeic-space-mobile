package com.toeicspace.android.feature.studytools.presentation.reminder

import android.content.res.Resources
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.components.ToeicTextField
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.BrandBlue
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.QuietFill
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.studytools.domain.RemindBefore
import com.toeicspace.android.feature.studytools.presentation.clockText
import com.toeicspace.android.feature.studytools.presentation.components.ContentCard
import com.toeicspace.android.feature.studytools.presentation.components.FormLabel
import com.toeicspace.android.feature.studytools.presentation.components.NoteBand
import com.toeicspace.android.feature.studytools.presentation.components.PickerField
import com.toeicspace.android.feature.studytools.presentation.dateText
import com.toeicspace.android.feature.studytools.presentation.daysText
import com.toeicspace.android.feature.studytools.presentation.fullNameRes
import com.toeicspace.android.feature.studytools.presentation.isDayRun
import com.toeicspace.android.feature.studytools.presentation.momentText
import com.toeicspace.android.feature.studytools.presentation.optionRes
import com.toeicspace.android.feature.studytools.presentation.ringTimeText
import com.toeicspace.android.feature.studytools.presentation.shortNameRes
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

private const val DATE_WEIGHT = 1.25f

/** Everything about one reminder but its buttons, which sit in the bar or at the end of the pane. */
@Composable
internal fun ReminderForm(
    editor: ReminderEditor,
    now: Instant,
    zone: ZoneId,
    onChange: (ReminderEditor) -> Unit,
    onContentClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    var isPickingWhen by remember { mutableStateOf(false) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            FormLabel(text = stringResource(R.string.reminder_label_content))
            ContentCard(
                content = editor.content,
                emptyTitle = stringResource(R.string.reminder_label_time_only),
                body =
                    stringResource(
                        when {
                            editor.content == null -> R.string.reminder_body_time_only
                            editor.content.isNext -> R.string.study_body_next
                            else -> R.string.reminder_body_lesson
                        },
                    ),
                onClick = onContentClick,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.smd)) {
            PickerField(
                label =
                    stringResource(
                        if (editor.days.isEmpty()) {
                            R.string.reminder_label_date
                        } else {
                            R.string.reminder_label_start_date
                        },
                    ),
                value = dateText(resources, editor.date),
                iconRes = R.drawable.ic_calendar_clock,
                onClick = { isPickingWhen = true },
                modifier = Modifier.weight(DATE_WEIGHT),
            )
            PickerField(
                label = stringResource(R.string.reminder_label_time),
                value = editor.time.clockText(),
                iconRes = R.drawable.ic_clock,
                onClick = { isPickingWhen = true },
                modifier = Modifier.weight(1f),
            )
        }
        RepeatDays(days = editor.days, onChange = { onChange(editor.copy(days = it)) })
        BeforeField(
            before = editor.before,
            time = editor.time,
            onChange = { onChange(editor.copy(before = it)) },
        )
        ToeicTextField(
            value = editor.message,
            onValueChange = { onChange(editor.copy(message = it.take(MAX_MESSAGE_LENGTH))) },
            label = stringResource(R.string.reminder_label_message),
            placeholder = stringResource(R.string.reminder_hint_message),
            imeAction = ImeAction.Done,
        )
        val note = reminderNote(resources, editor, now, zone)
        NoteBand(
            text = note ?: stringResource(R.string.reminder_error_past),
            tone = if (note != null) MintTone else BlushTone,
        )
    }
    if (isPickingWhen) {
        WhenSheet(
            date = editor.date,
            time = editor.time,
            today = now.atZone(zone).toLocalDate(),
            onPick = { date, time ->
                isPickingWhen = false
                onChange(editor.copy(date = date, time = time))
            },
            onDismiss = { isPickingWhen = false },
        )
    }
}

/** "Oysteic nhắc bạn lúc 19:30, từ T2 đến T6."; null when it would never ring. */
internal fun reminderNote(
    resources: Resources,
    editor: ReminderEditor,
    now: Instant,
    zone: ZoneId,
): String? {
    val firstRing = editor.firstRing(now, zone) ?: return null
    val first = momentText(resources, firstRing, now, zone)
    if (editor.days.isEmpty()) return resources.getString(R.string.reminder_note_once, first)
    val ringTime = ringTimeText(resources, editor.time, editor.before)
    val days = daysText(resources, editor.days)
    val isDaily = editor.days.size == DayOfWeek.entries.size
    val note =
        when {
            isDaily && editor.before.days == 0L ->
                resources.getString(R.string.reminder_note_daily, ringTime)
            // "19:30 hôm trước, từ T2" could be read as Sunday or Monday, so those name study days.
            editor.before.days == 0L && isDayRun(editor.days) ->
                resources.getString(R.string.reminder_note_range, ringTime, days)
            editor.before.days == 0L ->
                resources.getString(R.string.reminder_note_days, ringTime, days)
            else -> resources.getString(R.string.reminder_note_repeat, ringTime, days)
        }
    // Worth saying only when the first one is not simply the next chosen weekday.
    val startsLater = editor.date > now.atZone(zone).toLocalDate()
    return if (startsLater) {
        note + " " + resources.getString(R.string.reminder_note_first, first)
    } else {
        note
    }
}

@Composable
private fun RepeatDays(
    days: Set<DayOfWeek>,
    onChange: (Set<DayOfWeek>) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            FormLabel(text = stringResource(R.string.reminder_label_repeat))
            if (days.isEmpty()) {
                Text(
                    text = stringResource(R.string.reminder_label_once),
                    style = AppTextStyles.Caption,
                    color = InkSoft,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.space6)) {
            DayOfWeek.entries.forEach { day ->
                val isOn = day in days
                val shape = MaterialTheme.shapes.small
                val description = stringResource(day.fullNameRes)
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(min = Dimens.smallKeySize)
                            .clip(shape)
                            .background(if (isOn) BrandBlue else CardSurface)
                            .border(Dimens.strokeThin, if (isOn) BrandBlue else CardBorder, shape)
                            .toggleable(value = isOn, role = Role.Checkbox) {
                                onChange(if (isOn) days - day else days + day)
                            }.semantics { contentDescription = description },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(day.shortNameRes),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isOn) OnHero else OceanicInk,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun BeforeField(
    before: RemindBefore,
    time: LocalTime,
    onChange: (RemindBefore) -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }
    var widthPx by remember { mutableIntStateOf(0) }
    val resources = LocalResources.current
    Box(modifier = Modifier.fillMaxWidth().onSizeChanged { widthPx = it.width }) {
        PickerField(
            label = stringResource(R.string.reminder_label_before_field),
            value = stringResource(before.optionRes),
            iconRes = R.drawable.ic_bell,
            onClick = { isOpen = true },
            isOpen = isOpen,
        )
        DropdownMenu(
            expanded = isOpen,
            onDismissRequest = { isOpen = false },
            shape = MaterialTheme.shapes.medium,
            containerColor = CardSurface,
            border = BorderStroke(Dimens.strokeThin, CardBorder),
            modifier = Modifier.width(with(LocalDensity.current) { widthPx.toDp() }),
        ) {
            RemindBefore.entries.forEach { option ->
                val isSelected = option == before
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(option.optionRes),
                            style = MaterialTheme.typography.titleSmall,
                            color = OceanicInk,
                        )
                    },
                    leadingIcon = {
                        Box(modifier = Modifier.size(Dimens.iconSm)) {
                            if (isSelected) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_check),
                                    contentDescription = stringResource(R.string.study_cd_selected),
                                    tint = AccentBlue,
                                )
                            }
                        }
                    },
                    trailingIcon = {
                        Text(
                            text = ringTimeText(resources, time, option),
                            style = AppTextStyles.Caption,
                            color = InkSoft,
                        )
                    },
                    onClick = {
                        isOpen = false
                        onChange(option)
                    },
                    modifier =
                        Modifier
                            .padding(horizontal = Spacing.space6)
                            .clip(MaterialTheme.shapes.small)
                            .background(if (isSelected) QuietFill else CardSurface),
                )
            }
        }
    }
}

internal val PreviewZone: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
internal val PreviewNow: Instant =
    LocalDateTime.of(2026, 12, 26, 9, 41).atZone(PreviewZone).toInstant()

@ThemePreviews
@Composable
private fun ReminderFormPreview() {
    PreviewTheme {
        ReminderForm(
            editor = ReminderEditor.new(LocalDate.of(2026, 12, 28)),
            now = PreviewNow,
            zone = PreviewZone,
            onChange = {},
            onContentClick = {},
            modifier = Modifier.padding(Spacing.md),
        )
    }
}
