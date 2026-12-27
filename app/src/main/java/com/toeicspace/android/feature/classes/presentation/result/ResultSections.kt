package com.toeicspace.android.feature.classes.presentation.result

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicProgressBar
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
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

/** As many bars as fit a phone with their scores readable. */
private const val TREND_POINTS = 7
private const val PERCENT = 100
private const val SECONDS_PER_MINUTE = 60.0
private const val MINUTES_PER_HOUR = 60
private val ChartHeight = 120.dp
private val BarMaxWidth = 28.dp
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

@Composable
internal fun SummaryCard(results: ClassResults) {
    val average = results.averagePercent
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            MutedText(stringResource(R.string.result_label_average))
            Text(
                text =
                    average?.let { percentText(it) } ?: stringResource(R.string.result_value_none),
                style = AppTextStyles.CourseTitleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            MutedText(
                if (average == null) {
                    stringResource(R.string.result_body_no_score)
                } else {
                    stringResource(R.string.result_body_scored, results.scoredCount)
                },
            )
        }
        ProgressLine(
            label = stringResource(R.string.result_label_completed),
            value =
                stringResource(
                    R.string.result_value_ratio,
                    results.completed.toString(),
                    results.assigned.toString(),
                ),
            progress =
                if (results.assigned == 0) 0f else results.completed / results.assigned.toFloat(),
        )
        if (results.overdue > 0) {
            Text(
                text = stringResource(R.string.result_label_overdue, results.overdue),
                style = AppTextStyles.Caption,
                color = MaterialTheme.colorScheme.error,
            )
        }
        results.attendancePercent?.let { percent ->
            ProgressLine(
                label = stringResource(R.string.result_label_attendance),
                value = percentText(percent),
                progress = (percent / PERCENT).toFloat(),
            )
        }
    }
}

@Composable
private fun ProgressLine(
    label: String,
    value: String,
    progress: Float,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Row {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        ToeicProgressBar(
            progress = progress.coerceIn(0f, 1f),
            // The numbers above already say it.
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics { },
        )
    }
}

/** The latest published scores, one bar each, earliest on the left. */
@Composable
internal fun TrendCard(points: List<ScorePoint>) {
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.result_section_trend),
            style = AppTextStyles.SectionTitle,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            points.takeLast(TREND_POINTS).forEach { point ->
                TrendBar(point = point, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TrendBar(
    point: ScorePoint,
    modifier: Modifier = Modifier,
) {
    val percent = percentText(point.percent)
    val day = point.at.dayText()
    val description = stringResource(R.string.result_cd_trend_point, day, percent)
    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(
            text = point.percent.roundToInt().toString(),
            style = AppTextStyles.Caption,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Box(
            modifier =
                Modifier
                    .height(ChartHeight)
                    .widthIn(max = BarMaxWidth)
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(SkyTone.container),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxHeight((point.percent / PERCENT).toFloat().coerceIn(0f, 1f))
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary),
            )
        }
        Text(
            text = day,
            style = AppTextStyles.Caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

private fun Instant.dayText(): String = DayFormat.format(atZone(ZoneId.systemDefault()))
