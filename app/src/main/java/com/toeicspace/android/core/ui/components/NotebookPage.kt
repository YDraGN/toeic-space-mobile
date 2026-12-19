package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CoralBadge
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.PearlPaper
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.core.ui.theme.softShadow

// The notebook page: faint ink rules and a coral margin, like the journal cards on Home.
private val RuleSpacing = 32.dp
private val DefaultRuleTop = 72.dp
private val MarginLineX = 28.dp
private val RuleStroke = 1.dp
private val MarginStroke = 1.5.dp
private const val RULE_ALPHA = 0.08f
private const val MARGIN_ALPHA = 0.55f

/** Content inset that keeps text right of the coral margin line. */
val NotebookMarginInset: Dp = 40.dp

/**
 * A cream notebook page: faint rules, a coral margin line and a soft shadow. Used by the
 * vocabulary flashcards and the grammar roadmap's lesson pages. [ruleTop] leaves the heading area
 * free of rules.
 */
@Composable
fun NotebookPage(
    modifier: Modifier = Modifier,
    ruleTop: Dp = DefaultRuleTop,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    val ruleColor = InkSoft.copy(alpha = RULE_ALPHA)
    val marginColor = CoralBadge.copy(alpha = MARGIN_ALPHA)
    Surface(
        modifier = modifier.softShadow(shape),
        shape = shape,
        color = PearlPaper,
        border = BorderStroke(Dimens.borderHairline, CardBorder),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val step = RuleSpacing.toPx()
                        var y = ruleTop.toPx()
                        while (y < size.height) {
                            drawLine(
                                color = ruleColor,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = RuleStroke.toPx(),
                            )
                            y += step
                        }
                        val x = MarginLineX.toPx()
                        drawLine(
                            color = marginColor,
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = MarginStroke.toPx(),
                        )
                    },
            content = content,
        )
    }
}

@Preview(widthDp = 360)
@Composable
private fun NotebookPagePreview() {
    ToeicSpaceTheme {
        NotebookPage(
            modifier = Modifier.padding(Spacing.md).size(width = 320.dp, height = 220.dp),
        ) {
            Text(
                text = "Ghi chú",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = NotebookMarginInset, top = Spacing.lg),
            )
        }
    }
}
