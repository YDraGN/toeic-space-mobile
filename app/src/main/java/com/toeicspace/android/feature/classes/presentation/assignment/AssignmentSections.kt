package com.toeicspace.android.feature.classes.presentation.assignment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.DashedCard
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicListDivider
import com.toeicspace.android.core.ui.components.ToeicListRow
import com.toeicspace.android.core.ui.components.ToeicListSection
import com.toeicspace.android.core.ui.components.ToeicSectionHeader
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.classes.domain.AssignmentAttempts
import com.toeicspace.android.feature.classes.domain.ClassAssignment
import com.toeicspace.android.feature.classes.domain.Submission
import com.toeicspace.android.feature.classes.domain.SubmissionHistory
import com.toeicspace.android.feature.classes.domain.SubmissionStatus
import com.toeicspace.android.feature.classes.presentation.components.FileRow
import com.toeicspace.android.feature.classes.presentation.components.OpenableFileRow
import com.toeicspace.android.feature.classes.presentation.components.RowSpinner
import com.toeicspace.android.feature.classes.presentation.components.TonePill
import com.toeicspace.android.feature.classes.presentation.components.UploadRow
import java.time.Instant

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

/** What the teacher wrote and attached. */
@Composable
internal fun InstructionsCard(
    assignment: ClassAssignment,
    state: AssignmentDetailUiState,
    actions: AssignmentDetailActions,
) {
    val files = state.attachments.orEmpty()
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        ToeicSectionHeader(
            title = stringResource(R.string.assignment_section_instructions),
            iconRes = R.drawable.ic_info,
            tone = SkyTone,
        )
        assignment.instructions?.let { BodyText(it) }
        files.forEach { OpenableFileRow(it, state.openingFileId, onOpen = actions.onFileOpen) }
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
    DashedCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(Spacing.md)) {
        ToeicSectionHeader(
            title = stringResource(R.string.assignment_section_pending),
            iconRes = R.drawable.ic_paperclip,
            tone = PeachTone,
        )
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
                when {
                    history.canSubmit -> R.string.assignment_body_file_rules
                    state.isClassPaused && history.remaining != 0 ->
                        R.string.assignment_body_class_paused
                    else -> R.string.assignment_body_no_more_files
                },
            ),
        )
    }
}

/** Every version handed in, newest first. One with a single file opens it from its row. */
@Composable
internal fun SubmissionsSection(
    history: SubmissionHistory,
    state: AssignmentDetailUiState,
    actions: AssignmentDetailActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
        ToeicSectionHeader(
            title = stringResource(R.string.assignment_section_submissions),
            iconRes = R.drawable.ic_file_text,
        )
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
            return@Column
        }
        ToeicListSection {
            history.versions.sortedByDescending { it.version }.forEachIndexed { index, version ->
                if (index > 0) ToeicListDivider()
                SubmissionRow(
                    version = version,
                    isOfficial = version.id == history.officialSubmissionId,
                    openingFileId = state.openingFileId,
                    onOpen = actions.onFileOpen,
                )
            }
        }
    }
}

@Composable
private fun SubmissionRow(
    version: Submission,
    isOfficial: Boolean,
    openingFileId: String?,
    onOpen: (fileId: String) -> Unit,
) {
    val onlyFile = version.files.singleOrNull()
    val tone = if (isOfficial) MintTone else SkyTone
    ToeicListRow(
        iconRes = R.drawable.ic_file_text,
        iconBackground = tone.container,
        iconTint = tone.content,
        label = stringResource(R.string.assignment_label_version, version.version),
        supportingText =
            listOfNotNull(version.submittedAt.momentText(), onlyFile?.name).joinToString(" · "),
        onClick = onlyFile?.let { { if (openingFileId == null) onOpen(it.id) } },
        trailing = {
            if (onlyFile != null && onlyFile.id == openingFileId) {
                RowSpinner()
            } else if (version.isLate) {
                TonePill(stringResource(R.string.assignment_state_late), BlushTone)
            } else {
                TonePill(stringResource(R.string.assignment_state_on_time), MintTone)
            }
        },
    )
    if (version.files.size > 1) {
        Column(modifier = Modifier.padding(horizontal = Spacing.md)) {
            version.files.forEach { OpenableFileRow(it, openingFileId, onOpen = onOpen) }
        }
    }
}

@Composable
internal fun AttemptsCard(
    attempts: AssignmentAttempts,
    state: AssignmentDetailUiState,
) {
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        ToeicSectionHeader(
            title = stringResource(R.string.assignment_section_attempts),
            iconRes = R.drawable.ic_pencil,
            tone = LilacTone,
        )
        BodyText(turnsText(used = attempts.used, remaining = attempts.remaining))
        when {
            attempts.canResume ->
                TonePill(stringResource(R.string.assignment_label_in_progress), SkyTone)
            attempts.remaining == 0 ->
                TonePill(stringResource(R.string.assignment_label_no_turns), BlushTone)
            !state.canTakeAssessment ->
                MutedText(
                    stringResource(
                        if (state.isClassPaused) {
                            R.string.assignment_body_class_paused
                        } else {
                            R.string.assignment_body_cannot_start
                        },
                    ),
                )
        }
    }
}

/** The teacher's words, and when they were written if that is known. */
@Composable
internal fun FeedbackSection(
    text: String?,
    updatedAt: Instant? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
        ToeicSectionHeader(
            title = stringResource(R.string.assignment_section_feedback),
            iconRes = R.drawable.ic_message,
            tone = LilacTone,
        )
        ToeicCard(modifier = Modifier.fillMaxWidth()) {
            if (text == null) {
                MutedText(stringResource(R.string.assignment_body_no_feedback))
            } else {
                BodyText(text)
                updatedAt?.let { MutedText(it.momentText()) }
            }
        }
    }
}
