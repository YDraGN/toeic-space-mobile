package com.toeicspace.android.feature.grammar.presentation.quiz

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.WindowWidth
import com.toeicspace.android.core.ui.components.AskSheet
import com.toeicspace.android.core.ui.components.BottomActionBar
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.EvenButtonRow
import com.toeicspace.android.core.ui.components.HeroCard
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.MAX_STARS
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.SegmentMark
import com.toeicspace.android.core.ui.components.SegmentStrip
import com.toeicspace.android.core.ui.components.StarRow
import com.toeicspace.android.core.ui.components.StatTile
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicListDivider
import com.toeicspace.android.core.ui.components.ToeicListRow
import com.toeicspace.android.core.ui.components.ToeicListSection
import com.toeicspace.android.core.ui.components.ToeicProgressBar
import com.toeicspace.android.core.ui.components.ToeicScene
import com.toeicspace.android.core.ui.components.ToeicSnackbarHost
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.HeroBrushes
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.SunlitOnHero
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.grammar.domain.AttemptResult
import com.toeicspace.android.feature.grammar.domain.Explanation
import com.toeicspace.android.feature.grammar.domain.GrammarAnswer
import com.toeicspace.android.feature.grammar.domain.GrammarQuestion
import com.toeicspace.android.feature.grammar.domain.QuestionKind
import com.toeicspace.android.feature.grammar.domain.QuestionResult
import com.toeicspace.android.feature.grammar.domain.Reveal
import com.toeicspace.android.feature.grammar.domain.StageProgress
import com.toeicspace.android.feature.grammar.domain.isComplete
import com.toeicspace.android.feature.grammar.domain.topicKey
import com.toeicspace.android.feature.grammar.presentation.components.CorrectTone
import com.toeicspace.android.feature.grammar.presentation.components.GrammarBackground
import com.toeicspace.android.feature.grammar.presentation.components.GrammarErrorState
import com.toeicspace.android.feature.grammar.presentation.components.GrammarTopBar
import com.toeicspace.android.feature.grammar.presentation.components.WrongTone
import com.toeicspace.android.feature.grammar.presentation.components.stageLockedText
import com.toeicspace.android.feature.grammar.presentation.components.starsFor
import com.toeicspace.android.feature.grammar.presentation.components.unlockProgress

private val ContentMaxWidth = 680.dp
private val PalettePaneWidth = 280.dp
private val PaletteCell = 32.dp
private const val SECONDS_PER_MINUTE = 60
private const val PERCENT = 100

data class GrammarQuizActions(
    val onBackClick: () -> Unit,
    val onSignInClick: () -> Unit,
    val onRetry: () -> Unit,
    val onAnswer: (questionId: String, GrammarAnswer) -> Unit,
    val onSelectQuestion: (Int) -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
    val onCheck: () -> Unit,
    val onReveal: () -> Unit,
    val onStartTest: () -> Unit,
    val onFinish: () -> Unit,
    val onSubmit: () -> Unit,
    val onReview: () -> Unit,
    val onBackToResult: () -> Unit,
    val onRetake: () -> Unit,
    val onNextTopic: (Int) -> Unit,
    val onMistakesClick: () -> Unit,
    val onMessageShown: () -> Unit,
)

@Composable
internal fun GrammarQuizRoute(
    onBackClick: () -> Unit,
    onSignInClick: () -> Unit,
    onNextTopic: (Int) -> Unit,
    onMistakesClick: () -> Unit,
    viewModel: GrammarQuizViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    GrammarQuizScreen(
        state = state,
        actions =
            GrammarQuizActions(
                onBackClick = onBackClick,
                onSignInClick = onSignInClick,
                onRetry = viewModel::onRetry,
                onAnswer = viewModel::onAnswer,
                onSelectQuestion = viewModel::onSelectQuestion,
                onNext = viewModel::onNext,
                onPrevious = viewModel::onPrevious,
                onCheck = viewModel::onCheck,
                onReveal = viewModel::onReveal,
                onStartTest = viewModel::onStartTest,
                onFinish = viewModel::onFinish,
                onSubmit = viewModel::onSubmit,
                onReview = viewModel::onReview,
                onBackToResult = viewModel::onBackToResult,
                onRetake = viewModel::onRetake,
                onNextTopic = onNextTopic,
                onMistakesClick = onMistakesClick,
                onMessageShown = viewModel::onMessageShown,
            ),
    )
}

/**
 * One round of questions, one question at a time under a strip with a mark per question. Practice grades each answer at once; tests are submitted, scored
 * with stars, then reviewed with the wrong answers fixable in place.
 */
@Composable
internal fun GrammarQuizScreen(
    state: GrammarQuizUiState,
    actions: GrammarQuizActions,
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
    var confirmSubmit by rememberSaveable { mutableStateOf(false) }
    GrammarBackground(modifier = modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                GrammarTopBar(
                    title = state.title,
                    subtitle = state.subtitle.takeIf { it.isNotBlank() },
                    onBackClick = actions.onBackClick,
                    trailing = {
                        val seconds = state.remainingSeconds
                        if (seconds != null &&
                            state.phase == QuizPhase.ANSWERING
                        ) {
                            TimerPill(seconds)
                        }
                    },
                    compact = state.phase != QuizPhase.RESULT && state.phase != QuizPhase.INTRO,
                    scene =
                        when (state.phase) {
                            QuizPhase.RESULT -> ToeicScene.VILLAGE
                            QuizPhase.INTRO -> ToeicScene.IGLOO
                            else -> ToeicScene.WATCHTOWER
                        },
                )
            },
            bottomBar = {
                if (!state.isLoading && state.error == null) {
                    QuizBottomBar(state = state, actions = actions, onSubmitClick = {
                        confirmSubmit =
                            true
                    })
                }
            },
            snackbarHost = { ToeicSnackbarHost(snackbarHostState) },
        ) { innerPadding ->
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(
                            innerPadding,
                        ).consumeWindowInsets(innerPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
                val error = state.error
                when {
                    state.isLoading -> LoadingState()
                    error != null -> GrammarErrorState(error = error, onRetry = actions.onRetry)
                    state.questions.isEmpty() && !state.isLocked ->
                        EmptyState(
                            title = stringResource(R.string.grammar_title_empty_questions),
                            body = stringResource(R.string.grammar_body_empty_questions),
                        )
                    state.phase == QuizPhase.INTRO -> TestIntro(state)
                    state.phase == QuizPhase.SUBMITTING -> LoadingState()
                    state.phase == QuizPhase.RESULT -> ResultPage(state, actions)
                    windowWidth == WindowWidth.EXPANDED ->
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = Spacing.lg),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
                        ) {
                            PalettePane(
                                state,
                                actions.onSelectQuestion,
                                Modifier.width(PalettePaneWidth).fillMaxHeight(),
                            )
                            Box(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                QuestionPage(state, actions, showPalette = false)
                            }
                        }
                    else -> QuestionPage(state, actions, showPalette = true)
                }
            }
        }
    }
    if (confirmSubmit) {
        val unanswered = state.unansweredCount
        AskSheet(
            title = stringResource(R.string.grammar_title_submit_confirm),
            body =
                if (unanswered > 0) {
                    stringResource(R.string.grammar_body_submit_unanswered, unanswered)
                } else {
                    stringResource(R.string.grammar_body_submit_ready)
                },
            confirmText = stringResource(R.string.grammar_action_submit),
            dismissText = stringResource(R.string.grammar_action_keep_working),
            onConfirm = {
                confirmSubmit = false
                actions.onSubmit()
            },
            onDismiss = { confirmSubmit = false },
            mascotResId = R.drawable.oy2_determined,
        )
    }
}

@Composable
private fun TimerPill(seconds: Int) {
    val minutes = seconds / SECONDS_PER_MINUTE
    val rest = seconds % SECONDS_PER_MINUTE
    val description = stringResource(R.string.grammar_cd_time_left, minutes, rest)
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = PeachTone.container,
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = description },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_clock),
                contentDescription = null,
                tint = PeachTone.content,
                modifier = Modifier.size(Spacing.md),
            )
            Text(
                text = stringResource(R.string.grammar_label_time_left, minutes, rest),
                style = AppTextStyles.SectionTitle,
                color = PeachTone.content,
            )
        }
    }
}

/** The colour of a question's palette cell. */
@Composable
@ReadOnlyComposable
private fun paletteTone(
    state: GrammarQuizUiState,
    question: GrammarQuestion,
): TagTone? =
    when {
        state.isGraded(question) && state.isCorrect(question) -> CorrectTone
        state.isGraded(question) -> WrongTone
        state.reveal(question).isNotEmpty() -> PeachTone
        state.answers[question.id] != null -> SkyTone
        else -> null
    }

@Composable
private fun PaletteCellView(
    number: Int,
    tone: TagTone?,
    current: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier =
            Modifier.selectable(selected = current, role = Role.Tab, onClick = onClick),
        shape = MaterialTheme.shapes.extraSmall,
        color = tone?.container ?: CardSurface,
        border =
            BorderStroke(
                Dimens.strokeThin,
                if (current) MaterialTheme.colorScheme.primary else CardBorder,
            ),
    ) {
        Box(
            modifier = Modifier.defaultMinSize(minWidth = PaletteCell, minHeight = PaletteCell),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = tone?.content ?: MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/** Phone: a row of numbered cells above the question. */
@Composable
private fun PaletteRow(
    state: GrammarQuizUiState,
    onSelect: (Int) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(state.index) { listState.animateScrollToItem(state.index) }
    LazyRow(state = listState, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        itemsIndexed(state.questions, key = { _, q -> q.id }) { i, q ->
            PaletteCellView(
                number = i + 1,
                tone =
                    paletteTone(
                        state,
                        q,
                    ),
                current = i == state.index,
                onClick = {
                    onSelect(i)
                },
            )
        }
    }
}

/** Tablet: every question as a grid of cells beside the page. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PalettePane(
    state: GrammarQuizUiState,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        ProgressHeader(state)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            state.questions.forEachIndexed { i, q ->
                PaletteCellView(
                    number = i + 1,
                    tone = paletteTone(state, q),
                    current =
                        i == state.index,
                    onClick = { onSelect(i) },
                )
            }
        }
    }
}

@Composable
private fun ProgressHeader(state: GrammarQuizUiState) {
    val label =
        stringResource(R.string.grammar_label_question_of, state.index + 1, state.questions.size)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        SegmentStrip(
            marks = state.questions.mapIndexed { i, question -> state.markOf(i, question) },
            contentDescription = label,
        )
    }
}

private fun GrammarQuizUiState.markOf(
    position: Int,
    question: GrammarQuestion,
): SegmentMark =
    when {
        isGraded(question) && isCorrect(question) -> SegmentMark.RIGHT
        isGraded(question) || reveal(question).isNotEmpty() -> SegmentMark.WRONG
        position == index -> SegmentMark.CURRENT
        else -> SegmentMark.TODO
    }

@Composable
private fun QuestionPage(
    state: GrammarQuizUiState,
    actions: GrammarQuizActions,
    showPalette: Boolean,
) {
    val question = state.current ?: return
    val scroll = rememberScrollState()
    LaunchedEffect(state.index) { scroll.scrollTo(0) }
    Column(
        modifier =
            Modifier
                .widthIn(max = ContentMaxWidth)
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        if (showPalette) {
            ProgressHeader(state)
            PaletteRow(state, actions.onSelectQuestion)
        }
        val graded = if (state.isGraded(question)) state.isCorrect(question) else null
        val reveals = state.reveal(question)
        ToeicCard(modifier = Modifier.fillMaxWidth()) {
            QuestionView(
                state =
                    QuestionViewState(
                        question = question,
                        answer = state.answers[question.id],
                        enabled = state.canEdit(question),
                        graded = graded,
                        blankResults =
                            question.scoredIds
                                .mapNotNull { id ->
                                    state.results[id]?.let {
                                        id to
                                            it.correct
                                    }
                                }.toMap(),
                        revealed = reveals.flatMap { it.answer },
                        revealedBlanks =
                            reveals.associate {
                                it.questionId to
                                    it.answer.firstOrNull().orEmpty()
                            },
                    ),
                onAnswer = { actions.onAnswer(question.id, it) },
            )
        }
        val showGrading = state.mode != QuizMode.TEST || state.phase == QuizPhase.REVIEW
        if (showGrading && graded != null) {
            val explanation =
                question.scoredIds.firstNotNullOfOrNull {
                    state.results[it]
                        ?.explanation
                }
            FeedbackCard(correct = graded, explanation = explanation)
        }
        if (reveals.isNotEmpty()) RevealCard(question = question, reveals = reveals)
    }
}

@Composable
private fun FeedbackCard(
    correct: Boolean,
    explanation: Explanation?,
) {
    val tone = if (correct) CorrectTone else WrongTone
    Surface(
        shape = MaterialTheme.shapes.small,
        color = tone.container,
        border = BorderStroke(Dimens.strokeThin, tone.content),
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            modifier = Modifier.padding(Spacing.smd),
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
            verticalAlignment = Alignment.Top,
        ) {
            MascotView(
                mascotResId = if (correct) R.drawable.oy2_joy else R.drawable.oy2_confused,
                size = Spacing.xxl,
                isFloating = false,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text =
                        stringResource(
                            if (correct) {
                                R.string.grammar_msg_correct
                            } else {
                                R.string.grammar_msg_wrong
                            },
                        ),
                    style = AppTextStyles.SectionTitle,
                    color = tone.content,
                )
                explanation?.let { ExplanationLines(signal = it.signal, rule = it.rule) }
            }
        }
    }
}

@Composable
private fun ExplanationLines(
    signal: String?,
    rule: String?,
) {
    signal?.takeIf { it.isNotBlank() }?.let { LabeledLine(R.string.grammar_label_signal, it) }
    rule?.takeIf { it.isNotBlank() }?.let { LabeledLine(R.string.grammar_label_rule, it) }
}

@Composable
private fun LabeledLine(
    label: Int,
    text: String,
) {
    Column {
        Text(
            text = stringResource(label),
            style = AppTextStyles.KickerLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = text,
            style = AppTextStyles.ReadingBody,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** The answer and the full explanation. */
@Composable
private fun RevealCard(
    question: GrammarQuestion,
    reveals: List<Reveal>,
) {
    val main = reveals.first()
    Surface(
        shape = MaterialTheme.shapes.small,
        color = CardSurface,
        border = BorderStroke(Dimens.strokeThin, CardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.smd),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(
                text = stringResource(R.string.grammar_label_answer),
                style = AppTextStyles.SectionTitle,
                color = CorrectTone.content,
            )
            Text(
                text = formatAnswer(question, reveals),
                style = AppTextStyles.SectionTitle,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (main.acceptedAnswers.size > 1) {
                Text(
                    text =
                        stringResource(
                            R.string.grammar_label_accepted,
                            main.acceptedAnswers.joinToString(", "),
                        ),
                    style = AppTextStyles.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            reveals.forEach { reveal ->
                ExplanationLines(signal = reveal.signal, rule = reveal.rule)
                if (reveal.whyWrong.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.grammar_label_why_wrong),
                        style = AppTextStyles.KickerLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    reveal.whyWrong.forEach {
                        Text(
                            text = "(${it.option}) ${it.reason}",
                            style = AppTextStyles.ReadingBody,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                reveal.trap?.let { LabeledLine(R.string.grammar_label_trap, it) }
                reveal.quickNote?.let { LabeledLine(R.string.grammar_label_quick_note, it) }
            }
        }
    }
}

/** The revealed answer written for the question's kind: the option text, the fixed part, pairs. */
@Composable
private fun formatAnswer(
    question: GrammarQuestion,
    reveals: List<Reveal>,
): String {
    val main = reveals.first()
    val letters = GrammarAnswer.LETTERS

    fun option(
        letter: String,
        options: List<String>,
    ) = "($letter) " + options.getOrElse(letters.indexOf(letter)) { "" }
    return when (question.kind) {
        QuestionKind.CHOICE -> main.answer.joinToString { option(it, question.options) }
        QuestionKind.WORD_FORM, QuestionKind.TRANSFORM -> main.answer.joinToString(" / ")
        QuestionKind.ERROR -> {
            val label = main.answer.firstOrNull().orEmpty()
            val part =
                question.underlines
                    .firstOrNull { it.label == label }
                    ?.text
                    .orEmpty()
            "($label) $part → ${main.correction.orEmpty()}"
        }
        QuestionKind.ORDER ->
            if (main.answer.all { it.toIntOrNull() != null }) {
                main.answer.joinToString(" ") { question.pieces.getOrElse(it.toInt()) { "" } }
            } else {
                main.answer.joinToString(" ")
            }
        QuestionKind.PARSE ->
            question.segments
                .mapIndexed {
                    i,
                    s,
                    ->
                    "$s = ${main.answer.getOrElse(i) { "?" }}"
                }.joinToString("\n")
        QuestionKind.MATCH ->
            main.answer.joinToString("\n") { pair ->
                val letter = pair.substringAfter('-')
                "${pair.substringBefore('-')} → ${option(letter, question.right)}"
            }
        QuestionKind.JUDGE -> {
            val verdict =
                stringResource(
                    if (main.answer.firstOrNull() == GrammarAnswer.VERDICT_CORRECT) {
                        R.string.grammar_label_verdict_correct
                    } else {
                        R.string.grammar_label_verdict_incorrect
                    },
                )
            val reason = main.correctReason?.let { option(it, question.reasons) }
            listOfNotNull(verdict, reason).joinToString("\n")
        }
        QuestionKind.CLOZE ->
            question.blanks.joinToString("\n") { blank ->
                val letter =
                    reveals
                        .firstOrNull { it.questionId == blank.id }
                        ?.answer
                        ?.firstOrNull()
                        .orEmpty()
                "${blank.position}: ${option(letter, blank.options)}"
            }
    }
}

@Composable
private fun QuizBottomBar(
    state: GrammarQuizUiState,
    actions: GrammarQuizActions,
    onSubmitClick: () -> Unit,
) {
    when (state.phase) {
        QuizPhase.INTRO -> IntroBar(state = state, actions = actions)
        QuizPhase.RESULT -> ResultBar(state = state, actions = actions)
        else -> Unit
    }
    val question = state.current
    val inQuestion = state.phase == QuizPhase.ANSWERING || state.phase == QuizPhase.REVIEW
    if (!inQuestion || question == null) return
    BottomActionBar {
        EvenButtonRow(modifier = Modifier.weight(1f), spacing = Spacing.smd) {
            val isLast = state.index == state.questions.lastIndex
            val revealed = state.reveal(question).isNotEmpty()
            val graded = state.isGraded(question)
            val correct = graded && state.isCorrect(question)
            val checking = question.id in state.checking
            val complete = state.answers[question.id].isComplete(question)
            when {
                state.mode == QuizMode.TEST && state.phase == QuizPhase.ANSWERING -> {
                    SecondaryButton(
                        text = stringResource(R.string.grammar_action_previous),
                        onClick = actions.onPrevious,
                        enabled = state.index > 0,
                    )
                    if (isLast) {
                        PrimaryButton(
                            text = stringResource(R.string.grammar_action_submit),
                            onClick = onSubmitClick,
                        )
                    } else {
                        PrimaryButton(
                            text = stringResource(R.string.grammar_action_next),
                            onClick = actions.onNext,
                        )
                    }
                }
                correct || revealed -> {
                    if (state.phase == QuizPhase.REVIEW) {
                        SecondaryButton(
                            text = stringResource(R.string.grammar_action_finish),
                            onClick = actions.onBackToResult,
                        )
                    }
                    PrimaryButton(
                        text =
                            stringResource(
                                if (isLast) {
                                    R.string.grammar_action_finish
                                } else {
                                    R.string.grammar_action_next
                                },
                            ),
                        onClick =
                            when {
                                !isLast -> actions.onNext
                                state.phase == QuizPhase.REVIEW -> actions.onBackToResult
                                else -> actions.onFinish
                            },
                    )
                }
                else -> {
                    SecondaryButton(
                        text = stringResource(R.string.grammar_action_reveal),
                        onClick = actions.onReveal,
                        isLoading = question.id in state.revealing,
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_eye),
                                contentDescription = null,
                                modifier = Modifier.size(Dimens.iconSm),
                            )
                        },
                    )
                    PrimaryButton(
                        text = stringResource(R.string.grammar_action_check),
                        onClick = actions.onCheck,
                        enabled = complete && !graded,
                        isLoading = checking,
                    )
                }
            }
        }
    }
}

/** Before a test: what it is made of, how the learner did so far, or what still opens it. */
@Composable
private fun TestIntro(state: GrammarQuizUiState) {
    val status = state.stageStatus
    Column(
        modifier =
            Modifier
                .widthIn(max = ContentMaxWidth)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        IntroHeading(state)
        TestFacts(state)
        if (status != null && !state.isLocked) StageRecord(status)
        if (!state.isLocked) TestNote(text = stringResource(R.string.grammar_label_test_intro))
    }
}

@Composable
private fun IntroHeading(state: GrammarQuizUiState) {
    val status = state.stageStatus
    val title =
        stringResource(
            if (state.isLocked) {
                R.string.grammar_title_stage_locked
            } else {
                R.string.grammar_title_test_ready
            },
        )
    val body =
        when {
            state.isLocked && !state.isSignedIn ->
                stringResource(R.string.grammar_body_stage_guest)
            state.isLocked && status != null -> stageLockedText(status)
            else ->
                state.stageScore?.let { stringResource(R.string.grammar_label_stage_score, it) }
        }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MascotView(
            mascotResId = if (state.isLocked) R.drawable.oy2_locked else R.drawable.oy2_determined,
            size = Dimens.mascotLg,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        if (body != null) {
            Text(
                text = body,
                style = AppTextStyles.ReadingBody,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (state.isLocked && state.isSignedIn && status != null) {
            ToeicProgressBar(progress = status.unlockProgress())
        }
    }
}

@Composable
private fun TestFacts(state: GrammarQuizUiState) {
    val passPercent = state.passMark?.takeIf { state.total > 0 }?.let { it * PERCENT / state.total }
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        val tileModifier = Modifier.weight(1f).fillMaxHeight()
        StatTile(
            value = state.total.toString(),
            label = stringResource(R.string.grammar_label_questions),
            tone = SkyTone,
            modifier = tileModifier,
        )
        state.timeMinutes?.let {
            StatTile(
                value = it.toString(),
                label = stringResource(R.string.grammar_label_minutes),
                tone = PeachTone,
                modifier = tileModifier,
            )
        }
        passPercent?.let {
            StatTile(
                value = stringResource(R.string.grammar_label_percent, it),
                label = stringResource(R.string.grammar_label_to_pass),
                tone = MintTone,
                modifier = tileModifier,
            )
        }
    }
}

@Composable
private fun StageRecord(status: StageProgress) {
    ToeicCard(modifier = Modifier.fillMaxWidth(), itemSpacing = Spacing.sm) {
        RecordLine(
            label = stringResource(R.string.grammar_label_topics_finished),
            value =
                stringResource(
                    R.string.grammar_label_score,
                    status.completedTopics,
                    status.topicCount,
                ),
        )
        status.best?.let {
            RecordLine(
                label = stringResource(R.string.grammar_label_best_score),
                value = stringResource(R.string.grammar_label_score, it, status.total),
            )
        }
    }
}

@Composable
private fun RecordLine(
    label: String,
    value: String,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            text = label,
            style = AppTextStyles.ReadingBody,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun TestNote(text: String) {
    val shape = MaterialTheme.shapes.small
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(SkyTone.container, shape)
                .border(Dimens.strokeThin, CardBorder, shape)
                .padding(Spacing.smd),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_clock),
            contentDescription = null,
            tint = SkyTone.content,
            modifier = Modifier.size(Dimens.iconSm),
        )
        Text(text = text, style = MaterialTheme.typography.titleSmall, color = SkyTone.content)
    }
}

/** A locked test has no way in: guests can sign in, learners go back to their topics. */
@Composable
private fun IntroBar(
    state: GrammarQuizUiState,
    actions: GrammarQuizActions,
) {
    BottomActionBar {
        val (text, onClick) =
            when {
                state.isLocked && !state.isSignedIn ->
                    R.string.grammar_action_sign_in to actions.onSignInClick
                state.isLocked -> R.string.grammar_action_back_to_roadmap to actions.onBackClick
                else -> R.string.grammar_action_start_test to actions.onStartTest
            }
        PrimaryButton(
            text = stringResource(text),
            onClick = onClick,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ResultHeading(
    title: String,
    body: String,
    @DrawableRes mascotResId: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        MascotView(mascotResId = mascotResId, size = Dimens.mascotMd)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = body,
                style = AppTextStyles.ReadingBody,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The score, large, beside what it needed; green when it is a pass. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResultScore(
    score: Int,
    total: Int,
    stars: Int,
    brush: Brush,
    lines: List<String>,
) {
    HeroCard(brush = brush, modifier = Modifier.fillMaxWidth()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.grammar_label_score, score, total),
                style = MaterialTheme.typography.displayLarge,
                color = SunlitOnHero,
            )
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                StarRow(count = stars)
                lines.forEach { Text(text = it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

/** What the test changed: the topic it closed, and the questions that went to the mistakes book. */
@Composable
private fun ResultRows(
    state: GrammarQuizUiState,
    passed: Boolean,
    wrongCount: Int,
    onMistakesClick: () -> Unit,
) {
    val closedTopic = state.topicNumber?.takeIf { passed }
    // Guests have no mistakes book.
    val hasMistakes = state.isSignedIn && wrongCount > 0
    if (closedTopic == null && !hasMistakes) return
    ToeicListSection {
        if (closedTopic != null) {
            ToeicListRow(
                iconRes = R.drawable.ic_check,
                iconBackground = MintTone.container,
                iconTint = MintTone.content,
                label =
                    stringResource(R.string.grammar_label_exercises_passed, topicKey(closedTopic)),
                supportingText = stringResource(R.string.grammar_label_exercises_passed_body),
            )
        }
        if (closedTopic != null && hasMistakes) ToeicListDivider()
        if (hasMistakes) {
            ToeicListRow(
                iconRes = R.drawable.ic_bookmark,
                iconBackground = BlushTone.container,
                iconTint = BlushTone.content,
                label = stringResource(R.string.grammar_label_to_mistakes, wrongCount),
                supportingText = stringResource(R.string.grammar_label_to_mistakes_body),
                onClick = onMistakesClick,
            )
        }
    }
}

/** Two ways on: back over the answers, and the next step of the road. */
@Composable
private fun ResultBar(
    state: GrammarQuizUiState,
    actions: GrammarQuizActions,
) {
    val attempt = state.attempt
    val passMark = attempt?.passMark ?: state.passMark
    val passed = passMark != null && (attempt?.score ?: 0) >= passMark
    val nextTopic = state.nextTopic?.takeIf { state.mode == QuizMode.TEST && passed }
    BottomActionBar {
        EvenButtonRow(modifier = Modifier.weight(1f), spacing = Spacing.smd) {
            when (state.mode) {
                QuizMode.TEST ->
                    SecondaryButton(
                        text = stringResource(R.string.grammar_action_review_answers),
                        onClick = actions.onReview,
                    )
                QuizMode.PRACTICE ->
                    SecondaryButton(
                        text = stringResource(R.string.grammar_action_retake),
                        onClick = actions.onRetake,
                    )
                QuizMode.MISTAKES -> Unit
            }
            if (nextTopic != null) {
                PrimaryButton(
                    text = stringResource(R.string.grammar_action_next_topic, topicKey(nextTopic)),
                    onClick = { actions.onNextTopic(nextTopic) },
                )
            } else if (state.mode == QuizMode.TEST && !passed) {
                PrimaryButton(
                    text = stringResource(R.string.grammar_action_retake),
                    onClick = actions.onRetake,
                )
            } else {
                PrimaryButton(
                    text = stringResource(R.string.grammar_action_back_to_topic),
                    onClick = actions.onBackClick,
                )
            }
        }
    }
}

@Composable
private fun ResultPage(
    state: GrammarQuizUiState,
    actions: GrammarQuizActions,
) {
    val attempt = state.attempt
    val score =
        when (state.mode) {
            QuizMode.TEST -> attempt?.score ?: 0
            QuizMode.PRACTICE -> state.firstTryScore
            QuizMode.MISTAKES -> state.fixedCount
        }
    val total = if (state.mode == QuizMode.MISTAKES) state.questions.size else state.total
    val passMark = attempt?.passMark ?: state.passMark
    val passed = passMark != null && score >= passMark
    val (titleRes, bodyRes) =
        when (state.mode) {
            QuizMode.TEST ->
                if (passed) {
                    R.string.grammar_title_passed to R.string.grammar_body_passed
                } else {
                    R.string.grammar_title_not_passed to
                        R.string.grammar_body_not_passed
                }
            QuizMode.PRACTICE ->
                R.string.grammar_title_practice_done to
                    R.string.grammar_body_practice_done
            QuizMode.MISTAKES ->
                R.string.grammar_title_mistakes_done to
                    R.string.grammar_body_mistakes_done
        }
    val stars = starsFor(score, total, if (state.mode == QuizMode.TEST) passMark else null)
    Column(
        modifier =
            Modifier
                .widthIn(
                    max = ContentMaxWidth,
                ).fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ResultHeading(
            title = stringResource(titleRes),
            body = stringResource(bodyRes),
            mascotResId =
                when {
                    stars >= MAX_STARS -> R.drawable.oy2_success
                    stars >= 2 || passed -> R.drawable.oy2_cheer
                    else -> R.drawable.oy2_determined
                },
        )
        ResultScore(
            score = score,
            total = total,
            stars = stars,
            brush =
                if (state.mode == QuizMode.TEST && !passed) {
                    HeroBrushes.Coral
                } else {
                    HeroBrushes.Green
                },
            lines =
                listOfNotNull(
                    passMark
                        ?.takeIf { state.mode == QuizMode.TEST }
                        ?.let { stringResource(R.string.grammar_label_pass_mark, it) },
                    state.tookSeconds?.let {
                        val minutes = (it + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE
                        stringResource(R.string.grammar_label_took, minutes)
                    },
                    attempt?.best?.let {
                        stringResource(R.string.grammar_label_best, it, attempt.total)
                    },
                    if (state.mode == QuizMode.MISTAKES) {
                        stringResource(
                            R.string.grammar_label_fixed_count,
                            state.fixedCount,
                            state.questions.size,
                        )
                    } else {
                        null
                    },
                ),
        )
        val note =
            when {
                state.saveFailed -> R.string.grammar_msg_submit_failed
                !state.isSignedIn && state.mode != QuizMode.MISTAKES ->
                    R.string.grammar_msg_guest_not_saved
                else -> null
            }
        note?.let {
            Text(
                text = stringResource(it),
                style = AppTextStyles.Caption,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (state.mode == QuizMode.TEST) {
            ResultRows(
                state = state,
                passed = passed,
                wrongCount = total - score,
                onMistakesClick = actions.onMistakesClick,
            )
        }
    }
}

// ---- Previews ----

private val PreviewActions =
    GrammarQuizActions(
        {},
        {},
        {},
        { _, _ -> },
        {},
        {},
        {},
        {},
        {},
        {},
        {},
        {},
        {},
        {},
        {},
        {},
        {},
        {},
    )

private val PreviewQuestions =
    listOf(
        GrammarQuestion(
            id = "q1",
            kind = QuestionKind.CHOICE,
            prompt = "The new receptionist ------- visitors at the front desk every morning.",
            options = listOf("greeting", "to greet", "greets", "greeter"),
        ),
        GrammarQuestion(
            id = "q2",
            kind = QuestionKind.JUDGE,
            prompt = "The new manager seems friendly.",
            reasons =
                listOf(
                    "Câu sai: friendly là trạng từ.",
                    "Câu đúng: friendly là tính từ.",
                    "Câu đúng: seems là động từ thường.",
                ),
        ),
        GrammarQuestion(
            id = "q3",
            kind = QuestionKind.WORD_FORM,
            prompt = "Ms. Haddad is very ------- to new employees.",
            baseWord = "help",
        ),
    )

private val PreviewState =
    GrammarQuizUiState(
        isLoading = false,
        title = "Thành phần của câu",
        subtitle = "CĐ01.1",
        questions = PreviewQuestions,
        answers = mapOf("q1" to GrammarAnswer.Choice("C")),
        results =
            mapOf(
                "q1" to
                    QuestionResult(
                        true,
                        Explanation("Câu chưa có động từ chính.", "S số ít nên V thêm -s."),
                    ),
            ),
        firstResults = mapOf("q1" to true),
    )

@Preview(widthDp = 390, heightDp = 860)
@Composable
private fun GrammarQuizPracticePreview() {
    ToeicSpaceTheme {
        GrammarQuizScreen(PreviewState, PreviewActions, windowWidth = WindowWidth.COMPACT)
    }
}

@Preview(widthDp = 390, heightDp = 860)
@Composable
private fun GrammarQuizRevealPreview() {
    ToeicSpaceTheme {
        GrammarQuizScreen(
            PreviewState.copy(
                answers = mapOf("q1" to GrammarAnswer.Choice("A")),
                results = mapOf("q1" to QuestionResult(false)),
                reveals =
                    mapOf(
                        "q1" to
                            Reveal(
                                questionId = "q1",
                                answer = listOf("C"),
                                signal = "Câu chưa có động từ chính.",
                                rule = "Mỗi câu cần S + V chia.",
                                quickNote = "Câu thiếu V chính: chọn V chia.",
                            ),
                    ),
            ),
            PreviewActions,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(widthDp = 390, heightDp = 800)
@Composable
private fun GrammarQuizResultPreview() {
    ToeicSpaceTheme {
        GrammarQuizScreen(
            PreviewState.copy(
                mode = QuizMode.TEST,
                phase = QuizPhase.RESULT,
                passMark = 2,
                attempt =
                    AttemptResult(
                        "1",
                        emptyMap(),
                        score = 2,
                        total = 3,
                        passMark = 2,
                        best = 3,
                        saved = true,
                    ),
                isSignedIn = true,
            ),
            PreviewActions,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(widthDp = 390, heightDp = 800)
@Composable
private fun GrammarQuizLockedPreview() {
    ToeicSpaceTheme {
        GrammarQuizScreen(
            PreviewState.copy(
                mode = QuizMode.TEST,
                phase = QuizPhase.INTRO,
                title = "Checkpoint 250+",
                timeMinutes = 40,
                passMark = 36,
                isSignedIn = true,
                stageStatus =
                    StageProgress(
                        unlocked = false,
                        completedTopics = 3,
                        requiredTopics = 8,
                        topicCount = 9,
                    ),
            ),
            PreviewActions,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun GrammarQuizTabletPreview() {
    ToeicSpaceTheme {
        GrammarQuizScreen(
            PreviewState.copy(mode = QuizMode.TEST, remainingSeconds = 754, results = emptyMap()),
            PreviewActions,
            windowWidth = WindowWidth.EXPANDED,
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun GrammarQuizLoadingPreview() {
    ToeicSpaceTheme {
        GrammarQuizScreen(GrammarQuizUiState(), PreviewActions, windowWidth = WindowWidth.COMPACT)
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun GrammarQuizErrorPreview() {
    ToeicSpaceTheme {
        GrammarQuizScreen(
            GrammarQuizUiState(isLoading = false, error = AppError.Network),
            PreviewActions,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}

@Preview(widthDp = 390, heightDp = 700)
@Composable
private fun GrammarQuizEmptyPreview() {
    ToeicSpaceTheme {
        GrammarQuizScreen(
            GrammarQuizUiState(isLoading = false),
            PreviewActions,
            windowWidth = WindowWidth.COMPACT,
        )
    }
}
