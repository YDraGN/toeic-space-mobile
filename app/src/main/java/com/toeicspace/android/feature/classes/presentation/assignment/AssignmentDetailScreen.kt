package com.toeicspace.android.feature.classes.presentation.assignment

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.components.AskSheet
import com.toeicspace.android.core.ui.components.BottomActionBar
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.HeroCard
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicSnackbarHost
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HeroBrushes
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SunlitOnHero
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.classes.domain.AssignmentAttempts
import com.toeicspace.android.feature.classes.domain.AssignmentFeedback
import com.toeicspace.android.feature.classes.domain.AssignmentFile
import com.toeicspace.android.feature.classes.domain.AssignmentKind
import com.toeicspace.android.feature.classes.domain.AssignmentLimits
import com.toeicspace.android.feature.classes.domain.ClassAssignment
import com.toeicspace.android.feature.classes.domain.StudentClassStatus
import com.toeicspace.android.feature.classes.domain.Submission
import com.toeicspace.android.feature.classes.domain.SubmissionGrade
import com.toeicspace.android.feature.classes.domain.SubmissionHistory
import com.toeicspace.android.feature.classes.domain.SubmissionStatus
import com.toeicspace.android.feature.classes.presentation.components.ClassStatusNote
import com.toeicspace.android.feature.classes.presentation.components.ClassesPageBackground
import com.toeicspace.android.feature.classes.presentation.components.ClassesTopBar
import com.toeicspace.android.feature.classes.presentation.components.TonePill
import com.toeicspace.android.feature.classes.presentation.components.UploadUiState
import com.toeicspace.android.feature.classes.presentation.components.classMessageRes
import com.toeicspace.android.feature.classes.presentation.components.staleBannerError

data class AssignmentDetailActions(
    val onBackClick: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onTakeAssessment: () -> Unit = {},
    val onFileOpen: (fileId: String) -> Unit = {},
    val onAddFileClick: () -> Unit = {},
    val onUploadCancel: () -> Unit = {},
    val onFileRemove: (fileId: String) -> Unit = {},
    val onSubmitClick: () -> Unit = {},
    val onSubmitConfirm: () -> Unit = {},
    val onSubmitDismiss: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

@Composable
internal fun AssignmentDetailRoute(
    onBackClick: () -> Unit,
    onOpenAttempt: (attemptId: String) -> Unit,
    viewModel: AssignmentDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val filePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.onFilePicked(uri.toString())
        }
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is AssignmentDetailEvent.OpenAttempt -> onOpenAttempt(event.attemptId)
                is AssignmentDetailEvent.OpenUrl ->
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, event.url.toUri()))
                    } catch (_: ActivityNotFoundException) {
                        viewModel.onFileNotOpened()
                    }
            }
        }
    }
    AssignmentDetailScreen(
        state = state,
        actions =
            AssignmentDetailActions(
                onBackClick = onBackClick,
                onRefresh = viewModel::onRefresh,
                onRetry = viewModel::onRetry,
                onTakeAssessment = viewModel::onTakeAssessment,
                onFileOpen = viewModel::onFileOpen,
                onAddFileClick = {
                    filePicker.launch(
                        AssignmentLimits.MimeTypeByExtension.values
                            .distinct()
                            .toTypedArray(),
                    )
                },
                onUploadCancel = viewModel::onUploadCancel,
                onFileRemove = viewModel::onFileRemove,
                onSubmitClick = viewModel::onSubmitClick,
                onSubmitConfirm = viewModel::onSubmitConfirm,
                onSubmitDismiss = viewModel::onSubmitDismiss,
                onMessageShown = viewModel::onMessageShown,
            ),
    )
}

/** One assignment: what is asked and until when, then the test to take or the files to hand in. */
@Composable
internal fun AssignmentDetailScreen(
    state: AssignmentDetailUiState,
    actions: AssignmentDetailActions,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = state.message?.let { stringResource(it.textRes()) }
    LaunchedEffect(state.message) {
        if (messageText == null) return@LaunchedEffect
        snackbarHostState.showSnackbar(messageText)
        actions.onMessageShown()
    }
    ClassesPageBackground(modifier = modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { ToeicSnackbarHost(snackbarHostState) },
            topBar = {
                ClassesTopBar(
                    title =
                        state.assignment?.title
                            ?: stringResource(R.string.assignment_title_detail),
                    onBackClick = actions.onBackClick,
                )
            },
            bottomBar = { ActionBar(state = state, actions = actions) },
        ) { innerPadding ->
            AssignmentDetailBody(
                state = state,
                actions = actions,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
            )
        }
    }
    if (state.isConfirmingSubmit) {
        SubmitDialog(
            fileCount =
                state.history
                    ?.pendingFiles
                    ?.size ?: 0,
            onConfirm = actions.onSubmitConfirm,
            onDismiss = actions.onSubmitDismiss,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssignmentDetailBody(
    state: AssignmentDetailUiState,
    actions: AssignmentDetailActions,
    modifier: Modifier = Modifier,
) {
    val assignment = state.assignment
    val error = state.error
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = actions.onRefresh,
        modifier = modifier,
    ) {
        when {
            assignment != null ->
                AssignmentContent(assignment = assignment, state = state, actions = actions)
            error != null && !state.isLoading ->
                ErrorState(
                    error = error,
                    onRetry = actions.onRetry.takeUnless { state.isNotFound },
                    title = stringResource(R.string.assignment_title_error),
                    body =
                        stringResource(
                            if (state.isNotFound) {
                                R.string.assignment_error_not_found
                            } else {
                                error.classMessageRes()
                            },
                        ),
                )
            else -> LoadingState(message = stringResource(R.string.assignment_label_loading))
        }
    }
}

@Composable
private fun AssignmentContent(
    assignment: ClassAssignment,
    state: AssignmentDetailUiState,
    actions: AssignmentDetailActions,
) {
    Box(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier =
                Modifier
                    .widthIn(max = AssignmentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            (state.error ?: state.workError)?.let {
                OfflineBanner(error = it.staleBannerError, onRetry = actions.onRetry)
            }
            if (state.isClassPaused) ClassStatusNote(status = StudentClassStatus.PAUSED)
            val history = state.history?.takeIf { assignment.kind == AssignmentKind.FILE }
            val grade = history?.officialGrade
            if (grade != null) {
                // Marked: the result comes first, what was asked is only for reference.
                ResultHero(grade = grade, history = history)
                if (history.pendingFiles.isNotEmpty() || state.upload != null) {
                    PendingFilesCard(history = history, state = state, actions = actions)
                }
                SubmissionsSection(history = history, state = state, actions = actions)
                FeedbackSection(text = grade.feedback)
                InstructionsCard(assignment = assignment, state = state, actions = actions)
                DatesCard(assignment = assignment, showsDeadline = true)
            } else {
                SummaryCard(assignment = assignment, state = state)
                DatesCard(assignment = assignment, showsDeadline = false)
                InstructionsCard(assignment = assignment, state = state, actions = actions)
            }
            if (history != null && grade == null) {
                PendingFilesCard(history = history, state = state, actions = actions)
                SubmissionsSection(history = history, state = state, actions = actions)
            }
            if (assignment.kind != AssignmentKind.FILE) {
                state.attempts?.let { AttemptsCard(attempts = it, state = state) }
                FeedbackSection(
                    text = state.feedback?.text,
                    updatedAt = state.feedback?.updatedAt,
                )
            }
            if (state.history == null && state.attempts == null && state.workError == null) {
                LoadingState(fullScreen = false)
            }
        }
    }
}

/** What to do and until when, on the orange card; the other dates sit in the card below. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummaryCard(
    assignment: ClassAssignment,
    state: AssignmentDetailUiState,
) {
    val cardState = assignment.stateAt(state.now)
    val turns =
        state.history?.let { turnsText(used = it.used, remaining = it.remaining) }
            ?: state.attempts?.let { turnsText(used = it.used, remaining = it.remaining) }
            ?: assignment.maxAttempts?.let { stringResource(R.string.assignment_value_max, it) }
            ?: stringResource(R.string.assignment_value_unlimited)
    HeroCard(brush = HeroBrushes.Orange) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            TonePill(text = stringResource(cardState.labelRes), tone = cardState.tone)
            TonePill(text = assignment.formatText(), tone = LilacTone)
        }
        Text(text = assignment.title, style = MaterialTheme.typography.headlineMedium)
        HeroFact(iconRes = R.drawable.ic_clock, text = assignment.deadlineText())
        HeroFact(iconRes = R.drawable.ic_refresh, text = turns)
    }
}

@Composable
private fun DatesCard(
    assignment: ClassAssignment,
    showsDeadline: Boolean,
) {
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        Fact(
            label = stringResource(R.string.assignment_label_open_from),
            value = assignment.availableFrom.momentText(),
        )
        if (showsDeadline && assignment.dueAt != null) {
            Fact(
                label = stringResource(R.string.assignment_label_due),
                value = assignment.dueAt.momentText(),
            )
        }
        assignment.closeAt?.let {
            Fact(
                label = stringResource(R.string.assignment_label_close),
                value = it.momentText(),
            )
        }
    }
}

/** The mark that counts, and how many more versions can be handed in. */
@Composable
private fun ResultHero(
    grade: SubmissionGrade,
    history: SubmissionHistory,
) {
    HeroCard(brush = HeroBrushes.Green) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.assignment_label_official),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text =
                        stringResource(
                            R.string.assignment_value_mark,
                            grade.score.scoreText(),
                            history.maxScore.scoreText(),
                        ),
                    style = MaterialTheme.typography.headlineLarge,
                    color = SunlitOnHero,
                )
                Text(
                    text = turnsText(used = history.used, remaining = history.remaining),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            MascotView(
                mascotResId = R.drawable.oy2_proud,
                size = Dimens.mascotSm,
                isFloating = false,
            )
        }
    }
}

@Composable
private fun HeroFact(
    @DrawableRes iconRes: Int,
    text: String,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = SunlitOnHero,
            modifier = Modifier.size(Dimens.iconSm),
        )
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Fact(
    label: String,
    value: String,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            text = label,
            style = AppTextStyles.Caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ActionBar(
    state: AssignmentDetailUiState,
    actions: AssignmentDetailActions,
) {
    val history = state.history
    val attempts = state.attempts
    val isFile = state.assignment?.kind == AssignmentKind.FILE
    val isVisible =
        state.assignment != null &&
            if (isFile) history?.canSubmit == true else state.canTakeAssessment
    if (!isVisible) return
    val isAgain = isFile && history?.versions?.isNotEmpty() == true
    // Nothing chosen yet for another version: the button starts with choosing.
    val isChoosing = isAgain && history?.pendingFiles?.isEmpty() == true && state.canAddFile
    val remaining = history?.remaining
    BottomActionBar {
        PrimaryButton(
            text =
                when {
                    isAgain && remaining != null ->
                        stringResource(R.string.assignment_action_submit_again_left, remaining)
                    isAgain -> stringResource(R.string.assignment_action_submit_again)
                    isFile -> stringResource(R.string.assignment_action_submit)
                    attempts?.canResume == true -> stringResource(R.string.assignment_action_resume)
                    (attempts?.used ?: 0) > 0 -> stringResource(R.string.assignment_action_again)
                    else -> stringResource(R.string.assignment_action_start)
                },
            onClick =
                when {
                    isChoosing -> actions.onAddFileClick
                    isFile -> actions.onSubmitClick
                    else -> actions.onTakeAssessment
                },
            enabled = !state.isBusy && (!isFile || isChoosing || state.canSubmit),
            isLoading = state.isSubmitting || state.isStarting,
            modifier =
                Modifier.weight(1f).testTag(TestTags.ASSIGNMENT_ACTION),
        )
    }
}

@Composable
private fun SubmitDialog(
    fileCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AskSheet(
        title = stringResource(R.string.assignment_dialog_submit_title),
        body = stringResource(R.string.assignment_dialog_submit_body, fileCount),
        confirmText = stringResource(R.string.assignment_action_submit),
        dismissText = stringResource(R.string.assignment_action_not_yet),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        mascotResId = R.drawable.oy2_determined,
    )
}

private val PreviewFiles =
    listOf(
        AssignmentFile("f1", "de-bai-email.pdf", 240_000),
        AssignmentFile("f2", "bai-lam-ban-nhap.docx", 1_800_000),
    )

private val PreviewFileState =
    AssignmentDetailUiState(
        assignment = previewAssignment("a1", "Viết email xin nghỉ phép", AssignmentKind.FILE),
        now = PreviewAssignmentNow,
        isLoading = false,
        attachments = PreviewFiles.take(1),
        history =
            SubmissionHistory(
                maxAttempts = 3,
                used = 1,
                remaining = 2,
                canSubmit = true,
                canUpload = true,
                status = SubmissionStatus.SUBMITTED,
                versions =
                    listOf(
                        Submission(
                            id = "v1",
                            version = 1,
                            submittedAt = PreviewAssignmentNow,
                            isLate = false,
                            files = PreviewFiles.takeLast(1),
                            grade = SubmissionGrade(8.5, "Bố cục tốt, chú ý thì của động từ."),
                        ),
                    ),
                pendingFiles = PreviewFiles.takeLast(1),
                officialSubmissionId = "v1",
                maxScore = 10.0,
            ),
    )

private val PreviewTestState =
    AssignmentDetailUiState(
        assignment = previewAssignment("a2", "Luyện Part 5 tuần 3", AssignmentKind.PRACTICE_SET),
        now = PreviewAssignmentNow,
        isLoading = false,
        attachments = emptyList(),
        attempts =
            AssignmentAttempts(
                maxAttempts = 3,
                used = 1,
                remaining = 2,
                activeAttemptId = "t1",
                canResume = true,
                canStart = false,
            ),
        feedback = AssignmentFeedback("Em làm tốt phần từ vựng.", PreviewAssignmentNow),
    )

@Preview(widthDp = 390, heightDp = 1300)
@Composable
private fun FileAssignmentPreview() {
    ToeicSpaceTheme { AssignmentDetailScreen(PreviewFileState, AssignmentDetailActions()) }
}

@Preview(widthDp = 390, heightDp = 1300)
@Composable
private fun FileAssignmentUploadingPreview() {
    ToeicSpaceTheme {
        AssignmentDetailScreen(
            PreviewFileState.copy(upload = UploadUiState("ghi-am-part-2.mp3", 0.4f)),
            AssignmentDetailActions(),
        )
    }
}

@Preview(widthDp = 390, heightDp = 900)
@Composable
private fun PracticeAssignmentPreview() {
    ToeicSpaceTheme { AssignmentDetailScreen(PreviewTestState, AssignmentDetailActions()) }
}

@Preview(widthDp = 1000, heightDp = 800)
@Composable
private fun PracticeAssignmentTabletPreview() {
    ToeicSpaceTheme {
        AssignmentDetailScreen(
            PreviewTestState.copy(error = AppError.Network),
            AssignmentDetailActions(),
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun AssignmentNotFoundPreview() {
    ToeicSpaceTheme {
        AssignmentDetailScreen(
            AssignmentDetailUiState(
                isLoading = false,
                error = AppError.Server("ASSIGNMENT_NOT_FOUND", 404),
            ),
            AssignmentDetailActions(),
        )
    }
}
