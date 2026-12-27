package com.toeicspace.android.feature.vocabulary.presentation.library

import android.content.ClipData
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicFilterChip
import com.toeicspace.android.core.ui.components.ToeicTextField
import com.toeicspace.android.core.ui.components.ToneLabel
import com.toeicspace.android.core.ui.components.toErrorStateContent
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.PillShape
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.SoftPageGradientBrush
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.vocabulary.domain.ImportFormat
import com.toeicspace.android.feature.vocabulary.domain.ImportItem
import com.toeicspace.android.feature.vocabulary.domain.ImportLimits
import com.toeicspace.android.feature.vocabulary.domain.ImportPreviewItem
import com.toeicspace.android.feature.vocabulary.domain.ImportProblem
import com.toeicspace.android.feature.vocabulary.domain.ImportRejection
import com.toeicspace.android.feature.vocabulary.domain.LibraryFolder
import com.toeicspace.android.feature.vocabulary.domain.PartOfSpeech
import com.toeicspace.android.feature.vocabulary.presentation.components.VocabularyTopBar
import com.toeicspace.android.feature.vocabulary.presentation.components.labelRes
import kotlinx.coroutines.launch

private const val HTTP_TOO_MANY_REQUESTS = 429

/** A long paste scrolls inside the field, so the rest of the form stays in reach. */
private val TextFieldMaxHeight = 320.dp

data class WordImportActions(
    val onBackClick: () -> Unit = {},
    val onDone: () -> Unit = {},
    val onFormatSelect: (ImportFormat) -> Unit = {},
    val onTextChange: (String) -> Unit = {},
    val onPreview: () -> Unit = {},
    val onRowToggle: (Int) -> Unit = {},
    val onSelectAll: (Boolean) -> Unit = {},
    val onFolderSelect: (String?) -> Unit = {},
    val onCategoriesSelect: (Boolean) -> Unit = {},
    val onEdit: () -> Unit = {},
    val onImport: () -> Unit = {},
    val onRetry: () -> Unit = {},
)

@Composable
internal fun WordImportRoute(
    onBackClick: () -> Unit,
    onDone: () -> Unit,
    viewModel: WordImportViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    WordImportScreen(
        state = state,
        actions =
            WordImportActions(
                onBackClick = onBackClick,
                onDone = onDone,
                onFormatSelect = viewModel::onFormatSelect,
                onTextChange = viewModel::onTextChange,
                onPreview = viewModel::onPreview,
                onRowToggle = viewModel::onRowToggle,
                onSelectAll = viewModel::onSelectAll,
                onFolderSelect = viewModel::onFolderSelect,
                onCategoriesSelect = viewModel::onCategoriesSelect,
                onEdit = viewModel::onEdit,
                onImport = viewModel::onImport,
                onRetry = viewModel::onRetry,
            ),
    )
}

/** Paste a list, check what was read, choose where it goes, save, see what happened. */
@Composable
internal fun WordImportScreen(
    state: WordImportUiState,
    actions: WordImportActions,
    modifier: Modifier = Modifier,
) {
    val run = state.run
    // Asked again for every run: one may finish while the question is open.
    var confirmsLeave by rememberSaveable(run?.isRunning) { mutableStateOf(false) }
    val onBack: () -> Unit = {
        when {
            run?.isRunning == true -> confirmsLeave = true
            run != null -> actions.onDone()
            state.rows != null -> actions.onEdit()
            else -> actions.onBackClick()
        }
    }
    BackHandler(enabled = run != null || state.rows != null, onBack = onBack)
    Scaffold(
        modifier = modifier.background(SoftPageGradientBrush),
        containerColor = Color.Transparent,
        topBar = {
            VocabularyTopBar(
                title = stringResource(R.string.word_import_title),
                onBackClick = onBack,
            )
        },
        bottomBar = { ImportBar(state = state, actions = actions) },
    ) { innerPadding ->
        Box(
            modifier =
                Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val content = Modifier.widthIn(max = LibraryMaxWidth).fillMaxWidth()
            when {
                run?.isRunning == true -> RunningContent(run = run, modifier = content)
                run != null ->
                    ResultContent(
                        state = state,
                        run = run,
                        actions = actions,
                        modifier = content,
                    )
                state.rows != null ->
                    PreviewContent(
                        state = state,
                        rows = state.rows,
                        actions = actions,
                        modifier = content,
                    )
                else -> InputContent(state = state, actions = actions, modifier = content)
            }
        }
    }
    if (confirmsLeave && run?.isRunning == true) {
        LeaveDialog(onLeave = actions.onDone, onStay = { confirmsLeave = false })
    }
}

@Composable
private fun LeaveDialog(
    onLeave: () -> Unit,
    onStay: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onStay,
        title = { Text(stringResource(R.string.word_import_dialog_leave_title)) },
        text = {
            Text(
                text = stringResource(R.string.word_import_dialog_leave_body),
                style = AppTextStyles.ReadingBody,
            )
        },
        confirmButton = {
            TextButton(onClick = onLeave) {
                Text(
                    text = stringResource(R.string.word_import_dialog_leave_confirm),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onStay) {
                Text(stringResource(R.string.word_import_dialog_leave_stay))
            }
        },
    )
}

/** The main action of the current step, always in reach under a long list. */
@Composable
private fun ImportBar(
    state: WordImportUiState,
    actions: WordImportActions,
) {
    val run = state.run
    if (run?.isRunning == true) return
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = Spacing.md, vertical = Spacing.smd),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = LibraryMaxWidth).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            when {
                run != null -> ResultButtons(run = run, actions = actions)
                state.rows != null -> {
                    if (state.selectedCount > 0) {
                        BarButton(
                            text =
                                stringResource(
                                    R.string.word_import_action_import,
                                    state.selectedCount,
                                ),
                            onClick = actions.onImport,
                        )
                    }
                    BarSecondaryButton(
                        text = stringResource(R.string.word_import_action_edit),
                        onClick = actions.onEdit,
                    )
                }
                else ->
                    BarButton(
                        text = stringResource(R.string.word_import_action_preview),
                        onClick = actions.onPreview,
                        enabled = state.canPreview,
                        isLoading = state.isParsing,
                    )
            }
        }
    }
}

@Composable
private fun ResultButtons(
    run: ImportRun,
    actions: WordImportActions,
) {
    val retryCount = run.retryable.size
    if (retryCount > 0) {
        BarButton(
            text = stringResource(R.string.word_import_action_retry, retryCount),
            onClick = actions.onRetry,
        )
    } else {
        BarButton(
            text = stringResource(R.string.word_import_action_done),
            onClick = actions.onDone,
        )
    }
    BarSecondaryButton(
        text =
            stringResource(
                if (run.isFullySaved) {
                    R.string.word_import_action_another
                } else {
                    R.string.word_import_action_edit
                },
            ),
        onClick = actions.onEdit,
    )
}

@Composable
private fun BarButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    isLoading: Boolean = false,
) {
    PrimaryButton(
        text = text,
        onClick = onClick,
        enabled = enabled,
        isLoading = isLoading,
        shape = PillShape,
        modifier = Modifier.fillMaxWidth().testTag(TestTags.LIBRARY_SAVE),
    )
}

@Composable
private fun BarSecondaryButton(
    text: String,
    onClick: () -> Unit,
) {
    SecondaryButton(
        text = text,
        onClick = onClick,
        shape = PillShape,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun InputContent(
    state: WordImportUiState,
    actions: WordImportActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            ToeicFilterChip(
                text = stringResource(R.string.word_import_format_list),
                selected = state.format == ImportFormat.LIST,
                onClick = { actions.onFormatSelect(ImportFormat.LIST) },
            )
            ToeicFilterChip(
                text = stringResource(R.string.word_import_format_json),
                selected = state.format == ImportFormat.JSON,
                onClick = { actions.onFormatSelect(ImportFormat.JSON) },
            )
        }
        Text(
            text =
                stringResource(
                    when (state.format) {
                        ImportFormat.LIST -> R.string.word_import_body_list
                        ImportFormat.JSON -> R.string.word_import_body_json
                    },
                ),
            style = AppTextStyles.ReadingBody,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.format == ImportFormat.JSON) CopyPromptButton()
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            ToeicTextField(
                value = state.text,
                onValueChange = actions.onTextChange,
                label = stringResource(R.string.word_import_label_text),
                singleLine = false,
                imeAction = ImeAction.Default,
                modifier = Modifier.heightIn(max = TextFieldMaxHeight),
            )
            Text(
                text =
                    stringResource(
                        R.string.word_import_label_length,
                        state.text.length,
                        ImportLimits.TEXT,
                    ),
                style = AppTextStyles.Caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (state.isTextCut) {
            ErrorText(stringResource(R.string.word_import_error_cut, ImportLimits.TEXT))
        }
        state.parseError?.let { ErrorText(stringResource(it.textRes())) }
    }
}

@Composable
private fun CopyPromptButton() {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var isCopied by remember { mutableStateOf(false) }
    SecondaryButton(
        text =
            stringResource(
                if (isCopied) {
                    R.string.word_import_action_copied
                } else {
                    R.string.word_import_action_copy_prompt
                },
            ),
        onClick = {
            scope.launch {
                clipboard.setClipEntry(
                    ClipData.newPlainText(null, AiImportPrompt).toClipEntry(),
                )
                isCopied = true
            }
        },
        shape = PillShape,
        leadingIcon = {
            Icon(
                painter =
                    painterResource(
                        if (isCopied) R.drawable.ic_check else R.drawable.ic_copy,
                    ),
                contentDescription = null,
                modifier = Modifier.size(Dimens.iconSm),
            )
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ErrorText(text: String) {
    Text(
        text = text,
        style = AppTextStyles.ReadingBody,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@StringRes
private fun AppError.textRes(): Int {
    val server = this as? AppError.Server
    return when {
        server?.code == CODE_INVALID_IMPORT_JSON -> R.string.word_import_error_json
        server?.code == CODE_FOLDER_NOT_FOUND -> R.string.word_import_error_folder_gone
        server?.status == HTTP_TOO_MANY_REQUESTS -> R.string.word_import_error_rate_limited
        else -> toErrorStateContent().bodyRes
    }
}

@StringRes
private fun ImportProblem.textRes(): Int =
    when (this) {
        ImportProblem.NO_LATIN_LETTER -> R.string.word_import_problem_no_latin
        ImportProblem.TOO_MANY_WORDS -> R.string.word_import_problem_too_many_words
        ImportProblem.TOO_LONG -> R.string.word_import_problem_too_long
        ImportProblem.MEANING_MISSING -> R.string.word_import_problem_meaning_missing
        ImportProblem.OTHER -> R.string.word_import_problem_other
    }

@Composable
private fun PreviewContent(
    state: WordImportUiState,
    rows: List<ImportRow>,
    actions: WordImportActions,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        if (rows.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    title = stringResource(R.string.word_import_title_empty),
                    body = stringResource(R.string.word_import_body_empty),
                    fullScreen = false,
                )
            }
        } else {
            item(key = "target") { Target(state = state, actions = actions) }
            item(key = "counts") { Counts(state = state, rows = rows, actions = actions) }
        }
        itemsIndexed(items = rows, key = { index, _ -> index }) { index, row ->
            PreviewRow(row = row, onToggle = { actions.onRowToggle(index) })
        }
        if (state.rejected.isNotEmpty()) {
            item(key = "rejected-title") {
                Text(
                    text =
                        stringResource(
                            R.string.word_import_label_rejected,
                            state.rejected.size,
                        ),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = Spacing.sm),
                )
            }
            itemsIndexed(
                items = state.rejected,
                key = { index, _ -> "rejected-$index" },
            ) { _, rejection ->
                // JSON has no lines the learner would recognise.
                ProblemRow(
                    text =
                        if (state.format == ImportFormat.JSON) {
                            rejection.text
                        } else {
                            stringResource(
                                R.string.word_import_label_rejected_line,
                                rejection.line,
                                rejection.text,
                            )
                        },
                    problem = rejection.problem,
                )
            }
        }
    }
}

@Composable
private fun Target(
    state: WordImportUiState,
    actions: WordImportActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
        if (state.hasCategories) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                ToeicFilterChip(
                    text = stringResource(R.string.word_import_target_folder),
                    selected = !state.usesCategories,
                    onClick = { actions.onCategoriesSelect(false) },
                )
                ToeicFilterChip(
                    text = stringResource(R.string.word_import_target_categories),
                    selected = state.usesCategories,
                    onClick = { actions.onCategoriesSelect(true) },
                )
            }
        }
        if (!state.usesCategories && state.folders.isNotEmpty()) {
            FolderChips(
                folders = state.folders,
                selectedId = state.folderId,
                onSelect = actions.onFolderSelect,
            )
        }
    }
}

@Composable
private fun Counts(
    state: WordImportUiState,
    rows: List<ImportRow>,
    actions: WordImportActions,
) {
    val allSelected = rows.none { it.canSelect && !it.isSelected }
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text =
                stringResource(
                    R.string.word_import_label_counts,
                    rows.size,
                    state.selectedCount,
                ),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = { actions.onSelectAll(!allSelected) }) {
            Text(
                stringResource(
                    if (allSelected) {
                        R.string.word_import_action_select_none
                    } else {
                        R.string.word_import_action_select_all
                    },
                ),
            )
        }
    }
}

@Composable
private fun PreviewRow(
    row: ImportRow,
    onToggle: () -> Unit,
) {
    val item = row.preview.item
    val colors = MaterialTheme.colorScheme
    ToeicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(Spacing.sm)) {
        Row(
            modifier =
                Modifier.fillMaxWidth().toggleable(
                    value = row.isSelected,
                    enabled = row.canSelect,
                    role = Role.Checkbox,
                    onValueChange = { onToggle() },
                ),
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = row.isSelected,
                onCheckedChange = null,
                enabled = row.canSelect,
                modifier = Modifier.padding(Spacing.smd),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = item.headword,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                )
                item.meaningVi?.let {
                    Text(
                        text = it,
                        style = AppTextStyles.ReadingBody,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                PreviewLabels(row)
            }
        }
    }
}

@Composable
private fun PreviewLabels(row: ImportRow) {
    val preview = row.preview
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        if (!row.canSelect) {
            ToneLabel(stringResource(R.string.word_import_problem_too_long), BlushTone)
        }
        if (preview.isDuplicate) {
            ToneLabel(stringResource(R.string.word_import_label_duplicate), PeachTone)
        }
        if (preview.isExisting) {
            ToneLabel(stringResource(R.string.word_import_label_existing), MintTone)
        }
        preview.item.partOfSpeech?.let { ToneLabel(stringResource(it.labelRes()), SkyTone) }
        preview.item.category?.let { ToneLabel(it, LilacTone) }
        if (preview.item.meaningVi == null && !preview.isExisting) {
            ToneLabel(stringResource(R.string.word_import_label_no_meaning), LilacTone)
        }
    }
}

@Composable
private fun ProblemRow(
    text: String,
    problem: ImportProblem,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            text = text,
            style = AppTextStyles.ReadingBody,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        ToneLabel(text = stringResource(problem.textRes()), tone = BlushTone)
    }
}

@Composable
private fun RunningContent(
    run: ImportRun,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Text(
            text = stringResource(R.string.word_import_title_running, run.done, run.total),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (run.done == 0) {
            // Nothing to measure before the first answer.
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        } else {
            LinearProgressIndicator(
                progress = { run.done.toFloat() / run.total },
                modifier = Modifier.fillMaxWidth(),
                drawStopIndicator = {},
            )
        }
        Text(
            text = stringResource(R.string.word_import_body_running),
            style = AppTextStyles.ReadingBody,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ResultContent(
    state: WordImportUiState,
    run: ImportRun,
    actions: WordImportActions,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        item(key = "summary") { ResultSummary(run) }
        // A folder deleted meanwhile is the one failure that needs another choice.
        if ((run.error as? AppError.Server)?.code == CODE_FOLDER_NOT_FOUND) {
            item(key = "target") { Target(state = state, actions = actions) }
        }
        itemsIndexed(items = run.failed, key = { index, _ -> index }) { _, failed ->
            ProblemRow(text = failed.item.headword, problem = failed.problem)
        }
    }
}

@Composable
private fun ResultSummary(run: ImportRun) {
    Column(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        Text(
            text =
                stringResource(
                    when {
                        run.isFullySaved -> R.string.word_import_title_done
                        run.error != null -> R.string.word_import_title_stopped
                        else -> R.string.word_import_title_partial
                    },
                ),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            ToneLabel(stringResource(R.string.word_import_label_created, run.created), MintTone)
            ToneLabel(stringResource(R.string.word_import_label_updated, run.updated), SkyTone)
            if (run.failed.isNotEmpty()) {
                ToneLabel(
                    stringResource(R.string.word_import_label_failed, run.failed.size),
                    BlushTone,
                )
            }
        }
        run.error?.let { ErrorText(stringResource(it.textRes())) }
        if (run.remaining.isNotEmpty()) {
            Text(
                text = stringResource(R.string.word_import_label_remaining, run.remaining.size),
                style = AppTextStyles.ReadingBody,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val PreviewRows =
    listOf(
        ImportRow(
            ImportPreviewItem(
                ImportItem("negotiate", "đàm phán", partOfSpeech = PartOfSpeech.VERB),
            ),
            isSelected = true,
        ),
        ImportRow(ImportPreviewItem(ImportItem("invoice"), isExisting = true), isSelected = true),
        ImportRow(ImportPreviewItem(ImportItem("refund"), isDuplicate = true), isSelected = false),
    )

private val PreviewState =
    WordImportUiState(
        text = "negotiate - đàm phán\ninvoice, refund, refund\n12345",
        folders = listOf(LibraryFolder("f1", "Part 7", wordCount = 1)),
    )

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun WordImportInputPreview() {
    ToeicSpaceTheme { WordImportScreen(PreviewState, WordImportActions()) }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun WordImportJsonErrorPreview() {
    ToeicSpaceTheme {
        WordImportScreen(
            PreviewState.copy(
                format = ImportFormat.JSON,
                parseError = AppError.Server(CODE_INVALID_IMPORT_JSON, status = 400),
            ),
            WordImportActions(),
        )
    }
}

@Preview(widthDp = 390, heightDp = 800)
@Composable
private fun WordImportRowsPreview() {
    ToeicSpaceTheme {
        WordImportScreen(
            PreviewState.copy(
                rows = PreviewRows,
                rejected = listOf(ImportRejection(3, "12345", ImportProblem.NO_LATIN_LETTER)),
            ),
            WordImportActions(),
        )
    }
}

@Preview(widthDp = 390, heightDp = 500)
@Composable
private fun WordImportRunningPreview() {
    ToeicSpaceTheme {
        WordImportScreen(
            PreviewState.copy(rows = PreviewRows, run = ImportRun(total = 120, done = 50)),
            WordImportActions(),
        )
    }
}

@Preview(widthDp = 390, heightDp = 600)
@Composable
private fun WordImportStoppedPreview() {
    ToeicSpaceTheme {
        WordImportScreen(
            PreviewState.copy(
                rows = PreviewRows,
                run =
                    ImportRun(
                        total = 3,
                        created = 1,
                        failed =
                            listOf(
                                FailedImport(
                                    ImportItem("zzyzx"),
                                    ImportProblem.MEANING_MISSING,
                                ),
                            ),
                        remaining = listOf(ImportItem("refund")),
                        error = AppError.Network,
                        isRunning = false,
                    ),
            ),
            WordImportActions(),
        )
    }
}
