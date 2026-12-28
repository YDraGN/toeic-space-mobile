package com.toeicspace.android.feature.vocabulary.presentation.library

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.components.ListenIconButton
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.components.ToeicTextField
import com.toeicspace.android.core.ui.components.ToneLabel
import com.toeicspace.android.core.ui.components.toErrorStateContent
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.vocabulary.domain.LibraryLimits
import com.toeicspace.android.feature.vocabulary.domain.LibraryWord
import com.toeicspace.android.feature.vocabulary.domain.VocabularyWord
import com.toeicspace.android.feature.vocabulary.domain.WordField
import com.toeicspace.android.feature.vocabulary.presentation.components.WordSpeaker
import com.toeicspace.android.feature.vocabulary.presentation.components.labelRes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryWordSheet(
    word: LibraryWord,
    state: LibraryUiState,
    actions: LibraryActions,
    speaker: WordSpeaker,
) {
    ModalBottomSheet(
        onDismissRequest = actions.onWordDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        LibraryWordContent(
            word = word,
            state = state,
            actions = actions,
            speaker = speaker,
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.xl),
        )
    }
}

/** The word in full; for a saved word also its folder, the learner's note and the way out. */
@Composable
internal fun LibraryWordContent(
    word: LibraryWord,
    state: LibraryUiState,
    actions: LibraryActions,
    speaker: WordSpeaker,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        WordHeader(word = word.word, speaker = speaker)
        WordStateLabels(word)
        WordMeaning(word.word)
        AiFillSection(word = word, aiFill = state.aiFill, onAiFill = actions.onAiFill)
        if (word.savedWordId == null) {
            PrimaryButton(
                text = stringResource(R.string.library_action_save_word),
                onClick = actions.onSaveMistake,
                isLoading = state.isSaving,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            if (state.folders.isNotEmpty()) {
                FolderPicker(
                    folders = state.folders,
                    selectedId = word.folderId,
                    onSelect = actions.onMoveWord,
                )
            }
            NoteEditor(
                word = word,
                isSaving = state.isSaving,
                onSave = actions.onNoteSave,
                onRemove = actions.onRemoveWordClick,
            )
        }
    }
}

@Composable
private fun WordHeader(
    word: VocabularyWord,
    speaker: WordSpeaker,
) {
    Column {
        Text(
            text = word.headword,
            style = MaterialTheme.typography.headlineLarge,
            color = OceanicInk,
            modifier = Modifier.semantics { heading() },
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                word.phonetic?.let {
                    Text(text = it, style = MaterialTheme.typography.bodyMedium, color = InkSoft)
                }
                ToneLabel(text = stringResource(word.partOfSpeech.labelRes()), tone = LilacTone)
            }
            ListenIconButton(
                onClick = { speaker.speak(word.headword) },
                contentDescription = stringResource(R.string.vocab_cd_play_audio, word.headword),
                isPlaying = speaker.speaking == word.headword,
            )
        }
    }
}

@Composable
private fun WordMeaning(word: VocabularyWord) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = word.meaningVi,
        style = MaterialTheme.typography.titleMedium,
        color = colors.onSurface,
    )
    word.definitionEn?.let {
        Text(text = it, style = AppTextStyles.ReadingBody, color = colors.onSurfaceVariant)
    }
    val example = word.example ?: return
    val bar = AccentBlue
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .drawBehind { drawRect(bar, size = Size(ExampleBar.toPx(), size.height)) }
                .padding(start = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(text = example, style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
        word.exampleVi?.let {
            Text(text = it, style = AppTextStyles.TranslationSmall, color = colors.onSurfaceVariant)
        }
    }
}

/** Offers AI for the blank fields of a private word, then says what it added. */
@Composable
private fun AiFillSection(
    word: LibraryWord,
    aiFill: AiFillState?,
    onAiFill: () -> Unit,
) {
    val mine = aiFill?.takeIf { it.savedWordId == word.savedWordId }
    if (word.canAiFill) {
        SecondaryButton(
            text = stringResource(R.string.library_action_ai_fill),
            onClick = onAiFill,
            enabled = aiFill?.isRunning != true,
            isLoading = mine?.isRunning == true,
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_sparkles),
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSm),
                )
            },
        )
    }
    val text =
        when (val status = mine?.status) {
            null -> null
            AiFillStatus.Running -> stringResource(R.string.library_msg_ai_fill_running)
            is AiFillStatus.Done ->
                if (status.filled.isEmpty()) {
                    stringResource(R.string.library_msg_ai_fill_nothing)
                } else {
                    stringResource(
                        R.string.library_msg_ai_fill_done,
                        status.filled.map { stringResource(it.labelRes()) }.joinToString(", "),
                    )
                }
            is AiFillStatus.Failed ->
                if ((status.error as? AppError.Server)?.status == HTTP_TOO_MANY_REQUESTS) {
                    stringResource(R.string.library_msg_ai_fill_busy)
                } else {
                    stringResource(status.error.toErrorStateContent().bodyRes)
                }
        }
    text?.let {
        Text(
            text = it,
            style = AppTextStyles.Caption,
            color =
                if (mine?.status is AiFillStatus.Failed) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

private const val HTTP_TOO_MANY_REQUESTS = 429
private val ExampleBar = 4.dp

@StringRes
private fun WordField.labelRes(): Int =
    when (this) {
        WordField.MEANING_VI -> R.string.library_field_meaning
        WordField.PHONETIC -> R.string.library_field_phonetic
        WordField.DEFINITION_EN -> R.string.library_field_definition
        WordField.EXAMPLE -> R.string.library_field_example
        WordField.EXAMPLE_VI -> R.string.library_field_example_vi
    }

/** The note, with its save key beside the way out of the notebook. */
@Composable
private fun NoteEditor(
    word: LibraryWord,
    isSaving: Boolean,
    onSave: (String) -> Unit,
    onRemove: () -> Unit,
) {
    var note by rememberSaveable(word.word.id) { mutableStateOf(word.note.orEmpty()) }
    ToeicTextField(
        value = note,
        onValueChange = { note = it.take(LibraryLimits.NOTE) },
        label = stringResource(R.string.library_label_note),
        singleLine = false,
        imeAction = ImeAction.Default,
    )
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        SecondaryButton(
            text = stringResource(R.string.library_action_remove_word),
            onClick = onRemove,
            enabled = !isSaving,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        PrimaryButton(
            text = stringResource(R.string.library_action_save_note),
            onClick = { onSave(note) },
            enabled = note.trim() != word.note.orEmpty().trim(),
            isLoading = isSaving,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
    }
}

@ThemePreviews
@Composable
private fun LibraryWordContentPreview() {
    PreviewTheme {
        LibraryWordContent(
            word = PreviewLibraryWords[0],
            state = PreviewLibraryState,
            actions = LibraryActions(),
            speaker = { },
            modifier = Modifier.padding(Spacing.lg),
        )
    }
}

@ThemePreviews
@Composable
private fun MistakeContentPreview() {
    PreviewTheme {
        LibraryWordContent(
            word = PreviewLibraryWords[1].copy(savedWordId = null, mistakeCount = 3),
            state = PreviewLibraryState,
            actions = LibraryActions(),
            speaker = { },
            modifier = Modifier.padding(Spacing.lg),
        )
    }
}
