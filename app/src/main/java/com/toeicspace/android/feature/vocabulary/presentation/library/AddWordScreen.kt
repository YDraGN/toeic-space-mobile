package com.toeicspace.android.feature.vocabulary.presentation.library

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.components.BottomActionBar
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicFilterChip
import com.toeicspace.android.core.ui.components.ToeicTextField
import com.toeicspace.android.core.ui.components.pageBackground
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.vocabulary.domain.LibraryFolder
import com.toeicspace.android.feature.vocabulary.domain.PartOfSpeech
import com.toeicspace.android.feature.vocabulary.presentation.components.VocabularyTopBar
import com.toeicspace.android.feature.vocabulary.presentation.components.labelRes

data class AddWordActions(
    val onBackClick: () -> Unit = {},
    val onHeadwordChange: (String) -> Unit = {},
    val onMeaningChange: (String) -> Unit = {},
    val onExampleChange: (String) -> Unit = {},
    val onExampleViChange: (String) -> Unit = {},
    val onPartOfSpeechSelect: (PartOfSpeech) -> Unit = {},
    val onFolderSelect: (String?) -> Unit = {},
    val onLookup: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onImportClick: () -> Unit = {},
)

@Composable
internal fun AddWordRoute(
    onBackClick: () -> Unit,
    onImportClick: (folderId: String?) -> Unit,
    viewModel: AddWordViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.isSaved) { if (state.isSaved) onBackClick() }
    AddWordScreen(
        state = state,
        actions =
            AddWordActions(
                onBackClick = onBackClick,
                onHeadwordChange = viewModel::onHeadwordChange,
                onMeaningChange = viewModel::onMeaningChange,
                onExampleChange = viewModel::onExampleChange,
                onExampleViChange = viewModel::onExampleViChange,
                onPartOfSpeechSelect = viewModel::onPartOfSpeechSelect,
                onFolderSelect = viewModel::onFolderSelect,
                onLookup = viewModel::onLookup,
                onSave = viewModel::onSave,
                onImportClick = { onImportClick(state.folderId) },
            ),
    )
}

/** Type a word, let the dictionary fill in the rest, correct it if needed, save. */
@Composable
internal fun AddWordScreen(
    state: AddWordUiState,
    actions: AddWordActions,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.pageBackground(),
        containerColor = Color.Transparent,
        topBar = {
            VocabularyTopBar(
                title = stringResource(R.string.library_action_add_word),
                onBackClick = actions.onBackClick,
                compact = true,
            )
        },
        bottomBar = {
            BottomActionBar {
                PrimaryButton(
                    text = stringResource(R.string.library_action_save_word),
                    onClick = actions.onSave,
                    enabled = state.canSave,
                    isLoading = state.isSaving,
                    modifier = Modifier.weight(1f).testTag(TestTags.LIBRARY_SAVE),
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier =
                    Modifier
                        .widthIn(max = LibraryMaxWidth)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                ToeicCard(modifier = Modifier.fillMaxWidth(), itemSpacing = Spacing.md) {
                    LookupFields(state = state, actions = actions)
                    DetailFields(state = state, actions = actions)
                }
                SecondaryButton(
                    text = stringResource(R.string.library_action_import),
                    onClick = actions.onImportClick,
                    enabled = !state.isSaving,
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_file_text),
                            contentDescription = null,
                            modifier = Modifier.size(Dimens.iconSm),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun LookupFields(
    state: AddWordUiState,
    actions: AddWordActions,
) {
    ToeicTextField(
        value = state.headword,
        onValueChange = actions.onHeadwordChange,
        label = stringResource(R.string.library_label_headword),
        isRequired = true,
        enabled = !state.isSaving,
        supportingText = state.phonetic.takeIf(String::isNotBlank),
        imeAction = ImeAction.Search,
        keyboardActions = KeyboardActions(onSearch = { actions.onLookup() }),
    )
    SecondaryButton(
        text = stringResource(R.string.library_action_lookup),
        onClick = actions.onLookup,
        enabled = state.canLookup,
        isLoading = state.isLookingUp,
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                modifier = Modifier.size(Dimens.iconSm),
            )
        },
        modifier = Modifier.fillMaxWidth(),
    )
    state.notice?.let {
        Text(
            text = stringResource(it.textRes()),
            style = AppTextStyles.Caption,
            color = it.color(),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun AddWordNotice.color(): Color =
    if (this == AddWordNotice.SAVE_FAILED || this == AddWordNotice.LOOKUP_FAILED) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

@StringRes
private fun AddWordNotice.textRes(): Int =
    when (this) {
        AddWordNotice.LOOKUP_FAILED -> R.string.library_msg_lookup_failed
        AddWordNotice.NOTHING_FOUND -> R.string.library_msg_lookup_nothing
        AddWordNotice.ALREADY_SAVED -> R.string.library_msg_already_saved
        AddWordNotice.SAVE_FAILED -> R.string.library_msg_save_failed
    }

@Composable
private fun DetailFields(
    state: AddWordUiState,
    actions: AddWordActions,
) {
    ToeicTextField(
        value = state.meaning,
        isValid = state.isMeaningFound,
        onValueChange = actions.onMeaningChange,
        label = stringResource(R.string.library_label_meaning),
        isRequired = true,
        enabled = !state.isSaving,
        singleLine = false,
    )
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            text = stringResource(R.string.library_label_part_of_speech),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            PartOfSpeech.entries.forEach { pos ->
                ToeicFilterChip(
                    text = stringResource(pos.labelRes()),
                    selected = pos == state.partOfSpeech,
                    onClick = { actions.onPartOfSpeechSelect(pos) },
                )
            }
        }
    }
    ToeicTextField(
        value = state.example,
        onValueChange = actions.onExampleChange,
        label = stringResource(R.string.library_label_example),
        enabled = !state.isSaving,
        singleLine = false,
    )
    ToeicTextField(
        value = state.exampleVi,
        onValueChange = actions.onExampleViChange,
        label = stringResource(R.string.library_label_example_vi),
        enabled = !state.isSaving,
        singleLine = false,
        imeAction = ImeAction.Done,
    )
    if (state.folders.isNotEmpty()) {
        FolderPicker(
            folders = state.folders,
            selectedId = state.folderId,
            onSelect = actions.onFolderSelect,
        )
    }
}

@ScreenPreviews
@Composable
private fun AddWordPreview() {
    PreviewTheme {
        AddWordScreen(
            state =
                AddWordUiState(
                    headword = "agenda",
                    phonetic = "/əˈdʒendə/",
                    meaning = "chương trình nghị sự",
                    folders = listOf(LibraryFolder("f1", "Part 7", wordCount = 1)),
                    folderId = "f1",
                ),
            actions = AddWordActions(),
        )
    }
}

@ScreenPreviews
@Composable
private fun AddWordNoticePreview() {
    PreviewTheme {
        AddWordScreen(
            state = AddWordUiState(headword = "agenda", notice = AddWordNotice.ALREADY_SAVED),
            actions = AddWordActions(),
        )
    }
}
