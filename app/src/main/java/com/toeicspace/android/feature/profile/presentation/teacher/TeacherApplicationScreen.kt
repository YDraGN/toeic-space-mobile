package com.toeicspace.android.feature.profile.presentation.teacher

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.model.UserRole
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.components.BottomActionBar
import com.toeicspace.android.core.ui.components.DetailScaffold
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.HeroButton
import com.toeicspace.android.core.ui.components.HeroCard
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.MascotMessage
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicTextField
import com.toeicspace.android.core.ui.components.isConnectivityError
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HeroBrushes
import com.toeicspace.android.core.ui.theme.HeroInks
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.auth.domain.FieldError
import com.toeicspace.android.feature.auth.presentation.common.messageRes
import com.toeicspace.android.feature.profile.domain.TeacherApplication
import com.toeicspace.android.feature.profile.domain.TeacherApplicationStatus
import com.toeicspace.android.feature.profile.presentation.toDisplayDate
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

private val VietnameseNumbers = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"))

@Composable
internal fun TeacherApplicationRoute(
    onBackClick: () -> Unit,
    onSessionEnded: () -> Unit,
    viewModel: TeacherApplicationViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.isSessionEnded) {
        if (uiState.isSessionEnded) onSessionEnded()
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    TeacherApplicationScreen(
        state = uiState,
        actions =
            TeacherApplicationActions(
                onBackClick = onBackClick,
                onRefresh = viewModel::onRefresh,
                onStatementChange = viewModel::onStatementChange,
                onSubmit = viewModel::onSubmit,
                onSignInAgain = viewModel::onSignInAgain,
            ),
    )
}

internal data class TeacherApplicationActions(
    val onBackClick: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onStatementChange: (String) -> Unit = {},
    val onSubmit: () -> Unit = {},
    val onSignInAgain: () -> Unit = {},
)

/** Apply to become a teacher, then follow the application until it is reviewed. */
@Composable
internal fun TeacherApplicationScreen(
    state: TeacherApplicationUiState,
    actions: TeacherApplicationActions,
    modifier: Modifier = Modifier,
) {
    val isRejected =
        state.stage == TeacherApplicationStage.FORM &&
            state.application?.status == TeacherApplicationStatus.REJECTED
    // The answer is read first. A draft left behind means the learner is already writing again.
    var isEditing by rememberSaveable { mutableStateOf(state.statement.isNotBlank()) }
    val showsForm = !isRejected || isEditing
    BackHandler(enabled = isRejected && isEditing) { isEditing = false }
    DetailScaffold(
        title = stringResource(id = R.string.teacher_application_title),
        onBackClick = actions.onBackClick,
        modifier = modifier,
        bottomBar = {
            if (state.application != null && state.stage == TeacherApplicationStage.FORM) {
                if (showsForm) {
                    SubmitBar(state = state, onSubmit = actions.onSubmit)
                } else {
                    BottomActionBar {
                        PrimaryButton(
                            text = stringResource(R.string.teacher_application_action_edit),
                            onClick = { isEditing = true },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        },
    ) {
        val application = state.application
        val stage = state.stage
        if (application == null || stage == null) {
            // The page scrolls as a whole, so these cannot take the full height themselves.
            if (state.loadError == null) {
                LoadingState(fullScreen = false)
            } else {
                LoadFailure(error = state.loadError, onRetry = actions.onRefresh)
            }
            return@DetailScaffold
        }

        state.loadError?.let { RefreshFailure(error = it, onRetry = actions.onRefresh) }
        when (stage) {
            TeacherApplicationStage.ROLE_CHANGED -> {
                StatusCard(
                    mascotResId = R.drawable.oy2_surprised,
                    titleRes = R.string.teacher_application_title_role_changed,
                    body = stringResource(id = R.string.teacher_application_body_role_changed),
                ) {
                    PrimaryButton(
                        text = stringResource(id = R.string.state_action_sign_in_again),
                        onClick = actions.onSignInAgain,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                ReviewCard(application = application)
            }
            TeacherApplicationStage.PENDING -> PendingCard(state = state, actions = actions)
            TeacherApplicationStage.TEACHER -> {
                StatusCard(
                    mascotResId = R.drawable.oy2_proud,
                    titleRes = R.string.teacher_application_title_teacher,
                )
                ReviewCard(application = application)
            }
            TeacherApplicationStage.CLOSED -> {
                ReviewCard(application = application)
                StatusCard(
                    mascotResId = R.drawable.oy2_tired,
                    titleRes = R.string.teacher_application_title_closed,
                    body = stringResource(id = R.string.teacher_application_body_closed),
                )
            }
            TeacherApplicationStage.FORM ->
                if (showsForm) {
                    if (isRejected) FeedbackCard(application = application)
                    InstructionsCard(text = application.instructions)
                    StatementForm(state = state, actions = actions)
                } else {
                    MascotMessage(
                        mascotResId = R.drawable.oy2_warm,
                        title = stringResource(R.string.teacher_application_title_not_approved),
                        body = stringResource(R.string.teacher_application_body_rejected),
                        fullScreen = false,
                    )
                    FeedbackCard(application = application)
                }
        }
    }
}

@Composable
private fun LoadFailure(
    error: AppError,
    onRetry: () -> Unit,
) {
    // The shared text for a 403 is about courses.
    val isForbidden = error.isForbidden
    ErrorState(
        error = error,
        onRetry = onRetry,
        fullScreen = false,
        title =
            if (isForbidden) {
                stringResource(id = R.string.teacher_application_title_not_allowed)
            } else {
                null
            },
        body =
            if (isForbidden) {
                stringResource(id = R.string.teacher_application_body_not_allowed)
            } else {
                null
            },
    )
}

/** The last answer stays on the page below this. */
@Composable
private fun RefreshFailure(
    error: AppError,
    onRetry: () -> Unit,
) {
    if (error.isConnectivityError) {
        OfflineBanner(error = error, onRetry = onRetry)
    } else {
        ErrorText(textRes = error.messageRes())
    }
}

@Composable
private fun ErrorText(
    @StringRes textRes: Int,
) {
    Text(
        text = stringResource(id = textRes),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun StatusCard(
    @DrawableRes mascotResId: Int,
    @StringRes titleRes: Int,
    body: String? = null,
    actions: @Composable ColumnScope.() -> Unit = {},
) {
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        MascotMessage(
            mascotResId = mascotResId,
            title = stringResource(id = titleRes),
            body = body,
            fullScreen = false,
            actions = actions,
        )
    }
}

@Composable
private fun PendingCard(
    state: TeacherApplicationUiState,
    actions: TeacherApplicationActions,
) {
    HeroCard(brush = HeroBrushes.Purple, modifier = Modifier.fillMaxWidth()) {
        MascotView(
            mascotResId = R.drawable.oy2_waiting,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Text(
            text = stringResource(id = R.string.teacher_application_title_pending),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(id = R.string.teacher_application_body_pending),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        HeroButton(
            text =
                stringResource(
                    if (state.isRefreshing) {
                        R.string.teacher_application_action_refreshing
                    } else {
                        R.string.teacher_application_action_refresh
                    },
                ),
            onClick = { if (!state.isRefreshing) actions.onRefresh() },
            contentColor = HeroInks.Purple,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    state.application?.submittedAt?.let {
        ToeicCard(modifier = Modifier.fillMaxWidth()) { CardText(text = submittedText(it)) }
    }
}

/** How the latest application ended, with the administrator's words. Nothing before a review. */
@Composable
private fun ReviewCard(application: TeacherApplication) {
    val isRejected = application.status == TeacherApplicationStatus.REJECTED
    if (!isRejected && application.status != TeacherApplicationStatus.APPROVED) return
    val tone = if (isRejected) PeachTone else MintTone
    ToeicCard(modifier = Modifier.fillMaxWidth(), containerColor = tone.container) {
        Text(
            text =
                stringResource(
                    id =
                        if (isRejected) {
                            R.string.teacher_application_title_rejected
                        } else {
                            R.string.teacher_application_title_approved
                        },
                ),
            style = MaterialTheme.typography.titleMedium,
            color = tone.content,
        )
        application.submittedAt?.let { CardCaption(text = submittedText(it), color = tone.content) }
        application.reviewNote?.let { note ->
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                CardCaption(
                    text = stringResource(id = R.string.teacher_application_label_note),
                    color = tone.content,
                )
                CardText(text = note)
            }
        }
    }
}

/** The administrator's words on a rejected application. */
@Composable
private fun FeedbackCard(application: TeacherApplication) {
    if (application.reviewNote == null && application.submittedAt == null) return
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        application.reviewNote?.let { note ->
            Text(
                text = stringResource(id = R.string.teacher_application_label_note),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            CardText(text = note)
        }
        application.submittedAt?.let { CardCaption(text = submittedText(it)) }
    }
}

@Composable
private fun InstructionsCard(text: String?) {
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(id = R.string.teacher_application_title_instructions),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FactRow(R.drawable.ic_mail, R.string.teacher_application_body_email)
        FactRow(R.drawable.ic_account, R.string.teacher_application_body_role)
        text?.let { CardText(text = it) }
    }
}

@Composable
private fun FactRow(
    @DrawableRes iconRes: Int,
    @StringRes textRes: Int,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = AccentBlue,
            modifier = Modifier.size(Dimens.iconSm),
        )
        CardText(text = stringResource(textRes))
    }
}

@Composable
private fun CardText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun CardCaption(
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Text(text = text, style = AppTextStyles.Caption, color = color)
}

@Composable
private fun submittedText(submittedAt: Instant): String =
    stringResource(
        id = R.string.teacher_application_label_submitted,
        submittedAt.atZone(ZoneId.systemDefault()).toLocalDate().toDisplayDate(),
    )

@Composable
private fun StatementForm(
    state: TeacherApplicationUiState,
    actions: TeacherApplicationActions,
) {
    val fieldErrorRes =
        state.statementError?.statementMessageRes()
            ?: R.string.teacher_application_error_statement
                .takeIf { state.submitError is AppError.Validation }
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        ToeicTextField(
            value = state.statement,
            onValueChange = actions.onStatementChange,
            label = stringResource(id = R.string.teacher_application_label_statement),
            enabled = !state.isSubmitting,
            errorText = fieldErrorRes?.let { stringResource(id = it) },
            singleLine = false,
            imeAction = ImeAction.Default,
            testTag = TestTags.TEACHER_APPLICATION_STATEMENT,
        )
        // Not the field's helper text: an error replaces that, just when the count matters most.
        CardCaption(
            text =
                stringResource(
                    id = R.string.teacher_application_hint_statement,
                    VietnameseNumbers.format(state.statementLength),
                ),
        )
    }
    state.submitError
        ?.takeUnless { it is AppError.Validation }
        ?.let { ErrorText(textRes = it.submitMessageRes()) }
}

@Composable
private fun SubmitBar(
    state: TeacherApplicationUiState,
    onSubmit: () -> Unit,
) {
    BottomActionBar(modifier = Modifier.imePadding()) {
        PrimaryButton(
            text = stringResource(id = R.string.teacher_application_action_submit),
            onClick = onSubmit,
            modifier = Modifier.weight(1f).testTag(TestTags.TEACHER_APPLICATION_SUBMIT),
            isLoading = state.isSubmitting,
            loadingText = stringResource(id = R.string.teacher_application_action_submitting),
        )
    }
}

@StringRes
private fun FieldError.statementMessageRes(): Int =
    if (this == FieldError.TooLong) R.string.teacher_application_error_too_long else messageRes()

@StringRes
private fun AppError.submitMessageRes(): Int =
    when ((this as? AppError.Server)?.code) {
        "ALREADY_PENDING" -> R.string.teacher_application_error_pending
        "APPLICATIONS_CLOSED" -> R.string.teacher_application_body_closed
        "TEACHER_INELIGIBLE" -> R.string.teacher_application_body_not_allowed
        else -> messageRes()
    }

// region Previews

private val PreviewApplication =
    TeacherApplication(
        isOpen = true,
        isTeacher = false,
        instructions = "Bạn nêu chứng chỉ, số năm giảng dạy và trình độ học viên muốn dạy.",
    )

@Composable
private fun PreviewScreen(state: TeacherApplicationUiState) {
    ToeicSpaceTheme {
        TeacherApplicationScreen(
            state = state.copy(role = UserRole.User),
            actions = TeacherApplicationActions(),
        )
    }
}

@Preview
@Composable
private fun TeacherApplicationScreenFormPreview() {
    PreviewScreen(TeacherApplicationUiState(application = PreviewApplication))
}

@Preview
@Composable
private fun TeacherApplicationScreenRejectedPreview() {
    PreviewScreen(
        TeacherApplicationUiState(
            application =
                PreviewApplication.copy(
                    status = TeacherApplicationStatus.REJECTED,
                    reviewNote = "Bạn bổ sung chứng chỉ giảng dạy nhé.",
                    submittedAt = Instant.EPOCH,
                ),
        ),
    )
}

@Preview
@Composable
private fun TeacherApplicationScreenPendingPreview() {
    PreviewScreen(
        TeacherApplicationUiState(
            application =
                PreviewApplication.copy(
                    status = TeacherApplicationStatus.PENDING,
                    submittedAt = Instant.EPOCH,
                ),
        ),
    )
}

@Preview
@Composable
private fun TeacherApplicationScreenApprovedPreview() {
    PreviewScreen(
        TeacherApplicationUiState(
            application =
                PreviewApplication.copy(
                    isTeacher = true,
                    status = TeacherApplicationStatus.APPROVED,
                ),
        ),
    )
}

@Preview
@Composable
private fun TeacherApplicationScreenClosedPreview() {
    PreviewScreen(
        TeacherApplicationUiState(application = PreviewApplication.copy(isOpen = false)),
    )
}

@Preview
@Composable
private fun TeacherApplicationScreenErrorPreview() {
    PreviewScreen(TeacherApplicationUiState(loadError = AppError.ServerUnreachable))
}

// endregion
