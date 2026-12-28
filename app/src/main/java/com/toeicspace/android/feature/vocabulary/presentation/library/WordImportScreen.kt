package com.toeicspace.android.feature.vocabulary.presentation.library

import android.content.ClipData
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.components.AskSheet
import com.toeicspace.android.core.ui.components.BottomActionBar
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.EvenButtonRow
import com.toeicspace.android.core.ui.components.IconTile
import com.toeicspace.android.core.ui.components.MascotTip
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.SegmentedTabs
import com.toeicspace.android.core.ui.components.StatTile
import com.toeicspace.android.core.ui.components.TextLink
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicProgressBar
import com.toeicspace.android.core.ui.components.ToeicTextField
import com.toeicspace.android.core.ui.components.ToneLabel
import com.toeicspace.android.core.ui.components.pageBackground
import com.toeicspace.android.core.ui.components.toErrorStateContent
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.BrandBlue
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SubtleBorder
import com.toeicspace.android.core.ui.theme.TagTone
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
private val SliceRadius = 18.dp
private val LabelsMaxWidth = 130.dp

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
        modifier = modifier.pageBackground(),
        containerColor = Color.Transparent,
        topBar = {
            VocabularyTopBar(
                title = stringResource(R.string.word_import_title),
                onBackClick = onBack,
            )
        },
        bottomBar = { ImportBar(state = state, actions = actions, onStop = onBack) },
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
        AskSheet(
            title = stringResource(R.string.word_import_dialog_leave_title),
            body = stringResource(R.string.word_import_dialog_leave_body),
            confirmText = stringResource(R.string.word_import_dialog_leave_confirm),
            dismissText = stringResource(R.string.word_import_dialog_leave_stay),
            mascotResId = R.drawable.oy2_waiting,
            isDestructive = true,
            onConfirm = actions.onDone,
            onDismiss = { confirmsLeave = false },
        )
    }
}

/** The main action of the current step, always in reach under a long list. */
@Composable
private fun ImportBar(
    state: WordImportUiState,
    actions: WordImportActions,
    onStop: () -> Unit,
) {
    val run = state.run
    BottomActionBar(modifier = Modifier.imePadding()) {
        when {
            run?.isRunning == true -> BarOther(R.string.word_import_action_stop, onStop)
            run != null ->
                EvenButtonRow(modifier = Modifier.weight(1f), spacing = Spacing.smd) {
                    ResultButtons(run = run, actions = actions)
                }
            state.rows != null && state.rows.isEmpty() ->
                BarOther(R.string.word_import_action_edit, actions.onEdit)
            state.rows != null ->
                BarMain(
                    text = stringResource(R.string.word_import_action_import, state.selectedCount),
                    onClick = actions.onImport,
                    enabled = state.selectedCount > 0,
                )
            else ->
                BarMain(
                    text = stringResource(R.string.word_import_action_preview),
                    onClick = actions.onPreview,
                    enabled = state.canPreview,
                    isLoading = state.isParsing,
                )
        }
    }
}

@Composable
private fun RowScope.ResultButtons(
    run: ImportRun,
    actions: WordImportActions,
) {
    val retryCount = run.retryable.size
    if (retryCount > 0) {
        BarOther(R.string.word_import_action_done, actions.onDone)
        BarMain(
            text = stringResource(R.string.word_import_action_retry, retryCount),
            onClick = actions.onRetry,
        )
    } else {
        BarOther(
            textRes =
                if (run.isFullySaved) {
                    R.string.word_import_action_another
                } else {
                    R.string.word_import_action_edit
                },
            onClick = actions.onEdit,
        )
        BarMain(text = stringResource(R.string.word_import_action_done), onClick = actions.onDone)
    }
}

@Composable
private fun RowScope.BarMain(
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
        modifier = Modifier.weight(1f).testTag(TestTags.LIBRARY_SAVE),
    )
}

@Composable
private fun RowScope.BarOther(
    @StringRes textRes: Int,
    onClick: () -> Unit,
) {
    SecondaryButton(
        text = stringResource(textRes),
        onClick = onClick,
        modifier = Modifier.weight(1f),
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
        SegmentedTabs(
            items = ImportFormat.entries,
            selected = state.format,
            label = {
                stringResource(
                    when (it) {
                        ImportFormat.LIST -> R.string.word_import_format_list
                        ImportFormat.JSON -> R.string.word_import_format_json
                    },
                )
            },
            onSelect = actions.onFormatSelect,
        )
        ToeicCard(modifier = Modifier.fillMaxWidth()) {
            if (state.format == ImportFormat.JSON) {
                Hint(stringResource(R.string.word_import_body_json))
                CopyPromptButton()
            }
            ToeicTextField(
                value = state.text,
                onValueChange = actions.onTextChange,
                label = stringResource(R.string.word_import_label_text),
                singleLine = false,
                imeAction = ImeAction.Default,
                placeholder =
                    stringResource(R.string.word_import_hint_list)
                        .takeIf { state.format == ImportFormat.LIST },
                modifier = Modifier.heightIn(max = TextFieldMaxHeight),
            )
            if (state.format == ImportFormat.LIST) {
                Hint(stringResource(R.string.word_import_body_list))
            }
            Text(
                text =
                    stringResource(
                        R.string.word_import_label_length,
                        state.text.length,
                        ImportLimits.TEXT,
                    ),
                style = AppTextStyles.Caption,
                color = InkSoft,
            )
        }
        if (state.isTextCut) {
            ErrorText(stringResource(R.string.word_import_error_cut, ImportLimits.TEXT))
        }
        state.parseError?.let { ErrorText(stringResource(it.textRes())) }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text = text, style = AppTextStyles.ReadingBody, color = InkSoft)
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
    LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = PaddingValues(Spacing.md)) {
        if (rows.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    title = stringResource(R.string.word_import_title_empty),
                    body = stringResource(R.string.word_import_body_empty),
                    fullScreen = false,
                )
            }
        } else {
            item(key = "counts") { Counts(state = state, rows = rows, actions = actions) }
        }
        itemsIndexed(items = rows, key = { index, _ -> index }) { index, row ->
            PreviewRow(
                row = row,
                onToggle = { actions.onRowToggle(index) },
                modifier = Modifier.cardSlice(index, rows.size),
            )
        }
        if (state.rejected.isNotEmpty()) {
            item(key = "rejected-title") {
                GroupTitle(stringResource(R.string.word_import_label_rejected, state.rejected.size))
            }
            itemsIndexed(
                items = state.rejected,
                key = { index, _ -> "rejected-$index" },
            ) { index, rejection ->
                WordResultRow(
                    // JSON has no lines the learner would recognise.
                    title =
                        if (state.format == ImportFormat.JSON) {
                            rejection.text
                        } else {
                            stringResource(
                                R.string.word_import_label_rejected_line,
                                rejection.line,
                                rejection.text,
                            )
                        },
                    body = stringResource(rejection.problem.textRes()),
                    iconRes = R.drawable.ic_x,
                    tone = BlushTone,
                    modifier = Modifier.cardSlice(index, state.rejected.size),
                )
            }
        }
        if (rows.isNotEmpty()) item(key = "target") { Target(state = state, actions = actions) }
    }
}

@Composable
private fun GroupTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = OceanicInk,
        modifier =
            Modifier
                .padding(top = Spacing.md, bottom = Spacing.sm)
                .semantics { heading() },
    )
}

/**
 * Draws one item of a lazy list as its slice of a single card: the outline goes round the whole
 * list, with hairlines between the items.
 */
@Composable
private fun Modifier.cardSlice(
    index: Int,
    count: Int,
): Modifier {
    val fill = CardSurface
    val line = CardBorder
    val divider = SubtleBorder
    return fillMaxWidth()
        .drawBehind {
            val stroke = Dimens.strokeThin.toPx()
            val radius = CornerRadius(SliceRadius.toPx())
            val beyond = SliceRadius.toPx() * 2
            val top = if (index == 0) stroke / 2 else -beyond
            val bottom = if (index == count - 1) size.height - stroke / 2 else size.height + beyond
            val corner = Offset(stroke / 2, top)
            val area = Size(size.width - stroke, bottom - top)
            clipRect {
                drawRoundRect(fill, corner, area, radius)
                if (index > 0) {
                    drawLine(
                        color = divider,
                        start = Offset(SliceRadius.toPx(), 0f),
                        end = Offset(size.width - SliceRadius.toPx(), 0f),
                        strokeWidth = stroke,
                    )
                }
                drawRoundRect(line, corner, area, radius, Stroke(stroke))
            }
        }.padding(horizontal = Spacing.smd)
}

@Composable
private fun Target(
    state: WordImportUiState,
    actions: WordImportActions,
) {
    val hasFolder = !state.usesCategories && state.folders.isNotEmpty()
    if (!state.hasCategories && !hasFolder) return
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.smd)) {
        GroupTitle(stringResource(R.string.word_import_label_target))
        if (state.hasCategories) {
            SegmentedTabs(
                items = listOf(false, true),
                selected = state.usesCategories,
                label = { byCategory ->
                    stringResource(
                        if (byCategory) {
                            R.string.word_import_target_categories
                        } else {
                            R.string.word_import_target_folder
                        },
                    )
                },
                onSelect = actions.onCategoriesSelect,
            )
        }
        if (hasFolder) {
            FolderPicker(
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
        modifier = Modifier.padding(bottom = Spacing.sm),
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
            color = OceanicInk,
            modifier = Modifier.weight(1f),
        )
        TextLink(
            text =
                stringResource(
                    if (allSelected) {
                        R.string.word_import_action_select_none
                    } else {
                        R.string.word_import_action_select_all
                    },
                ),
            onClick = { actions.onSelectAll(!allSelected) },
        )
    }
}

@Composable
private fun PreviewRow(
    row: ImportRow,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val item = row.preview.item
    Row(
        modifier =
            modifier
                .toggleable(
                    value = row.isSelected,
                    enabled = row.canSelect,
                    role = Role.Checkbox,
                    onValueChange = { onToggle() },
                ).padding(vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = row.isSelected,
            onCheckedChange = null,
            enabled = row.canSelect,
            colors =
                CheckboxDefaults.colors(checkedColor = BrandBlue, uncheckedColor = CardBorder),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.headword,
                style = MaterialTheme.typography.titleMedium,
                color = OceanicInk,
            )
            Text(
                text =
                    item.meaningVi
                        ?: stringResource(R.string.word_import_label_no_meaning)
                            .takeUnless { row.preview.isExisting }
                            .orEmpty(),
                style = AppTextStyles.ReadingBody,
                color = InkSoft,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        PreviewLabels(row)
    }
}

@Composable
private fun PreviewLabels(row: ImportRow) {
    val preview = row.preview
    Column(
        modifier = Modifier.widthIn(max = LabelsMaxWidth),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        if (!row.canSelect) {
            ToneLabel(stringResource(R.string.word_import_problem_too_long), BlushTone)
        }
        if (preview.isDuplicate) {
            ToneLabel(stringResource(R.string.word_import_label_duplicate), PeachTone)
        }
        if (preview.isExisting) {
            ToneLabel(stringResource(R.string.word_import_label_existing), SkyTone)
        } else if (preview.item.meaningVi == null) {
            ToneLabel(stringResource(R.string.word_import_label_meaning_missing), PeachTone)
        }
        preview.item.partOfSpeech?.let { ToneLabel(stringResource(it.labelRes()), LilacTone) }
        preview.item.category?.let { ToneLabel(it, MintTone) }
    }
}

/** One word and how its saving went. */
@Composable
private fun WordResultRow(
    title: String,
    body: String,
    @DrawableRes iconRes: Int,
    tone: TagTone,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(iconRes = iconRes, tone = tone)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = OceanicInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = body,
                style = AppTextStyles.Caption,
                color = InkSoft,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Oysteic over the state of the run, for the steps that save. */
@Composable
private fun RunHeader(
    title: String,
    body: String?,
    @DrawableRes mascotResId: Int,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(bottom = Spacing.md)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        MascotView(mascotResId = mascotResId, size = Dimens.mascotLg)
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = OceanicInk,
            textAlign = TextAlign.Center,
        )
        body?.let {
            Text(
                text = it,
                style = AppTextStyles.ReadingBody,
                color = InkSoft,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun RunningContent(
    run: ImportRun,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = PaddingValues(Spacing.md)) {
        item(key = "header") {
            RunHeader(
                title = stringResource(R.string.word_import_title_running, run.done, run.total),
                body = stringResource(R.string.word_import_body_running),
                mascotResId = R.drawable.oy2_waiting,
            )
        }
        item(key = "progress") {
            Box(modifier = Modifier.padding(bottom = Spacing.md)) {
                if (run.done == 0) {
                    // Nothing to measure before the first answer.
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                } else {
                    ToeicProgressBar(progress = run.done.toFloat() / run.total)
                }
            }
        }
        itemsIndexed(items = run.items, key = { index, _ -> index }) { index, item ->
            RunningRow(run, index, item, Modifier.cardSlice(index, run.total))
        }
    }
}

@Composable
private fun RunningRow(
    run: ImportRun,
    index: Int,
    item: ImportItem,
    modifier: Modifier = Modifier,
) {
    val failure = run.failed.firstOrNull { it.item == item }
    val isDone = index < run.done
    val isSending = !isDone && index < run.done + ImportLimits.BATCH
    WordResultRow(
        title = item.headword,
        body =
            when {
                isDone && failure != null -> stringResource(failure.problem.textRes())
                item.meaningVi != null -> item.meaningVi
                isDone -> stringResource(R.string.word_import_label_saved)
                isSending -> stringResource(R.string.word_import_label_looking_up)
                else -> stringResource(R.string.word_import_label_waiting)
            },
        iconRes =
            when {
                isDone && failure != null -> R.drawable.ic_x
                isDone -> R.drawable.ic_check
                isSending -> R.drawable.ic_search
                else -> R.drawable.ic_clock
            },
        tone =
            when {
                isDone && failure != null -> BlushTone
                isDone -> MintTone
                else -> SkyTone
            },
        modifier = modifier,
    )
}

@Composable
private fun ResultContent(
    state: WordImportUiState,
    run: ImportRun,
    actions: WordImportActions,
    modifier: Modifier = Modifier,
) {
    val error = run.error
    val failedCount = run.failed.size + run.remaining.size
    LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = PaddingValues(Spacing.md)) {
        item(key = "header") {
            RunHeader(
                title =
                    stringResource(
                        when {
                            run.isFullySaved -> R.string.word_import_title_done
                            error != null -> R.string.word_import_title_stopped
                            else -> R.string.word_import_title_partial
                        },
                    ),
                body = resultBody(state, run),
                mascotResId =
                    if (run.isFullySaved) R.drawable.oy2_success else R.drawable.oy2_confused,
            )
        }
        item(key = "numbers") {
            Row(
                modifier = Modifier.height(IntrinsicSize.Min).padding(bottom = Spacing.md),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                val tile = Modifier.weight(1f).fillMaxHeight()
                StatTile(
                    value = run.created.toString(),
                    label = stringResource(R.string.word_import_label_created),
                    tone = MintTone,
                    modifier = tile,
                )
                StatTile(
                    value = run.updated.toString(),
                    label = stringResource(R.string.word_import_label_updated),
                    tone = SkyTone,
                    modifier = tile,
                )
                if (failedCount > 0) {
                    StatTile(
                        value = failedCount.toString(),
                        label = stringResource(R.string.word_import_label_failed),
                        tone = BlushTone,
                        modifier = tile,
                    )
                }
            }
        }
        if (run.isFullySaved) {
            item(key = "tip") {
                MascotTip(
                    text = stringResource(R.string.word_import_tip_saved),
                    mascotResId = R.drawable.oy2_joy,
                )
            }
        }
        // A folder deleted meanwhile is the one failure that needs another choice.
        if ((error as? AppError.Server)?.code == CODE_FOLDER_NOT_FOUND) {
            item(key = "target") {
                Box(modifier = Modifier.padding(bottom = Spacing.md)) {
                    Target(state = state, actions = actions)
                }
            }
        }
        itemsIndexed(items = run.failed, key = { index, _ -> index }) { index, failed ->
            WordResultRow(
                title = failed.item.headword,
                body = stringResource(failed.problem.textRes()),
                iconRes = R.drawable.ic_x,
                tone = BlushTone,
                modifier = Modifier.cardSlice(index, failedCount),
            )
        }
        itemsIndexed(items = run.remaining, key = { index, _ -> "left-$index" }) { index, item ->
            WordResultRow(
                title = item.headword,
                body =
                    stringResource(error?.textRes() ?: R.string.word_import_label_not_saved),
                iconRes = R.drawable.ic_x,
                tone = BlushTone,
                modifier = Modifier.cardSlice(run.failed.size + index, failedCount),
            )
        }
    }
}

/** Where the words went; or, when some are left, that trying again is safe. */
@Composable
private fun resultBody(
    state: WordImportUiState,
    run: ImportRun,
): String? {
    val folder = state.folders.firstOrNull { it.id == state.folderId && !state.usesCategories }
    return when {
        run.isFullySaved && folder != null ->
            stringResource(R.string.word_import_body_done_folder, folder.name)
        run.isFullySaved -> stringResource(R.string.word_import_body_done)
        run.retryable.isNotEmpty() -> stringResource(R.string.word_import_body_retry)
        else -> null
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

private val PreviewRun = ImportRun(items = PreviewRows.map { it.preview.item }, done = 1)

private val PreviewState =
    WordImportUiState(
        text = "negotiate - đàm phán\ninvoice, refund, refund\n12345",
        folders = listOf(LibraryFolder("f1", "Part 7", wordCount = 1)),
    )

@ScreenPreviews
@Composable
private fun WordImportInputPreview() {
    PreviewTheme { WordImportScreen(PreviewState, WordImportActions()) }
}

@ScreenPreviews
@Composable
private fun WordImportJsonErrorPreview() {
    PreviewTheme {
        WordImportScreen(
            PreviewState.copy(
                format = ImportFormat.JSON,
                parseError = AppError.Server(CODE_INVALID_IMPORT_JSON, status = 400),
            ),
            WordImportActions(),
        )
    }
}

@ScreenPreviews
@Composable
private fun WordImportRowsPreview() {
    PreviewTheme {
        WordImportScreen(
            PreviewState.copy(
                rows = PreviewRows,
                rejected = listOf(ImportRejection(3, "12345", ImportProblem.NO_LATIN_LETTER)),
            ),
            WordImportActions(),
        )
    }
}

@ScreenPreviews
@Composable
private fun WordImportRunningPreview() {
    PreviewTheme {
        WordImportScreen(
            PreviewState.copy(rows = PreviewRows, run = PreviewRun),
            WordImportActions(),
        )
    }
}

@ScreenPreviews
@Composable
private fun WordImportStoppedPreview() {
    PreviewTheme {
        WordImportScreen(
            PreviewState.copy(
                rows = PreviewRows,
                run =
                    ImportRun(
                        items = PreviewRows.map { it.preview.item },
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

@ScreenPreviews
@Composable
private fun WordImportDonePreview() {
    PreviewTheme {
        WordImportScreen(
            PreviewState.copy(
                rows = PreviewRows,
                folderId = "f1",
                run = PreviewRun.copy(done = 3, created = 2, updated = 1, isRunning = false),
            ),
            WordImportActions(),
        )
    }
}
