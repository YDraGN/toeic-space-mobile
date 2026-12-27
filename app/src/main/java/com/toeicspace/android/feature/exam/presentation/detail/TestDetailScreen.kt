package com.toeicspace.android.feature.exam.presentation.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.SignInRequiredState
import com.toeicspace.android.core.ui.components.ToeicFilterChip
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HintText
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.exam.domain.ActiveTestAttempt
import com.toeicspace.android.feature.exam.domain.AttemptMode
import com.toeicspace.android.feature.exam.domain.ToeicParts
import com.toeicspace.android.feature.exam.domain.ToeicTestDetail
import com.toeicspace.android.feature.exam.domain.testLabel
import com.toeicspace.android.feature.exam.presentation.components.PartLabel
import com.toeicspace.android.feature.exam.presentation.components.PixelBadge
import com.toeicspace.android.feature.exam.presentation.home.previewTests

data class TestDetailActions(
    val onBackClick: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onContinue: () -> Unit = {},
    val onStartMock: () -> Unit = {},
    val onStartPractice: () -> Unit = {},
    val onPartToggle: (Int) -> Unit = {},
    val onSectionToggle: (listening: Boolean) -> Unit = {},
    val onSignInClick: () -> Unit = {},
    val onSignUpClick: () -> Unit = {},
)

@Composable
fun TestDetailRoute(
    onBackClick: () -> Unit,
    onOpenAttempt: (attemptId: String) -> Unit,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
    viewModel: TestDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose {}
    }
    OpenAttemptEffect(state.openAttemptId, onOpenAttempt, viewModel::onAttemptOpened)
    ErrorSnackbar(state.startError, snackbarHostState, viewModel::onStartErrorShown)
    TestDetailScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        actions =
            TestDetailActions(
                onBackClick = onBackClick,
                onRetry = viewModel::onRetry,
                onContinue = viewModel::onContinue,
                onStartMock = viewModel::onStartMock,
                onStartPractice = viewModel::onStartPractice,
                onPartToggle = viewModel::onPartToggle,
                onSectionToggle = viewModel::onSectionToggle,
                onSignInClick = onSignInClick,
                onSignUpClick = onSignUpClick,
            ),
    )
}

@Composable
internal fun TestDetailScreen(
    state: TestDetailUiState,
    actions: TestDetailActions,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val detail = state.detail
    DetailScaffold(
        scene = ToeicScene.WINDMILL,
        title = detail?.let { testLabel(it.test) } ?: stringResource(R.string.exam_title_test),
        onBackClick = actions.onBackClick,
        snackbarHostState = snackbarHostState,
    ) {
        when {
            state.isLoading && detail == null -> LoadingState(fullScreen = false)
            detail == null ->
                ErrorState(
                    error = state.error ?: AppError.Unknown,
                    onRetry = actions.onRetry,
                    fullScreen = false,
                )
            else -> TestDetailBody(state, detail, actions)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TestDetailBody(
    state: TestDetailUiState,
    detail: ToeicTestDetail,
    actions: TestDetailActions,
) {
    val test = detail.test
    DetailSheet(title = test.title, body = test.description, ruled = true) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PixelBadge(
                text = stringResource(R.string.exam_label_questions_short, test.totalQuestions),
            )
            PixelBadge(
                text = stringResource(R.string.exam_label_minutes_short, test.durationMinutes),
            )
            test.category?.let { Text(text = it, style = AppTextStyles.Caption, color = HintText) }
        }
        ToeicParts.ALL.forEach { part ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                PartLabel(part = part, modifier = Modifier.weight(1f, fill = false))
                Text(
                    text =
                        stringResource(
                            R.string.exam_label_questions_count,
                            detail.partCounts[part] ?: ToeicParts.FULL_TEST_COUNTS.getValue(part),
                        ),
                    style = MaterialTheme.typography.bodySmall,
                    color = OceanicInk,
                )
            }
        }
    }

    if (!state.isSignedIn) {
        SignInRequiredState(
            title = stringResource(R.string.exam_title_sign_in_to_start),
            body = stringResource(R.string.exam_body_sign_in_to_start),
            onSignUpClick = actions.onSignUpClick,
            onSignInClick = actions.onSignInClick,
            fullScreen = false,
        )
        return
    }

    state.active?.let { active -> ActiveCard(active, actions.onContinue) }

    DetailSheet(
        title = stringResource(R.string.exam_title_mock),
        body = stringResource(R.string.exam_body_mock, test.durationMinutes),
    ) {
        PrimaryButton(
            text = stringResource(R.string.exam_action_start_mock),
            onClick = actions.onStartMock,
            isLoading = state.startingMode == AttemptMode.FULL_TEST,
            loadingText = stringResource(R.string.exam_label_preparing),
            enabled = state.startingMode == null,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = {
                Icon(
                    painterResource(R.drawable.ic_clock),
                    null,
                    Modifier.size(Dimens.iconSm),
                )
            },
        )
        Text(
            text = stringResource(R.string.exam_hint_preparing),
            style = AppTextStyles.Caption,
            color = HintText,
        )
    }

    DetailSheet(
        title = stringResource(R.string.exam_title_part_practice),
        body = stringResource(R.string.exam_body_part_practice),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            ToeicFilterChip(
                text = stringResource(R.string.exam_action_all_listening),
                selected = state.selectedParts.containsAll(ToeicParts.LISTENING),
                onClick = { actions.onSectionToggle(true) },
            )
            ToeicFilterChip(
                text = stringResource(R.string.exam_action_all_reading),
                selected = state.selectedParts.containsAll(ToeicParts.READING),
                onClick = { actions.onSectionToggle(false) },
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            ToeicParts.ALL.forEach { part ->
                ToeicFilterChip(
                    text = stringResource(R.string.exam_label_part, part),
                    selected = part in state.selectedParts,
                    onClick = { actions.onPartToggle(part) },
                )
            }
        }
        SecondaryButton(
            text =
                if (state.selectedParts.isEmpty()) {
                    stringResource(R.string.exam_action_pick_parts)
                } else {
                    stringResource(
                        R.string.exam_action_start_parts,
                        state.selectedParts.sorted().joinToString(", "),
                    )
                },
            onClick = actions.onStartPractice,
            enabled = state.selectedParts.isNotEmpty() && state.startingMode == null,
            isLoading = state.startingMode == AttemptMode.PRACTICE,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun ActiveCard(
    active: ActiveTestAttempt,
    onContinue: () -> Unit,
) {
    DetailSheet(
        title = stringResource(R.string.exam_title_active),
        body =
            stringResource(
                if (active.mode ==
                    AttemptMode.FULL_TEST
                ) {
                    R.string.exam_body_active_mock
                } else {
                    R.string.exam_body_active_practice
                },
                active.answeredCount,
                active.totalQuestions,
            ),
    ) {
        PrimaryButton(
            text = stringResource(R.string.exam_action_continue),
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.exam_hint_restart_replaces),
            style = AppTextStyles.Caption,
            color = HintText,
        )
    }
}

// ---- Previews ----

private val previewDetail = ToeicTestDetail(previewTests().first(), ToeicParts.FULL_TEST_COUNTS)

@Preview(name = "Test · member", widthDp = 390, heightDp = 1400)
@Composable
private fun TestDetailPreview() {
    ToeicSpaceTheme {
        TestDetailScreen(
            state =
                TestDetailUiState(
                    isLoading = false,
                    detail = previewDetail,
                    isSignedIn = true,
                    active =
                        ActiveTestAttempt(
                            "a1",
                            AttemptMode.FULL_TEST,
                            ToeicParts.ALL,
                            48,
                            200,
                        ),
                    selectedParts = setOf(5, 6, 7),
                ),
            actions = TestDetailActions(),
        )
    }
}

@Preview(name = "Test · guest · tablet", widthDp = 1024, heightDp = 900)
@Composable
private fun TestDetailGuestPreview() {
    ToeicSpaceTheme {
        TestDetailScreen(
            state = TestDetailUiState(isLoading = false, detail = previewDetail),
            actions = TestDetailActions(),
        )
    }
}

@Preview(name = "Test · error", widthDp = 390, heightDp = 700)
@Composable
private fun TestDetailErrorPreview() {
    ToeicSpaceTheme {
        TestDetailScreen(
            state = TestDetailUiState(isLoading = false, error = AppError.Server("NOT_FOUND", 404)),
            actions = TestDetailActions(),
        )
    }
}
