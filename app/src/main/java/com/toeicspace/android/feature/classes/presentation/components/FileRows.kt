package com.toeicspace.android.feature.classes.presentation.components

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
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicProgressBar
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.classes.domain.AssignmentFile

/** A file on its way to the server. */
data class UploadUiState(
    val fileName: String,
    val progress: Float = 0f,
)

/** Name and size of a file, with what can be done with it at the end. */
@Composable
internal fun FileRow(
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
            Text(
                text = Formatter.formatShortFileSize(LocalContext.current, file.sizeBytes),
                style = AppTextStyles.Caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        trailing()
    }
}

@Composable
internal fun RowSpinner() {
    CircularProgressIndicator(
        modifier = Modifier.size(Dimens.progressSm),
        strokeWidth = Dimens.strokeThin,
    )
}

@Composable
internal fun OpenableFileRow(
    file: AssignmentFile,
    openingFileId: String?,
    onOpen: (fileId: String) -> Unit,
) {
    FileRow(file = file) {
        if (openingFileId == file.id) {
            RowSpinner()
        } else {
            ToeicIconButton(
                onClick = { onOpen(file.id) },
                enabled = openingFileId == null,
                contentDescription = stringResource(R.string.assignment_cd_open_file, file.name),
            ) {
                Icon(painter = painterResource(R.drawable.ic_eye), contentDescription = null)
            }
        }
    }
}

@Composable
internal fun UploadRow(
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
                ToeicProgressBar(
                    progress = upload.progress,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
        TextButton(onClick = onCancel) { Text(stringResource(R.string.assignment_action_cancel)) }
    }
}
