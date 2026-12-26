package com.toeicspace.android.core.ui.markdown

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.QuietFill
import com.toeicspace.android.core.ui.theme.SecondaryButtonContent
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme

private val QuoteBarWidth = 3.dp
private val MarkerWidth = 22.dp

/** Markdown as a column of blocks; web addresses in it can be tapped. */
@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    keepLineBreaks: Boolean = false,
) {
    val blocks =
        remember(markdown, keepLineBreaks) { parseMarkdown(markdown, keepLineBreaks) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        blocks.forEach { block -> MarkdownBlockView(block) }
    }
}

@Composable
private fun MarkdownBlockView(block: MarkdownBlock) {
    when (block) {
        is MarkdownBlock.Heading ->
            Text(
                text = block.text.toStyledText(),
                style =
                    when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge
                        2 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleSmall
                    },
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = Spacing.xs).semantics { heading() },
            )
        is MarkdownBlock.Paragraph -> ReadingText(block.text)
        is MarkdownBlock.ListItem ->
            Row {
                Text(
                    text = block.marker,
                    style = AppTextStyles.ReadingBody,
                    color = SecondaryButtonContent,
                    modifier = Modifier.width(MarkerWidth),
                )
                ReadingText(block.text, modifier = Modifier.weight(1f))
            }
        is MarkdownBlock.Quote ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(QuietFill),
            ) {
                // Intrinsic height lets the bar follow the quote, however many lines it takes.
                Box(
                    modifier =
                        Modifier
                            .width(QuoteBarWidth)
                            .fillMaxHeight()
                            .background(LilacTone.content),
                )
                ReadingText(
                    block.text,
                    modifier = Modifier.padding(horizontal = Spacing.smd, vertical = Spacing.sm),
                )
            }
    }
}

@Composable
private fun ReadingText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.toStyledText(),
        style = AppTextStyles.ReadingBody,
        color = InkSoft,
        modifier = modifier,
    )
}

@Composable
private fun String.toStyledText(): AnnotatedString {
    val linkColor = SecondaryButtonContent
    val codeBackground = QuietFill
    // Unset fields of the default style, so the Text's own color shows through.
    val plain = TextStyle.Default
    return remember(this) {
        buildAnnotatedString {
            parseInline(this@toStyledText).forEach { span ->
                val style =
                    SpanStyle(
                        fontWeight = if (span.bold) FontWeight.Bold else null,
                        fontStyle = if (span.italic) FontStyle.Italic else null,
                        fontFamily = if (span.code) FontFamily.Monospace else null,
                        background = if (span.code) codeBackground else plain.background,
                        color = if (span.link) linkColor else plain.color,
                        textDecoration = if (span.link) TextDecoration.Underline else null,
                    )
                if (span.url != null) {
                    withLink(LinkAnnotation.Url(span.url, TextLinkStyles(style))) {
                        append(span.text)
                    }
                } else {
                    withStyle(style) { append(span.text) }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun MarkdownTextPreview() {
    ToeicSpaceTheme {
        MarkdownText("## Tuần 3\n\nHọc **Part 5** tại https://toeicspace.vn\n\n- Từ loại\n- Thì")
    }
}
