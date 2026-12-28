package com.toeicspace.android.feature.grammar.presentation.topic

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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.WindowWidth
import com.toeicspace.android.core.ui.components.BottomActionBar
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.MascotTip
import com.toeicspace.android.core.ui.components.OfflineBanner
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.ScrollToTopButton
import com.toeicspace.android.core.ui.components.SegmentedTabs
import com.toeicspace.android.core.ui.components.ToeicSnackbarHost
import com.toeicspace.android.core.ui.components.ToneLabel
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.QuietFill
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.classes.presentation.components.ClassEntryCard
import com.toeicspace.android.feature.grammar.domain.GrammarBlock
import com.toeicspace.android.feature.grammar.domain.GrammarKnowledge
import com.toeicspace.android.feature.grammar.domain.GrammarTopicContent
import com.toeicspace.android.feature.grammar.domain.GrammarWord
import com.toeicspace.android.feature.grammar.domain.KnowledgeUnit
import com.toeicspace.android.feature.grammar.domain.LessonPart
import com.toeicspace.android.feature.grammar.domain.LessonProgress
import com.toeicspace.android.feature.grammar.domain.UnitScore
import com.toeicspace.android.feature.grammar.presentation.components.GrammarBackground
import com.toeicspace.android.feature.grammar.presentation.components.GrammarErrorState
import com.toeicspace.android.feature.grammar.presentation.components.GrammarTopBar
import com.toeicspace.android.feature.grammar.presentation.components.labelRes
import com.toeicspace.android.feature.vocabulary.domain.PartOfSpeech
import com.toeicspace.android.feature.vocabulary.domain.WordOrigin
import com.toeicspace.android.feature.vocabulary.presentation.save.WordBookHost
import kotlinx.coroutines.launch

private val OutlineWidth = 280.dp
private val ContentMaxWidth = 720.dp

/** Items before the first unit in the theory list: the goals page. */
private const val THEORY_UNITS_OFFSET = 1

data class GrammarTopicActions(
    val onBackClick: () -> Unit,
    val onPartSelect: (LessonPart) -> Unit,
    val onConfirm: (LessonPart) -> Unit,
    val onToggleKnown: (String) -> Unit,
    val onStartBlock: (blockKey: String) -> Unit,
    val onCommentsClick: () -> Unit,
    val onRetry: () -> Unit,
    val onMessageShown: () -> Unit,
)

@Composable
internal fun GrammarTopicRoute(
    onBackClick: () -> Unit,
    onStartBlock: (topic: Int, block: String) -> Unit,
    onCommentsClick: (topic: Int) -> Unit,
    onSignUpClick: () -> Unit,
    onSignInClick: () -> Unit,
    viewModel: GrammarTopicViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    WordBookHost(
        origin = WordOrigin.GRAMMAR,
        onSignUpClick = onSignUpClick,
        onSignInClick = onSignInClick,
    ) {
        GrammarTopicScreen(
            state = state,
            actions =
                GrammarTopicActions(
                    onBackClick = onBackClick,
                    onPartSelect = viewModel::onPartSelect,
                    onConfirm = viewModel::onConfirm,
                    onToggleKnown = viewModel::onToggleKnown,
                    onStartBlock = { onStartBlock(state.topic, it) },
                    onCommentsClick = { onCommentsClick(state.topic) },
                    onRetry = viewModel::onRetry,
                    onMessageShown = viewModel::onMessageShown,
                ),
        )
    }
}

/**
 * A topic as three tabs: the theory, the topic's words, and its exercise blocks.
 * On tablets the theory keeps an outline of its units beside the pages.
 */
@Composable
internal fun GrammarTopicScreen(
    state: GrammarTopicUiState,
    actions: GrammarTopicActions,
    modifier: Modifier = Modifier,
    windowWidth: WindowWidth = currentWindowWidth(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    LaunchedEffect(state.messageRes) {
        val res = state.messageRes ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(resources.getString(res))
        actions.onMessageShown()
    }
    GrammarBackground(modifier = modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                GrammarTopBar(
                    title = state.title,
                    subtitle =
                        stringResource(
                            R.string.grammar_label_joined,
                            stringResource(
                                R.string.grammar_label_topic_code,
                                topicKeyOf(state.topic),
                            ),
                            stringResource(R.string.grammar_label_stage, state.stage),
                        ),
                    onBackClick = actions.onBackClick,
                )
            },
            bottomBar = { if (state.content != null) PartBar(state = state, actions = actions) },
            snackbarHost = { ToeicSnackbarHost(snackbarHostState) },
        ) { innerPadding ->
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(
                            innerPadding,
                        ).consumeWindowInsets(innerPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SegmentedTabs(
                    items = LessonPart.entries,
                    selected = state.part,
                    label = { stringResource(it.labelRes()) },
                    onSelect = actions.onPartSelect,
                    isDone = state.lesson::isDone,
                    modifier =
                        Modifier
                            .widthIn(max = ContentMaxWidth)
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.md)
                            .padding(top = Spacing.md, bottom = Spacing.sm),
                )
                val content = state.content
                val error = state.error
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    when {
                        state.isLoading && content == null -> LoadingState()
                        error != null && content == null ->
                            GrammarErrorState(
                                error = error,
                                onRetry = actions.onRetry,
                            )
                        content != null -> TopicBody(state, content, actions, windowWidth)
                    }
                }
            }
        }
    }
}

private fun topicKeyOf(topic: Int) = topic.toString().padStart(2, '0')

/** Closes the part being read, then leads to the next one. The exercises have their own buttons. */
@Composable
private fun PartBar(
    state: GrammarTopicUiState,
    actions: GrammarTopicActions,
) {
    val isDone = state.lesson.isDone(state.part)
    val (text, next) =
        when (state.part) {
            LessonPart.THEORY ->
                if (isDone) {
                    R.string.grammar_action_to_vocab to LessonPart.VOCAB
                } else {
                    R.string.grammar_action_confirm_theory to null
                }
            LessonPart.VOCAB ->
                if (isDone) {
                    R.string.grammar_action_to_exercises to LessonPart.EXERCISES
                } else {
                    R.string.grammar_action_confirm_vocab to null
                }
            LessonPart.EXERCISES -> return
        }
    BottomActionBar {
        PrimaryButton(
            text = stringResource(text),
            onClick = {
                if (next == null) actions.onConfirm(state.part) else actions.onPartSelect(next)
            },
            isLoading = state.confirming == state.part,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TopicBody(
    state: GrammarTopicUiState,
    content: GrammarTopicContent,
    actions: GrammarTopicActions,
    windowWidth: WindowWidth,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(state.part) { listState.scrollToItem(0) }
    val showOutline = windowWidth == WindowWidth.EXPANDED && state.part == LessonPart.THEORY
    Row(
        modifier =
            Modifier.fillMaxSize().padding(
                horizontal = if (showOutline) Spacing.lg else 0.dp,
            ),
        horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        if (showOutline) {
            TheoryOutline(
                knowledge = content.knowledge,
                listState = listState,
                modifier = Modifier.width(OutlineWidth).fillMaxHeight(),
            )
        }
        Box(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxSize(),
                contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                if (state.fromCache) {
                    item(
                        key = "offline",
                    ) { OfflineBanner(error = AppError.Network, onRetry = actions.onRetry) }
                }
                when (state.part) {
                    LessonPart.THEORY -> theoryItems(content, state, actions)
                    LessonPart.VOCAB -> vocabItems(content.vocab, state, actions)
                    LessonPart.EXERCISES -> exerciseItems(content, state.lesson, actions)
                }
            }
            ScrollToTopButton(state = listState)
        }
    }
}

private fun LazyListScope.theoryItems(
    content: GrammarTopicContent,
    state: GrammarTopicUiState,
    actions: GrammarTopicActions,
) {
    item(key = "goals") { GoalsPage(title = content.title, goals = content.knowledge.goals) }
    itemsIndexed(content.knowledge.units, key = {
        _,
        unit,
        ->
        unit.code
    }) { _, unit -> UnitPage(unit) }
    if (content.knowledge.summary.isNotEmpty()) {
        item(key = "summary") { SummaryPage(content.knowledge.summary) }
    }
    // Only an entry: the comments load on their own page, not with the lesson.
    item(key = "comments") {
        ClassEntryCard(
            iconRes = R.drawable.ic_message,
            title = stringResource(R.string.grammar_title_comments),
            body = stringResource(R.string.grammar_body_comments_entry),
            onClick = actions.onCommentsClick,
        )
    }
}

private fun LazyListScope.vocabItems(
    words: List<GrammarWord>,
    state: GrammarTopicUiState,
    actions: GrammarTopicActions,
) {
    if (words.isEmpty()) {
        item(key = "empty") { EmptyState(fullScreen = false) }
        return
    }
    item(key = "count") {
        val knownCount = words.count { it.word in state.knownWords }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.grammar_label_word_count, words.size),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            if (knownCount > 0) {
                ToneLabel(
                    text = stringResource(R.string.grammar_label_known_count, knownCount),
                    tone = MintTone,
                )
            }
        }
    }
    itemsIndexed(words, key = { _, word -> word.id }) { _, word ->
        WordCard(
            word = word,
            partOfSpeech = partOfSpeechOf(word.partOfSpeech),
            isSignedIn = state.isSignedIn,
            known = word.word in state.knownWords,
            onToggleKnown = { actions.onToggleKnown(word.word) },
        )
    }
}

private fun partOfSpeechOf(raw: String): PartOfSpeech =
    when (raw) {
        "n" -> PartOfSpeech.NOUN
        "v" -> PartOfSpeech.VERB
        "adj" -> PartOfSpeech.ADJECTIVE
        "adv" -> PartOfSpeech.ADVERB
        "prep" -> PartOfSpeech.PREPOSITION
        "conj" -> PartOfSpeech.CONJUNCTION
        "pron" -> PartOfSpeech.PRONOUN
        "det" -> PartOfSpeech.DETERMINER
        "phrase" -> PartOfSpeech.PHRASE
        else -> PartOfSpeech.OTHER
    }

private fun LazyListScope.exerciseItems(
    content: GrammarTopicContent,
    lesson: LessonProgress,
    actions: GrammarTopicActions,
) {
    val blocks = content.quickChecks.filter { it.questions.isNotEmpty() }
    val mini = content.miniTest
    if (blocks.isEmpty() && mini.questions.isEmpty()) {
        item(key = "empty") {
            EmptyState(
                title = stringResource(R.string.grammar_title_empty_questions),
                body = stringResource(R.string.grammar_body_empty_questions),
                fullScreen = false,
            )
        }
        return
    }
    itemsIndexed(blocks, key = { _, block -> block.key }) { _, block ->
        val unit = content.knowledge.units.firstOrNull { it.code == block.unitCode }
        BlockCard(
            title = stringResource(R.string.grammar_label_quick_check, block.unitCode.orEmpty()),
            meta =
                stringResource(
                    R.string.grammar_label_joined,
                    unit?.title.orEmpty(),
                    stringResource(R.string.grammar_label_block_questions, block.total),
                ),
            best = lesson.bestOf(block),
            passMark = null,
            passed = false,
            onClick = { actions.onStartBlock(block.key) },
        )
    }
    if (mini.questions.isNotEmpty()) {
        item(key = "mini-test") {
            BlockCard(
                title = stringResource(R.string.grammar_title_mini_test),
                meta =
                    stringResource(
                        R.string.grammar_label_test_meta,
                        mini.total,
                        mini.timeMinutes ?: 0,
                        mini.passMark ?: 0,
                    ),
                best = lesson.bestOf(mini),
                passMark = mini.passMark,
                passed = lesson.miniTestPassed,
                onClick = { actions.onStartBlock(GrammarBlock.MINI_TEST) },
            )
        }
    }
    if (mini.questions.isNotEmpty() && !lesson.miniTestPassed) {
        item(key = "tip") { MascotTip(text = stringResource(R.string.grammar_tip_mini_test)) }
    }
}

/** Tablet: the units of the theory; a tap scrolls the pages to that unit. */
@Composable
private fun TheoryOutline(
    knowledge: GrammarKnowledge,
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val current = (listState.firstVisibleItemIndex - THEORY_UNITS_OFFSET).coerceAtLeast(0)
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        item {
            Text(
                text = stringResource(R.string.grammar_label_outline),
                style = AppTextStyles.SectionTitle,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        itemsIndexed(knowledge.units, key = {
            _,
            unit,
            ->
            "outline-${unit.code}"
        }) { i, unit: KnowledgeUnit ->
            val selected = i == current
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else QuietFill,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            scope.launch {
                                listState.animateScrollToItem(
                                    i + THEORY_UNITS_OFFSET,
                                )
                            }
                        },
            ) {
                Column(modifier = Modifier.padding(Spacing.sm)) {
                    Text(
                        text = unit.code,
                        style = AppTextStyles.KickerLabel,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        text = unit.title,
                        style = AppTextStyles.ListItemTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

// ---- Previews ----

private val PreviewActions = GrammarTopicActions({}, {}, {}, {}, {}, {}, {}, {})

private val PreviewContent =
    GrammarTopicContent(
        key = "01",
        number = 1,
        stage = "01",
        title = "Cấu trúc câu tiếng Anh căn bản",
        knowledge =
            GrammarKnowledge(
                goals = listOf("Nhận ra chủ ngữ, động từ chính, tân ngữ và bổ ngữ."),
                units =
                    listOf(
                        KnowledgeUnit(
                            code = "CĐ01.1",
                            number = "1",
                            title = "Thành phần của câu",
                            mainIdea = "Một câu hoàn chỉnh cần ít nhất chủ ngữ và động từ.",
                            formula = "S + V (+ O / C)",
                        ),
                        KnowledgeUnit(
                            code = "CĐ01.2",
                            number = "2",
                            title = "5 mẫu câu cơ bản",
                            mainIdea = "S + V, S + V + O…",
                        ),
                    ),
                summary = listOf("Câu tối thiểu: S + V chia."),
            ),
        vocab =
            listOf(
                GrammarWord(
                    id = "cd01-v-01",
                    word = "arrive",
                    ipa = "/əˈraɪv/",
                    partOfSpeech = "v",
                    meaning = "đến (nơi)",
                    collocations = listOf("arrive at the hotel"),
                    example = "The guests arrive at the hotel at 3 p.m.",
                    exampleTranslation = "Khách đến khách sạn lúc 3 giờ chiều.",
                ),
            ),
        quickChecks =
            listOf(
                GrammarBlock(key = "qc-1", questions = emptyList(), unitCode = "CĐ01.1"),
            ),
        miniTest =
            GrammarBlock(
                key = "mt",
                questions = emptyList(),
                timeMinutes = 15,
                passMark = 12,
            ),
    )

private val PreviewState =
    GrammarTopicUiState(
        topic = 1,
        title = PreviewContent.title,
        stage = "01",
        isLoading = false,
        content = PreviewContent,
        lesson = LessonProgress(theoryDone = true, quickCheckUnits = mapOf("1" to UnitScore(3, 4))),
        isSignedIn = true,
    )

@Preview(widthDp = 390, heightDp = 900)
@Composable
private fun GrammarTopicTheoryPreview() {
    ToeicSpaceTheme {
        GrammarTopicScreen(PreviewState, PreviewActions, windowWidth = WindowWidth.COMPACT)
    }
}

@Preview(widthDp = 390, heightDp = 800)
@Composable
private fun GrammarTopicVocabPreview() {
    ToeicSpaceTheme {
        GrammarTopicScreen(
            PreviewState.copy(part = LessonPart.VOCAB),
            PreviewActions,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun GrammarTopicTabletPreview() {
    ToeicSpaceTheme {
        GrammarTopicScreen(PreviewState, PreviewActions, windowWidth = WindowWidth.EXPANDED)
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun GrammarTopicLoadingPreview() {
    ToeicSpaceTheme {
        GrammarTopicScreen(
            GrammarTopicUiState(title = "Danh từ căn bản", stage = "01"),
            PreviewActions,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(widthDp = 900, heightDp = 700)
@Composable
private fun GrammarTopicErrorPreview() {
    ToeicSpaceTheme {
        GrammarTopicScreen(
            GrammarTopicUiState(
                isLoading = false,
                error = AppError.ServerUnreachable,
                stage = "01",
            ),
            PreviewActions,
            windowWidth = WindowWidth.MEDIUM,
        )
    }
}
