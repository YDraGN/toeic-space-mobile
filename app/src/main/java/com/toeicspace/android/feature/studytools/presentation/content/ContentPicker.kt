package com.toeicspace.android.feature.studytools.presentation.content

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.IconTile
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SheetPage
import com.toeicspace.android.core.ui.components.SheetTitle
import com.toeicspace.android.core.ui.components.TextLink
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicSheet
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.QuietFill
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.studytools.domain.StudyContent
import com.toeicspace.android.feature.studytools.domain.StudyCount
import com.toeicspace.android.feature.studytools.domain.StudyGroup
import com.toeicspace.android.feature.studytools.domain.StudyItem
import com.toeicspace.android.feature.studytools.domain.StudyKind
import com.toeicspace.android.feature.studytools.domain.StudyLessons
import com.toeicspace.android.feature.studytools.domain.StudyStatus
import com.toeicspace.android.feature.studytools.presentation.components.ContentText
import com.toeicspace.android.feature.studytools.presentation.components.TabletPreviews
import com.toeicspace.android.feature.studytools.presentation.components.iconRes
import com.toeicspace.android.feature.studytools.presentation.components.tone
import com.toeicspace.android.feature.studytools.presentation.nameRes
import com.toeicspace.android.feature.studytools.presentation.studyKindName
import com.toeicspace.android.feature.studytools.presentation.studyLessonName

private val GameTileSize = 40.dp
private val DialogMaxWidth = 960.dp
private val DialogMaxHeight = 680.dp
private val KindListWidth = 300.dp

/** The part of the window's height the list of lessons may take inside the sheet. */
private const val LIST_HEIGHT_SHARE = 0.42f

private val WideGames = listOf(StudyKind.DICTATION, StudyKind.NEWS, StudyKind.GRAMMAR)
private val NarrowGames = listOf(StudyKind.VOCABULARY, StudyKind.VIDEO)
private val OtherKinds = listOf(StudyKind.PART, StudyKind.EXAM, StudyKind.COURSE)

/** What the picker can do; one bundle, since the sheet and the dialog pass it down alike. */
internal class ContentPickerActions(
    val onKindClick: (StudyKind) -> Unit = {},
    val onBackToKinds: () -> Unit = {},
    val onGroupClick: (String) -> Unit = {},
    val onFilterClick: (LessonFilter) -> Unit = {},
    val onNextClick: () -> Unit = {},
    val onItemClick: (StudyItem) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onSignInClick: () -> Unit = {},
    val onPick: (StudyContent?) -> Unit = {},
    val onDismiss: () -> Unit = {},
)

/**
 * Chooses what to study: a sheet on phones, one dialog with both steps side by side on tablets.
 * [noneText] is the way out without a lesson; [onPick] gets null for it.
 */
@Composable
internal fun ContentPicker(
    selected: StudyContent?,
    noneText: String,
    onPick: (StudyContent?) -> Unit,
    onDismiss: () -> Unit,
    onSignInClick: () -> Unit,
    viewModel: ContentPickerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isWide = currentWindowWidth().isAtLeastMedium
    LaunchedEffect(viewModel) { viewModel.open(selected = selected, opensKind = isWide) }
    val actions =
        ContentPickerActions(
            onKindClick = viewModel::onKindClick,
            onBackToKinds = viewModel::onBackToKinds,
            onGroupClick = viewModel::onGroupClick,
            onFilterClick = viewModel::onFilterClick,
            onNextClick = viewModel::onNextClick,
            onItemClick = viewModel::onItemClick,
            onRetry = viewModel::onRetry,
            onSignInClick = onSignInClick,
            onPick = onPick,
            onDismiss = onDismiss,
        )
    if (isWide) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            WideContentPicker(state = uiState, noneText = noneText, actions = actions)
        }
    } else {
        ToeicSheet(onDismiss = onDismiss) {
            BackHandler(enabled = uiState.kind != null, onBack = viewModel::onBackToKinds)
            PhoneContentPicker(state = uiState, noneText = noneText, actions = actions)
        }
    }
}

@Composable
private fun ColumnScope.PhoneContentPicker(
    state: ContentPickerUiState,
    noneText: String,
    actions: ContentPickerActions,
) {
    val kind = state.kind
    if (kind == null) {
        PickerHeader(
            title = stringResource(R.string.study_title_pick),
            onCloseClick = actions.onDismiss,
        )
        KindChooser(counts = state.counts, onKindClick = actions.onKindClick)
        TextLink(
            text = noneText,
            onClick = { actions.onPick(null) },
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    } else {
        PickerHeader(
            title = studyKindName(LocalResources.current, kind, state.group.orEmpty()),
            onCloseClick = actions.onDismiss,
            onBackClick = actions.onBackToKinds,
        )
        LessonList(
            state = state,
            actions = actions,
            modifier = Modifier.heightIn(max = lessonListHeight()),
        )
        PickButton(state = state, onPick = actions.onPick)
    }
}

@Composable
private fun lessonListHeight(): Dp {
    val height = LocalWindowInfo.current.containerSize.height
    return with(LocalDensity.current) { (height * LIST_HEIGHT_SHARE).toDp() }
}

@Composable
private fun WideContentPicker(
    state: ContentPickerUiState,
    noneText: String,
    actions: ContentPickerActions,
) {
    val shape = MaterialTheme.shapes.extraLarge
    Column(
        modifier =
            Modifier
                .padding(Spacing.lg)
                .widthIn(max = DialogMaxWidth)
                .heightIn(max = DialogMaxHeight)
                .fillMaxSize()
                .background(CardSurface, shape)
                .border(Dimens.strokeThin, CardBorder, shape)
                .padding(Spacing.space22),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        PickerHeader(
            title = stringResource(R.string.study_title_pick),
            onCloseClick = actions.onDismiss,
        )
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Column(
                modifier =
                    Modifier
                        .width(KindListWidth)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.smd),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                StudyKind.entries.forEach { kind ->
                    KindRow(
                        kind = kind,
                        count = state.counts[kind],
                        isSelected = kind == state.kind,
                        onClick = { actions.onKindClick(kind) },
                    )
                }
                TextLink(text = noneText, onClick = { actions.onPick(null) })
            }
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(Spacing.smd),
            ) {
                LessonList(state = state, actions = actions, modifier = Modifier.weight(1f))
                PickButton(state = state, onPick = actions.onPick)
            }
        }
    }
}

@Composable
internal fun PickerHeader(
    title: String,
    onCloseClick: () -> Unit,
    onBackClick: (() -> Unit)? = null,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBackClick != null) {
            ToeicIconButton(
                onClick = onBackClick,
                contentDescription = stringResource(R.string.common_action_back),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = null,
                )
            }
        }
        SheetTitle(text = title, modifier = Modifier.weight(1f))
        ToeicIconButton(
            onClick = onCloseClick,
            contentDescription = stringResource(R.string.common_action_close),
        ) {
            Icon(painter = painterResource(R.drawable.ic_x), contentDescription = null)
        }
    }
}

@Composable
private fun PickButton(
    state: ContentPickerUiState,
    onPick: (StudyContent?) -> Unit,
) {
    val resources = LocalResources.current
    val selected = state.selected
    val text =
        when {
            selected == null -> stringResource(R.string.study_action_pick_empty)
            selected.isNext -> stringResource(R.string.study_action_pick_next)
            else -> {
                val name =
                    if (selected.kind == StudyKind.DICTATION) {
                        stringResource(R.string.study_label_stage_inline, selected.order)
                    } else {
                        studyLessonName(resources, selected)
                    }
                stringResource(
                    if (state.isStudyingAgain) {
                        R.string.study_action_pick_again
                    } else {
                        R.string.study_action_pick
                    },
                    name,
                )
            }
        }
    PrimaryButton(
        text = text,
        onClick = { onPick(selected) },
        enabled = selected != null && selected.kind == state.kind,
        modifier = Modifier.fillMaxWidth(),
    )
}

// --- Kinds ---

@Composable
private fun KindChooser(
    counts: Map<StudyKind, StudyCount>,
    onKindClick: (StudyKind) -> Unit,
) {
    SectionName(text = stringResource(R.string.study_section_games))
    // Large text needs the whole width of a row for each name.
    if (LocalDensity.current.fontScale > MAX_TILE_FONT_SCALE) {
        (WideGames + NarrowGames).forEach { KindRow(it, counts[it], onClick = { onKindClick(it) }) }
    } else {
        KindTiles(kinds = WideGames, counts = counts, isTall = true, onKindClick = onKindClick)
        KindTiles(kinds = NarrowGames, counts = counts, isTall = false, onKindClick = onKindClick)
    }
    SectionName(text = stringResource(R.string.study_section_exam_course))
    OtherKinds.forEach { KindRow(it, counts[it], onClick = { onKindClick(it) }) }
}

private const val MAX_TILE_FONT_SCALE = 1.3f

@Composable
private fun SectionName(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        color = OceanicInk,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun KindTiles(
    kinds: List<StudyKind>,
    counts: Map<StudyKind, StudyCount>,
    isTall: Boolean,
    onKindClick: (StudyKind) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.smd)) {
        kinds.forEach { kind ->
            ToeicCard(
                onClick = { onKindClick(kind) },
                contentPadding = PaddingValues(Spacing.smd),
                modifier = Modifier.weight(1f),
            ) {
                val text: @Composable () -> Unit = {
                    ContentText(
                        title = stringResource(kind.nameRes),
                        body = countText(kind, counts[kind]),
                    )
                }
                val tile: @Composable () -> Unit = {
                    IconTile(iconRes = kind.iconRes, tone = kind.tone(), size = GameTileSize)
                }
                if (isTall) {
                    tile()
                    text()
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        tile()
                        text()
                    }
                }
            }
        }
    }
}

@Composable
private fun KindRow(
    kind: StudyKind,
    count: StudyCount?,
    onClick: () -> Unit,
    isSelected: Boolean = false,
) {
    ToeicCard(
        onClick = onClick,
        raised = false,
        containerColor = if (isSelected) QuietFill else CardSurface,
        contentPadding = PaddingValues(horizontal = Spacing.smd, vertical = Spacing.sm),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(iconRes = kind.iconRes, tone = kind.tone(), size = GameTileSize)
            ContentText(
                title = stringResource(kind.nameRes),
                body = countText(kind, count),
                modifier = Modifier.weight(1f),
            )
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = OceanicInk,
                modifier = Modifier.size(Dimens.iconSm),
            )
        }
    }
}

/** "3/100 màn"; null while the numbers are on their way or cannot be read. */
@Composable
private fun countText(
    kind: StudyKind,
    count: StudyCount?,
): String? {
    if (kind == StudyKind.PART) return stringResource(R.string.study_value_parts)
    if (count == null) return null
    val total = count.total
    val done = count.done
    return when (kind) {
        StudyKind.VOCABULARY -> stringResource(R.string.study_value_words_known, done)
        StudyKind.COURSE -> stringResource(R.string.study_value_courses, done)
        StudyKind.DICTATION -> stringResource(R.string.study_value_stages, done, total ?: 0)
        StudyKind.VIDEO -> stringResource(R.string.study_value_videos, done, total ?: 0)
        StudyKind.EXAM -> stringResource(R.string.study_value_exams, done, total ?: 0)
        else -> stringResource(R.string.study_value_lessons, done, total ?: 0)
    }
}

// --- Previews ---

private val PreviewCounts =
    mapOf(
        StudyKind.DICTATION to StudyCount(3, 100),
        StudyKind.NEWS to StudyCount(3, 24),
        StudyKind.GRAMMAR to StudyCount(7, 44),
        StudyKind.VOCABULARY to StudyCount(126),
        StudyKind.VIDEO to StudyCount(5, 40),
        StudyKind.EXAM to StudyCount(1, 10),
        StudyKind.COURSE to StudyCount(2),
    )

private fun previewItem(
    number: Int,
    status: StudyStatus,
    done: Int = 0,
) = StudyItem(
    content = StudyContent(StudyKind.DICTATION, "$number", group = "1", order = number),
    status = status,
    done = done,
    total = 28,
    stars = if (status == StudyStatus.DONE) 3 else 0,
)

internal val PreviewPickerState =
    ContentPickerUiState(
        counts = PreviewCounts,
        kind = StudyKind.DICTATION,
        group = "1",
        lessons =
            StudyLessons(
                groups = (1..5).map { StudyGroup("$it", order = it) },
                selectedGroup = "1",
                items =
                    listOf(
                        previewItem(1, StudyStatus.DONE),
                        previewItem(2, StudyStatus.DONE),
                        previewItem(3, StudyStatus.DOING, done = 6),
                        previewItem(4, StudyStatus.LOCKED),
                    ),
            ),
        selected = StudyContent(StudyKind.DICTATION, "2", group = "1", order = 2),
    )

@ThemePreviews
@Composable
private fun KindChooserPreview() {
    PreviewTheme {
        SheetPage(mascotResId = null) {
            PhoneContentPicker(
                state = ContentPickerUiState(counts = PreviewCounts),
                noneText = "Chỉ nhắc giờ, không chọn bài",
                actions = ContentPickerActions(),
            )
        }
    }
}

@ThemePreviews
@Composable
private fun LessonChooserPreview() {
    PreviewTheme {
        SheetPage(mascotResId = null) {
            PhoneContentPicker(PreviewPickerState, noneText = "", actions = ContentPickerActions())
        }
    }
}

@TabletPreviews
@Composable
private fun WideContentPickerPreview() {
    PreviewTheme {
        WideContentPicker(
            state = PreviewPickerState,
            noneText = "Chỉ nhắc giờ, không chọn bài",
            actions = ContentPickerActions(),
        )
    }
}
