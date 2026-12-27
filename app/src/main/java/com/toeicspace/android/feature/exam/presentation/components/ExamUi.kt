package com.toeicspace.android.feature.exam.presentation.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.fromHtml
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.ToeicProgressBar
import com.toeicspace.android.core.ui.components.ToneLabel
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.feature.exam.domain.ToeicParts

/** A number or a short state on a pill of its [tone]. */
@Composable
internal fun ExamBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: TagTone = SkyTone,
) {
    ToneLabel(text = text, tone = tone, modifier = modifier)
}

/** Progress from 0 to 100 on the app's bar, filled with [color]. */
@Composable
internal fun ExamProgress(
    percent: Int,
    modifier: Modifier = Modifier,
    color: Color = SkyTone.content,
) {
    ToeicProgressBar(
        progress = percent.coerceIn(0, 100) / 100f,
        brush = SolidColor(color),
        modifier = modifier,
    )
}

/** Listening parts are sky, reading parts are blush (the web's blue / rose mapping). */
@Composable
@ReadOnlyComposable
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
                .background(tone.container, PillShape)
                .padding(horizontal = Spacing.smd, vertical = Spacing.xs),
    )
}

/** Heading of a card on the exam pages. */
@Composable
internal fun examHeadingStyle(): TextStyle =
    MaterialTheme.typography.headlineSmall.copy(color = OceanicInk)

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
