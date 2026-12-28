package com.toeicspace.android.feature.studytools.presentation.reminder

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.PillButton
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SheetPage
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicSheet
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BrandBlue
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.studytools.presentation.clockText
import com.toeicspace.android.feature.studytools.presentation.components.WheelColon
import com.toeicspace.android.feature.studytools.presentation.components.WheelFrame
import com.toeicspace.android.feature.studytools.presentation.components.WheelPicker
import com.toeicspace.android.feature.studytools.presentation.components.twoDigits
import com.toeicspace.android.feature.studytools.presentation.content.PickerHeader
import com.toeicspace.android.feature.studytools.presentation.fullNameRes
import com.toeicspace.android.feature.studytools.presentation.shortNameRes
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

private const val HOURS = 24
private const val MINUTES = 60
private const val MONTHS = 12

/** How far ahead a reminder can start. */
private const val YEARS_AHEAD = 5
private const val DISABLED_ALPHA = 0.45f
private val DayCellHeight = 42.dp

/** "Ngày và giờ học": a calendar over the wheels of the time. */
@Composable
internal fun WhenSheet(
    date: LocalDate,
    time: LocalTime,
    today: LocalDate,
    onPick: (LocalDate, LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    ToeicSheet(onDismiss = onDismiss) {
        WhenContent(date = date, time = time, today = today, onPick = onPick, onDismiss = onDismiss)
    }
}

@Composable
private fun WhenContent(
    date: LocalDate,
    time: LocalTime,
    today: LocalDate,
    onPick: (LocalDate, LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    // A repeating reminder may have started long ago; it can only be moved to a day ahead.
    var pickedDate by remember { mutableStateOf(maxOf(date, today)) }
    var month by remember { mutableStateOf(YearMonth.from(pickedDate)) }
    var hour by remember { mutableIntStateOf(time.hour) }
    var minuteStep by remember { mutableIntStateOf(time.minute / MINUTE_STEP) }
    var isPickingMonth by remember { mutableStateOf(false) }
    val firstMonth = YearMonth.from(today)
    val lastMonth = YearMonth.of(today.year + YEARS_AHEAD, MONTHS)
    val pickedTime = LocalTime.of(hour, minuteStep * MINUTE_STEP)

    PickerHeader(title = stringResource(R.string.reminder_title_when), onCloseClick = onDismiss)
    MonthRow(
        month = month,
        range = firstMonth..lastMonth,
        isPickingMonth = isPickingMonth,
        onMonthClick = { isPickingMonth = !isPickingMonth },
        onMonthChange = {
            isPickingMonth = false
            month = it
        },
    )
    if (isPickingMonth) {
        MonthChooser(
            month = month,
            range = firstMonth..lastMonth,
            onPick = {
                month = it
                isPickingMonth = false
            },
        )
    } else {
        MonthGrid(
            month = month,
            today = today,
            selected = pickedDate,
            onSelect = {
                pickedDate = it
                month = YearMonth.from(it)
            },
        )
    }
    WheelFrame {
        WheelPicker(
            count = HOURS,
            selected = hour,
            onSelect = { hour = it },
            label = stringResource(R.string.study_label_hour),
            text = ::twoDigits,
            modifier = Modifier.weight(1f),
        )
        WheelColon()
        WheelPicker(
            count = MINUTES / MINUTE_STEP,
            selected = minuteStep,
            onSelect = { minuteStep = it },
            label = stringResource(R.string.study_label_minute),
            text = { twoDigits(it * MINUTE_STEP) },
            modifier = Modifier.weight(1f),
        )
    }
    PrimaryButton(
        text =
            stringResource(
                R.string.reminder_action_pick_when,
                pickedTime.clockText(),
                stringResource(pickedDate.dayOfWeek.fullNameRes),
                pickedDate.dayOfMonth,
                pickedDate.monthValue,
            ),
        onClick = { onPick(pickedDate, pickedTime) },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun MonthRow(
    month: YearMonth,
    range: ClosedRange<YearMonth>,
    isPickingMonth: Boolean,
    onMonthClick: () -> Unit,
    onMonthChange: (YearMonth) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PillButton(
            text = stringResource(R.string.reminder_label_month_year, month.monthValue, month.year),
            onClick = onMonthClick,
            isPrimary = isPickingMonth,
            trailingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_down),
                    contentDescription = null,
                )
            },
        )
        Spacer(modifier = Modifier.weight(1f))
        ToeicIconButton(
            onClick = { onMonthChange(month.minusMonths(1)) },
            enabled = month > range.start,
            contentDescription = stringResource(R.string.reminder_cd_previous_month),
        ) {
            Icon(painter = painterResource(R.drawable.ic_chevron_left), contentDescription = null)
        }
        ToeicIconButton(
            onClick = { onMonthChange(month.plusMonths(1)) },
            enabled = month < range.endInclusive,
            contentDescription = stringResource(R.string.reminder_cd_next_month),
        ) {
            Icon(painter = painterResource(R.drawable.ic_chevron_right), contentDescription = null)
        }
    }
}

/** Jumps to a month far ahead without tapping through the ones between. */
@Composable
private fun MonthChooser(
    month: YearMonth,
    range: ClosedRange<YearMonth>,
    onPick: (YearMonth) -> Unit,
) {
    var monthIndex by remember { mutableIntStateOf(month.monthValue - 1) }
    var yearIndex by remember { mutableIntStateOf(month.year - range.start.year) }
    val picked = YearMonth.of(range.start.year + yearIndex, monthIndex + 1)
    val monthNames = (1..MONTHS).map { stringResource(R.string.reminder_label_month, it) }
    ToeicCard {
        WheelFrame {
            WheelPicker(
                count = MONTHS,
                selected = monthIndex,
                onSelect = { monthIndex = it },
                label = stringResource(R.string.study_label_month),
                text = { monthNames[it] },
                textStyle = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            WheelPicker(
                count = range.endInclusive.year - range.start.year + 1,
                selected = yearIndex,
                onSelect = { yearIndex = it },
                label = stringResource(R.string.study_label_year),
                text = { "${range.start.year + it}" },
                isEndless = false,
                textStyle = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
        }
        PrimaryButton(
            text =
                stringResource(
                    R.string.reminder_action_view_month,
                    picked.monthValue,
                    picked.year,
                ),
            onClick = { onPick(picked) },
            enabled = picked in range,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    today: LocalDate,
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
) {
    Column {
        Row(modifier = Modifier.clearAndSetSemantics {}) {
            DayOfWeek.entries.forEach { day ->
                Text(
                    text = stringResource(day.shortNameRes),
                    style = AppTextStyles.Caption,
                    color = OceanicInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).padding(vertical = Spacing.xs),
                )
            }
        }
        monthCells(month).chunked(DayOfWeek.entries.size).forEach { week ->
            Row {
                week.forEach { day ->
                    DayCell(
                        date = day,
                        isInMonth = YearMonth.from(day) == month,
                        isToday = day == today,
                        isSelected = day == selected,
                        isEnabled = day >= today,
                        onClick = { onSelect(day) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isInMonth: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    isEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.small
    val description =
        stringResource(
            R.string.reminder_cd_day,
            stringResource(date.dayOfWeek.fullNameRes),
            date.dayOfMonth,
            date.monthValue,
        )
    Box(
        modifier =
            modifier
                .padding(horizontal = 1.dp)
                .heightIn(min = DayCellHeight)
                .clip(shape)
                .background(if (isSelected) BrandBlue else Color.Transparent)
                .border(Dimens.strokeThin, if (isToday) CardBorder else Color.Transparent, shape)
                .selectable(selected = isSelected, enabled = isEnabled, onClick = onClick)
                .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "${date.dayOfMonth}",
            style = MaterialTheme.typography.titleSmall,
            color = if (isSelected) OnHero else OceanicInk,
            modifier =
                Modifier
                    .clearAndSetSemantics {}
                    .alpha(if (isSelected || (isEnabled && isInMonth)) 1f else DISABLED_ALPHA),
        )
    }
}

@ThemePreviews
@Composable
private fun WhenContentPreview() {
    PreviewTheme {
        SheetPage(mascotResId = null) {
            WhenContent(
                date = LocalDate.of(2026, 12, 28),
                time = LocalTime.of(20, 0),
                today = LocalDate.of(2026, 12, 26),
                onPick = { _, _ -> },
                onDismiss = {},
            )
        }
    }
}

@ThemePreviews
@Composable
private fun MonthChooserPreview() {
    PreviewTheme {
        MonthChooser(
            month = YearMonth.of(2026, 12),
            range = YearMonth.of(2026, 12)..YearMonth.of(2031, 12),
            onPick = {},
        )
    }
}
