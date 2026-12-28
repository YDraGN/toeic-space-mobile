package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.toeicspace.android.core.ui.theme.BrandGradientBrush
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.PearlEdge
import com.toeicspace.android.core.ui.theme.PearlLight
import com.toeicspace.android.core.ui.theme.PearlMid
import com.toeicspace.android.core.ui.theme.Spacing

private val BarHeight = 16.dp

/** The pearl is a little taller than the bar it rides on. */
private val PearlOverhang = 6.dp
private const val PEARL_MID_STOP = 0.38f

/**
 * Progress as a pearl rolling along an outlined track. [progress] goes from 0 to 1; [brush] colors
 * the part already covered.
 */
@Composable
fun ToeicProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    brush: Brush = BrandGradientBrush,
    height: Dp = BarHeight,
) {
    val colors = LocalToeicColors.current
    // NaN (0 of 0) would make the canvas throw.
    val value = if (progress.isNaN()) 0f else progress.coerceIn(0f, 1f)
    Spacer(
        modifier =
            modifier
                .fillMaxWidth()
                .height(height + PearlOverhang)
                .semantics { progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f) }
                .drawBehind {
                    val stroke = Dimens.strokeThin.toPx()
                    val barHeight = height.toPx()
                    val top = (size.height - barHeight) / 2
                    val bar = Size(size.width, barHeight)
                    val radius = CornerRadius(barHeight / 2)
                    val knob = size.height / 2
                    val knobX = knob + (size.width - knob * 2) * value

                    drawRoundRect(colors.tint, Offset(0f, top), bar, radius)
                    drawRoundRect(brush, Offset(0f, top), Size(knobX, barHeight), radius)
                    drawRoundRect(
                        color = colors.line,
                        topLeft = Offset(stroke / 2, top + stroke / 2),
                        size = Size(bar.width - stroke, barHeight - stroke),
                        cornerRadius = radius,
                        style = Stroke(stroke),
                    )
                    val center = Offset(knobX, size.height / 2)
                    drawCircle(
                        brush =
                            Brush.radialGradient(
                                0f to PearlLight,
                                PEARL_MID_STOP to PearlMid,
                                1f to PearlEdge,
                                center = center - Offset(knob / 3, knob / 3),
                                radius = knob * 1.4f,
                            ),
                        radius = knob - stroke / 2,
                        center = center,
                    )
                    drawCircle(colors.line, knob - stroke / 2, center, style = Stroke(stroke))
                },
    )
}

@ThemePreviews
@Composable
private fun ToeicProgressBarPreview() {
    PreviewTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            ToeicProgressBar(progress = 0f)
            ToeicProgressBar(progress = 0.42f)
            ToeicProgressBar(progress = 1f)
        }
    }
}
