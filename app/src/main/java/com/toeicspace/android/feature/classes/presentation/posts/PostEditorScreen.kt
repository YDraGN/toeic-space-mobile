package com.toeicspace.android.feature.classes.presentation.posts

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicSnackbarHost
import com.toeicspace.android.core.ui.components.ToeicTextField
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.classes.domain.AssignmentFile
import com.toeicspace.android.feature.classes.domain.PostLimits
import com.toeicspace.android.feature.classes.presentation.assignment.AssignmentMaxWidth
import com.toeicspace.android.feature.classes.presentation.components.ClassesPageBackground
import com.toeicspace.android.feature.classes.presentation.components.ClassesTopBar
import com.toeicspace.android.feature.classes.presentation.components.FileRow
import com.toeicspace.android.feature.classes.presentation.components.UploadRow
import com.toeicspace.android.feature.classes.presentation.components.UploadUiState

data class PostEditorActions(
    val onCloseClick: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onTitleChange: (String) -> Unit = {},
    val onContentChange: (String) -> Unit = {},
    val onAddFileClick: () -> Unit = {},
    val onUploadCancel: () -> Unit = {},
    val onFileRemove: (fileId: String) -> Unit = {},
    val onSave: () -> Unit = {},
    val onDiscardConfirm: () -> Unit = {},
    val onDiscardDismiss: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

@Composable
internal fun PostEditorRoute(
    onClose: () -> Unit,
    viewModel: PostEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val filePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.onFilePicked(uri.toString())
        }
    LaunchedEffect(viewModel) { viewModel.closed.collect { onClose() } }
    BackHandler(enabled = state.isChanged || state.isSaving, onBack = viewModel::onCloseClick)
    PostEditorScreen(
        state = state,
        actions =
            PostEditorActions(
                onCloseClick = viewModel::onCloseClick,
                onRetry = viewModel::onRetry,
                onTitleChange = viewModel::onTitleChange,
                onContentChange = viewModel::onContentChange,
                onAddFileClick = {
                    filePicker.launch(
                        PostLimits.MimeTypeByExtension.values
                            .distinct()
                            .toTypedArray(),
                    )
                },
                onUploadCancel = viewModel::onUploadCancel,
                onFileRemove = viewModel::onFileRemove,
                onSave = viewModel::onSave,
                onDiscardConfirm = viewModel::onDiscardConfirm,
                onDiscardDismiss = viewModel::onDiscardDismiss,
                onMessageShown = viewModel::onMessageShown,
            ),
    )
}

/** Writes a new discussion, with files, or changes the words of one. */
@Composable
internal fun PostEditorScreen(
    state: PostEditorUiState,
    actions: PostEditorActions,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    PostMessageEffect(state.message, snackbarHostState, actions.onMessageShown)
    ClassesPageBackground(modifier = modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { ToeicSnackbarHost(snackbarHostState) },
            topBar = {
                ClassesTopBar(
                    title =
                        stringResource(
                            if (state.isEditing) {
                                R.string.post_title_edit
                            } else {
                                R.string.post_title_new
                            },
                        ),
                    onBackClick = actions.onCloseClick,
                    compact = true,
                )
            },
            bottomBar = { SaveBar(state = state, onSave = actions.onSave) },
        ) { innerPadding ->
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
            ) {
                val error = state.error
                when {
                    state.isLoading ->
                        LoadingState(message = stringResource(R.string.post_label_loading_post))
                    error != null ->
                        ErrorState(
                            error = error,
                            onRetry = actions.onRetry.takeUnless { error.isPostGone },
                            title = stringResource(R.string.post_title_post_error),
                            body = stringResource(error.postMessageRes()),
                        )
                    else -> EditorForm(state = state, actions = actions)
                }
            }
        }
    }
    if (state.isConfirmingDiscard) {
        ConfirmDialog(
            title = stringResource(R.string.post_dialog_discard_title),
            body = stringResource(R.string.post_dialog_discard_body),
            confirmText = stringResource(R.string.post_action_discard),
            dismissText = stringResource(R.string.post_action_keep_writing),
            onConfirm = actions.onDiscardConfirm,
            onDismiss = actions.onDiscardDismiss,
        )
    }
}

@Composable
private fun SaveBar(
    state: PostEditorUiState,
    onSave: () -> Unit,
) {
    if (state.isLoading || state.error != null) return
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = Spacing.md, vertical = Spacing.smd),
        contentAlignment = Alignment.Center,
    ) {
        PrimaryButton(
            text =
                stringResource(
                    if (state.isEditing) {
                        R.string.post_action_save
                    } else {
                        R.string.post_action_publish
                    },
                ),
            onClick = onSave,
            enabled = state.canSave,
            isLoading = state.isSaving,
            shape = PillShape,
            modifier = Modifier.widthIn(max = AssignmentMaxWidth).fillMaxWidth(),
        )
    }
}

@Composable
private fun EditorForm(
    state: PostEditorUiState,
    actions: PostEditorActions,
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
            ToeicCard(modifier = Modifier.fillMaxWidth()) {
                ToeicTextField(
                    value = state.title,
                    onValueChange = actions.onTitleChange,
                    label = stringResource(R.string.post_field_title),
                    enabled = !state.isSaving,
                    errorText = textProblem(state.title, PostLimits.MAX_TITLE),
                )
                ToeicTextField(
                    value = state.content,
                    onValueChange = actions.onContentChange,
                    label = stringResource(R.string.post_field_content),
                    enabled = !state.isSaving,
                    errorText = textProblem(state.content, PostLimits.MAX_CONTENT),
                    singleLine = false,
                    imeAction = ImeAction.Default,
                    testTag = TestTags.POST_CONTENT_FIELD,
                )
            }
            if (!state.isEditing || state.files.isNotEmpty()) {
                FilesCard(state = state, actions = actions)
            }
        }
    }
}

@Composable
private fun FilesCard(
    state: PostEditorUiState,
    actions: PostEditorActions,
) {
    ToeicCard(modifier = Modifier.fillMaxWidth()) {
        state.files.forEach { file ->
            FileRow(file = file) {
                if (!state.isEditing) {
                    ToeicIconButton(
                        onClick = { actions.onFileRemove(file.id) },
                        enabled = !state.isSaving,
                        contentDescription =
                            stringResource(R.string.assignment_cd_remove_file, file.name),
                    ) {
                        Icon(painterResource(R.drawable.ic_x), contentDescription = null)
                    }
                }
            }
        }
        state.upload?.let { UploadRow(upload = it, onCancel = actions.onUploadCancel) }
        if (!state.isEditing) {
            SecondaryButton(
                text = stringResource(R.string.post_action_add_file),
                onClick = actions.onAddFileClick,
                enabled = state.canAddFile,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Text(
            text =
                stringResource(
                    if (state.isEditing) {
                        R.string.post_body_files_kept
                    } else {
                        R.string.post_body_files
                    },
                ),
            style = AppTextStyles.Caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun PostEditorScreenPreview() {
    ToeicSpaceTheme {
        PostEditorScreen(
            state =
                PostEditorUiState(
                    title = "Xin ghi chú",
                    content = "Có bạn nào ghi lại Part 3 hôm nay không?",
                    files = listOf(AssignmentFile("f1", "de-part-3.pdf", 240_000)),
                    upload = UploadUiState("ghi-am.mp3", 0.4f),
                ),
            actions = PostEditorActions(),
        )
    }
}
