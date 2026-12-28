package com.toeicspace.android.feature.news.presentation.article

import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalReaderPaper
import com.toeicspace.android.core.ui.theme.PlayfairDisplay
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.news.domain.NewsParagraph
import kotlin.math.roundToInt

/** English words a learner can look up (letters, inner apostrophes and hyphens). */
private val WordPattern = Regex("[A-Za-z][A-Za-z'’-]*[A-Za-z]|[A-Za-z]")
private const val DROP_CAP_LINES = 2

/** How tall a capital is at font size 1: Playfair Display for the drop cap, Lora for the text. */
private const val CAP_FONT_CAPITAL = 0.708f
private const val BODY_FONT_CAPITAL = 0.7f

/** Large letters and a large drop cap fight for the line, so the cap goes first. */
private const val DROP_CAP_MAX_FONT_SCALE = 1.3f
private const val LINE_SAMPLE = "H\nH"
private const val MARK_TAG = "mark"

/** A paragraph whose words can be tapped; the ones worth learning carry a dotted line. */
@Composable
internal fun ArticleParagraph(
    paragraph: NewsParagraph,
    style: TextStyle,
    markedWords: Set<String>,
    onWordClick: (word: String, sentence: String) -> Unit,
    modifier: Modifier = Modifier,
    withDropCap: Boolean = false,
) {
    val paper = LocalReaderPaper.current
    val onWord by rememberUpdatedState(onWordClick)
    val text =
        remember(paragraph, markedWords, paper) {
            val pressed = SpanStyle(background = paper.mark.copy(alpha = 0.2f))
            paragraph.tappableText(
                styles = TextLinkStyles(style = SpanStyle(), pressedStyle = pressed),
                markedWords = markedWords,
                onWordClick = { word, sentence -> onWord(word, sentence) },
            )
        }
    val canDropCap =
        withDropCap &&
            text.firstOrNull()?.isLetter() == true &&
            LocalDensity.current.fontScale <= DROP_CAP_MAX_FONT_SCALE &&
            !isTouchExplorationOn()
    if (canDropCap) {
        DropCapText(text = text, style = style, modifier = modifier)
    } else {
        MarkedText(text = text, style = style, modifier = modifier)
    }
}

/** A cut-off first letter would be read out as "L, ast", so TalkBack gets the plain paragraph. */
@Composable
private fun isTouchExplorationOn(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled ==
            true
    }
}

/**
 * The first letter over exactly [DROP_CAP_LINES] lines, the text beside it, then the rest at full
 * width. The letter's top is level with the capitals of the first line and it stands on the last
 * of those lines. A paragraph too short to fill them keeps a plain first letter.
 */
@Composable
private fun DropCapText(
    text: AnnotatedString,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val fit =
            remember(text, style, density, constraints.maxWidth) {
                fitDropCap(measurer, density, text, style, constraints.maxWidth)
            }
        if (fit == null) {
            MarkedText(text = text, style = style)
            return@BoxWithConstraints
        }
        Column {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                modifier = Modifier.height(with(density) { fit.height.toDp() }),
            ) {
                Text(
                    text = text.subSequence(0, 1),
                    style = fit.style,
                    softWrap = false,
                    modifier = Modifier.standingOn(fit.baseline, fit.height),
                )
                MarkedText(text = text.subSequence(1, fit.end), style = style)
            }
            if (fit.end < text.length) {
                MarkedText(text = text.subSequence(fit.end, text.length), style = style)
            }
        }
    }
}

/**
 * [style] of the letter, the [baseline] it stands on, the [height] of the lines it takes, line
 * spacing included, and the [end] of the text on those lines.
 */
private class DropCapFit(
    val style: TextStyle,
    val baseline: Float,
    val height: Float,
    val end: Int,
)

/** Null when the text beside the letter does not fill the lines. */
private fun fitDropCap(
    measurer: TextMeasurer,
    density: Density,
    text: AnnotatedString,
    style: TextStyle,
    maxWidth: Int,
): DropCapFit? =
    with(density) {
        // Every line is as far from the next, however wide the text is.
        val lines = measurer.measure(LINE_SAMPLE, style)
        val lineStep = lines.getLineBaseline(1) - lines.getLineBaseline(0)
        val capital = lineStep * (DROP_CAP_LINES - 1) + style.fontSize.toPx() * BODY_FONT_CAPITAL
        val capStyle =
            style.copy(
                fontFamily = PlayfairDisplay,
                fontWeight = FontWeight.SemiBold,
                fontSize = (capital / CAP_FONT_CAPITAL).toSp(),
                lineHeight = TextUnit.Unspecified,
            )
        val capWidth = measurer.measure(text.subSequence(0, 1), capStyle).size.width
        val beside = (maxWidth - capWidth - Spacing.sm.roundToPx()).coerceAtLeast(1)
        val layout =
            measurer.measure(
                text.subSequence(1, text.length),
                style,
                constraints = Constraints(maxWidth = beside),
            )
        if (layout.lineCount < DROP_CAP_LINES) return@with null
        DropCapFit(
            style = capStyle,
            baseline = layout.getLineBaseline(DROP_CAP_LINES - 1),
            height = lineStep * DROP_CAP_LINES,
            end = 1 + layout.getLineEnd(DROP_CAP_LINES - 1),
        )
    }

/** Puts the text's baseline at [baseline] in a box of [height], whatever room its font asks for. */
private fun Modifier.standingOn(
    baseline: Float,
    height: Float,
) = layout { measurable, _ ->
    val placeable = measurable.measure(Constraints())
    layout(placeable.width, height.roundToInt()) {
        placeable.place(0, baseline.roundToInt() - placeable[FirstBaseline])
    }
}

/** Text with a dotted line under the ranges tagged as words to learn. */
@Composable
private fun MarkedText(
    text: AnnotatedString,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    var layout by remember(text) { mutableStateOf<TextLayoutResult?>(null) }
    val color = LocalReaderPaper.current.mark
    Text(
        text = text,
        style = style,
        onTextLayout = { layout = it },
        modifier =
            modifier.drawBehind {
                val result = layout ?: return@drawBehind
                val stroke = Dimens.strokeThin.toPx()
                val dots = PathEffect.dashPathEffect(floatArrayOf(stroke, stroke))
                text.getStringAnnotations(MARK_TAG, 0, text.length).forEach { range ->
                    if (range.end > result.layoutInput.text.length) return@forEach
                    val first = result.getBoundingBox(range.start)
                    val last = result.getBoundingBox(range.end - 1)
                    val y =
                        result.getLineBaseline(result.getLineForOffset(range.start)) + stroke * 2
                    // A word broken over two lines is only marked where it starts.
                    val end =
                        if (last.top > first.top) {
                            result.getLineRight(result.getLineForOffset(range.start))
                        } else {
                            last.right
                        }
                    drawLine(
                        color = color,
                        start = Offset(first.left, y),
                        end = Offset(end, y),
                        strokeWidth = stroke,
                        pathEffect = dots,
                    )
                }
            },
    )
}

/** Every English word is a link; tapping it looks the word up with its sentence as context. */
private fun NewsParagraph.tappableText(
    styles: TextLinkStyles,
    markedWords: Set<String>,
    onWordClick: (word: String, sentence: String) -> Unit,
): AnnotatedString =
    buildAnnotatedString {
        sentences.forEachIndexed { index, sentence ->
            if (index > 0) append(' ')
            var cursor = 0
            WordPattern.findAll(sentence.text).forEach { match ->
                append(sentence.text.substring(cursor, match.range.first))
                val word = match.value
                val start = length
                withLink(
                    LinkAnnotation.Clickable(tag = word, styles = styles) {
                        onWordClick(word, sentence.text)
                    },
                ) { append(word) }
                if (word.lowercase() in markedWords) {
                    addStringAnnotation(MARK_TAG, word, start, length)
                }
                cursor = match.range.last + 1
            }
            append(sentence.text.substring(cursor))
        }
    }
