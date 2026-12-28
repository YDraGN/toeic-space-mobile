package com.toeicspace.android.feature.dictation.presentation.roadmap

import android.view.accessibility.AccessibilityManager
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.WindowWidth
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.SceneAppBar
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.StarRow
import com.toeicspace.android.core.ui.components.StatTile
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.ToeicProgressBar
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.components.pageBackground
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BrandGradientBrush
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.MapStageColors
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.PriceGreen
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.core.ui.theme.hardShadow
import com.toeicspace.android.feature.dictation.domain.DictationLevel
import com.toeicspace.android.feature.dictation.domain.DictationMode
import com.toeicspace.android.feature.dictation.domain.DictationRoadmap
import com.toeicspace.android.feature.dictation.domain.DictationStage
import com.toeicspace.android.feature.dictation.domain.StageState
import kotlin.math.roundToInt

private val ListMaxWidth = 640.dp
private val SidePanelWidth = 380.dp
private val RowNodeWidth = 52.dp
private val RowNodeHeight = 55.dp
private val RowNumberLift = 8.dp
private val LevelButtonMinHeight = 56.dp
private val LevelButtonShape = RoundedCornerShape(13.dp)
private val SheetMascot = 96.dp

data class DictationRoadmapActions(
    val onBackClick: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onSignInClick: () -> Unit = {},
    val onLevelSelect: (Int) -> Unit = {},
    val onStageClick: (DictationStage) -> Unit = {},
    val onDismissStage: () -> Unit = {},
    val onPlay: (DictationStage, DictationMode) -> Unit = { _, _ -> },
)

@Composable
internal fun DictationRoadmapRoute(
    onBackClick: () -> Unit,
    onSignInClick: () -> Unit,
    onPlayStage: (level: Int, stage: Int, courseId: Int, mode: DictationMode) -> Unit,
    viewModel: DictationRoadmapViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    DictationRoadmapScreen(
        state = state,
        actions =
            DictationRoadmapActions(
                onBackClick = onBackClick,
                onRetry = viewModel::onRetry,
                onSignInClick = onSignInClick,
                onLevelSelect = viewModel::onLevelSelect,
                onStageClick = viewModel::onStageClick,
                onDismissStage = viewModel::onDismissStage,
                onPlay = { stage, mode ->
                    viewModel.onDismissStage()
                    onPlayStage(state.selectedLevel, stage.number, stage.courseId, mode)
                },
            ),
    )
}

@Composable
internal fun DictationRoadmapScreen(
    state: DictationRoadmapUiState,
    actions: DictationRoadmapActions,
    modifier: Modifier = Modifier,
    windowWidth: WindowWidth = currentWindowWidth(),
) {
    val roadmap = state.roadmap
    val level = state.level
    if (roadmap == null || level == null) {
        Scaffold(
            modifier = modifier.pageBackground(),
            containerColor = Color.Transparent,
            topBar = {
                SceneAppBar(
                    title = stringResource(R.string.dictation_title),
                    onBackClick = actions.onBackClick,
                    scene = ToeicScene.WINDMILL,
                )
            },
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                if (state.error != null) {
                    ErrorState(
                        error = state.error,
                        onRetry = actions.onRetry,
                        title = stringResource(R.string.dictation_title_error_roadmap),
                    )
                } else {
                    LoadingState(message = stringResource(R.string.dictation_loading_map))
                }
            }
        }
    } else {
        LevelPage(
            roadmap = roadmap,
            level = level,
            isGuest = state.isGuest,
            actions = actions,
            isWide = windowWidth.isAtLeastMedium,
            modifier = modifier,
        )
    }
    val picked = state.pickedStage
    if (picked != null) {
        StageSheet(
            stage = picked,
            level = state.selectedLevel,
            onDismiss = actions.onDismissStage,
            onPlay = { mode -> actions.onPlay(picked, mode) },
        )
    }
}

/**
 * The map of one level with its bars on top. The list shows the same stages one below the other;
 * it opens first for a screen reader, and stands beside the map on a wide window.
 */
@Composable
private fun LevelPage(
    roadmap: DictationRoadmap,
    level: DictationLevel,
    isGuest: Boolean,
    actions: DictationRoadmapActions,
    isWide: Boolean,
    modifier: Modifier = Modifier,
) {
    val isTouchExploring = isTouchExploring()
    var isList by rememberSaveable { mutableStateOf(isTouchExploring) }
    var locateRequest by remember { mutableIntStateOf(0) }
    val showsMap = isWide || !isList
    Scaffold(
        modifier = modifier.pageBackground(),
        containerColor = Color.Transparent,
        topBar = {
            MapTopBar(
                level = level,
                isList = isList,
                canSwitch = !isWide,
                onBackClick = actions.onBackClick,
                onSwitchClick = { isList = !isList },
            )
        },
        bottomBar = {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .systemBarStrip(LocalToeicColors.current.page)
                        .navigationBarsPadding()
                        .padding(horizontal = Spacing.smd, vertical = Spacing.smd),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f).padding(end = Spacing.sm)) {
                        if (isGuest) GuestNote(onSignInClick = actions.onSignInClick)
                    }
                    if (showsMap && level.stages.any { it.state == StageState.CURRENT }) {
                        ToeicIconButton(
                            onClick = { locateRequest++ },
                            contentDescription = stringResource(R.string.dictation_cd_locate),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_target),
                                contentDescription = null,
                                tint = LocalToeicColors.current.accent,
                            )
                        }
                    }
                }
                LevelBar(
                    levels = roadmap.levels,
                    selected = level.level,
                    onSelect = actions.onLevelSelect,
                )
            }
        },
    ) { padding ->
        val map: @Composable (Modifier) -> Unit = { mapModifier ->
            StageMap(
                level = level,
                locateRequest = locateRequest,
                onStageClick = actions.onStageClick,
                bottomInset = padding.calculateBottomPadding(),
                modifier = mapModifier,
            )
        }
        when {
            isWide ->
                Row {
                    map(Modifier.weight(1f))
                    StageList(
                        level = level,
                        padding = padding,
                        actions = actions,
                        modifier = Modifier.width(SidePanelWidth),
                        showsCurrent = true,
                    )
                }
            isList -> StageList(level, padding, actions, Modifier.fillMaxWidth())
            else -> map(Modifier)
        }
    }
}

/** Covers what scrolls under the phone's own buttons, so the two do not run into each other. */
@Composable
private fun Modifier.systemBarStrip(color: Color): Modifier {
    val height = WindowInsets.navigationBars.getBottom(LocalDensity.current).toFloat()
    return drawBehind {
        drawRect(
            color = color,
            topLeft = Offset(0f, size.height - height),
            size = Size(size.width, height),
        )
    }
}

/** A screen reader is on: a list reads better than a map. */
@Composable
private fun isTouchExploring(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val manager = context.getSystemService(AccessibilityManager::class.java)
        manager?.isTouchExplorationEnabled == true
    }
}

@Composable
private fun MapTopBar(
    level: DictationLevel,
    isList: Boolean,
    canSwitch: Boolean,
    onBackClick: () -> Unit,
    onSwitchClick: () -> Unit,
) {
    val colors = LocalToeicColors.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = Spacing.smd, vertical = Spacing.smd),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToeicIconButton(
            onClick = onBackClick,
            contentDescription = stringResource(R.string.common_action_back),
        ) {
            Icon(painterResource(R.drawable.ic_chevron_left), contentDescription = null)
        }
        Row(
            modifier =
                Modifier
                    .weight(1f)
                    .heightIn(min = Dimens.smallKeySize)
                    .background(colors.card, MaterialTheme.shapes.small)
                    .border(Dimens.strokeThin, colors.line, MaterialTheme.shapes.small)
                    .padding(horizontal = Spacing.smd, vertical = Spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text =
                    stringResource(
                        R.string.dictation_label_stages_done,
                        level.stagesCompleted,
                        level.stages.size,
                    ),
                style = MaterialTheme.typography.labelLarge,
                color = colors.ink,
            )
            ToeicProgressBar(
                progress = level.stagesCompleted.toFloat() / level.stages.size.coerceAtLeast(1),
                brush = SolidColor(levelColor(level.level)),
                modifier = Modifier.weight(1f),
            )
        }
        if (canSwitch) {
            ToeicIconButton(
                onClick = onSwitchClick,
                contentDescription =
                    stringResource(
                        if (isList) {
                            R.string.dictation_cd_show_map
                        } else {
                            R.string.dictation_cd_show_list
                        },
                    ),
            ) {
                Icon(
                    painter =
                        painterResource(
                            if (isList) R.drawable.ic_map else R.drawable.ic_list,
                        ),
                    contentDescription = null,
                )
            }
        }
    }
}

private fun levelColor(level: Int): Color = MapStageColors[(level - 1).mod(MapStageColors.size)]

/** Five keys, one per level. They share the width, and scroll once large text needs more. */
@Composable
private fun LevelBar(
    levels: List<DictationLevel>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    val colors = LocalToeicColors.current
    val shape = MaterialTheme.shapes.medium
    BoxWithConstraints(
        modifier =
            Modifier
                .fillMaxWidth()
                .hardShadow(shape)
                .background(colors.card, shape)
                .border(Dimens.strokeThin, colors.line, shape)
                .padding(Spacing.space6),
    ) {
        val gaps = Spacing.space6 * (levels.size - 1).coerceAtLeast(0)
        val keyWidth = (maxWidth - gaps) / levels.size.coerceAtLeast(1)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.space6),
        ) {
            levels.forEach { level ->
                val isSelected = level.level == selected
                val label =
                    stringResource(R.string.dictation_label_map_sign, level.level, level.band)
                Column(
                    modifier =
                        Modifier
                            .widthIn(min = keyWidth)
                            .heightIn(min = LevelButtonMinHeight)
                            .clip(LevelButtonShape)
                            .background(if (isSelected) levelColor(level.level) else colors.card)
                            .border(Dimens.strokeThin, colors.line, LevelButtonShape)
                            .selectable(selected = isSelected, role = Role.Tab) {
                                onSelect(level.level)
                            }.clearAndSetSemantics {
                                contentDescription = label
                                this.selected = isSelected
                                role = Role.Tab
                                onClick {
                                    onSelect(level.level)
                                    true
                                }
                            }.padding(vertical = Spacing.xs),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = level.level.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (isSelected) OnHero else colors.ink,
                    )
                    Text(
                        text = level.band,
                        style = AppTextStyles.HelperText,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) OnHero else colors.ink,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun GuestNote(onSignInClick: () -> Unit) {
    Surface(
        onClick = onSignInClick,
        shape = MaterialTheme.shapes.small,
        color = PeachTone.container,
        border = BorderStroke(Dimens.strokeThin, CardBorder),
    ) {
        Text(
            text = stringResource(R.string.dictation_msg_guest_map),
            style = AppTextStyles.Caption,
            color = PeachTone.content,
            modifier = Modifier.padding(horizontal = Spacing.smd, vertical = Spacing.sm),
        )
    }
}

@Composable
private fun StageList(
    level: DictationLevel,
    padding: PaddingValues,
    actions: DictationRoadmapActions,
    modifier: Modifier = Modifier,
    showsCurrent: Boolean = false,
) {
    val current = level.stages.indexOfFirst { it.state == StageState.CURRENT }
    val listState =
        rememberSaveable(level.level, saver = LazyListState.Saver) {
            LazyListState(firstVisibleItemIndex = if (showsCurrent) 0 else current.coerceAtLeast(0))
        }
    Box(modifier = modifier.pageBackground(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier.widthIn(max = ListMaxWidth).fillMaxSize(),
            contentPadding =
                PaddingValues(
                    start = Spacing.md,
                    end = Spacing.md,
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding() + Spacing.md,
                ),
            verticalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            item(key = "title") {
                Column {
                    Text(
                        text = stringResource(mapPlaceName(level.level)),
                        style = AppTextStyles.ScreenTitle,
                        color = OceanicInk,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text =
                            stringResource(
                                R.string.dictation_label_map_sign,
                                level.level,
                                level.band,
                            ),
                        style = MaterialTheme.typography.labelLarge,
                        color = InkSoft,
                    )
                }
            }
            // Beside the map the stage to play next is open right away, ready to start.
            level.stages.getOrNull(current)?.takeIf { showsCurrent }?.let { stage ->
                item(key = "current") {
                    ToeicCard(modifier = Modifier.fillMaxWidth()) {
                        StageSheetContent(
                            stage = stage,
                            level = level.level,
                            onPlay = { mode -> actions.onPlay(stage, mode) },
                        )
                    }
                }
            }
            items(level.stages, key = { it.number }) { stage ->
                StageRow(stage = stage, onClick = { actions.onStageClick(stage) })
            }
        }
    }
}

@Composable
private fun StageRow(
    stage: DictationStage,
    onClick: () -> Unit,
) {
    val isCurrent = stage.state == StageState.CURRENT
    val description = stageDescription(stage) + ". " + stage.title
    Surface(
        onClick = onClick,
        modifier =
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
                contentDescription = description
            },
        shape = MaterialTheme.shapes.medium,
        color = if (isCurrent) SkyTone.container else CardSurface,
        border = BorderStroke(Dimens.strokeThin, CardBorder),
    ) {
        Row(
            modifier =
                Modifier
                    .padding(horizontal = Spacing.smd, vertical = Spacing.sm)
                    .clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(stage.state.nodeRes()),
                    contentDescription = null,
                    modifier = Modifier.size(RowNodeWidth, RowNodeHeight),
                )
                Text(
                    text = stage.number.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = stage.state.numberColor(),
                    modifier = Modifier.padding(bottom = RowNumberLift),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stage.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = OceanicInk,
                )
                Text(
                    text =
                        stringResource(
                            R.string.dictation_label_stage_line,
                            stringResource(stage.state.labelRes()),
                            stage.passedCount,
                            stage.itemCount,
                        ),
                    style = AppTextStyles.Caption,
                    color = InkSoft,
                )
            }
            if (stage.state == StageState.DONE) StarRow(count = stage.stars, size = Dimens.iconSm)
        }
    }
}

internal fun StageState.labelRes(): Int =
    when (this) {
        StageState.DONE -> R.string.dictation_state_done
        StageState.CURRENT -> R.string.dictation_state_current
        StageState.LOCKED -> R.string.dictation_state_locked
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StageSheet(
    stage: DictationStage,
    level: Int,
    onDismiss: () -> Unit,
    onPlay: (DictationMode) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CardSurface,
    ) {
        StageSheetContent(
            stage = stage,
            level = level,
            onPlay = onPlay,
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = Spacing.md)
                    .padding(bottom = Spacing.md),
        )
    }
}

@Composable
private fun StageSheetContent(
    stage: DictationStage,
    level: Int,
    onPlay: (DictationMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text =
                        stringResource(
                            R.string.dictation_label_sheet_level,
                            level,
                            stringResource(mapPlaceName(level)),
                        ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = PriceGreen,
                )
                Text(
                    text = stringResource(R.string.dictation_label_stage, stage.number),
                    style = MaterialTheme.typography.headlineMedium,
                    color = OceanicInk,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stage.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSoft,
                )
                if (stage.state == StageState.DONE) {
                    StarRow(count = stage.stars, modifier = Modifier.padding(top = Spacing.xs))
                }
            }
            MascotView(
                mascotResId = R.drawable.oy2_determined,
                size = SheetMascot,
                isFloating = false,
            )
        }
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            StatTile(
                value = stage.itemCount.toString(),
                label = stringResource(R.string.dictation_label_sentences),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            StatTile(
                value = stage.passedCount.toString(),
                label = stringResource(R.string.dictation_label_passed),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            StatTile(
                value = stage.wordsPerSentence.roundToInt().toString(),
                label = stringResource(R.string.dictation_label_words_per_sentence),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        ToeicProgressBar(
            progress = stage.passedCount.toFloat() / stage.itemCount.coerceAtLeast(1),
        )
        when (stage.state) {
            StageState.LOCKED -> SheetNote(R.string.dictation_msg_stage_locked, SkyTone)
            StageState.DONE -> SheetNote(R.string.dictation_msg_stage_done, MintTone)
            StageState.CURRENT -> Unit
        }
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            ModeCard(
                title = stringResource(R.string.dictation_mode_basic),
                body =
                    stringResource(
                        if (stage.vocabCount > 0) {
                            R.string.dictation_mode_basic_body_vocab
                        } else {
                            R.string.dictation_mode_basic_body
                        },
                    ),
                isMain = true,
                onClick = { onPlay(DictationMode.BASIC) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            ModeCard(
                title = stringResource(R.string.dictation_mode_pro),
                body = stringResource(R.string.dictation_mode_pro_body),
                isMain = false,
                onClick = { onPlay(DictationMode.PRO) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        Text(
            text = stringResource(R.string.dictation_msg_shared_stars),
            style = AppTextStyles.Caption,
            color = InkSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SheetNote(
    @StringRes textRes: Int,
    tone: TagTone,
) {
    Text(
        text = stringResource(textRes),
        style = AppTextStyles.Caption,
        color = tone.content,
        modifier =
            Modifier
                .fillMaxWidth()
                .background(tone.container, MaterialTheme.shapes.small)
                .padding(horizontal = Spacing.smd, vertical = Spacing.sm),
    )
}

/** A way to play the stage: what it is called and how it goes. */
@Composable
private fun ModeCard(
    title: String,
    body: String,
    isMain: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.small
    val fill = if (isMain) BrandGradientBrush else SolidColor(CardSurface)
    Column(
        modifier =
            modifier
                .hardShadow(shape)
                .clip(shape)
                .background(fill)
                .border(Dimens.strokeThin, CardBorder, shape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(Spacing.smd),
        verticalArrangement = Arrangement.spacedBy(Spacing.space2),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = if (isMain) OnHero else AccentBlue,
        )
        Text(
            text = body,
            style = AppTextStyles.Caption,
            color = if (isMain) OnHero else OceanicInk,
        )
    }
}

internal fun previewRoadmap(authenticated: Boolean = true): DictationRoadmap {
    val stages =
        (1..100).map { n ->
            DictationStage(
                number = n,
                courseId = n,
                title =
                    listOf(
                        "Chuyên đề: Đồ ăn được làm ở đâu",
                        "Miêu tả đặc điểm ngoại hình & đồ vật",
                        "Chuyên đề: Mệt, chán và lo lắng",
                    )[
                        n %
                            3,
                    ],
                itemCount = 28,
                passedCount =
                    if (n < 3) {
                        28
                    } else if (n == 3) {
                        9
                    } else {
                        0
                    },
                stars = if (n < 3) 3 - n % 2 else 0,
                state =
                    if (n <
                        3
                    ) {
                        StageState.DONE
                    } else if (n == 3) {
                        StageState.CURRENT
                    } else {
                        StageState.LOCKED
                    },
                wordsPerSentence = 6.8,
                vocabCount = 40,
            )
        }
    return DictationRoadmap(
        authenticated = authenticated,
        itemCount = 12177,
        passedCount = 65,
        levels =
            listOf(
                DictationLevel(1, "Starter", "10-250", "A1", 2908, 65, 2, 5, stages),
                DictationLevel(2, "Elementary", "250-400", "A2", 2699, 0, 0, 0, stages),
                DictationLevel(3, "Intermediate", "400-600", "B1", 2398, 0, 0, 0, stages),
                DictationLevel(4, "Upper-Intermediate", "600-800", "B2", 2402, 0, 0, 0, stages),
                DictationLevel(5, "Advanced", "800-990", "B2+/C1", 1770, 0, 0, 0, stages),
            ),
    )
}

@ScreenPreviews
@Composable
private fun DictationRoadmapPreview() {
    PreviewTheme {
        DictationRoadmapScreen(
            state =
                DictationRoadmapUiState(
                    isLoading = false,
                    roadmap = previewRoadmap(authenticated = false),
                ),
            actions = DictationRoadmapActions(),
        )
    }
}

@Preview(name = "Tablet", widthDp = 1024, heightDp = 768)
@Composable
private fun DictationRoadmapTabletPreview() {
    ToeicSpaceTheme {
        DictationRoadmapScreen(
            state = DictationRoadmapUiState(isLoading = false, roadmap = previewRoadmap()),
            actions = DictationRoadmapActions(),
        )
    }
}

@Preview(name = "Loading", widthDp = 380, heightDp = 640)
@Composable
private fun DictationRoadmapLoadingPreview() {
    ToeicSpaceTheme {
        DictationRoadmapScreen(
            state = DictationRoadmapUiState(),
            actions = DictationRoadmapActions(),
        )
    }
}

@Preview(name = "Error", widthDp = 380, heightDp = 640)
@Composable
private fun DictationRoadmapErrorPreview() {
    ToeicSpaceTheme {
        DictationRoadmapScreen(
            state = DictationRoadmapUiState(isLoading = false, error = AppError.Network),
            actions = DictationRoadmapActions(),
        )
    }
}

@Preview(name = "Stage sheet", widthDp = 380, showBackground = true, backgroundColor = 0xFFFFF8E8)
@Composable
private fun StageSheetPreview() {
    ToeicSpaceTheme {
        StageSheetContent(stage = previewRoadmap().levels.first().stages[3], level = 1, onPlay = {})
    }
}
