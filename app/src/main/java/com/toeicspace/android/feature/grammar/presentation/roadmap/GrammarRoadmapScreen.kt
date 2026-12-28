package com.toeicspace.android.feature.grammar.presentation.roadmap

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.WindowWidth
import com.toeicspace.android.core.ui.components.AskBody
import com.toeicspace.android.core.ui.components.HeroButton
import com.toeicspace.android.core.ui.components.HeroCard
import com.toeicspace.android.core.ui.components.IconTile
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.ScrollToTopButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.SheetPage
import com.toeicspace.android.core.ui.components.StarRow
import com.toeicspace.android.core.ui.components.ThemePreviews
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicProgressBar
import com.toeicspace.android.core.ui.components.ToeicSectionHeader
import com.toeicspace.android.core.ui.components.ToeicSheet
import com.toeicspace.android.core.ui.components.isConnectivityError
import com.toeicspace.android.core.ui.components.stageMascot
import com.toeicspace.android.core.ui.components.stageTone
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HeroBrushes
import com.toeicspace.android.core.ui.theme.HeroInks
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SubtleBorder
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
import com.toeicspace.android.feature.grammar.presentation.components.CodeTile
import com.toeicspace.android.feature.grammar.presentation.components.GrammarBackground
import com.toeicspace.android.feature.grammar.presentation.components.GrammarTopBar
import com.toeicspace.android.feature.grammar.presentation.components.labelRes
import com.toeicspace.android.feature.grammar.presentation.components.stageLockedText
import com.toeicspace.android.feature.grammar.presentation.components.starsFor
import com.toeicspace.android.feature.grammar.presentation.components.unlockProgress

private val SidePaneWidth = 340.dp
private val ContentMaxWidth = 720.dp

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
 * The road through the grammar: where to go on, then a card per stage with its topics and its test.
 * Tablets keep the overview and the stage list in a side column beside the picked stage.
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
                    trailing = {
                        if (state.isSignedIn) {
                            MistakesButton(
                                count = state.progress.reviewCount,
                                onClick = actions.onMistakesClick,
                            )
                        }
                    },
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
                        verticalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        item(key = "stage") {
                            StageCard(stage = state.stage, state = state, actions = actions)
                        }
                    }
                }
            } else {
                Box(modifier = contentModifier, contentAlignment = Alignment.TopCenter) {
                    val listState = rememberLazyListState()
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxSize(),
                        contentPadding =
                            PaddingValues(
                                horizontal = Spacing.md,
                                vertical = Spacing.md,
                            ),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        overviewItems(state, actions)
                        items(state.stages, key = { "stage-${it.number}" }) { stage ->
                            StageCard(stage = stage, state = state, actions = actions)
                        }
                    }
                    ScrollToTopButton(state = listState)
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
}

/** Where to go on, on the green card: the topic, the part and the whole road's progress. */
@Composable
private fun ProgressHero(
    progress: GrammarProgress,
    isLoading: Boolean,
    onContinue: (StudyPosition?) -> Unit,
) {
    val current = progress.current?.takeIf { it.topicNumber?.let(GrammarCurriculum::topic) != null }
    val stageOrder =
        current?.topicNumber?.let { GrammarCurriculum.stageOfTopic(it)?.order } ?: 1
    HeroCard(brush = HeroBrushes.Green, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text =
                        current?.let { stringResource(R.string.grammar_title_continue, it.topic) }
                            ?: stringResource(R.string.grammar_label_start_here),
                    style = MaterialTheme.typography.headlineSmall,
                )
                current?.let {
                    Text(
                        text =
                            stringResource(
                                R.string.grammar_label_joined,
                                GrammarCurriculum.topic(it.topicNumber ?: 0)?.title.orEmpty(),
                                stringResource(it.lessonPart.labelRes()),
                            ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Text(
                    text =
                        stringResource(
                            R.string.grammar_label_topics_done,
                            progress.completedTopics,
                            GrammarCurriculum.topicCount,
                        ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            MascotView(mascotResId = stageMascot(stageOrder), size = Dimens.mascotSm)
        }
        HeroButton(
            text =
                stringResource(
                    if (current != null) {
                        R.string.grammar_action_continue
                    } else {
                        R.string.grammar_action_start_roadmap
                    },
                ),
            onClick = { onContinue(current) },
            contentColor = HeroInks.Green,
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** The way into the mistakes book, with how many questions wait there. */
@Composable
private fun MistakesButton(
    count: Int,
    onClick: () -> Unit,
) {
    SecondaryButton(
        text =
            if (count > 0) {
                stringResource(R.string.grammar_action_mistakes_count, count)
            } else {
                stringResource(R.string.grammar_title_mistakes)
            },
        onClick = onClick,
    )
}

@Composable
private fun GuestNote(onSignInClick: () -> Unit) {
    ToeicCard(
        modifier = Modifier.fillMaxWidth(),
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

/** Tablet: one stage in the side column. */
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
        modifier = modifier.selectable(selected = selected, role = Role.Tab, onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = if (selected) tone.container else CardSurface,
        border = BorderStroke(Dimens.strokeThin, if (selected) tone.content else CardBorder),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.smd),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            StageTitleRow(stage, status)
            ToeicProgressBar(progress = status.progressOf(stage))
        }
    }
}

private fun StageProgress.progressOf(stage: CurriculumStage): Float =
    completedTopics.toFloat() / stage.topics.size.coerceAtLeast(1)

@Composable
private fun StageTitleRow(
    stage: CurriculumStage,
    status: StageProgress,
) {
    val isDone = status.completedTopics >= stage.topics.size
    ToeicSectionHeader(
        title = stringResource(R.string.grammar_label_stage_with_score, stage.order, stage.score),
        iconRes = R.drawable.ic_map,
        tone = stageTone(stage.order),
    ) {
        Text(
            text =
                stringResource(
                    R.string.grammar_label_stage_topics,
                    status.completedTopics,
                    stage.topics.size,
                ),
            style = MaterialTheme.typography.titleSmall,
            color = if (isDone) MintTone.content else MaterialTheme.colorScheme.primary,
        )
    }
}

/** A stage: how far along, a row per topic, then the test that closes it. */
@Composable
private fun StageCard(
    stage: CurriculumStage,
    state: GrammarRoadmapUiState,
    actions: GrammarRoadmapActions,
) {
    val status = state.progress.stage(stage.number)
    var isTestLocked by rememberSaveable(stage.number) { mutableStateOf(false) }
    ToeicCard(modifier = Modifier.fillMaxWidth(), itemSpacing = Spacing.sm) {
        StageTitleRow(stage, status)
        Text(
            text = stage.title,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ToeicProgressBar(progress = status.progressOf(stage), brush = HeroBrushes.Green)
        stage.topics.forEach { topic ->
            HorizontalDivider(color = SubtleBorder)
            TopicRow(
                topic = topic,
                lesson = state.progress.lesson(topic.number),
                onClick = { part -> actions.onTopicClick(topic.number, part.apiValue) },
            )
        }
        HorizontalDivider(color = SubtleBorder)
        StageTestRow(
            stage = stage,
            status = status,
            isSignedIn = state.isSignedIn,
            onClick = {
                // Guests go on to the test page, which offers to sign in.
                if (state.isSignedIn && !status.unlocked) {
                    isTestLocked = true
                } else {
                    actions.onStageTestClick(stage.number)
                }
            },
        )
    }
    if (isTestLocked) {
        val nextTopic =
            stage.topics.firstOrNull { state.progress.lesson(it.number)?.completed != true }
        ToeicSheet(onDismiss = { isTestLocked = false }, mascotResId = R.drawable.oy2_locked) {
            StageLockedBody(
                status = status,
                onNextTopic =
                    nextTopic?.let { topic ->
                        {
                            isTestLocked = false
                            val lesson = state.progress.lesson(topic.number)
                            val part = LessonPart.entries.firstOrNull { lesson?.isDone(it) != true }
                            actions.onTopicClick(
                                topic.number,
                                (part ?: LessonPart.THEORY).apiValue,
                            )
                        }
                    },
            )
        }
    }
}

/** How many topics the test still waits for, and the way to the next one. */
@Composable
private fun StageLockedBody(
    status: StageProgress,
    onNextTopic: (() -> Unit)?,
) {
    AskBody(
        title = stringResource(R.string.grammar_title_stage_locked),
        body = stageLockedText(status),
    )
    ToeicProgressBar(progress = status.unlockProgress())
    if (onNextTopic != null) {
        PrimaryButton(
            text = stringResource(R.string.grammar_action_next_open_topic),
            onClick = onNextTopic,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@ThemePreviews
@Composable
private fun StageLockedPreview() {
    PreviewTheme {
        SheetPage(mascotResId = R.drawable.oy2_locked) {
            StageLockedBody(
                status = StageProgress(completedTopics = 6, requiredTopics = 8, topicCount = 10),
                onNextTopic = {},
            )
        }
    }
}

@Composable
private fun TopicRow(
    topic: CurriculumTopic,
    lesson: LessonProgress?,
    onClick: (LessonPart) -> Unit,
) {
    val isDone = lesson?.completed == true
    val nextPart = LessonPart.entries.firstOrNull { lesson?.isDone(it) != true }
    val isStarted = LessonPart.entries.any { lesson?.isDone(it) == true }
    val score = lesson?.miniTest
    val body =
        when {
            isDone && score != null && score.total > 0 ->
                stringResource(R.string.grammar_label_topic_score, score.correct, score.total)
            isDone -> stringResource(R.string.grammar_label_topic_finished)
            isStarted && nextPart != null ->
                stringResource(
                    R.string.grammar_label_topic_next,
                    stringResource(nextPart.labelRes()),
                )
            topic.featured -> stringResource(R.string.grammar_label_featured)
            else -> stringResource(R.string.grammar_label_topic_new)
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable { onClick(nextPart ?: LessonPart.THEORY) }
                .padding(vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        CodeTile(
            text = stringResource(R.string.grammar_label_topic_code, topic.key),
            tone = if (isDone) MintTone else SkyTone,
        )
        RowText(title = topic.title, body = body, modifier = Modifier.weight(1f))
        RowEnd(isDone = isDone)
    }
}

@Composable
private fun RowText(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RowEnd(isDone: Boolean) {
    Icon(
        painter =
            painterResource(if (isDone) R.drawable.ic_check else R.drawable.ic_chevron_right),
        contentDescription = null,
        tint = if (isDone) MintTone.content else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(Dimens.iconSm),
    )
}

@Composable
private fun StageTestRow(
    stage: CurriculumStage,
    status: StageProgress,
    isSignedIn: Boolean,
    onClick: () -> Unit,
) {
    val best = status.best
    val body =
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
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        IconTile(
            iconRes = if (status.unlocked) R.drawable.ic_target else R.drawable.ic_lock,
            tone = if (status.unlocked) PeachTone else LilacTone,
        )
        RowText(title = stage.testTitle, body = body, modifier = Modifier.weight(1f))
        if (best != null && status.total > 0) {
            StarRow(count = starsFor(best, status.total, status.passMark), size = Spacing.md)
        } else {
            RowEnd(isDone = false)
        }
    }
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
