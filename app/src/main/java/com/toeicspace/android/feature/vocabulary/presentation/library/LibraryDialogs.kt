package com.toeicspace.android.feature.vocabulary.presentation.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.AskSheet
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.SheetButtons
import com.toeicspace.android.core.ui.components.SheetTitle
import com.toeicspace.android.core.ui.components.ToeicSheet
import com.toeicspace.android.core.ui.components.ToeicTextField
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
            AskSheet(
                title =
                    stringResource(R.string.library_dialog_delete_folder_title, dialog.folder.name),
                body = stringResource(R.string.library_dialog_delete_folder_body),
                confirmText = stringResource(R.string.library_action_delete_folder),
                dismissText = stringResource(R.string.library_action_keep),
                isDestructive = true,
                isBusy = isSaving,
                onConfirm = actions.onDeleteFolderConfirm,
                onDismiss = actions.onDismiss,
            )
        is LibraryDialog.RemoveWord ->
            AskSheet(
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
                confirmText = stringResource(R.string.library_action_delete_word),
                dismissText = stringResource(R.string.library_action_keep),
                isDestructive = true,
                isBusy = isSaving,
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
    val isNew = dialog.folder == null
    ToeicSheet(onDismiss = actions.onDismiss, isBusy = isSaving) {
        SheetTitle(
            text =
                stringResource(
                    if (isNew) {
                        R.string.library_dialog_new_folder_title
                    } else {
                        R.string.library_dialog_rename_title
                    },
                ),
        )
        ToeicTextField(
            value = name,
            onValueChange = { name = it.take(LibraryLimits.FOLDER_NAME) },
            label = stringResource(R.string.library_label_folder_name),
            errorText =
                stringResource(R.string.library_error_folder_taken)
                    .takeIf { dialog.nameTaken },
            imeAction = ImeAction.Done,
        )
        SheetButtons { buttonModifier ->
            SecondaryButton(
                text = stringResource(R.string.library_action_cancel),
                onClick = actions.onDismiss,
                enabled = !isSaving,
                modifier = buttonModifier,
            )
            PrimaryButton(
                text =
                    stringResource(
                        if (isNew) {
                            R.string.library_dialog_new_folder_title
                        } else {
                            R.string.library_action_save_name
                        },
                    ),
                onClick = { actions.onFolderNameSubmit(name) },
                enabled = name.isNotBlank(),
                isLoading = isSaving,
                modifier = buttonModifier,
            )
        }
    }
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
