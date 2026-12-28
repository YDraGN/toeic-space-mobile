package com.toeicspace.android.feature.studytools.presentation.timer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.theme.BrandBlue
import com.toeicspace.android.core.ui.theme.BrandPink
import com.toeicspace.android.core.ui.theme.BrandViolet
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.studytools.presentation.countdownText
import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private const val FULL_TURN = 360f
private const val TOP = -90f

/** Turns the gradient's seam away from the round start of the arc. */
private const val SEAM = 12f

private val TrackWidth = 26.dp
private val ArcWidth = 18.dp
private val KnobRadius = 13.dp

/** The mascot and the time leave this much of the ring's width free. */
private const val INNER_SHARE = 0.72f
private const val MASCOT_SHARE = 0.27f

/** The time left as a ring that empties, with the exact time inside. */
@Composable
internal fun TimerRing(
    left: Duration,
    total: Duration,
    isPaused: Boolean,
    isBreak: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val share = if (total > Duration.ZERO) (left / total).toFloat().coerceIn(0f, 1f) else 0f
    val line = CardBorder
    val track = SkyTone.container
    val face = CardSurface
    val arc =
        if (isPaused) {
            SolidColor(InkSoft)
        } else {
            Brush.sweepGradient(
                0f to BrandViolet,
                0.12f to lerp(BrandViolet, BrandPink, 0.8f),
                0.45f to BrandViolet,
                0.65f to BrandBlue,
                0.97f to BrandBlue,
                1f to BrandViolet,
            )
        }
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Dimens.strokeThin.toPx()
            val outer = this.size.minDimension / 2 - stroke / 2
            val inner = outer - TrackWidth.toPx()
            val middle = (outer + inner) / 2
            drawCircle(color = track, radius = outer)
            drawCircle(color = face, radius = inner)
            if (share > 0f) {
                rotate(TOP - SEAM) {
                    drawArc(
                        brush = arc,
                        startAngle = SEAM,
                        sweepAngle = share * FULL_TURN,
                        useCenter = false,
                        topLeft = center - Offset(middle, middle),
                        size = Size(middle * 2, middle * 2),
                        style = Stroke(width = ArcWidth.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
            drawCircle(color = line, radius = outer, style = Stroke(stroke))
            drawCircle(color = line, radius = inner, style = Stroke(stroke))
            val angle = Math.toRadians((TOP + share * FULL_TURN).toDouble())
            val knob = center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * middle
            drawCircle(color = OnHero, radius = KnobRadius.toPx(), center = knob)
            drawCircle(
                color = line,
                radius = KnobRadius.toPx(),
                center = knob,
                style = Stroke(stroke),
            )
        }
        Column(
            modifier = Modifier.size(size * INNER_SHARE),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            MascotView(
                mascotResId =
                    when {
                        isPaused -> R.drawable.oy2_waiting
                        isBreak -> R.drawable.oy2_warm
                        else -> R.drawable.oy2_focus
                    },
                size = size * MASCOT_SHARE,
                isFloating = false,
            )
            // Eight digits have to fit whatever the size of the ring and of the learner's text.
            BasicText(
                text = countdownText(left, isFull = true),
                style = MaterialTheme.typography.displayLarge.copy(color = OceanicInk),
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = 72.sp),
                modifier = Modifier.weight(1f, fill = false),
            )
            Text(
                text =
                    stringResource(
                        when {
                            isPaused -> R.string.timer_label_paused
                            isBreak -> R.string.timer_label_break_left
                            else -> R.string.timer_label_left
                        },
                    ),
                style = MaterialTheme.typography.titleSmall,
                color = InkSoft,
            )
        }
    }
}

@ThemePreviews
@Composable
private fun TimerRingPreview() {
    PreviewTheme {
        TimerRing(
            left = 18.minutes + 42.seconds,
            total = 25.minutes,
            isPaused = false,
            isBreak = false,
            size = 294.dp,
            modifier = Modifier.padding(Spacing.md),
        )
    }
}
