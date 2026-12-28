package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.toeicspace.android.core.ui.theme.BrandGradientBrush
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.ToeicSpaceShapes

private val LabelPadding = 9.dp
private val LabelVerticalPadding = 3.dp

/** A small tinted pill such as a part of speech, a level or "Bài 03". */
@Composable
fun ToneLabel(
    text: String,
    tone: TagTone,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = tone.content,
        modifier =
            modifier
                .background(tone.container, PillShape)
                .padding(horizontal = LabelPadding, vertical = LabelVerticalPadding),
    )
}

/**
 * Selectable chip of a filter row: the brand gradient when selected, an outlined card otherwise.
 * [dense] trims the sides, for a few answers that should share one row.
 */
@Composable
fun ToeicFilterChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dense: Boolean = false,
) {
    val colors = LocalToeicColors.current
    val shape = ToeicSpaceShapes.small
    Box(
        modifier =
            modifier
                .heightIn(min = Dimens.smallKeySize)
                .clip(shape)
                .background(if (selected) BrandGradientBrush else SolidColor(colors.card))
                .border(Dimens.strokeThin, colors.line, shape)
                .selectable(selected = selected, onClick = onClick)
                .padding(
                    horizontal = if (dense) Spacing.sm else Spacing.md,
                    vertical = Spacing.sm,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) OnHero else colors.ink,
            maxLines = if (dense) 1 else Int.MAX_VALUE,
        )
    }
}

@ThemePreviews
@Composable
private fun ToeicChipPreview() {
    PreviewTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                ToneLabel(text = "Danh từ", tone = LilacTone)
                ToneLabel(text = "Sắp ra mắt", tone = PeachTone)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                ToeicFilterChip(text = "Tất cả", selected = true, onClick = {})
                ToeicFilterChip(text = "650+", selected = false, onClick = {})
            }
        }
    }
}
