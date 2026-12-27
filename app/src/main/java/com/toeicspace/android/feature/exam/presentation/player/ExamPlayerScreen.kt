package com.toeicspace.android.feature.exam.presentation.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.WindowWidth
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SceneBarTitle
import com.toeicspace.android.core.ui.components.SceneHeader
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.components.ToeicSnackbarHost
import com.toeicspace.android.core.ui.components.pageBackground
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HintText
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.exam.domain.AnswerOption
import com.toeicspace.android.feature.exam.domain.AttemptMode
import com.toeicspace.android.feature.exam.domain.buildAttemptGroups
import com.toeicspace.android.feature.exam.domain.counts
import com.toeicspace.android.feature.exam.domain.formatClock
import com.toeicspace.android.feature.exam.presentation.examSnackbarRes

data class ExamPlayerActions(
    val onClose: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onAnswer: (questionId: String, option: AnswerOption) -> Unit = { _, _ -> },
    val onFlag: (questionId: String) -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onQuestionSelect: (questionId: String) -> Unit = {},
    val onCheck: () -> Unit = {},
    val onSubmitClick: () -> Unit = {},
    val onSubmitConfirm: () -> Unit = {},
    val onSubmitDismiss: () -> Unit = {},
    val onRetrySaves: () -> Unit = {},
    val onSignInClick: () -> Unit = {},
)

@Composable
fun ExamPlayerRoute(
    onBackClick: () -> Unit,
    onFinished: (attemptId: String) -> Unit,
    onSignInClick: () -> Unit,
    viewModel: ExamPlayerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val audio by viewModel.audio.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmExit by rememberSaveable { mutableStateOf(false) }
    val leaveKeepsAttempt =
        !state.isReview && state.groups.isNotEmpty() && state.finishedAttemptId == null

    LifecycleResumeEffect(viewModel) {
        onPauseOrDispose { viewModel.audio.pause() }
    }
    LaunchedEffect(state.finishedAttemptId) {
        state.finishedAttemptId?.let { id ->
            viewModel.onFinishedHandled()
            onFinished(id)
        }
    }
    val messageText = state.message?.let { stringResource(it.examSnackbarRes()) }
    LaunchedEffect(state.message) {
        if (messageText != null) {
            viewModel.onMessageShown()
            snackbarHostState.showSnackbar(messageText)
        }
    }
    BackHandler(enabled = leaveKeepsAttempt) { confirmExit = true }

    ExamPlayerScreen(
        state = state,
        audio = audio,
        audioControls = rememberAudioControls(viewModel.audio),
        snackbarHostState = snackbarHostState,
        actions =
            ExamPlayerActions(
                onClose = { if (leaveKeepsAttempt) confirmExit = true else onBackClick() },
                onRetry = viewModel::onRetry,
                onAnswer = viewModel::onAnswerSelect,
                onFlag = viewModel::onFlagToggle,
                onPrevious = viewModel::onPrevious,
                onNext = viewModel::onNext,
                onQuestionSelect = viewModel::onQuestionSelect,
                onCheck = viewModel::onCheckCurrent,
                onSubmitClick = viewModel::onSubmitClick,
                onSubmitConfirm = viewModel::onSubmitConfirm,
                onSubmitDismiss = viewModel::onSubmitDismiss,
                onRetrySaves = viewModel::onRetrySaves,
                onSignInClick = onSignInClick,
            ),
    )

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text(stringResource(R.string.exam_title_leave)) },
            text = {
                Text(
                    stringResource(
                        if (state.isMock) {
                            R.string.exam_body_leave_mock
                        } else {
                            R.string.exam_body_leave_practice
                        },
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmExit = false
                    viewModel.audio.pause()
                    onBackClick()
                }) { Text(stringResource(R.string.exam_action_leave)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmExit = false },
                ) { Text(stringResource(R.string.exam_action_stay)) }
            },
        )
    }
}

private val NavigatorWidth = 320.dp
private val PaperMaxWidth = 760.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExamPlayerScreen(
    state: ExamPlayerUiState,
    audio: AudioState,
    actions: ExamPlayerActions,
    audioControls: AudioControls = AudioControls(),
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    windowWidth: WindowWidth = currentWindowWidth(),
) {
    val twoPane = windowWidth.isAtLeastMedium
    var showNavigator by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        modifier = Modifier.pageBackground(),
        containerColor = Color.Transparent,
        topBar = {
            PlayerTopBar(
                state = state,
                showGridButton = !twoPane && state.groups.isNotEmpty(),
                onClose = actions.onClose,
                onGridClick = { showNavigator = true },
                onRetrySaves = actions.onRetrySaves,
            )
        },
        bottomBar = {
            if (state.groups.isNotEmpty()) {
                PlayerBottomBar(
                    state = state,
                    actions = actions,
                    showSubmit = !twoPane,
                )
            }
        },
        snackbarHost = { ToeicSnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading ->
                    LoadingState(
                        message = stringResource(R.string.exam_label_opening),
                    )
                state.error != null && state.groups.isEmpty() ->
                    ErrorState(
                        error = state.error,
                        onRetry = actions.onRetry,
                        onSignInClick = actions.onSignInClick,
                    )
                state.groups.isEmpty() ->
                    ErrorState(error = AppError.Server("NOTHING_TO_PRACTICE", 409), onRetry = null)
                twoPane ->
                    Row(modifier = Modifier.fillMaxSize()) {
                        PaperColumn(state, audio, audioControls, actions, Modifier.weight(1f))
                        NavigatorPanel(
                            state,
                            actions,
                            Modifier.width(NavigatorWidth).fillMaxHeight(),
                        )
                    }
                else -> PaperColumn(state, audio, audioControls, actions, Modifier.fillMaxSize())
            }
            if (state.isSubmitting) {
                Box(
                    modifier =
                        Modifier.fillMaxSize().background(
                            CardSurface.copy(alpha = OVERLAY_ALPHA),
                        ),
                    contentAlignment = Alignment.Center,
                ) { LoadingState(message = stringResource(R.string.exam_label_submitting)) }
            }
        }
    }

    if (showNavigator && !twoPane) {
        ModalBottomSheet(
            onDismissRequest = { showNavigator = false },
            containerColor = CardSurface,
        ) {
            Column(
                modifier =
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Spacing.md)
                        .padding(bottom = Spacing.lg)
                        .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                CountsLine(state)
                QuestionNavigator(
                    groups = state.groups,
                    currentIndex = state.currentIndex,
                    onQuestionClick = {
                        showNavigator = false
                        actions.onQuestionSelect(it)
                    },
                )
                if (!state.isReview) {
                    PrimaryButton(
                        text = stringResource(R.string.exam_action_submit),
                        onClick = {
                            showNavigator = false
                            actions.onSubmitClick()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    if (state.showSubmitDialog) SubmitDialog(state, actions)
}

private val ClockMinHeight = 44.dp
private const val OVERLAY_ALPHA = 0.85f

@Composable
private fun PlayerTopBar(
    state: ExamPlayerUiState,
    showGridButton: Boolean,
    onClose: () -> Unit,
    onGridClick: () -> Unit,
    onRetrySaves: () -> Unit,
) {
    SceneHeader(scene = ToeicScene.WINDMILL, compact = true) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToeicIconButton(
                onClick = onClose,
                contentDescription = stringResource(R.string.exam_cd_close),
            ) {
                Icon(painterResource(R.drawable.ic_x), contentDescription = null)
            }
            SceneBarTitle(
                title = state.title,
                subtitle =
                    stringResource(
                        when {
                            state.isReview -> R.string.exam_label_mode_review
                            state.mode == AttemptMode.FULL_TEST -> R.string.exam_label_mode_mock
                            else -> R.string.exam_label_mode_practice
                        },
                    ),
                modifier = Modifier.weight(1f),
            )
            state.remainingSeconds?.let { seconds -> ClockPill(seconds, state.isTimeLow) }
            if (showGridButton) {
                ToeicIconButton(
                    onClick = onGridClick,
                    contentDescription = stringResource(R.string.exam_cd_open_navigator),
                ) {
                    Icon(painterResource(R.drawable.ic_layout_grid), contentDescription = null)
                }
            }
        }
        SaveIndicator(state.saveStatus, onRetrySaves)
    }
}

/** The time left, in red once it runs low. */
@Composable
private fun ClockPill(
    seconds: Long,
    isLow: Boolean,
) {
    val colors = LocalToeicColors.current
    val ink = if (isLow) BlushTone.content else colors.ink
    Row(
        modifier =
            Modifier
                .background(
                    if (isLow) BlushTone.container else colors.card,
                    MaterialTheme.shapes.small,
                ).border(Dimens.strokeThin, colors.line, MaterialTheme.shapes.small)
                .heightIn(min = ClockMinHeight)
                .padding(horizontal = Spacing.smd),
        horizontalArrangement = Arrangement.spacedBy(Spacing.space6),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_clock),
            contentDescription = null,
            tint = ink,
            modifier = Modifier.size(Dimens.iconSm),
        )
        Text(text = formatClock(seconds), style = MaterialTheme.typography.labelLarge, color = ink)
    }
}

@Composable
private fun SaveIndicator(
    status: SaveStatus,
    onRetry: () -> Unit,
) {
    when (status) {
        SaveStatus.IDLE -> Unit
        SaveStatus.SAVING ->
            Text(
                stringResource(R.string.exam_save_saving),
                style = AppTextStyles.Caption,
                color = HintText,
            )
        SaveStatus.SAVED ->
            Text(
                stringResource(R.string.exam_save_saved),
                style = AppTextStyles.Caption,
                color = MintTone.content,
            )
        SaveStatus.FAILED ->
            TextButton(onClick = onRetry) {
                Text(
                    stringResource(R.string.exam_save_failed),
                    style = AppTextStyles.Caption,
                    color = BlushTone.content,
                )
            }
    }
}

@Composable
private fun PaperColumn(
    state: ExamPlayerUiState,
    audio: AudioState,
    audioControls: AudioControls,
    actions: ExamPlayerActions,
    modifier: Modifier = Modifier,
) {
    val group = state.currentGroup ?: return
    // A new scroll position per group, so every group starts at its top.
    val scroll = rememberSaveable(group.id, saver = ScrollState.Saver) { ScrollState(0) }
    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        GroupSheet(
            group = group,
            audio = audio,
            canAnswer = state.canAnswer,
            isReview = state.isReview,
            onAnswer = actions.onAnswer,
            onFlag = actions.onFlag,
            audioControls = audioControls,
            modifier =
                Modifier
                    .widthIn(max = PaperMaxWidth)
                    .fillMaxWidth()
                    .verticalScroll(scroll)
                    .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        )
    }
}

@Composable
private fun NavigatorPanel(
    state: ExamPlayerUiState,
    actions: ExamPlayerActions,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = CardSurface,
        border = BorderStroke(Dimens.strokeThin, CardBorder),
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                stringResource(R.string.exam_title_navigator),
                style = MaterialTheme.typography.titleMedium,
                color = OceanicInk,
            )
            CountsLine(state)
            QuestionNavigator(
                groups = state.groups,
                currentIndex = state.currentIndex,
                onQuestionClick = actions.onQuestionSelect,
            )
            if (!state.isReview) {
                PrimaryButton(
                    text = stringResource(R.string.exam_action_submit),
                    onClick = actions.onSubmitClick,
                    enabled = !state.isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun CountsLine(state: ExamPlayerUiState) {
    val counts = state.groups.counts()
    Text(
        text =
            stringResource(
                R.string.exam_label_counts,
                counts.answered,
                counts.total,
                counts.flagged,
            ),
        style = MaterialTheme.typography.bodyMedium,
        color = HintText,
    )
}

@Composable
private fun PlayerBottomBar(
    state: ExamPlayerUiState,
    actions: ExamPlayerActions,
    showSubmit: Boolean,
) {
    val isLast = state.currentIndex >= state.groups.lastIndex
    Surface(color = CardSurface, border = BorderStroke(Dimens.strokeThin, CardBorder)) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToeicIconButton(
                onClick = actions.onPrevious,
                enabled = state.currentIndex > 0,
                contentDescription = stringResource(R.string.exam_cd_previous),
            ) { Icon(painterResource(R.drawable.ic_chevron_left), contentDescription = null) }
            Text(
                text =
                    stringResource(
                        R.string.exam_label_group_position,
                        state.currentIndex + 1,
                        state.groups.size,
                    ),
                style = AppTextStyles.Caption,
                color = HintText,
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                when {
                    state.canCheckCurrent ->
                        SecondaryButton(
                            text = stringResource(R.string.exam_action_check),
                            onClick = actions.onCheck,
                            isLoading = state.isChecking,
                        )
                    isLast && showSubmit && !state.isReview ->
                        PrimaryButton(
                            text = stringResource(R.string.exam_action_submit),
                            onClick = actions.onSubmitClick,
                        )
                    else -> Unit
                }
            }
            ToeicIconButton(
                onClick = actions.onNext,
                enabled = !isLast,
                contentDescription = stringResource(R.string.exam_cd_next),
            ) { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null) }
        }
    }
}

@Composable
private fun SubmitDialog(
    state: ExamPlayerUiState,
    actions: ExamPlayerActions,
) {
    val counts = state.groups.counts()
    AlertDialog(
        onDismissRequest = actions.onSubmitDismiss,
        title = { Text(stringResource(R.string.exam_title_submit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(stringResource(R.string.exam_body_submit, counts.answered, counts.total))
                if (counts.unanswered > 0) {
                    Text(
                        stringResource(R.string.exam_body_submit_unanswered, counts.unanswered),
                        color = BlushTone.content,
                    )
                }
                if (counts.flagged > 0) {
                    Text(
                        stringResource(R.string.exam_body_submit_flagged, counts.flagged),
                        color = HintText,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = actions.onSubmitConfirm,
            ) { Text(stringResource(R.string.exam_action_submit)) }
        },
        dismissButton = {
            TextButton(onClick = actions.onSubmitDismiss) {
                Text(stringResource(R.string.exam_action_keep_working))
            }
        },
        containerColor = CardSurface,
    )
}

// ---- Previews ----

@Preview(name = "Player · phone · reading", widthDp = 390, heightDp = 860)
@Composable
private fun PlayerPhonePreview() {
    ToeicSpaceTheme {
        ExamPlayerScreen(
            state = previewPlayerState(),
            audio = AudioState(),
            actions = ExamPlayerActions(),
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(name = "Player · phone · listening", widthDp = 390, heightDp = 860)
@Composable
private fun PlayerListeningPreview() {
    ToeicSpaceTheme {
        ExamPlayerScreen(
            state = previewPlayerState().copy(currentIndex = 0),
            audio =
                AudioState(
                    url = "a",
                    isPlaying = true,
                    positionMs = 12_000,
                    durationMs = 40_000,
                ),
            actions = ExamPlayerActions(),
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(name = "Player · tablet · two panes", widthDp = 1280, heightDp = 800)
@Composable
private fun PlayerTabletPreview() {
    ToeicSpaceTheme {
        ExamPlayerScreen(
            state = previewPlayerState(),
            audio = AudioState(),
            actions = ExamPlayerActions(),
            windowWidth = WindowWidth.EXPANDED,
        )
    }
}

@Preview(name = "Review · phone", widthDp = 390, heightDp = 860)
@Composable
private fun PlayerReviewPreview() {
    ToeicSpaceTheme {
        ExamPlayerScreen(
            state = previewPlayerState(review = true),
            audio = AudioState(),
            actions = ExamPlayerActions(),
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(name = "Player · error", widthDp = 390, heightDp = 700)
@Composable
private fun PlayerErrorPreview() {
    ToeicSpaceTheme {
        ExamPlayerScreen(
            state = ExamPlayerUiState(isLoading = false, error = AppError.Network),
            audio = AudioState(),
            actions = ExamPlayerActions(),
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

private fun previewPlayerState(review: Boolean = false): ExamPlayerUiState {
    val attempt = previewAttempt(review)
    return ExamPlayerUiState(
        isLoading = false,
        isReview = review,
        title = attempt.title,
        mode = attempt.mode,
        groups = buildAttemptGroups(attempt),
        currentIndex = 1,
        remainingSeconds = if (review) null else 4_235,
        saveStatus = SaveStatus.SAVED,
    )
}
