package com.toeicspace.android.feature.classes.presentation.result

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.HeroCard
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.StatTile
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HeroBrushes
import com.toeicspace.android.core.ui.theme.HintText
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SunlitOnHero
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.feature.classes.domain.ClassResults
import com.toeicspace.android.feature.classes.domain.ResultScore
import com.toeicspace.android.feature.classes.domain.ResultStatus
import com.toeicspace.android.feature.classes.domain.ScorePoint
import com.toeicspace.android.feature.classes.presentation.assignment.scoreText
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** As many points as fit a phone with their scores readable. */
private const val TREND_POINTS = 7
private const val PERCENT = 100
private const val SECONDS_PER_MINUTE = 60.0
private const val MINUTES_PER_HOUR = 60
private val ChartHeight = 120.dp
private val LineWidth = 4.dp
private val DotRadius = 6.dp
private val DayFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")
private val Vietnamese: Locale = Locale.forLanguageTag("vi-VN")

@get:StringRes
internal val ResultStatus.labelRes: Int
    get() =
        when (this) {
            ResultStatus.NOT_STARTED -> R.string.result_status_not_started
            ResultStatus.COMPLETED -> R.string.result_status_completed
            ResultStatus.LATE -> R.string.assignment_state_late
            ResultStatus.OVERDUE -> R.string.assignment_state_overdue
            ResultStatus.PENDING -> R.string.result_status_pending
            ResultStatus.SUBMITTED -> R.string.assignment_state_submitted
        }

internal val ResultStatus.tone: TagTone
    @Composable @ReadOnlyComposable
    get() =
        when (this) {
            ResultStatus.NOT_STARTED -> LilacTone
            ResultStatus.COMPLETED -> MintTone
            ResultStatus.LATE -> PeachTone
            ResultStatus.OVERDUE -> BlushTone
            ResultStatus.PENDING, ResultStatus.SUBMITTED -> SkyTone
        }

/** At most one decimal, as on the web: "78,5%", "80%". */
@Composable
internal fun percentText(percent: Double): String {
    val number = NumberFormat.getNumberInstance(Vietnamese).apply { maximumFractionDigits = 1 }
    return stringResource(R.string.result_value_percent, number.format(percent))
}

/** What the percentage stands for: "7,5/10", "750/990" or "24/30 câu". */
@Composable
internal fun ResultScore.detailText(): String? =
    when {
        points != null && maxPoints != null ->
            stringResource(R.string.result_value_ratio, points.scoreText(), maxPoints.scoreText())
        toeicScore != null -> stringResource(R.string.result_value_toeic, toeicScore)
        correct != null && total != null && total > 0 ->
            stringResource(R.string.result_value_correct, correct, total)
        else -> null
    }

/** Null when the server did not measure it. */
@Composable
internal fun durationText(seconds: Int): String? {
    if (seconds <= 0) return null
    val minutes = (seconds / SECONDS_PER_MINUTE).roundToInt().coerceAtLeast(1)
    return if (minutes < MINUTES_PER_HOUR) {
        stringResource(R.string.result_value_minutes, minutes)
    } else {
        stringResource(
            R.string.result_value_hours,
            minutes / MINUTES_PER_HOUR,
            minutes % MINUTES_PER_HOUR,
        )
    }
}

/** The average on the green card, then what is done, overdue and attended as tiles. */
@Composable
internal fun SummaryCard(results: ClassResults) {
    val average = results.averagePercent
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        HeroCard(brush = HeroBrushes.Green) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.result_label_average),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text =
                            average?.let { percentText(it) }
                                ?: stringResource(R.string.result_value_none),
                        style = MaterialTheme.typography.displaySmall,
                        color = SunlitOnHero,
                    )
                    Text(
                        text =
                            if (average == null) {
                                stringResource(R.string.result_body_no_score)
                            } else {
                                stringResource(R.string.result_body_scored, results.scoredCount)
                            },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                MascotView(
                    mascotResId =
                        if (average == null) R.drawable.oy2_waiting else R.drawable.oy2_proud,
                    size = Dimens.mascotSm,
                )
            }
        }
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            val tile = Modifier.weight(1f).fillMaxHeight()
            StatTile(
                value =
                    stringResource(
                        R.string.result_value_ratio,
                        results.completed.toString(),
                        results.assigned.toString(),
                    ),
                label = stringResource(R.string.result_label_completed),
                tone = SkyTone,
                modifier = tile,
            )
            StatTile(
                value = results.overdue.toString(),
                label = stringResource(R.string.result_label_overdue_short),
                tone = BlushTone,
                modifier = tile,
            )
            results.attendancePercent?.let {
                StatTile(
                    value = percentText(it),
                    label = stringResource(R.string.result_label_attendance),
                    tone = MintTone,
                    modifier = tile,
                )
            }
        }
    }
}

/** The latest published scores as one line, earliest on the left. */
@Composable
internal fun TrendCard(points: List<ScorePoint>) {
    val shown = points.takeLast(TREND_POINTS)
    val description =
        shown
            .map {
                stringResource(
                    R.string.result_cd_trend_point,
                    it.at.dayText(),
                    percentText(it.percent),
                )
            }.joinToString(". ")
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.result_section_trend),
            style = AppTextStyles.SectionTitle,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Column(modifier = Modifier.clearAndSetSemantics { contentDescription = description }) {
            TrendLabels(shown.map { percentText(it.percent) }, OceanicInk)
            TrendLine(shown)
            TrendLabels(shown.map { it.at.dayText() }, HintText)
        }
    }
}

@Composable
private fun TrendLabels(
    labels: List<String>,
    color: Color,
) {
    Row {
        labels.forEach {
            Text(
                text = it,
                style = AppTextStyles.HelperText,
                color = color,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TrendLine(points: List<ScorePoint>) {
    val line = AccentBlue
    val dot = CardSurface
    val base = CardBorder
    Canvas(modifier = Modifier.fillMaxWidth().height(ChartHeight)) {
        val stroke = LineWidth.toPx()
        val radius = DotRadius.toPx()
        val column = size.width / points.size
        val room = size.height - 2 * radius - stroke
        val spots =
            points.mapIndexed { index, point ->
                val share = (point.percent / PERCENT).toFloat().coerceIn(0f, 1f)
                Offset(column * (index + 0.5f), radius + stroke / 2 + room * (1 - share))
            }
        drawLine(base, Offset(0f, size.height), Offset(size.width, size.height), stroke / 2)
        spots.zipWithNext { from, to -> drawLine(line, from, to, stroke, StrokeCap.Round) }
        spots.forEach {
            drawCircle(dot, radius, it)
            drawCircle(line, radius, it, style = Stroke(stroke))
        }
    }
}

private fun Instant.dayText(): String = DayFormat.format(atZone(ZoneId.systemDefault()))
