package com.toeicspace.android.feature.classes.presentation.assignment

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.classes.domain.AssignmentAttempts
import com.toeicspace.android.feature.classes.domain.AssignmentFeedback
import com.toeicspace.android.feature.classes.domain.AssignmentFile
import com.toeicspace.android.feature.classes.domain.ClassAssignment
import com.toeicspace.android.feature.classes.domain.Submission
import com.toeicspace.android.feature.classes.domain.SubmissionGrade
import com.toeicspace.android.feature.classes.domain.SubmissionHistory
import com.toeicspace.android.feature.classes.domain.SubmissionStatus
import com.toeicspace.android.feature.classes.presentation.components.TonePill

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = AppTextStyles.SectionTitle,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun MutedText(text: String) {
    Text(
        text = text,
        style = AppTextStyles.Caption,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun BodyText(text: String) {
    Text(
        text = text,
        style = AppTextStyles.ReadingBody,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

/** Name and size of a file, with what can be done with it at the end. */
@Composable
private fun FileRow(
    file: AssignmentFile,
    trailing: @Composable () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_paperclip),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(Dimens.iconSm),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = file.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            MutedText(Formatter.formatShortFileSize(LocalContext.current, file.sizeBytes))
        }
        trailing()
    }
}

@Composable
private fun RowSpinner() {
    CircularProgressIndicator(
        modifier = Modifier.size(Dimens.progressSm),
        strokeWidth = Dimens.strokeThin,
    )
}

@Composable
private fun OpenableFileRow(
    file: AssignmentFile,
    state: AssignmentDetailUiState,
    onOpen: (fileId: String) -> Unit,
) {
    FileRow(file = file) {
        if (state.openingFileId == file.id) {
            RowSpinner()
        } else {
            ToeicIconButton(
                onClick = { onOpen(file.id) },
                enabled = state.openingFileId == null,
                contentDescription = stringResource(R.string.assignment_cd_open_file, file.name),
            ) {
                Icon(painter = painterResource(R.drawable.ic_eye), contentDescription = null)
            }
        }
    }
}

/** What the teacher wrote and attached. */
@Composable
internal fun InstructionsCard(
    assignment: ClassAssignment,
    state: AssignmentDetailUiState,
    actions: AssignmentDetailActions,
) {
    val files = state.attachments.orEmpty()
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.assignment_section_instructions))
        assignment.instructions?.let { BodyText(it) }
        files.forEach { OpenableFileRow(file = it, state = state, onOpen = actions.onFileOpen) }
        when {
            state.attachmentsFailed && state.attachments == null ->
                MutedText(stringResource(R.string.assignment_error_attachments))
            assignment.instructions == null && state.attachments != null && files.isEmpty() ->
                MutedText(stringResource(R.string.assignment_body_no_instructions))
        }
    }
}

/** Files uploaded but not handed in yet: nothing counts until "Nộp bài". */
@Composable
internal fun PendingFilesCard(
    history: SubmissionHistory,
    state: AssignmentDetailUiState,
    actions: AssignmentDetailActions,
) {
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.assignment_section_pending))
        MutedText(turnsText(used = history.used, remaining = history.remaining))
        history.pendingFiles.forEach { file ->
            FileRow(file = file) {
                if (state.removingFileId == file.id) {
                    RowSpinner()
                } else {
                    ToeicIconButton(
                        onClick = { actions.onFileRemove(file.id) },
                        enabled = !state.isBusy,
                        contentDescription =
                            stringResource(R.string.assignment_cd_remove_file, file.name),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_trash),
                            contentDescription = null,
                        )
                    }
                }
            }
        }
        state.upload?.let { UploadRow(upload = it, onCancel = actions.onUploadCancel) }
        if (state.canAddFile && state.upload == null) {
            SecondaryButton(
                text = stringResource(R.string.assignment_action_add_file),
                onClick = actions.onAddFileClick,
                enabled = !state.isBusy,
                shape = PillShape,
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_plus),
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconSm),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        MutedText(
            stringResource(
                if (history.canSubmit) {
                    R.string.assignment_body_file_rules
                } else {
                    R.string.assignment_body_no_more_files
                },
            ),
        )
    }
}

@Composable
private fun UploadRow(
    upload: UploadUiState,
    onCancel: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                text = stringResource(R.string.assignment_label_uploading, upload.fileName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // All sent, but the server still has to store it: show that it is not stuck.
            if (upload.progress in 0.01f..0.99f) {
                LinearProgressIndicator(
                    progress = { upload.progress },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
        TextButton(onClick = onCancel) { Text(stringResource(R.string.assignment_action_cancel)) }
    }
}

@Composable
internal fun SubmissionsCard(
    history: SubmissionHistory,
    state: AssignmentDetailUiState,
    actions: AssignmentDetailActions,
) {
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.assignment_section_submissions))
        if (history.versions.isEmpty()) {
            MutedText(
                stringResource(
                    if (history.status == SubmissionStatus.OVERDUE) {
                        R.string.assignment_body_overdue
                    } else {
                        R.string.assignment_body_no_submissions
                    },
                ),
            )
        }
        history.versions.forEach { version ->
            SubmissionItem(
                version = version,
                isOfficial = version.id == history.officialSubmissionId,
                maxScore = history.maxScore,
                state = state,
                onOpen = actions.onFileOpen,
            )
        }
    }
}

@Composable
private fun SubmissionItem(
    version: Submission,
    isOfficial: Boolean,
    maxScore: Double,
    state: AssignmentDetailUiState,
    onOpen: (fileId: String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.assignment_label_version, version.version),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (version.isLate) {
                TonePill(stringResource(R.string.assignment_state_late), PeachTone)
            }
            if (isOfficial) {
                TonePill(stringResource(R.string.assignment_label_official), MintTone)
            }
        }
        MutedText(version.submittedAt.momentText())
        version.files.forEach { OpenableFileRow(file = it, state = state, onOpen = onOpen) }
        version.grade?.let { GradeText(grade = it, maxScore = maxScore) }
    }
}

@Composable
private fun GradeText(
    grade: SubmissionGrade,
    maxScore: Double,
) {
    Text(
        text =
            stringResource(
                R.string.assignment_value_score,
                grade.score.scoreText(),
                maxScore.scoreText(),
            ),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary,
    )
    grade.feedback?.let { BodyText(it) }
}

@Composable
internal fun AttemptsCard(
    attempts: AssignmentAttempts,
    state: AssignmentDetailUiState,
) {
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.assignment_section_attempts))
        BodyText(turnsText(used = attempts.used, remaining = attempts.remaining))
        when {
            attempts.canResume ->
                TonePill(stringResource(R.string.assignment_label_in_progress), SkyTone)
            attempts.remaining == 0 ->
                TonePill(stringResource(R.string.assignment_label_no_turns), BlushTone)
            !state.canTakeAssessment ->
                MutedText(stringResource(R.string.assignment_body_cannot_start))
        }
    }
}

@Composable
internal fun FeedbackCard(feedback: AssignmentFeedback?) {
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.assignment_section_feedback))
        if (feedback == null) {
            MutedText(stringResource(R.string.assignment_body_no_feedback))
        } else {
            BodyText(feedback.text)
            feedback.updatedAt?.let { MutedText(it.momentText()) }
        }
    }
}
