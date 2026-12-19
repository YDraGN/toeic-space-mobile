package com.toeicspace.android.feature.grammar.presentation.roadmap

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.WindowWidth
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.NotebookMarginInset
import com.toeicspace.android.core.ui.components.NotebookPage
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToneLabel
import com.toeicspace.android.core.ui.components.isConnectivityError
import com.toeicspace.android.core.ui.components.stageMascot
import com.toeicspace.android.core.ui.components.stageTone
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.InkSoft
import com.toeicspace.android.core.ui.theme.LevelDotOff
import com.toeicspace.android.core.ui.theme.PaperRow
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SunlitGold
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.grammar.domain.CurriculumStage
import com.toeicspace.android.feature.grammar.domain.CurriculumTopic
import com.toeicspace.android.feature.grammar.domain.GrammarCurriculum
import com.toeicspace.android.feature.grammar.domain.GrammarProgress
import com.toeicspace.android.feature.grammar.domain.LessonPart
import com.toeicspace.android.feature.grammar.domain.LessonProgress
import com.toeicspace.android.feature.grammar.domain.ScorePair
import com.toeicspace.android.feature.grammar.domain.StageProgress
import com.toeicspace.android.feature.grammar.domain.StudyPosition
import com.toeicspace.android.feature.grammar.presentation.components.GrammarBackground
import com.toeicspace.android.feature.grammar.presentation.components.GrammarTopBar
import com.toeicspace.android.feature.grammar.presentation.components.PixelBadge
import com.toeicspace.android.feature.grammar.presentation.components.PixelProgressBar
import com.toeicspace.android.feature.grammar.presentation.components.PixelStars
import com.toeicspace.android.feature.grammar.presentation.components.labelRes
import com.toeicspace.android.feature.grammar.presentation.components.starsFor

private val SidePaneWidth = 340.dp
private val ContentMaxWidth = 720.dp
private val StageTileWidth = 132.dp
private val PartPipSize = 8.dp
private val PathLineX = 24.dp
private val PathStroke = 2.dp
private val PathDash = 6.dp
private val WashiWidth = 96.dp
private val WashiHeight = 26.dp
private const val WASHI_TILT_DEGREES = -5f
private const val PERCENT = 100f

data class GrammarRoadmapActions(
    val onBackClick: () -> Unit,
    val onStageSelect: (String) -> Unit,
    val onTopicClick: (topic: Int, part: String) -> Unit,
    val onStageTestClick: (String) -> Unit,
    val onMistakesClick: () -> Unit,
    val onSignInClick: () -> Unit,
    val onRetry: () -> Unit,
)

@Composable
internal fun GrammarRoadmapRoute(
    onBackClick: () -> Unit,
    onTopicClick: (topic: Int, part: String) -> Unit,
    onStageTestClick: (String) -> Unit,
    onMistakesClick: () -> Unit,
    onSignInClick: () -> Unit,
    viewModel: GrammarRoadmapViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    GrammarRoadmapScreen(
        state = state,
        actions =
            GrammarRoadmapActions(
                onBackClick = onBackClick,
                onStageSelect = viewModel::onStageSelect,
                onTopicClick = onTopicClick,
                onStageTestClick = onStageTestClick,
                onMistakesClick = onMistakesClick,
                onSignInClick = onSignInClick,
                onRetry = viewModel::onRetry,
            ),
    )
}

/**
 * The level map: progress and "Học tiếp" on a notebook page, the five stages as tiles and the
 * selected stage's topics as a dotted path ending in its test. Tablets keep the overview and the
 * stage list in a side column beside the path.
 */
@Composable
internal fun GrammarRoadmapScreen(
    state: GrammarRoadmapUiState,
    actions: GrammarRoadmapActions,
    modifier: Modifier = Modifier,
    windowWidth: WindowWidth = currentWindowWidth(),
) {
    GrammarBackground(modifier = modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                GrammarTopBar(
                    title = stringResource(R.string.grammar_title_roadmap),
                    onBackClick = actions.onBackClick,
                )
            },
        ) { innerPadding ->
            val contentModifier =
                Modifier
                    .fillMaxSize()
                    .padding(
                        innerPadding,
                    ).consumeWindowInsets(innerPadding)
            if (windowWidth.isAtLeastMedium) {
                Row(
                    modifier = contentModifier.padding(horizontal = Spacing.lg),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
                ) {
                    LazyColumn(
                        modifier = Modifier.width(SidePaneWidth).fillMaxHeight(),
                        contentPadding = PaddingValues(vertical = Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        overviewItems(state, actions)
                        items(state.stages, key = { "stage-${it.number}" }) { stage ->
                            StageTile(
                                stage = stage,
                                status = state.progress.stage(stage.number),
                                selected = stage.number == state.selectedStage,
                                onClick = { actions.onStageSelect(stage.number) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        contentPadding = PaddingValues(vertical = Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        stagePathItems(state, actions)
                    }
                }
            } else {
                Box(modifier = contentModifier, contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxSize(),
                        contentPadding =
                            PaddingValues(
                                horizontal = Spacing.md,
                                vertical = Spacing.md,
                            ),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        overviewItems(state, actions)
                        item(key = "stages") {
                            StageRow(
                                state = state,
                                onStageSelect = actions.onStageSelect,
                                modifier = Modifier.padding(top = Spacing.sm),
                            )
                        }
                        stagePathItems(state, actions)
                    }
                }
            }
        }
    }
}

private fun LazyListScope.overviewItems(
    state: GrammarRoadmapUiState,
    actions: GrammarRoadmapActions,
) {
    val error = state.error
    if (error != null && state.isSignedIn) {
        item(key = "offline") {
            // The roadmap itself comes from the curriculum; only the progress is the last copy.
            OfflineBanner(
                error = if (error.isConnectivityError) error else AppError.ServerUnreachable,
                onRetry = actions.onRetry,
            )
        }
    }
    item(key = "hero") {
        ProgressHero(
            progress = state.progress,
            isLoading = state.isLoading,
            onContinue = { position ->
                if (position == null) {
                    actions.onTopicClick(
                        GrammarCurriculum.stages
                            .first()
                            .topics
                            .first()
                            .number,
                        LessonPart.THEORY.apiValue,
                    )
                } else {
                    actions.onTopicClick(position.topicNumber ?: 1, position.lessonPart.apiValue)
                }
            },
        )
    }
    if (!state.isLoading && !state.isSignedIn) {
        item(key = "guest") { GuestNote(onSignInClick = actions.onSignInClick) }
    }
    if (state.isSignedIn) {
        item(key = "mistakes") {
            MistakesEntry(
                reviewCount = state.progress.reviewCount,
                onClick = actions.onMistakesClick,
            )
        }
    }
}

private fun LazyListScope.stagePathItems(
    state: GrammarRoadmapUiState,
    actions: GrammarRoadmapActions,
) {
    val stage = state.stage
    val tone = stageTone(stage.order)
    item(key = "header-${stage.number}") {
        StageHeader(stage = stage, status = state.progress.stage(stage.number))
    }
    items(stage.topics, key = { "topic-${it.number}" }) { topic ->
        TopicNode(
            topic = topic,
            lesson = state.progress.lesson(topic.number),
            tone = tone,
            onClick = { part -> actions.onTopicClick(topic.number, part.apiValue) },
        )
    }
    item(key = "test-${stage.number}") {
        StageTestNode(
            stage = stage,
            status = state.progress.stage(stage.number),
            isSignedIn = state.isSignedIn,
            onClick = { actions.onStageTestClick(stage.number) },
        )
    }
}

/** Overall progress with a pixel bar and the way back into the last topic. */
@Composable
private fun ProgressHero(
    progress: GrammarProgress,
    isLoading: Boolean,
    onContinue: (StudyPosition?) -> Unit,
) {
    val current = progress.current?.takeIf { it.topicNumber?.let(GrammarCurriculum::topic) != null }
    val stageOrder =
        current?.topicNumber?.let { GrammarCurriculum.stageOfTopic(it)?.order } ?: 1
    Box(modifier = Modifier.fillMaxWidth().padding(top = Spacing.smd)) {
        NotebookPage(modifier = Modifier.fillMaxWidth(), ruleTop = Spacing.xxl) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            start = NotebookMarginInset,
                            end = Spacing.md,
                            top = Spacing.lg,
                            bottom = Spacing.md,
                        ),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.grammar_tagline),
                            style = AppTextStyles.HeroTagline,
                            color = InkSoft,
                        )
                        Text(
                            text = stringResource(R.string.grammar_label_progress),
                            style = AppTextStyles.KickerLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text =
                                stringResource(
                                    R.string.grammar_label_percent,
                                    progress.progressPercent,
                                ),
                            style = AppTextStyles.Editorial,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    MascotView(mascotResId = stageMascot(stageOrder), size = Dimens.mascotSm)
                }
                PixelProgressBar(progress = progress.progressPercent / PERCENT)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    ToneLabel(
                        text =
                            stringResource(
                                R.string.grammar_label_topics_done,
                                progress.completedTopics,
                                GrammarCurriculum.topicCount,
                            ),
                        tone = stageTone(stageOrder),
                    )
                    if (progress.isSignedIn && progress.reviewCount > 0) {
                        ToneLabel(
                            text =
                                stringResource(
                                    R.string.grammar_label_review_count,
                                    progress.reviewCount,
                                ),
                            tone = PeachTone,
                        )
                    }
                }
                val title =
                    current
                        ?.let { position ->
                            stringResource(
                                R.string.grammar_label_continue_at,
                                position.topic,
                                stringResource(position.lessonPart.labelRes()),
                                GrammarCurriculum.topic(position.topicNumber ?: 0)?.title.orEmpty(),
                            )
                        } ?: stringResource(R.string.grammar_label_start_here)
                Text(
                    text = title,
                    style = AppTextStyles.ListItemTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                PrimaryButton(
                    text =
                        stringResource(
                            if (current !=
                                null
                            ) {
                                R.string.grammar_action_continue
                            } else {
                                R.string.grammar_action_start_roadmap
                            },
                        ),
                    onClick = { onContinue(current) },
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Image(
            painter = painterResource(R.drawable.img_washi_tape),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(bottom = Spacing.sm)
                    .size(width = WashiWidth, height = WashiHeight)
                    .rotate(WASHI_TILT_DEGREES),
        )
    }
}

@Composable
private fun GuestNote(onSignInClick: () -> Unit) {
    ToeicCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = PaperRow,
        itemSpacing = Spacing.sm,
    ) {
        Text(
            text = stringResource(R.string.grammar_title_guest_note),
            style = AppTextStyles.SectionTitle,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.grammar_body_guest_note),
            style = AppTextStyles.ReadingBody,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SecondaryButton(
            text = stringResource(R.string.grammar_action_sign_in),
            onClick = onSignInClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun MistakesEntry(
    reviewCount: Int,
    onClick: () -> Unit,
) {
    ToeicCard(modifier = Modifier.fillMaxWidth(), containerColor = PaperRow, onClick = onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            PixelBadge(text = reviewCount.toString(), tone = PeachTone, size = Spacing.space40)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.grammar_title_mistakes),
                    style = AppTextStyles.SectionTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.grammar_body_mistakes_entry),
                    style = AppTextStyles.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Phone: the five stages side by side, scrolled to the selected one. */
@Composable
private fun StageRow(
    state: GrammarRoadmapUiState,
    onStageSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val selectedIndex = state.stages.indexOfFirst { it.number == state.selectedStage }
    LaunchedEffect(selectedIndex) {
        if (selectedIndex >= 0) listState.animateScrollToItem(selectedIndex)
    }
    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        items(state.stages, key = { it.number }) { stage ->
            StageTile(
                stage = stage,
                status = state.progress.stage(stage.number),
                selected = stage.number == state.selectedStage,
                onClick = { onStageSelect(stage.number) },
                modifier = Modifier.width(StageTileWidth),
            )
        }
    }
}

@Composable
private fun StageTile(
    stage: CurriculumStage,
    status: StageProgress,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tone = stageTone(stage.order)
    Surface(
        modifier =
            modifier.clickable(role = Role.Tab, onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = if (selected) tone.container else PaperRow,
        border =
            BorderStroke(
                if (selected) Dimens.strokeThin else Dimens.borderHairline,
                if (selected) tone.content else CardBorder,
            ),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.smd),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.grammar_label_stage, stage.number),
                    style = AppTextStyles.KickerLabel,
                    color = tone.content,
                    modifier = Modifier.weight(1f),
                )
                if (status.passed) PixelStars(stars = 1, starSize = Spacing.smd)
            }
            Text(
                text = stage.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.grammar_label_stage_score, stage.score),
                style = AppTextStyles.Caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PixelProgressBar(
                progress =
                    if (status.topicCount ==
                        0
                    ) {
                        0f
                    } else {
                        status.completedTopics.toFloat() / status.topicCount
                    },
                cells = stage.topics.size,
                height = Spacing.space6,
                fill = tone.content,
            )
        }
    }
}

@Composable
private fun StageHeader(
    stage: CurriculumStage,
    status: StageProgress,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.sm)) {
        Text(
            text =
                stringResource(
                    R.string.grammar_label_stage_with_score,
                    stage.number,
                    stage.score,
                ),
            style = AppTextStyles.KickerLabel,
            color = stageTone(stage.order).content,
        )
        Text(
            text = stage.title,
            style = AppTextStyles.Editorial,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stage.description,
            style = AppTextStyles.ReadingBody,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text =
                stringResource(
                    R.string.grammar_label_stage_topics,
                    status.completedTopics,
                    stage.topics.size,
                ),
            style = AppTextStyles.Caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** A dashed path on the left links the topic nodes like a level map. */
private fun Modifier.pathLine(color: Color): Modifier =
    drawBehind {
        val x = PathLineX.toPx()
        drawLine(
            color = color,
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = PathStroke.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(PathDash.toPx(), PathDash.toPx())),
        )
    }

@Composable
private fun TopicNode(
    topic: CurriculumTopic,
    lesson: LessonProgress?,
    tone: TagTone,
    onClick: (LessonPart) -> Unit,
) {
    val done = lesson?.completed == true
    val badgeTone = if (done) TagTone(SunlitGold, MaterialTheme.colorScheme.onSurface) else tone
    val nextPart =
        LessonPart.entries.firstOrNull { lesson?.isDone(it) != true } ?: LessonPart.THEORY
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .pathLine(LevelDotOff)
                .clickable { onClick(nextPart) }
                .padding(vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        PixelBadge(text = topic.key, tone = badgeTone)
        Surface(
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.small,
            color = PaperRow,
            border = BorderStroke(Dimens.borderHairline, CardBorder),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = Spacing.smd, vertical = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Text(
                        text = stringResource(R.string.grammar_label_topic_code, topic.key),
                        style = AppTextStyles.KickerLabel,
                        color = tone.content,
                    )
                    if (topic.featured) {
                        ToneLabel(
                            text = stringResource(R.string.grammar_label_featured),
                            tone = PeachTone,
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (done) {
                        PixelStars(stars = starsOf(lesson), starSize = Spacing.smd)
                    }
                }
                Text(
                    text = topic.title,
                    style = AppTextStyles.ListItemTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                PartPips(lesson = lesson, tone = tone)
            }
        }
    }
}

/** Stars of a completed topic come from its best mini test score. */
private fun starsOf(lesson: LessonProgress): Int {
    val mini = lesson.miniTest ?: ScorePair(0, 0)
    return starsFor(mini.correct, mini.total, lesson.passMark).coerceAtLeast(1)
}

/** Three pixel pips: theory, words, mini test; filled once done. */
@Composable
private fun PartPips(
    lesson: LessonProgress?,
    tone: TagTone,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LessonPart.entries.forEach { part ->
            val done = lesson?.isDone(part) == true
            val label = stringResource(part.labelRes())
            val description =
                if (done) {
                    stringResource(
                        R.string.grammar_cd_part_done,
                        label,
                    )
                } else {
                    label
                }
            Row(
                modifier =
                    Modifier.semantics(mergeDescendants = true) {
                        contentDescription =
                            description
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(PartPipSize)
                            .drawBehind { drawRect(if (done) tone.content else LevelDotOff) },
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (done) tone.content else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StageTestNode(
    stage: CurriculumStage,
    status: StageProgress,
    isSignedIn: Boolean,
    onClick: () -> Unit,
) {
    val tone = stageTone(stage.order)
    val best = status.best
    val subtitle =
        when {
            status.passed -> stringResource(R.string.grammar_label_stage_passed)
            !isSignedIn -> stringResource(R.string.grammar_label_stage_guest)
            !status.unlocked ->
                stringResource(
                    R.string.grammar_label_stage_locked,
                    status.completedTopics,
                    status.requiredTopics,
                )
            best != null -> stringResource(R.string.grammar_label_stage_best, best, status.total)
            else -> stringResource(R.string.grammar_label_stage_open)
        }
    val lockedDescription = stringResource(R.string.grammar_cd_locked)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(
                    onClick = onClick,
                ).padding(vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        Box(modifier = Modifier.size(Spacing.xxl), contentAlignment = Alignment.Center) {
            PixelBadge(
                text = "",
                tone = if (status.unlocked) TagTone(SunlitGold, tone.content) else tone,
            )
            Icon(
                painter =
                    painterResource(
                        if (status.unlocked) R.drawable.ic_target else R.drawable.ic_lock,
                    ),
                contentDescription = if (status.unlocked) null else lockedDescription,
                tint = tone.content,
                modifier = Modifier.size(Dimens.iconSm),
            )
        }
        Surface(
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.small,
            color = tone.container,
            border = BorderStroke(Dimens.strokeThin, tone.content),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = Spacing.smd, vertical = Spacing.smd),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.space2),
                ) {
                    Text(
                        text = stage.testTitle,
                        style = AppTextStyles.SectionTitle,
                        color = tone.content,
                    )
                    Text(
                        text =
                            stringResource(
                                R.string.grammar_label_joined,
                                stage.testDescription,
                                subtitle,
                            ),
                        style = AppTextStyles.Caption,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (best != null && status.total > 0) {
                    PixelStars(
                        stars = starsFor(best, status.total, status.passMark),
                        starSize = Spacing.md,
                    )
                }
            }
        }
    }
    Spacer(modifier = Modifier.height(Spacing.lg))
}

// ---- Previews ----

private val PreviewActions =
    GrammarRoadmapActions({}, {}, { _, _ -> }, {}, {}, {}, {})

private val PreviewProgress =
    GrammarProgress(
        isLoaded = true,
        isSignedIn = true,
        completedTopics = 2,
        reviewCount = 7,
        progressPercent = 6,
        current = StudyPosition(topic = "03", part = "vocab"),
        lessons =
            mapOf(
                "01" to
                    LessonProgress(
                        true,
                        true,
                        miniTest = ScorePair(14, 15),
                        miniTestPassed = true,
                        passMark = 12,
                        completed = true,
                    ),
                "02" to
                    LessonProgress(
                        true,
                        true,
                        miniTest = ScorePair(12, 15),
                        miniTestPassed = true,
                        passMark = 12,
                        completed = true,
                    ),
                "03" to LessonProgress(theoryDone = true),
            ),
        stages =
            mapOf(
                "01" to
                    StageProgress(
                        completedTopics = 2,
                        requiredTopics = 8,
                        topicCount = 9,
                        total = 45,
                    ),
            ),
    )

@Preview(widthDp = 390, heightDp = 1000)
@Composable
private fun GrammarRoadmapPhonePreview() {
    ToeicSpaceTheme {
        GrammarRoadmapScreen(
            state = GrammarRoadmapUiState(progress = PreviewProgress),
            actions = PreviewActions,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(widthDp = 390, heightDp = 900)
@Composable
private fun GrammarRoadmapGuestPreview() {
    ToeicSpaceTheme {
        GrammarRoadmapScreen(
            state = GrammarRoadmapUiState(progress = GrammarProgress(isLoaded = true)),
            actions = PreviewActions,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(widthDp = 390, heightDp = 800)
@Composable
private fun GrammarRoadmapLoadingPreview() {
    ToeicSpaceTheme {
        GrammarRoadmapScreen(
            state = GrammarRoadmapUiState(),
            actions = PreviewActions,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(widthDp = 390, heightDp = 800)
@Composable
private fun GrammarRoadmapOfflinePreview() {
    ToeicSpaceTheme {
        GrammarRoadmapScreen(
            state = GrammarRoadmapUiState(progress = PreviewProgress, error = AppError.Network),
            actions = PreviewActions,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun GrammarRoadmapTabletPreview() {
    ToeicSpaceTheme {
        GrammarRoadmapScreen(
            state = GrammarRoadmapUiState(progress = PreviewProgress, selectedStage = "01"),
            actions = PreviewActions,
            windowWidth = WindowWidth.EXPANDED,
        )
    }
}
