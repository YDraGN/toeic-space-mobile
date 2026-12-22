package com.toeicspace.android.feature.vocabulary.presentation.library

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.ToeicTextField
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.vocabulary.domain.LibraryLimits

data class LibraryDialogActions(
    val onDismiss: () -> Unit = {},
    val onFolderNameSubmit: (String) -> Unit = {},
    val onDeleteFolderConfirm: () -> Unit = {},
    val onRemoveWordConfirm: () -> Unit = {},
)

@Composable
internal fun LibraryDialogHost(
    dialog: LibraryDialog,
    isSaving: Boolean,
    actions: LibraryDialogActions,
) {
    when (dialog) {
        is LibraryDialog.EditFolder -> FolderNameDialog(dialog, isSaving, actions)
        is LibraryDialog.DeleteFolder ->
            ConfirmDialog(
                title =
                    stringResource(R.string.library_dialog_delete_folder_title, dialog.folder.name),
                body = stringResource(R.string.library_dialog_delete_folder_body),
                isSaving = isSaving,
                onConfirm = actions.onDeleteFolderConfirm,
                onDismiss = actions.onDismiss,
            )
        is LibraryDialog.RemoveWord ->
            ConfirmDialog(
                title =
                    stringResource(R.string.library_dialog_remove_title, dialog.word.word.headword),
                body =
                    stringResource(
                        if (dialog.word.isCustom) {
                            R.string.library_dialog_remove_custom_body
                        } else {
                            R.string.library_dialog_remove_body
                        },
                    ),
                isSaving = isSaving,
                onConfirm = actions.onRemoveWordConfirm,
                onDismiss = actions.onDismiss,
            )
    }
}

@Composable
private fun FolderNameDialog(
    dialog: LibraryDialog.EditFolder,
    isSaving: Boolean,
    actions: LibraryDialogActions,
) {
    var name by rememberSaveable { mutableStateOf(dialog.folder?.name.orEmpty()) }
    AlertDialog(
        onDismissRequest = actions.onDismiss,
        title = {
            Text(
                stringResource(
                    if (dialog.folder == null) {
                        R.string.library_dialog_new_folder_title
                    } else {
                        R.string.library_dialog_rename_title
                    },
                ),
            )
        },
        text = {
            ToeicTextField(
                value = name,
                onValueChange = { name = it.take(LibraryLimits.FOLDER_NAME) },
                label = stringResource(R.string.library_label_folder_name),
                errorText =
                    stringResource(R.string.library_error_folder_taken)
                        .takeIf { dialog.nameTaken },
                imeAction = ImeAction.Done,
            )
        },
        confirmButton = {
            TextButton(
                onClick = { actions.onFolderNameSubmit(name) },
                enabled = name.isNotBlank() && !isSaving,
            ) { Text(stringResource(R.string.library_action_save)) }
        },
        dismissButton = {
            TextButton(onClick = actions.onDismiss) {
                Text(stringResource(R.string.library_action_cancel))
            }
        },
    )
}

@Composable
private fun ConfirmDialog(
    title: String,
    body: String,
    isSaving: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text = body, style = AppTextStyles.ReadingBody) },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !isSaving) {
                Text(
                    text = stringResource(R.string.library_action_delete),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.library_action_cancel)) }
        },
    )
}

@Preview
@Composable
private fun FolderNameDialogPreview() {
    ToeicSpaceTheme {
        LibraryDialogHost(
            dialog = LibraryDialog.EditFolder(folder = null, nameTaken = true),
            isSaving = false,
            actions = LibraryDialogActions(),
        )
    }
}

@Preview
@Composable
private fun RemoveWordDialogPreview() {
    ToeicSpaceTheme {
        LibraryDialogHost(
            dialog = LibraryDialog.RemoveWord(PreviewLibraryWords[1]),
            isSaving = false,
            actions = LibraryDialogActions(),
        )
    }
}
