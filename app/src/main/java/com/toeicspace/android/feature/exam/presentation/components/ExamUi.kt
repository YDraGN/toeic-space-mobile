package com.toeicspace.android.feature.exam.presentation.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CoralBadge
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.JournalPaper
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.PearlPaper
import com.toeicspace.android.core.ui.theme.PlayfairDisplay
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.softShadow
import com.toeicspace.android.feature.exam.domain.ToeicParts

private val RuleSpacing = 28.dp
private val RuleTop = 44.dp
private val RuleStroke = 1.dp
private val MarginLineX = 28.dp
private val MarginStroke = 1.5.dp
private const val RULE_ALPHA = 0.12f
private const val MARGIN_ALPHA = 0.5f

/**
 * An exam sheet: cream paper with faint ink rules and a coral margin, like the vocabulary
 * notebook. [ruled] = false gives the plain journal page for long passages.
 */
@Composable
internal fun ExamPaper(
    modifier: Modifier = Modifier,
    ruled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    val ruleColor = InkSoft.copy(alpha = RULE_ALPHA)
    val marginColor = CoralBadge.copy(alpha = MARGIN_ALPHA)
    Surface(
        modifier = modifier.softShadow(shape, elevation = 6.dp),
        shape = shape,
        color = if (ruled) PearlPaper else JournalPaper,
        border = BorderStroke(Dimens.borderHairline, CardBorder),
    ) {
        Box(
            modifier =
                Modifier.drawBehind {
                    if (!ruled) return@drawBehind
                    val step = RuleSpacing.toPx()
                    var y = RuleTop.toPx()
                    while (y < size.height) {
                        drawLine(ruleColor, Offset(0f, y), Offset(size.width, y), RuleStroke.toPx())
                        y += step
                    }
                    val x = MarginLineX.toPx()
                    drawLine(
                        marginColor,
                        Offset(x, 0f),
                        Offset(x, size.height),
                        MarginStroke.toPx(),
                    )
                },
            content = content,
        )
    }
}

/** Inner padding of [ExamPaper] content: clears the margin line on the left. */
internal val PaperPadding =
    Modifier.padding(
        start = MarginLineX + Spacing.smd,
        end = Spacing.md,
        top = Spacing.md,
        bottom = Spacing.md,
    )

/** Corners cut in two steps, the pixel look of the dictation game's badges. */
internal val PixelShape: Shape =
    GenericShape { size, _ ->
        val s = minOf(size.width, size.height) * PIXEL_STEP_FRACTION
        val w = size.width
        val h = size.height
        moveTo(2 * s, 0f)
        lineTo(w - 2 * s, 0f)
        lineTo(w - 2 * s, s)
        lineTo(w - s, s)
        lineTo(w - s, 2 * s)
        lineTo(w, 2 * s)
        lineTo(w, h - 2 * s)
        lineTo(w - s, h - 2 * s)
        lineTo(w - s, h - s)
        lineTo(w - 2 * s, h - s)
        lineTo(w - 2 * s, h)
        lineTo(2 * s, h)
        lineTo(2 * s, h - s)
        lineTo(s, h - s)
        lineTo(s, h - 2 * s)
        lineTo(0f, h - 2 * s)
        lineTo(0f, 2 * s)
        lineTo(s, 2 * s)
        lineTo(s, s)
        lineTo(2 * s, s)
        close()
    }

/** One corner step as a share of the shorter side. */
private const val PIXEL_STEP_FRACTION = 0.12f

private val PixelFont = FontFamily.Monospace

/** Score or progress badge in the pixel style: monospace digits on a cut-corner block. */
@Composable
internal fun PixelBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: TagTone = SkyTone,
    large: Boolean = false,
) {
    val typography = MaterialTheme.typography
    Box(
        modifier =
            modifier
                .background(tone.container, PixelShape)
                .padding(
                    horizontal = if (large) Spacing.md else Spacing.sm,
                    vertical = if (large) Spacing.sm else 2.dp,
                ),
    ) {
        Text(
            text = text,
            style =
                TextStyle(
                    fontFamily = PixelFont,
                    fontWeight = FontWeight.Bold,
                    fontSize =
                        (if (large) typography.headlineMedium else typography.labelMedium)
                            .fontSize,
                ),
            color = tone.content,
        )
    }
}

/** Progress as a row of square blocks (pixel accent). */
@Composable
internal fun PixelProgress(
    percent: Int,
    modifier: Modifier = Modifier,
    color: Color = SkyTone.content,
    blocks: Int = 10,
) {
    val filled = (percent.coerceIn(0, 100) * blocks + 50) / 100
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(blocks) { index ->
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .height(6.dp)
                        .background(
                            if (index <
                                filled
                            ) {
                                color
                            } else {
                                color.copy(alpha = EMPTY_BLOCK_ALPHA)
                            },
                        ),
            )
        }
    }
}

private const val EMPTY_BLOCK_ALPHA = 0.16f

/** Listening parts are sky, reading parts are blush (the web's blue / rose mapping). */
internal fun partTone(part: Int): TagTone = if (ToeicParts.isListening(part)) SkyTone else BlushTone

@StringRes
internal fun partNameRes(part: Int): Int =
    when (part) {
        1 -> R.string.exam_part_1
        2 -> R.string.exam_part_2
        3 -> R.string.exam_part_3
        4 -> R.string.exam_part_4
        5 -> R.string.exam_part_5
        6 -> R.string.exam_part_6
        else -> R.string.exam_part_7
    }

/** "Part 5 · Điền vào câu" pill. */
@Composable
internal fun PartLabel(
    part: Int,
    modifier: Modifier = Modifier,
    showName: Boolean = true,
) {
    val tone = partTone(part)
    val text =
        if (showName) {
            stringResource(R.string.exam_label_part_named, part, stringResource(partNameRes(part)))
        } else {
            stringResource(R.string.exam_label_part, part)
        }
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = tone.content,
        modifier =
            modifier
                .background(tone.container, MaterialTheme.shapes.extraSmall)
                .padding(horizontal = Spacing.sm, vertical = 2.dp),
    )
}

/** Playfair heading for exam pages. */
@Composable
internal fun examHeadingStyle(): TextStyle =
    MaterialTheme.typography.titleLarge.copy(
        fontFamily = PlayfairDisplay,
        fontWeight = FontWeight.SemiBold,
        color = OceanicInk,
    )

private val HtmlTag = Regex("<[a-zA-Z/!][^>]*>")

/**
 * Content from the bank is plain text or simple HTML (`docs/CONTENT_FORMAT.md`): HTML goes
 * through the platform parser (no scripts, links are inert text), plain text keeps its line breaks.
 * Studychill markdown `**bold**` / `*italic*` is mapped to tags first.
 */
internal fun richText(value: String): AnnotatedString {
    val markdown =
        value
            .replace(Regex("\\*\\*(.+?)\\*\\*"), "<b>$1</b>")
            .replace(Regex("(?<![*\\w])\\*(?!\\s)([^*\\n]+?)\\*(?![*\\w])"), "<i>$1</i>")
    val html = if (HtmlTag.containsMatchIn(markdown)) markdown else markdown.replace("\n", "<br>")
    return AnnotatedString.fromHtml(html.trim())
}

/** One-line plain text of rich content (options, titles). */
internal fun plainText(value: String): String =
    richText(value).text.replace(Regex("\\s+"), " ").trim()
