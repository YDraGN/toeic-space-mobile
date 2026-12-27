package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.MarkGreen
import com.toeicspace.android.core.ui.theme.MarkRed
import com.toeicspace.android.core.ui.theme.Spacing

private val StripHeight = 14.dp
private val SegmentGap = 3.dp
private val SegmentStroke = 1.5.dp
private val SegmentRadius = 4.dp

/** How much of its slot a segment that is not the current one leaves empty, top and bottom. */
private val RestInset = 2.dp

enum class SegmentMark {
    RIGHT,
    WRONG,
    CURRENT,
    TODO,
}

/** The questions of a round as one row of blocks: right, wrong, here and still to come. */
@Composable
fun SegmentStrip(
    marks: List<SegmentMark>,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalToeicColors.current
    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(StripHeight)
                .clearAndSetSemantics { this.contentDescription = contentDescription },
    ) {
        if (marks.isEmpty()) return@Canvas
        // Long rounds get narrow blocks, so the gap shrinks with them.
        val slot = size.width / marks.size
        val gap = minOf(SegmentGap.toPx(), slot / 3)
        val radius = CornerRadius(minOf(SegmentRadius.toPx(), (slot - gap) / 2))
        val stroke = minOf(SegmentStroke.toPx(), (slot - gap) / 4)
        marks.forEachIndexed { index, mark ->
            val inset = if (mark == SegmentMark.CURRENT) 0f else RestInset.toPx()
            val topLeft = Offset(index * slot + gap / 2, inset)
            val block = Size(slot - gap, size.height - inset * 2)
            val fill =
                when (mark) {
                    SegmentMark.RIGHT -> MarkGreen
                    SegmentMark.WRONG -> MarkRed
                    SegmentMark.CURRENT -> colors.ink
                    SegmentMark.TODO -> colors.card
                }
            drawRoundRect(fill, topLeft, block, radius)
            drawRoundRect(
                color = colors.line,
                topLeft = topLeft + Offset(stroke / 2, stroke / 2),
                size = Size(block.width - stroke, block.height - stroke),
                cornerRadius = radius,
                style = Stroke(stroke),
            )
        }
    }
}

@ThemePreviews
@Composable
private fun SegmentStripPreview() {
    PreviewTheme {
        SegmentStrip(
            marks =
                List(28) {
                    when {
                        it == 3 -> SegmentMark.WRONG
                        it < 6 -> SegmentMark.RIGHT
                        it == 6 -> SegmentMark.CURRENT
                        else -> SegmentMark.TODO
                    }
                },
            contentDescription = "Câu 7 trên 28",
            modifier = Modifier.padding(Spacing.md),
        )
    }
}
