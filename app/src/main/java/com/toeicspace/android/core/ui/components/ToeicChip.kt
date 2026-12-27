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
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.BrandGradientBrush
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.QuietFill
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.ToeicSpaceShapes

private val LabelPadding = 9.dp
private val LabelVerticalPadding = 3.dp

enum class ToeicChipStyle {
    /** Tags and benefits. */
    NEUTRAL,

    /** "Coming soon", "Sample data": something the user should not count on yet. */
    NOTICE,

    /** A category in sky blue, such as the Online study mode. */
    SKY,

    /** A category in coral, such as the Offline study mode. */
    BLUSH,
}

private val ToeicChipStyle.tone: TagTone
    @Composable @ReadOnlyComposable
    get() =
        when (this) {
            ToeicChipStyle.NEUTRAL -> TagTone(container = QuietFill, content = OceanicInk)
            ToeicChipStyle.NOTICE -> PeachTone
            ToeicChipStyle.SKY -> SkyTone
            ToeicChipStyle.BLUSH -> BlushTone
        }

/** [ToneLabel] in one of the named styles, with an optional emoji in front. */
@Composable
fun ToeicChip(
    text: String,
    modifier: Modifier = Modifier,
    emoji: String? = null,
    style: ToeicChipStyle = ToeicChipStyle.NEUTRAL,
) {
    ToneLabel(
        text = if (emoji != null) "$emoji $text" else text,
        tone = style.tone,
        modifier = modifier,
    )
}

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

/** Selectable chip of a filter row: the brand gradient when selected, an outlined card otherwise. */
@Composable
fun ToeicFilterChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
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
                .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) OnHero else colors.ink,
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
                ToeicChip(text = "Chuỗi ôn từ", emoji = "🔥")
                ToeicChip(text = "Sắp ra mắt", style = ToeicChipStyle.NOTICE)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                ToeicFilterChip(text = "Tất cả", selected = true, onClick = {})
                ToeicFilterChip(text = "650+", selected = false, onClick = {})
            }
        }
    }
}
