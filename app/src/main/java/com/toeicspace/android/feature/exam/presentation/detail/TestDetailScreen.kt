package com.toeicspace.android.feature.exam.presentation.detail

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.toeicspace.android.core.ui.components.BottomActionBar
import com.toeicspace.android.core.ui.components.DetailScaffold
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.SignInRequiredState
import com.toeicspace.android.core.ui.components.ToeicFilterChip
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HintText
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.exam.domain.ActiveTestAttempt
import com.toeicspace.android.feature.exam.domain.AttemptMode
import com.toeicspace.android.feature.exam.domain.ToeicParts
import com.toeicspace.android.feature.exam.domain.ToeicTestDetail
import com.toeicspace.android.feature.exam.domain.testLabel
import com.toeicspace.android.feature.exam.presentation.components.ExamBadge
import com.toeicspace.android.feature.exam.presentation.components.partNameRes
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
        bottomBar = {
            if (detail != null && state.isSignedIn) {
                MockBar(state = state, onStartMock = actions.onStartMock)
            }
        },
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
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MascotView(
            mascotResId = R.drawable.oy2_determined,
            size = Dimens.mascotSm,
            isFloating = false,
        )
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = stringResource(R.string.exam_title_ready),
                style = MaterialTheme.typography.headlineSmall,
                color = OceanicInk,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                ExamBadge(
                    text = stringResource(R.string.exam_label_questions_short, test.totalQuestions),
                )
                ExamBadge(
                    text = stringResource(R.string.exam_label_minutes_short, test.durationMinutes),
                    tone = PeachTone,
                )
                test.category?.let { ExamBadge(text = it, tone = LilacTone) }
            }
        }
    }
    test.description?.takeIf { it.isNotBlank() }?.let {
        Text(text = it, style = MaterialTheme.typography.bodyMedium, color = OceanicInk)
    }
    if (state.isSignedIn) {
        state.active?.let { active -> ActiveCard(active, actions.onContinue) }
    }
    PartsCard(R.string.exam_label_listening, ToeicParts.LISTENING, detail)
    PartsCard(R.string.exam_label_reading, ToeicParts.READING, detail)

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

/** The whole test against the clock. The first opening of a test can take a while. */
@Composable
private fun MockBar(
    state: TestDetailUiState,
    onStartMock: () -> Unit,
) {
    BottomActionBar {
        PrimaryButton(
            text = stringResource(R.string.exam_action_start_mock),
            onClick = onStartMock,
            isLoading = state.startingMode == AttemptMode.FULL_TEST,
            loadingText = stringResource(R.string.exam_label_preparing),
            enabled = state.startingMode == null,
            modifier = Modifier.weight(1f),
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_clock),
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSm),
                )
            },
        )
    }
}

/** One section of the test: its parts by name, with their number of questions. */
@Composable
private fun PartsCard(
    @StringRes titleRes: Int,
    parts: List<Int>,
    detail: ToeicTestDetail,
) {
    DetailSheet(title = stringResource(titleRes)) {
        parts.forEach { part ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.smd)) {
                Text(
                    text = stringResource(R.string.exam_label_part, part),
                    style = MaterialTheme.typography.titleSmall,
                    color = OceanicInk,
                )
                Text(
                    text = stringResource(partNameRes(part)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSoft,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text =
                        stringResource(
                            R.string.exam_label_questions_count,
                            detail.partCounts[part] ?: ToeicParts.FULL_TEST_COUNTS.getValue(part),
                        ),
                    style = MaterialTheme.typography.titleSmall,
                    color = OceanicInk,
                )
            }
        }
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

@ScreenPreviews
@Composable
private fun TestDetailPreview() {
    PreviewTheme {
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
    PreviewTheme {
        TestDetailScreen(
            state = TestDetailUiState(isLoading = false, detail = previewDetail),
            actions = TestDetailActions(),
        )
    }
}

@Preview(name = "Test · error", widthDp = 390, heightDp = 700)
@Composable
private fun TestDetailErrorPreview() {
    PreviewTheme {
        TestDetailScreen(
            state = TestDetailUiState(isLoading = false, error = AppError.Server("NOT_FOUND", 404)),
            actions = TestDetailActions(),
        )
    }
}
