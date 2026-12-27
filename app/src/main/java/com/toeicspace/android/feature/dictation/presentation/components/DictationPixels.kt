package com.toeicspace.android.feature.dictation.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.SeaTurquoise
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SubtleBorder
import com.toeicspace.android.core.ui.theme.SunlitGold
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import kotlin.math.roundToInt

// Light pixel-game accents for the dictation game, drawn in Compose (no image assets): stepped
// corners, pixel stars and a segmented progress bar, on top of the notebook pages.

/**
 * A rectangle whose corners are cut in [steps] stair steps of [step], like an 8-bit button.
 * Works with `background`, `border` and `clip`.
 */
class PixelShape(
    private val step: Dp = 4.dp,
    private val steps: Int = 2,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val s = with(density) { step.toPx() }
        val w = size.width
        val h = size.height
        val path =
            Path().apply {
                moveTo(s * steps, 0f)
                lineTo(w - s * steps, 0f)
                for (i in 1..steps) {
                    lineTo(w - s * (steps - i + 1), s * (i - 1))
                    lineTo(w - s * (steps - i + 1), s * i)
                    lineTo(w - s * (steps - i), s * i)
                }
                lineTo(w, h - s * steps)
                for (i in 1..steps) {
                    lineTo(w - s * (i - 1), h - s * (steps - i + 1))
                    lineTo(w - s * i, h - s * (steps - i + 1))
                    lineTo(w - s * i, h - s * (steps - i))
                }
                lineTo(s * steps, h)
                for (i in 1..steps) {
                    lineTo(s * (steps - i + 1), h - s * (i - 1))
                    lineTo(s * (steps - i + 1), h - s * i)
                    lineTo(s * (steps - i), h - s * i)
                }
                lineTo(0f, s * steps)
                for (i in 1..steps) {
                    lineTo(s * (i - 1), s * (steps - i + 1))
                    lineTo(s * i, s * (steps - i + 1))
                    lineTo(s * i, s * (steps - i))
                }
                close()
            }
        return Outline.Generic(path)
    }
}

/** A 7×7 pixel star; `X` cells are drawn. */
private val StarCells =
    listOf(
        "...X...",
        "..XXX..",
        "XXXXXXX",
        ".XXXXX.",
        "..XXX..",
        ".XX.XX.",
        "XX...XX",
    )

@Composable
fun PixelStar(
    filled: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    color: Color = SunlitGold,
    emptyColor: Color = SubtleBorder,
) {
    Canvas(modifier = modifier.size(size)) {
        val cell = this.size.width / StarCells.size
        StarCells.forEachIndexed { row, line ->
            line.forEachIndexed { col, c ->
                if (c == 'X') {
                    drawRect(
                        color = if (filled) color else emptyColor,
                        topLeft = Offset(col * cell, row * cell),
                        // A hair wider, so neighbouring cells never show a seam.
                        size = Size(cell + 0.5f, cell + 0.5f),
                    )
                }
            }
        }
    }
}

/** [count] of 3 stars, read out as "2 trên 3 sao". */
@Composable
fun PixelStars(
    count: Int,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    max: Int = 3,
) {
    val description = stringResource(R.string.dictation_cd_stars, count)
    Row(
        modifier = modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(size / 4),
    ) {
        repeat(max) { i -> PixelStar(filled = i < count, size = size) }
    }
}

/**
 * Progress in square blocks, like a game's health bar: [done] of [total], drawn with at most
 * [maxSegments] blocks so long stages still fit.
 */
@Composable
fun PixelProgressBar(
    done: Int,
    total: Int,
    modifier: Modifier = Modifier,
    maxSegments: Int = 20,
    height: Dp = 10.dp,
    filledColor: Color = SeaTurquoise,
    emptyColor: Color = SubtleBorder,
) {
    val segments = total.coerceIn(1, maxSegments)
    val filled =
        if (total <= 0) {
            0
        } else {
            (done.toFloat() / total * segments).roundToInt().coerceIn(0, segments)
        }
    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        val gap = 2.dp.toPx()
        val w = (size.width - gap * (segments - 1)) / segments
        repeat(segments) { i ->
            drawRect(
                color = if (i < filled) filledColor else emptyColor,
                topLeft = Offset(i * (w + gap), 0f),
                size = Size(w, size.height),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF8E8)
@Composable
private fun DictationPixelsPreview() {
    ToeicSpaceTheme {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            PixelStars(count = 2, size = 24.dp)
            PixelProgressBar(done = 7, total = 28)
            Text(text = "7/28", style = AppTextStyles.Caption, color = InkSoft)
        }
    }
}
