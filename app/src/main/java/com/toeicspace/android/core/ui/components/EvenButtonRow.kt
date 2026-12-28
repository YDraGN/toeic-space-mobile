package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.toeicspace.android.core.ui.theme.Spacing

/**
 * Buttons side by side, all of one height and each on one line of text. They share the width evenly,
 * or by the length of their labels when an even share would wrap one. Where a line of text needs
 * more room than the row has (a narrow phone, a large font) the last buttons move to a new row.
 */
@Composable
fun EvenButtonRow(
    modifier: Modifier = Modifier,
    spacing: Dp = Spacing.sm,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier.fillMaxWidth()) { measurables, constraints ->
        val gap = spacing.roundToPx()
        val width = constraints.maxWidth
        val wanted = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val rows =
            splitIntoRows(wanted, width, gap).map { row ->
                val widths = shareWidth(row.map { wanted[it] }, width, gap)
                placeRow(row.map { measurables[it] }, widths)
            }
        val height = rows.sumOf { it.first().height } + gap * (rows.size - 1).coerceAtLeast(0)
        layout(width, height) {
            var y = 0
            rows.forEach { row ->
                var x = 0
                row.forEach { button ->
                    button.placeRelative(x, y)
                    x += button.width + gap
                }
                y += row.first().height + gap
            }
        }
    }
}

private fun placeRow(
    buttons: List<Measurable>,
    widths: List<Int>,
) = buttons
    .mapIndexed { index, button -> button.minIntrinsicHeight(widths[index]) }
    .max()
    .let { height ->
        buttons.mapIndexed { index, button ->
            button.measure(Constraints.fixed(widths[index], height))
        }
    }

/** Indexes of the buttons in each row: as many as fit, in their order. */
internal fun splitIntoRows(
    wanted: List<Int>,
    width: Int,
    gap: Int,
): List<List<Int>> {
    val rows = mutableListOf<MutableList<Int>>()
    var used = 0
    wanted.forEachIndexed { index, buttonWidth ->
        val row = rows.lastOrNull()
        if (row != null && used + gap + buttonWidth <= width) {
            row += index
            used += gap + buttonWidth
        } else {
            rows += mutableListOf(index)
            used = buttonWidth
        }
    }
    return rows
}

/** Even widths when every label fits in one; otherwise each its own width plus an even extra. */
internal fun shareWidth(
    wanted: List<Int>,
    width: Int,
    gap: Int,
): List<Int> {
    val room = (width - gap * (wanted.size - 1)).coerceAtLeast(0)
    val even = room / wanted.size
    if (wanted.size == 1 || wanted.all { it <= even }) return wanted.map { even }
    val extra = (room - wanted.sum()) / wanted.size
    return wanted.map { it + extra }
}

@ThemePreviews
@Composable
private fun EvenButtonRowPreview() {
    PreviewTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            EvenButtonRow {
                SecondaryButton(text = "Chưa thuộc", onClick = {})
                PrimaryButton(text = "Đã thuộc", onClick = {})
            }
            EvenButtonRow {
                SecondaryButton(text = "Chữ đầu", onClick = {}, compact = true, dense = true)
                SecondaryButton(text = "Hé một từ", onClick = {}, compact = true, dense = true)
                SecondaryButton(text = "Đáp án", onClick = {}, compact = true, dense = true)
            }
        }
    }
}
