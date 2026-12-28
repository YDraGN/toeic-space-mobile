package com.toeicspace.android.feature.news.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.BrandLogo
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.BeVietnamPro
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalReaderPaper
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.Lora
import com.toeicspace.android.core.ui.theme.PlayfairDisplay
import com.toeicspace.android.core.ui.theme.ReaderPaper
import com.toeicspace.android.core.ui.theme.ReaderPapers
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.news.domain.ReaderLook
import com.toeicspace.android.feature.news.domain.ReaderStyle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val HEADLINE_SCALE = 1.9f
private const val HEADLINE_LEADING = 1.2f
private const val BODY_LEADING = 1.65f
private const val THICK_RULE = 3
private val PaperDateFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy", Locale.forLanguageTag("vi"))

/** "Thứ Bảy, 26/12/2026", as printed under the masthead. */
internal fun paperDate(date: LocalDate): String =
    PaperDateFormat.format(date).replaceFirstChar { it.titlecase(Locale.forLanguageTag("vi")) }

/**
 * Everything of the news section sits on a [ReaderPaper]. The app theme inside follows the paper,
 * so shared parts (errors, loading, chips) stay readable when the reader is dark and the app is not.
 */
@Composable
internal fun NewsPaperTheme(
    look: ReaderLook,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isDark = look.isDark ?: LocalToeicColors.current.isDark
    val paper = ReaderPapers.of(isClassic = look.style == ReaderStyle.CLASSIC, isDark = isDark)
    ToeicSpaceTheme(darkTheme = isDark) {
        CompositionLocalProvider(LocalReaderPaper provides paper) {
            Surface(
                modifier = modifier,
                color = paper.background,
                contentColor = paper.ink,
                content = content,
            )
        }
    }
}

/** Headline of an article: Playfair on newsprint, the app's own body font on the modern page. */
internal fun ReaderPaper.paperHeadline(size: Int): TextStyle =
    TextStyle(
        fontFamily = if (isClassic) PlayfairDisplay else BeVietnamPro,
        fontWeight = if (isClassic) FontWeight.SemiBold else FontWeight.Bold,
        fontSize = (size * HEADLINE_SCALE).sp,
        lineHeight = (size * HEADLINE_SCALE * HEADLINE_LEADING).sp,
        color = ink,
    )

internal fun ReaderPaper.paperBody(size: Int): TextStyle =
    TextStyle(
        fontFamily = if (isClassic) Lora else BeVietnamPro,
        fontWeight = FontWeight.Normal,
        fontSize = size.sp,
        lineHeight = (size * BODY_LEADING).sp,
        color = ink,
    )

/**
 * Back at the start and the word book at the end, the logo in the space between; the page's own
 * [trailing] keys stand before the word book. On a tablet the bar keeps clear of the edges.
 */
@Composable
internal fun PaperTopBar(
    onBackClick: () -> Unit,
    onLibraryClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    val paper = LocalReaderPaper.current
    val side = if (currentWindowWidth().isAtLeastMedium) Spacing.md else Spacing.sm
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = side, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBackClick) {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_left),
                contentDescription = stringResource(R.string.common_action_back),
                tint = paper.ink,
            )
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) { BrandLogo() }
        trailing()
        IconButton(onClick = onLibraryClick) {
            Icon(
                painter = painterResource(R.drawable.ic_book_marked),
                contentDescription = stringResource(R.string.library_title),
                tint = paper.ink,
            )
        }
    }
}

@Composable
internal fun PaperRule(
    modifier: Modifier = Modifier,
    isThick: Boolean = false,
) {
    val width = if (isThick) Dimens.borderHairline * THICK_RULE else Dimens.borderHairline
    HorizontalDivider(modifier = modifier, thickness = width, color = LocalReaderPaper.current.rule)
}

/** The line between two rules under the masthead: the date, the level, the reading time. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MetaStrip(
    items: List<String>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        PaperRule(isThick = true)
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            items.forEach {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelMedium,
                    color = LocalReaderPaper.current.ink,
                )
            }
        }
        PaperRule()
    }
}

/** A square ink button; [isFilled] for the main action. */
@Composable
internal fun PaperButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFilled: Boolean = false,
    enabled: Boolean = true,
    iconRes: Int? = null,
) {
    val paper = LocalReaderPaper.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = if (isFilled) paper.ink else paper.sheet,
        contentColor = if (isFilled) paper.sheet else paper.ink,
        border = BorderStroke(Dimens.strokeThin, paper.ink),
    ) {
        Row(
            modifier =
                Modifier
                    .heightIn(min = Dimens.buttonHeight)
                    .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            iconRes?.let {
                Icon(
                    painter = painterResource(it),
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSm),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** A choice of a filter row, ink on paper. */
@Composable
internal fun PaperChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val paper = LocalReaderPaper.current
    Surface(
        modifier = Modifier.selectable(selected = selected, role = Role.Tab, onClick = onClick),
        shape = MaterialTheme.shapes.extraSmall,
        color = if (selected) paper.ink else paper.background,
        contentColor = if (selected) paper.background else paper.ink,
        border = BorderStroke(Dimens.borderHairline, paper.ink),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.smd),
        )
    }
}

/** A bottom sheet of the same paper: a title, a way out, then [content]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PaperSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val paper = LocalReaderPaper.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = paper.sheet,
        contentColor = paper.ink,
        dragHandle = null,
        modifier = modifier,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
            content = content,
        )
    }
}

@Preview(widthDp = 360)
@Composable
private fun PaperPartsPreview() {
    Column {
        listOf(false, true).forEach { isDark ->
            ReaderStyle.entries.forEach { style ->
                NewsPaperTheme(look = ReaderLook(style = style, isDark = isDark)) {
                    Column(
                        modifier = Modifier.padding(Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
                    ) {
                        MetaStrip(items = listOf("Thứ Bảy, 26/12/2026", "TOEIC 650", "6 phút đọc"))
                        Text(
                            text = "Old warehouse becomes a market",
                            style = LocalReaderPaper.current.paperHeadline(17),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            PaperButton(text = "Lưu vào sổ từ", onClick = {}, isFilled = true)
                            PaperButton(text = "Đã biết", onClick = {})
                        }
                    }
                }
            }
        }
    }
}
