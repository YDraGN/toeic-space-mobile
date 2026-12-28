package com.toeicspace.android.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.toeicspace.android.core.ui.theme.BrandGradientBrush
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.PearlEdge
import com.toeicspace.android.core.ui.theme.PearlLight
import com.toeicspace.android.core.ui.theme.PearlMid
import com.toeicspace.android.core.ui.theme.Spacing
import kotlin.math.abs
import kotlin.math.min

private val TrackHeight = 16.dp
private val PearlSize = 26.dp
private val MiddleMarkWidth = 3.dp
private val MiddleMarkHeight = 24.dp
private const val PEARL_MID_STOP = 0.38f
private const val DISABLED_ALPHA = 0.5f

/**
 * [ToeicProgressBar] that can be moved: a pearl on an outlined track. With [fillsFromMiddle] the
 * color starts at a mark in the middle, for values that go both ways. A screen reader hears
 * [contentDescription] and [valueDescription].
 */
@Composable
fun ToeicSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    contentDescription: String,
    valueDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fillsFromMiddle: Boolean = false,
) {
    val span = valueRange.endInclusive - valueRange.start
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val state = remember(valueRange) { SliderState(value, trackRange = valueRange) }
    state.value = value
    Slider(
        state = state,
        onValueChange = onValueChange,
        enabled = enabled,
        thumb = { Pearl() },
        track = { Track(fraction = fraction, fillsFromMiddle = fillsFromMiddle) },
        modifier =
            modifier
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .semantics {
                    this.contentDescription = contentDescription
                    stateDescription = valueDescription
                },
    )
}

@Composable
private fun Track(
    fraction: Float,
    fillsFromMiddle: Boolean,
) {
    val colors = LocalToeicColors.current
    Canvas(modifier = Modifier.fillMaxWidth().height(TrackHeight)) {
        val stroke = Dimens.strokeThin.toPx()
        val radius = CornerRadius(size.height / 2)
        val track = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), radius)) }
        val origin = if (fillsFromMiddle) 0.5f else 0f
        clipPath(track) {
            drawRect(colors.tint)
            translate(left = size.width * min(origin, fraction)) {
                val width = size.width * abs(fraction - origin)
                if (width > 0f) drawRect(BrandGradientBrush, size = Size(width, size.height))
            }
        }
        drawRoundRect(
            color = colors.line,
            topLeft = Offset(stroke / 2, stroke / 2),
            size = Size(size.width - stroke, size.height - stroke),
            cornerRadius = radius,
            style = Stroke(stroke),
        )
        if (fillsFromMiddle) {
            val mark = Size(MiddleMarkWidth.toPx(), MiddleMarkHeight.toPx())
            drawRoundRect(
                color = colors.line,
                topLeft = Offset(center.x - mark.width / 2, center.y - mark.height / 2),
                size = mark,
                cornerRadius = CornerRadius(mark.width / 2),
            )
        }
    }
}

@Composable
private fun Pearl() {
    val line = LocalToeicColors.current.line
    Canvas(modifier = Modifier.size(PearlSize)) {
        val stroke = Dimens.strokeThin.toPx()
        val radius = size.width / 2
        drawCircle(
            brush =
                Brush.radialGradient(
                    0f to PearlLight,
                    PEARL_MID_STOP to PearlMid,
                    1f to PearlEdge,
                    center = center - Offset(radius / 3, radius / 3),
                    radius = radius * 1.4f,
                ),
            radius = radius - stroke / 2,
        )
        drawCircle(line, radius - stroke / 2, style = Stroke(stroke))
    }
}

@ThemePreviews
@Composable
private fun ToeicSliderPreview() {
    PreviewTheme {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            ToeicSlider(0.4f, {}, 0f..1f, "Phóng to", "40%")
            ToeicSlider(-60f, {}, -180f..180f, "Xoay", "-60 độ", fillsFromMiddle = true)
            ToeicSlider(60f, {}, -180f..180f, "Xoay", "60 độ", fillsFromMiddle = true)
            ToeicSlider(0.4f, {}, 0f..1f, "Phóng to", "40%", enabled = false)
        }
    }
}
