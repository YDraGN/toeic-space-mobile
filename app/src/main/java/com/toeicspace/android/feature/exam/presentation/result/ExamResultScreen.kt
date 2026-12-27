package com.toeicspace.android.feature.exam.presentation.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.components.DetailScaffold
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HintText
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.exam.domain.AttemptMode
import com.toeicspace.android.feature.exam.domain.AttemptResult
import com.toeicspace.android.feature.exam.domain.AttemptScore
import com.toeicspace.android.feature.exam.domain.AttemptSource
import com.toeicspace.android.feature.exam.domain.AttemptSourceKind
import com.toeicspace.android.feature.exam.domain.Cefr
import com.toeicspace.android.feature.exam.domain.PartScore
import com.toeicspace.android.feature.exam.domain.ScoreBand
import com.toeicspace.android.feature.exam.domain.ToeicParts
import com.toeicspace.android.feature.exam.domain.cefrOrFallback
import com.toeicspace.android.feature.exam.domain.counts
import com.toeicspace.android.feature.exam.domain.formatClock
import com.toeicspace.android.feature.exam.domain.percentOf
import com.toeicspace.android.feature.exam.domain.scoreBandOf
import com.toeicspace.android.feature.exam.presentation.components.PartLabel
import com.toeicspace.android.feature.exam.presentation.components.PixelBadge
import com.toeicspace.android.feature.exam.presentation.components.PixelProgress
import com.toeicspace.android.feature.exam.presentation.components.examHeadingStyle
import com.toeicspace.android.feature.exam.presentation.detail.DetailSheet
import com.toeicspace.android.feature.exam.presentation.detail.ErrorSnackbar
import com.toeicspace.android.feature.exam.presentation.detail.OpenAttemptEffect

data class ExamResultActions(
    val onBackClick: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onReviewClick: () -> Unit = {},
    val onRetakeWrong: () -> Unit = {},
    val onAgain: () -> Unit = {},
)

@Composable
fun ExamResultRoute(
    onBackClick: () -> Unit,
    onReviewClick: (attemptId: String) -> Unit,
    onOpenAttempt: (attemptId: String) -> Unit,
    viewModel: ExamResultViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    OpenAttemptEffect(state.openAttemptId, onOpenAttempt, viewModel::onAttemptOpened)
    ErrorSnackbar(state.actionError, snackbarHostState, viewModel::onActionErrorShown)
    ExamResultScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        actions =
            ExamResultActions(
                onBackClick = onBackClick,
                onRetry = viewModel::onRetry,
                onReviewClick = { state.result?.let { onReviewClick(it.attemptId) } },
                onRetakeWrong = viewModel::onRetakeWrong,
                onAgain = viewModel::onAgain,
            ),
    )
}

/** Ocean page with the mascot: the calm exam paper ends in a small celebration. */
@Composable
internal fun ExamResultScreen(
    state: ExamResultUiState,
    actions: ExamResultActions,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    DetailScaffold(
        scene = ToeicScene.WINDMILL,
        title = stringResource(R.string.exam_title_result),
        onBackClick = actions.onBackClick,
        snackbarHostState = snackbarHostState,
    ) {
        val result = state.result
        when {
            state.isLoading && result == null -> LoadingState(fullScreen = false)
            result == null ->
                ErrorState(
                    error = state.error ?: AppError.Unknown,
                    onRetry = actions.onRetry,
                    fullScreen = false,
                )
            else -> ResultBody(result, state, actions)
        }
    }
}

@Composable
private fun ResultBody(
    result: AttemptResult,
    state: ExamResultUiState,
    actions: ExamResultActions,
) {
    val score = result.score
    val band = scoreBandOf(score)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        MascotView(mascotResId = band.mascot(), size = Dimens.mascotMd)
        Text(
            text = result.title,
            style = examHeadingStyle().copy(color = MaterialTheme.colorScheme.onBackground),
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(band.commentRes()),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }

    DetailSheet(title = stringResource(R.string.exam_title_score), ruled = true) {
        ScoreHeadline(score)
        val counts = score.counts()
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Kpi(
                stringResource(R.string.exam_kpi_correct),
                counts.correct.toString(),
                MintTone,
                Modifier.weight(1f),
            )
            Kpi(
                stringResource(R.string.exam_kpi_wrong),
                counts.wrong.toString(),
                BlushTone,
                Modifier.weight(1f),
            )
            Kpi(
                stringResource(R.string.exam_kpi_skipped),
                counts.skipped.toString(),
                PeachTone,
                Modifier.weight(1f),
            )
        }
        Text(
            text =
                stringResource(
                    R.string.exam_label_duration,
                    formatClock(result.durationSeconds.toLong()),
                ),
            style = AppTextStyles.Caption,
            color = HintText,
        )
    }

    if (result.byPart.isNotEmpty()) {
        DetailSheet(title = stringResource(R.string.exam_title_by_part)) {
            result.byPart.forEach { part -> PartRow(part) }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        PrimaryButton(
            text = stringResource(R.string.exam_action_review),
            onClick = actions.onReviewClick,
            modifier = Modifier.fillMaxWidth(),
        )
        if (state.canRetakeWrong) {
            SecondaryButton(
                text = stringResource(R.string.exam_action_retake_wrong),
                onClick = actions.onRetakeWrong,
                isLoading = state.pendingAction == RetakeAction.WRONG,
                enabled = state.pendingAction == null,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (!state.forAssignment) {
            SecondaryButton(
                text =
                    stringResource(
                        if (result.mode ==
                            AttemptMode.FULL_TEST
                        ) {
                            R.string.exam_action_mock_again
                        } else {
                            R.string.exam_action_practice_again
                        },
                    ),
                onClick = actions.onAgain,
                isLoading = state.pendingAction == RetakeAction.AGAIN,
                enabled = state.pendingAction == null,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        TextButton(onClick = actions.onBackClick, modifier = Modifier.fillMaxWidth()) {
            Text(
                stringResource(
                    if (state.forAssignment) {
                        R.string.assignment_action_back
                    } else {
                        R.string.exam_action_back_to_practice
                    },
                ),
            )
        }
    }
}

@Composable
private fun ScoreHeadline(score: AttemptScore) {
    val total = score.totalScaled
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        if (total != null) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                PixelBadge(text = total.toString(), tone = SkyTone, large = true)
                Text("/990", style = MaterialTheme.typography.titleMedium, color = HintText)
            }
            score.cefrOrFallback()?.let { cefr ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    PixelBadge(text = cefr.level, tone = LilacTone)
                    Text(
                        cefr.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = OceanicInk,
                    )
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                PixelBadge(
                    text = "${percentOf(score.correct, score.questionCount)}%",
                    tone = SkyTone,
                    large = true,
                )
            }
            Text(
                text =
                    stringResource(
                        R.string.exam_label_correct_of,
                        score.correct,
                        score.questionCount,
                    ),
                style = MaterialTheme.typography.titleSmall,
                color = OceanicInk,
            )
            Text(
                text = stringResource(R.string.exam_hint_not_scaled),
                style = AppTextStyles.Caption,
                color = HintText,
                textAlign = TextAlign.Center,
            )
        }
        if (score.listeningScaled != null || score.readingScaled != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                modifier = Modifier.fillMaxWidth(),
            ) {
                score.listeningScaled?.let {
                    SectionScore(
                        stringResource(R.string.exam_label_listening),
                        it,
                        score.listeningCorrect,
                        score.listeningTotal,
                        SkyTone,
                        Modifier.weight(1f),
                    )
                }
                score.readingScaled?.let {
                    SectionScore(
                        stringResource(R.string.exam_label_reading),
                        it,
                        score.readingCorrect,
                        score.readingTotal,
                        BlushTone,
                        Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionScore(
    label: String,
    scaled: Int,
    correct: Int,
    total: Int,
    tone: TagTone,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = tone.content)
        PixelBadge(text = "$scaled/495", tone = tone)
        Text(
            stringResource(R.string.exam_label_correct_of, correct, total),
            style = AppTextStyles.Caption,
            color = HintText,
        )
    }
}

@Composable
private fun Kpi(
    label: String,
    value: String,
    tone: TagTone,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        PixelBadge(text = value, tone = tone)
        Text(
            label,
            style = AppTextStyles.Caption,
            color = HintText,
            modifier = Modifier.padding(top = Spacing.xs),
        )
    }
}

@Composable
private fun PartRow(part: PartScore) {
    val percent = percentOf(part.correct, part.total)
    val color =
        when {
            percent >= GOOD_PERCENT -> MintTone.content
            percent >= MID_PERCENT -> SkyTone.content
            else -> BlushTone.content
        }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            PartLabel(part = part.part, modifier = Modifier.weight(1f, fill = false))
            Text(
                text =
                    stringResource(
                        R.string.exam_label_part_score,
                        part.correct,
                        part.total,
                        percent,
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = OceanicInk,
            )
        }
        PixelProgress(percent = percent, color = color)
    }
}

/** Mini bar bands of the web result table: ≥70 good, ≥45 mid, else low. */
private const val GOOD_PERCENT = 70
private const val MID_PERCENT = 45

private fun ScoreBand.mascot(): Int =
    when (this) {
        ScoreBand.EXCELLENT -> R.drawable.oy2_proud
        ScoreBand.GOOD -> R.drawable.oy2_cheer
        ScoreBand.FAIR -> R.drawable.oy2_determined
        ScoreBand.KEEP_GOING -> R.drawable.oy2_warm
    }

private fun ScoreBand.commentRes(): Int =
    when (this) {
        ScoreBand.EXCELLENT -> R.string.exam_comment_excellent
        ScoreBand.GOOD -> R.string.exam_comment_good
        ScoreBand.FAIR -> R.string.exam_comment_fair
        ScoreBand.KEEP_GOING -> R.string.exam_comment_keep_going
    }

// ---- Previews ----

private val previewMock =
    AttemptResult(
        attemptId = "a1",
        mode = AttemptMode.FULL_TEST,
        title = "ETS 2026 Test 1",
        source = AttemptSource(AttemptSourceKind.TEST, "t1", "T1", "ETS 2026 Test 1", null),
        parts = ToeicParts.ALL,
        durationSeconds = 6_420,
        score =
            AttemptScore(
                200,
                192,
                158,
                84,
                100,
                74,
                100,
                420,
                365,
                785,
                Cefr("C1", "Vững vàng cao cấp"),
            ),
        byPart =
            listOf(
                PartScore(1, 6, 6, 6),
                PartScore(2, 25, 25, 19),
                PartScore(3, 39, 38, 31),
                PartScore(4, 30, 29, 28),
                PartScore(5, 30, 30, 24),
                PartScore(6, 16, 16, 12),
                PartScore(7, 54, 48, 38),
            ),
        answers = emptyList(),
    )

@Preview(name = "Result · mock · phone", widthDp = 390, heightDp = 1500)
@Composable
private fun ResultMockPreview() {
    ToeicSpaceTheme {
        ExamResultScreen(
            state = ExamResultUiState(isLoading = false, result = previewMock),
            actions = ExamResultActions(),
        )
    }
}

@Preview(name = "Result · practice · tablet", widthDp = 1024, heightDp = 1100)
@Composable
private fun ResultPracticePreview() {
    val practice =
        previewMock.copy(
            mode = AttemptMode.PRACTICE,
            title = "Part 5 · 20 câu ngẫu nhiên",
            score = AttemptScore(20, 18, 9, 0, 0, 9, 20, null, null, null, null),
            byPart = listOf(PartScore(5, 20, 18, 9)),
        )
    ToeicSpaceTheme {
        ExamResultScreen(
            state = ExamResultUiState(isLoading = false, result = practice),
            actions = ExamResultActions(),
        )
    }
}

@Preview(name = "Result · error", widthDp = 390, heightDp = 700)
@Composable
private fun ResultErrorPreview() {
    ToeicSpaceTheme {
        ExamResultScreen(
            state =
                ExamResultUiState(
                    isLoading = false,
                    error = AppError.Server("ATTEMPT_NOT_COMPLETED", 409),
                ),
            actions = ExamResultActions(),
        )
    }
}
