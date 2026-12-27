package com.toeicspace.android.feature.exam.presentation.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.components.DetailScaffold
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SignInRequiredState
import com.toeicspace.android.core.ui.components.ToeicFilterChip
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.HintText
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.exam.domain.PracticeSelection
import com.toeicspace.android.feature.exam.domain.SetProgress
import com.toeicspace.android.feature.exam.domain.toItemProgress
import com.toeicspace.android.feature.exam.presentation.components.PartLabel
import com.toeicspace.android.feature.exam.presentation.components.PixelBadge
import com.toeicspace.android.feature.exam.presentation.components.PixelProgress
import com.toeicspace.android.feature.exam.presentation.components.partTone
import com.toeicspace.android.feature.exam.presentation.home.previewSets
import com.toeicspace.android.feature.exam.presentation.home.setHeadline

data class PracticeSetActions(
    val onBackClick: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onContinue: () -> Unit = {},
    val onStart: () -> Unit = {},
    val onSelectionChange: (PracticeSelection) -> Unit = {},
    val onCountChange: (Int?) -> Unit = {},
    val onSignInClick: () -> Unit = {},
    val onSignUpClick: () -> Unit = {},
)

@Composable
fun PracticeSetRoute(
    onBackClick: () -> Unit,
    onOpenAttempt: (attemptId: String) -> Unit,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
    viewModel: PracticeSetViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose {}
    }
    OpenAttemptEffect(state.openAttemptId, onOpenAttempt, viewModel::onAttemptOpened)
    ErrorSnackbar(state.startError, snackbarHostState, viewModel::onStartErrorShown)
    PracticeSetScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        actions =
            PracticeSetActions(
                onBackClick = onBackClick,
                onRetry = viewModel::onRetry,
                onContinue = viewModel::onContinue,
                onStart = viewModel::onStart,
                onSelectionChange = viewModel::onSelectionChange,
                onCountChange = viewModel::onCountChange,
                onSignInClick = onSignInClick,
                onSignUpClick = onSignUpClick,
            ),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PracticeSetScreen(
    state: PracticeSetUiState,
    actions: PracticeSetActions,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val set = state.set
    DetailScaffold(
        scene = ToeicScene.WINDMILL,
        title =
            set?.let { stringResource(R.string.exam_label_part, it.part) }
                ?: stringResource(R.string.exam_title_set),
        onBackClick = actions.onBackClick,
        snackbarHostState = snackbarHostState,
    ) {
        when {
            state.isLoading && set == null -> LoadingState(fullScreen = false)
            set == null ->
                ErrorState(
                    error = state.error ?: AppError.Unknown,
                    onRetry = actions.onRetry,
                    fullScreen = false,
                )
            else -> {
                DetailSheet(title = setHeadline(set), body = set.description, ruled = true) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PartLabel(part = set.part)
                        PixelBadge(
                            text =
                                stringResource(
                                    R.string.exam_label_questions_short,
                                    set.questionCount,
                                ),
                            tone = partTone(set.part),
                        )
                    }
                    if (setHeadline(set) != set.title) {
                        Text(
                            text = set.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = OceanicInk,
                        )
                    }
                    state.progress?.let { ProgressSummary(it, set.questionCount) }
                }
                if (!state.isSignedIn) {
                    SignInRequiredState(
                        title = stringResource(R.string.exam_title_sign_in_to_start),
                        body = stringResource(R.string.exam_body_sign_in_to_practice),
                        onSignUpClick = actions.onSignUpClick,
                        onSignInClick = actions.onSignInClick,
                        fullScreen = false,
                    )
                } else {
                    if (state.activeAttemptId != null) {
                        DetailSheet(
                            title = stringResource(R.string.exam_title_active),
                            body = stringResource(R.string.exam_body_active_set),
                        ) {
                            PrimaryButton(
                                text = stringResource(R.string.exam_action_continue),
                                onClick = actions.onContinue,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = stringResource(R.string.exam_hint_restart_replaces),
                                style = AppTextStyles.Caption,
                                color = HintText,
                            )
                        }
                    }
                    DetailSheet(title = stringResource(R.string.exam_title_new_session)) {
                        Column(modifier = Modifier.selectableGroup()) {
                            PracticeSelection.entries.forEach { selection ->
                                val enabled =
                                    selection != PracticeSelection.MISTAKES ||
                                        state.canPracticeMistakes
                                SelectionRow(
                                    selection = selection,
                                    selected = selection == state.selection,
                                    enabled = enabled,
                                    onClick = { actions.onSelectionChange(selection) },
                                )
                            }
                        }
                        if (state.usesCount) {
                            Text(
                                text = stringResource(R.string.exam_label_session_size),
                                style = MaterialTheme.typography.labelLarge,
                                color = OceanicInk,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                PracticeCounts.forEach { count ->
                                    ToeicFilterChip(
                                        text =
                                            count?.let {
                                                stringResource(
                                                    R.string.exam_label_questions_count,
                                                    it,
                                                )
                                            }
                                                ?: stringResource(
                                                    R.string.exam_label_all_questions,
                                                ),
                                        selected = count == state.count,
                                        onClick = { actions.onCountChange(count) },
                                    )
                                }
                            }
                        }
                        PrimaryButton(
                            text = stringResource(R.string.exam_action_start_practice),
                            onClick = actions.onStart,
                            isLoading = state.isStarting,
                            loadingText = stringResource(R.string.exam_label_preparing),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressSummary(
    progress: SetProgress,
    questionCount: Int,
) {
    val item = progress.toItemProgress(questionCount)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        PixelProgress(percent = item.percent, color = MintTone.content)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Text(
                text =
                    stringResource(
                        R.string.exam_label_answered_of,
                        progress.answeredQuestions,
                        progress.totalQuestions,
                    ),
                style = AppTextStyles.Caption,
                color = HintText,
            )
            Text(
                text = stringResource(R.string.exam_label_correct_count, progress.correctQuestions),
                style = AppTextStyles.Caption,
                color = MintTone.content,
            )
            Text(
                text = stringResource(R.string.exam_label_wrong_count, progress.wrongQuestions),
                style = AppTextStyles.Caption,
                color = BlushTone.content,
            )
        }
    }
}

@Composable
private fun SelectionRow(
    selection: PracticeSelection,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val (title, body) =
        when (selection) {
            PracticeSelection.CONTINUE ->
                R.string.exam_selection_continue to
                    R.string.exam_selection_continue_body
            PracticeSelection.RANDOM ->
                R.string.exam_selection_random to
                    R.string.exam_selection_random_body
            PracticeSelection.MISTAKES ->
                R.string.exam_selection_mistakes to
                    R.string.exam_selection_mistakes_body
            PracticeSelection.ALL -> R.string.exam_selection_all to R.string.exam_selection_all_body
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .selectable(
                    selected = selected,
                    enabled = enabled,
                    role = Role.RadioButton,
                    onClick = onClick,
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) OceanicInk else HintText,
            )
            Text(text = stringResource(body), style = AppTextStyles.Caption, color = HintText)
        }
    }
}

// ---- Previews ----

@Preview(name = "Set · member", widthDp = 390, heightDp = 1200)
@Composable
private fun PracticeSetPreview() {
    ToeicSpaceTheme {
        PracticeSetScreen(
            state =
                PracticeSetUiState(
                    isLoading = false,
                    set = previewSets().first(),
                    isSignedIn = true,
                    progress = SetProgress("s1", 20, 12, 9, 3, "a9"),
                    activeAttemptId = "a9",
                ),
            actions = PracticeSetActions(),
        )
    }
}

@Preview(name = "Set · guest · tablet", widthDp = 1024, heightDp = 800)
@Composable
private fun PracticeSetGuestPreview() {
    ToeicSpaceTheme {
        PracticeSetScreen(
            state = PracticeSetUiState(isLoading = false, set = previewSets()[1]),
            actions = PracticeSetActions(),
        )
    }
}

@Preview(name = "Set · loading", widthDp = 390, heightDp = 600)
@Composable
private fun PracticeSetLoadingPreview() {
    ToeicSpaceTheme {
        PracticeSetScreen(
            state = PracticeSetUiState(),
            actions = PracticeSetActions(),
        )
    }
}
