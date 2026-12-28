package com.toeicspace.android.feature.news.presentation.article

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalReaderPaper
import com.toeicspace.android.core.ui.theme.ReaderPapers
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.news.domain.NewsReadingMode
import com.toeicspace.android.feature.news.domain.ReaderLook
import com.toeicspace.android.feature.news.domain.ReaderStyle
import com.toeicspace.android.feature.news.presentation.components.NewsPaperTheme
import com.toeicspace.android.feature.news.presentation.components.PaperSheet
import com.toeicspace.android.feature.news.presentation.components.labelRes
import com.toeicspace.android.feature.news.presentation.components.paperBody
import com.toeicspace.android.feature.news.presentation.components.paperHeadline

private const val SAMPLE_TITLE = "Old warehouse"
private const val SAMPLE_BODY = "Last spring, the harbour stood empty."
private const val SAMPLE_SIZE = 13

/**
 * "Kiểu báo": the paper, the language, its background and the size of the letters. The list of
 * articles is always bilingual with letters of one size, so it opens the sheet without a [mode] and
 * gets the paper and the background only.
 */
@Composable
internal fun ReaderStyleSheet(
    look: ReaderLook,
    onLookChange: (ReaderLook) -> Unit,
    onDismiss: () -> Unit,
    mode: NewsReadingMode? = null,
    onModeSelect: (NewsReadingMode) -> Unit = {},
) {
    PaperSheet(onDismiss = onDismiss) {
        SheetTitle(title = stringResource(R.string.news_title_style), onDismiss = onDismiss)
        ReaderStyleContent(look, mode, onLookChange, onModeSelect)
    }
}

/** Title of a paper sheet with its close button. */
@Composable
internal fun SheetTitle(
    title: String,
    onDismiss: () -> Unit,
) {
    val paper = LocalReaderPaper.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            style = paper.paperHeadline(SAMPLE_SIZE),
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        IconButton(onClick = onDismiss) {
            Icon(
                painter = painterResource(R.drawable.ic_x),
                contentDescription = stringResource(R.string.common_action_close),
                tint = paper.ink,
            )
        }
    }
}

@Composable
internal fun ColumnScope.ReaderStyleContent(
    look: ReaderLook,
    mode: NewsReadingMode?,
    onLookChange: (ReaderLook) -> Unit,
    onModeSelect: (NewsReadingMode) -> Unit,
) {
    val paper = LocalReaderPaper.current
    Row(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        ReaderStyle.entries.forEach { style ->
            StyleCard(
                style = style,
                isDark = paper.isDark,
                selected = look.style == style,
                onClick = { onLookChange(look.copy(style = style)) },
                modifier = Modifier.weight(1f),
            )
        }
    }
    if (mode != null) {
        SettingRow(label = stringResource(R.string.news_label_language)) {
            val description = stringResource(R.string.news_cd_mode)
            PaperSwitch(
                options = NewsReadingMode.entries,
                selected = mode,
                label = { stringResource(it.labelRes) },
                onSelect = onModeSelect,
                modifier =
                    Modifier
                        .testTag(TestTags.NEWS_MODE_SWITCH)
                        .semantics { contentDescription = description },
            )
        }
    }
    SettingRow(label = stringResource(R.string.news_label_background)) {
        PaperSwitch(
            options = listOf(false, true),
            selected = paper.isDark,
            label = {
                stringResource(
                    if (it) R.string.news_background_dark else R.string.news_background_light,
                )
            },
            iconRes = { if (it) R.drawable.ic_moon else R.drawable.ic_sun },
            onSelect = { onLookChange(look.copy(isDark = it)) },
        )
    }
    // The size only changes the text of an article, so the list of articles does not offer it.
    if (mode != null) FontSizeRow(look = look, onLookChange = onLookChange)
}

@Composable
private fun FontSizeRow(
    look: ReaderLook,
    onLookChange: (ReaderLook) -> Unit,
) {
    val paper = LocalReaderPaper.current
    SettingRow(label = stringResource(R.string.news_label_font_size)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepButton(
                iconRes = R.drawable.ic_minus,
                description = stringResource(R.string.news_cd_font_smaller),
                enabled = look.fontSize > ReaderLook.MIN_FONT_SIZE,
                onClick = { onLookChange(look.resized(-1)) },
            )
            Text(
                text = stringResource(R.string.news_label_percent, look.fontPercent),
                style = MaterialTheme.typography.titleMedium,
                color = paper.ink,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            StepButton(
                iconRes = R.drawable.ic_plus,
                description = stringResource(R.string.news_cd_font_larger),
                enabled = look.fontSize < ReaderLook.MAX_FONT_SIZE,
                onClick = { onLookChange(look.resized(1)) },
            )
        }
    }
}

internal val NewsReadingMode.labelRes: Int
    get() =
        when (this) {
            NewsReadingMode.ENGLISH -> R.string.news_mode_english
            NewsReadingMode.BILINGUAL -> R.string.news_mode_bilingual
            NewsReadingMode.VIETNAMESE -> R.string.news_mode_vietnamese
        }

/** A sample of the paper; the picked one has the blue frame. */
@Composable
private fun StyleCard(
    style: ReaderStyle,
    isDark: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val current = LocalReaderPaper.current
    val sample = ReaderPapers.of(isClassic = style == ReaderStyle.CLASSIC, isDark = isDark)
    Column(
        modifier = modifier.selectable(selected = selected, role = Role.RadioButton) { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = sample.background,
            border =
                BorderStroke(
                    if (selected) Dimens.strokeThin else Dimens.borderHairline,
                    if (selected) current.mark else current.ink,
                ),
        ) {
            Column(
                modifier =
                    Modifier.fillMaxWidth().padding(Spacing.smd).clearAndSetSemantics {},
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = SAMPLE_TITLE,
                    style =
                        sample.paperHeadline(SAMPLE_SIZE).copy(
                            fontSize = MaterialTheme.typography.titleMedium.fontSize,
                            lineHeight = MaterialTheme.typography.titleMedium.lineHeight,
                        ),
                )
                Text(text = SAMPLE_BODY, style = sample.paperBody(SAMPLE_SIZE))
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            if (selected) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = current.ink,
                    modifier = Modifier.size(Spacing.md),
                )
            }
            Text(
                text =
                    stringResource(
                        when (style) {
                            ReaderStyle.CLASSIC -> R.string.news_style_classic
                            ReaderStyle.MODERN -> R.string.news_style_modern
                        },
                    ),
                style = MaterialTheme.typography.titleSmall,
                color = current.ink,
            )
        }
    }
}

@Composable
private fun SettingRow(
    label: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = LocalReaderPaper.current.ink,
        )
        content()
    }
}

@Composable
private fun <T> PaperSwitch(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    iconRes: ((T) -> Int)? = null,
) {
    val paper = LocalReaderPaper.current
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .border(Dimens.borderHairline, paper.ink, MaterialTheme.shapes.small)
                .padding(Spacing.xs)
                .selectableGroup(),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Row(
                modifier =
                    Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(if (isSelected) paper.ink else paper.sheet)
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = { onSelect(option) },
                        ).padding(horizontal = Spacing.xs, vertical = Spacing.smd),
                horizontalArrangement =
                    Arrangement.spacedBy(Spacing.sm, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val color = if (isSelected) paper.sheet else paper.ink
                iconRes?.let {
                    Icon(
                        painter = painterResource(it(option)),
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(Dimens.iconSm),
                    )
                }
                Text(
                    text = label(option),
                    style = MaterialTheme.typography.labelLarge,
                    color = color,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun StepButton(
    iconRes: Int,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val paper = LocalReaderPaper.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        color = paper.sheet,
        border = BorderStroke(Dimens.borderHairline, if (enabled) paper.ink else paper.rule),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            tint = if (enabled) paper.ink else paper.inkSoft,
            modifier = Modifier.padding(Spacing.smd).size(Dimens.iconSm),
        )
    }
}

@Preview(widthDp = 360)
@Preview(widthDp = 320, fontScale = 2f)
@Composable
private fun ReaderStylePreview() {
    NewsPaperTheme(look = ReaderLook()) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            ReaderStyleContent(ReaderLook(), NewsReadingMode.BILINGUAL, {}, {})
        }
    }
}
