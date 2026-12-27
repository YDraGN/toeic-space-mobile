package com.toeicspace.android.feature.news.presentation.article

import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Constraints
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalReaderPaper
import com.toeicspace.android.core.ui.theme.PlayfairDisplay
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.news.domain.NewsParagraph

/** English words a learner can look up (letters, inner apostrophes and hyphens). */
private val WordPattern = Regex("[A-Za-z][A-Za-z'’-]*[A-Za-z]|[A-Za-z]")
private const val DROP_CAP_LINES = 2
private const val DROP_CAP_SCALE = 3.4f
private const val DROP_CAP_LEADING = 0.9f

/** Large letters and a large drop cap fight for the line, so the cap goes first. */
private const val DROP_CAP_MAX_FONT_SCALE = 1.3f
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

/** The first letter over two lines, the text beside it, then the rest at full width. */
@Composable
private fun DropCapText(
    text: AnnotatedString,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val capStyle =
        style.copy(
            fontFamily = PlayfairDisplay,
            fontWeight = FontWeight.SemiBold,
            fontSize = style.fontSize * DROP_CAP_SCALE,
            lineHeight = style.fontSize * DROP_CAP_SCALE * DROP_CAP_LEADING,
        )
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val cap = text.subSequence(0, 1)
        val rest = text.subSequence(1, text.length)
        val gap = with(LocalDensity.current) { Spacing.sm.roundToPx() }
        val split =
            remember(text, style, constraints.maxWidth) {
                val capWidth = measurer.measure(cap, capStyle).size.width
                val beside = (constraints.maxWidth - capWidth - gap).coerceAtLeast(1)
                val layout =
                    measurer.measure(rest, style, constraints = Constraints(maxWidth = beside))
                if (layout.lineCount <= DROP_CAP_LINES) {
                    rest.length
                } else {
                    layout.getLineEnd(DROP_CAP_LINES - 1)
                }
            }
        Column {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(text = cap, style = capStyle)
                MarkedText(text = rest.subSequence(0, split), style = style)
            }
            if (split < rest.length) {
                MarkedText(text = rest.subSequence(split, rest.length), style = style)
            }
        }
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
