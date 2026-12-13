package com.toeicspace.android.feature.dictation.presentation.roadmap

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CoralBadge
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.JournalPaper
import com.toeicspace.android.core.ui.theme.LevelDotOff
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.NightSea
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.OnHero
import com.toeicspace.android.core.ui.theme.PaperRow
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.PearlPaper
import com.toeicspace.android.core.ui.theme.SeaDeep
import com.toeicspace.android.core.ui.theme.SeaTurquoise
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SunlitGold
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.core.ui.theme.WaveFoam
import com.toeicspace.android.feature.dictation.domain.DictationLevel
import com.toeicspace.android.feature.dictation.domain.DictationMode
import com.toeicspace.android.feature.dictation.domain.DictationRoadmap
import com.toeicspace.android.feature.dictation.domain.DictationStage
import com.toeicspace.android.feature.dictation.domain.StageState
import com.toeicspace.android.feature.dictation.presentation.components.PixelProgressBar
import com.toeicspace.android.feature.dictation.presentation.components.PixelShape
import com.toeicspace.android.feature.dictation.presentation.components.PixelStars
import com.toeicspace.android.feature.vocabulary.presentation.components.VocabularyTopBar
import com.toeicspace.android.feature.vocabulary.presentation.flashcard.NotebookPage
import java.util.Locale

private val MapMaxWidth = 720.dp
private val NodeSize = 64.dp
private val NodeRowMinHeight = 96.dp
private val CardMaxWidth = 360.dp
private val LockIconSize = 14.dp
private val WashiWidth = 96.dp
private val WashiHeight = 22.dp
private val HeaderMascot = 88.dp
private val PathStroke = 3.dp
private val RowGap = Spacing.smd

private const val PATH_DASH = 10f
private const val PATH_ALPHA = 0.55f

/** Title line height as a multiple of its font size: two lines stay compact. */
private const val TITLE_LINE_HEIGHT = 1.3f

/** Distances of the tiles from their edge, in turn. */
private val TileIndents = listOf(Spacing.xs, Spacing.xl, Spacing.lg + Spacing.xl)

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
) {
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.img_splash_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                VocabularyTopBar(
                    title = stringResource(R.string.dictation_title),
                    onBackClick = actions.onBackClick,
                )
            },
        ) { padding ->
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.TopCenter,
            ) {
                val roadmap = state.roadmap
                val level = state.level
                when {
                    roadmap != null && level != null ->
                        RoadmapContent(
                            roadmap = roadmap,
                            level = level,
                            isGuest = state.isGuest,
                            actions = actions,
                            modifier = Modifier.widthIn(max = MapMaxWidth),
                        )
                    state.error != null ->
                        ErrorState(
                            error = state.error,
                            onRetry = actions.onRetry,
                            title = stringResource(R.string.dictation_title_error_roadmap),
                        )
                    else -> LoadingState(message = stringResource(R.string.dictation_loading_map))
                }
            }
        }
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

@Composable
private fun RoadmapContent(
    roadmap: DictationRoadmap,
    level: DictationLevel,
    isGuest: Boolean,
    actions: DictationRoadmapActions,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val currentIndex = level.stages.indexOfFirst { it.state == StageState.CURRENT }
    // Header, level picker and the guest note come before the stages.
    val stageOffset = if (isGuest) 3 else 2
    LaunchedEffect(level.level) {
        if (currentIndex > 0) listState.scrollToItem(stageOffset + currentIndex - 1)
    }
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.md, end = Spacing.md, bottom = Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(RowGap),
    ) {
        item(key = "header") { LevelHeader(level = level) }
        item(key = "levels") {
            LevelPicker(
                levels = roadmap.levels,
                selected = level.level,
                onSelect = actions.onLevelSelect,
            )
        }
        if (isGuest) {
            item(key = "guest") { GuestNote(onSignInClick = actions.onSignInClick) }
        }
        itemsIndexed(level.stages, key = { _, stage -> "stage-${stage.number}" }) { index, stage ->
            StageNodeRow(
                stage = stage,
                index = index,
                isLast = index == level.stages.lastIndex,
                onClick = { actions.onStageClick(stage) },
            )
        }
    }
}

/** The level's notebook page: name, TOEIC band, sentences passed and stages done. */
@Composable
private fun LevelHeader(
    level: DictationLevel,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth().padding(top = Spacing.sm)) {
        NotebookPage(modifier = Modifier.fillMaxWidth().padding(top = Spacing.smd)) {
            Row(
                modifier =
                    Modifier.padding(
                        start = Spacing.xl + Spacing.sm,
                        end = Spacing.md,
                        top = Spacing.lg,
                        bottom = Spacing.md,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Text(
                        text = stringResource(R.string.dictation_tagline),
                        style = AppTextStyles.HeroTagline,
                        color = CoralBadge,
                    )
                    Text(
                        text =
                            stringResource(R.string.dictation_label_level, level.level) +
                                " · " + level.name,
                        style = AppTextStyles.Editorial,
                        color = OceanicInk,
                    )
                    Text(
                        text =
                            stringResource(R.string.dictation_label_band, level.band) +
                                " · " + level.cefr,
                        style = AppTextStyles.Caption,
                        color = InkSoft,
                    )
                    PixelProgressBar(
                        done = level.passedCount,
                        total = level.itemCount,
                        modifier = Modifier.padding(top = Spacing.sm),
                    )
                    Text(
                        text =
                            stringResource(
                                R.string.dictation_label_sentences_progress,
                                level.passedCount,
                                level.itemCount,
                            ) + " · " +
                                stringResource(
                                    R.string.dictation_label_stages_done,
                                    level.stagesCompleted,
                                    level.stages.size,
                                ),
                        style = AppTextStyles.Caption,
                        color = InkSoft,
                    )
                }
                MascotView(mascotResId = R.drawable.oy2_listening, size = HeaderMascot)
            }
        }
        Image(
            painter = painterResource(R.drawable.img_washi_tape),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .size(width = WashiWidth, height = WashiHeight),
        )
    }
}

/** Five pixel tabs, one per TOEIC level. */
@Composable
private fun LevelPicker(
    levels: List<DictationLevel>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        items(levels, key = { it.level }) { level ->
            val isSelected = level.level == selected
            val shape = PixelShape(step = 3.dp)
            Column(
                modifier =
                    Modifier
                        .background(if (isSelected) NightSea else PaperRow, shape)
                        .border(
                            BorderStroke(
                                Dimens.strokeThin,
                                if (isSelected) NightSea else CardBorder,
                            ),
                            shape,
                        ).clickable(role = Role.Tab) { onSelect(level.level) }
                        .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.dictation_label_level, level.level),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) OnHero else OceanicInk,
                )
                Text(
                    text = level.band,
                    style = AppTextStyles.Caption,
                    color = if (isSelected) SunlitGold else InkSoft,
                )
            }
        }
    }
}

@Composable
private fun GuestNote(
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(PeachTone.container, MaterialTheme.shapes.small)
                .padding(start = Spacing.md, end = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.dictation_msg_guest_map),
            style = AppTextStyles.Caption,
            color = PeachTone.content,
            modifier = Modifier.weight(1f).padding(vertical = Spacing.sm),
        )
        TextButton(onClick = onSignInClick) {
            Text(text = stringResource(R.string.dictation_action_sign_in))
        }
    }
}

private data class NodeColors(
    val fill: Color,
    val border: Color,
    val content: Color,
)

private fun StageState.colors(): NodeColors =
    when (this) {
        StageState.DONE -> NodeColors(SeaTurquoise, SeaDeep, OnHero)
        StageState.CURRENT -> NodeColors(SunlitGold, NightSea, NightSea)
        StageState.LOCKED -> NodeColors(JournalPaper, LevelDotOff, InkSoft)
    }

/**
 * One stage on the map: a pixel tile and its name card side by side. Tiles alternate sides and
 * step in and out a little, joined by a dashed sea path, so the stages wind down like a level map.
 * The card takes the rest of the row, so long names and large fonts get room.
 */
@Composable
private fun StageNodeRow(
    stage: DictationStage,
    index: Int,
    isLast: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tileOnLeft = isTileOnLeft(index)
    val pathColor = WaveFoam.copy(alpha = PATH_ALPHA)
    val description = stringResource(R.string.dictation_label_stage, stage.number)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = NodeRowMinHeight)
                .drawBehind {
                    // Each row draws its half of the path to the rows above and below, meeting
                    // in the gap between them, so rows of any height stay joined.
                    val x = tileCenterX(index, size.width)
                    val top = (size.height - NodeSize.toPx()) / 2
                    val bottom = top + NodeSize.toPx()
                    val gap = RowGap.toPx() / 2
                    val effect = PathEffect.dashPathEffect(floatArrayOf(PATH_DASH, PATH_DASH))
                    if (index > 0) {
                        drawLine(
                            color = pathColor,
                            start = Offset((x + tileCenterX(index - 1, size.width)) / 2, -gap),
                            end = Offset(x, top),
                            strokeWidth = PathStroke.toPx(),
                            cap = StrokeCap.Square,
                            pathEffect = effect,
                        )
                    }
                    if (!isLast) {
                        drawLine(
                            color = pathColor,
                            start = Offset(x, bottom),
                            end =
                                Offset(
                                    (x + tileCenterX(index + 1, size.width)) / 2,
                                    size.height + gap,
                                ),
                            strokeWidth = PathStroke.toPx(),
                            cap = StrokeCap.Square,
                            pathEffect = effect,
                        )
                    }
                }.clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
        horizontalArrangement = if (tileOnLeft) Arrangement.Start else Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val indent = indentOf(index)
        // The card fills the row up to a readable width; on tablets the rest stays open sea.
        val card = Modifier.weight(1f).widthIn(max = CardMaxWidth)
        if (tileOnLeft) {
            Spacer(modifier = Modifier.width(indent))
            StageTile(stage)
            Spacer(modifier = Modifier.width(Spacing.smd))
            StageCard(stage, card)
        } else {
            StageCard(stage, card)
            Spacer(modifier = Modifier.width(Spacing.smd))
            StageTile(stage)
            Spacer(modifier = Modifier.width(indent))
        }
    }
}

/** Tiles switch sides every stage. */
private fun isTileOnLeft(index: Int): Boolean = index % 2 == 0

/** How far a tile sits from its edge, so the path weaves instead of zig-zagging flat. */
private fun indentOf(index: Int): Dp = TileIndents[(index / 2) % TileIndents.size]

private fun androidx.compose.ui.unit.Density.tileCenterX(
    index: Int,
    width: Float,
): Float {
    val fromEdge = (indentOf(index) + NodeSize / 2).toPx()
    return if (isTileOnLeft(index)) fromEdge else width - fromEdge
}

@Composable
private fun StageTile(stage: DictationStage) {
    val colors = stage.state.colors()
    val shape = PixelShape(step = 4.dp)
    Box(
        modifier =
            Modifier
                .size(NodeSize)
                .background(colors.fill, shape)
                .border(BorderStroke(3.dp, colors.border), shape),
        contentAlignment = Alignment.Center,
    ) {
        if (stage.state == StageState.LOCKED) {
            Icon(
                painter = painterResource(R.drawable.ic_lock),
                contentDescription = null,
                tint = colors.content,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = Spacing.xs, end = Spacing.xs)
                        .size(LockIconSize),
            )
        }
        Text(
            text = stage.number.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = colors.content,
        )
    }
}

/**
 * The stage's name card: "Màn 1" with its state in a pill, the title in two lines at most, then
 * the sentences passed and the stars. Text always starts at the left edge of the card.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StageCard(
    stage: DictationStage,
    modifier: Modifier = Modifier,
) {
    val titleStyle = MaterialTheme.typography.titleSmall
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = PearlPaper,
        border = BorderStroke(Dimens.borderHairline, CardBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.smd, vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            // A pill wraps to the next line instead of being cut off on narrow cards.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.space2),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.dictation_label_stage, stage.number),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (stage.state == StageState.CURRENT) CoralBadge else InkSoft,
                )
                StatePill(stage.state)
            }
            Text(
                text = stage.title,
                style = titleStyle.copy(lineHeight = titleStyle.fontSize * TITLE_LINE_HEIGHT),
                color = OceanicInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text =
                        stringResource(
                            R.string.dictation_label_sentences_progress,
                            stage.passedCount,
                            stage.itemCount,
                        ),
                    style = AppTextStyles.Caption,
                    color = InkSoft,
                    modifier = Modifier.weight(1f),
                )
                PixelStars(count = stage.stars, size = 12.dp)
            }
        }
    }
}

@Composable
private fun StatePill(state: StageState) {
    val tone =
        when (state) {
            StageState.DONE -> MintTone
            StageState.CURRENT -> PeachTone
            StageState.LOCKED -> SkyTone
        }
    val label =
        stringResource(
            when (state) {
                StageState.DONE -> R.string.dictation_state_done
                StageState.CURRENT -> R.string.dictation_state_current
                StageState.LOCKED -> R.string.dictation_state_locked
            },
        )
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = tone.content,
        maxLines = 1,
        modifier =
            Modifier
                .background(tone.container, PixelShape(step = 2.dp))
                .padding(horizontal = Spacing.sm, vertical = Spacing.space2),
    )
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
        containerColor = PearlPaper,
    ) {
        StageSheetContent(stage = stage, level = level, onPlay = onPlay)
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
        modifier =
            modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        Text(
            text =
                stringResource(R.string.dictation_label_level, level) + " · " +
                    stringResource(R.string.dictation_label_stage, stage.number),
            style = AppTextStyles.HeroTagline,
            color = CoralBadge,
        )
        Text(text = stage.title, style = MaterialTheme.typography.headlineSmall, color = OceanicInk)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            StatBox(
                value = stage.itemCount.toString(),
                label = stringResource(R.string.dictation_label_sentences),
                modifier = Modifier.weight(1f),
            )
            StatBox(
                value = String.format(Locale.US, "%.1f", stage.wordsPerSentence),
                label = stringResource(R.string.dictation_label_words_per_sentence),
                modifier = Modifier.weight(1f),
            )
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .background(JournalPaper, PixelShape(step = 3.dp))
                        .border(
                            BorderStroke(Dimens.borderHairline, CardBorder),
                            PixelShape(step = 3.dp),
                        ).padding(Spacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                PixelStars(count = stage.stars, size = 18.dp)
                Text(
                    text = stringResource(R.string.dictation_label_stars),
                    style = AppTextStyles.Caption,
                    color = InkSoft,
                )
            }
        }
        PixelProgressBar(done = stage.passedCount, total = stage.itemCount)
        when (stage.state) {
            StageState.LOCKED ->
                Note(
                    stringResource(R.string.dictation_msg_stage_locked),
                    SkyTone.container,
                    SkyTone.content,
                )
            StageState.DONE ->
                Note(
                    stringResource(R.string.dictation_msg_stage_done),
                    MintTone.container,
                    MintTone.content,
                )
            StageState.CURRENT -> Unit
        }
        ModeCard(
            title = stringResource(R.string.dictation_mode_basic),
            body =
                stringResource(
                    if (stage.vocabCount >
                        0
                    ) {
                        R.string.dictation_mode_basic_body_vocab
                    } else {
                        R.string.dictation_mode_basic_body
                    },
                ),
            fill = SeaDeep,
            content = OnHero,
            onClick = { onPlay(DictationMode.BASIC) },
        )
        ModeCard(
            title = stringResource(R.string.dictation_mode_pro),
            body = stringResource(R.string.dictation_mode_pro_body),
            fill = SunlitGold,
            content = NightSea,
            onClick = { onPlay(DictationMode.PRO) },
        )
    }
}

@Composable
private fun StatBox(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val shape = PixelShape(step = 3.dp)
    Column(
        modifier =
            modifier
                .background(JournalPaper, shape)
                .border(BorderStroke(Dimens.borderHairline, CardBorder), shape)
                .padding(Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = value, style = MaterialTheme.typography.titleLarge, color = OceanicInk)
        Text(text = label, style = AppTextStyles.Caption, color = InkSoft)
    }
}

@Composable
private fun Note(
    text: String,
    container: Color,
    content: Color,
) {
    Text(
        text = text,
        style = AppTextStyles.Caption,
        color = content,
        modifier =
            Modifier
                .fillMaxWidth()
                .background(container, MaterialTheme.shapes.small)
                .padding(horizontal = Spacing.smd, vertical = Spacing.sm),
    )
}

@Composable
private fun ModeCard(
    title: String,
    body: String,
    fill: Color,
    content: Color,
    onClick: () -> Unit,
) {
    val shape = PixelShape(step = 4.dp)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(fill, shape)
                .border(BorderStroke(Dimens.strokeThin, NightSea), shape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = Spacing.md, vertical = Spacing.smd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = content)
            Text(text = body, style = AppTextStyles.Caption, color = content)
        }
        Icon(
            painter = painterResource(R.drawable.ic_play),
            contentDescription = null,
            tint = content,
        )
    }
}

internal fun previewRoadmap(authenticated: Boolean = true): DictationRoadmap {
    val stages =
        (1..8).map { n ->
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

@Preview(name = "Phone", widthDp = 380, heightDp = 820)
@Composable
private fun DictationRoadmapPhonePreview() {
    ToeicSpaceTheme {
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

@Preview(name = "Phone large font", widthDp = 360, heightDp = 820, fontScale = 1.5f)
@Composable
private fun DictationRoadmapLargeFontPreview() {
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
