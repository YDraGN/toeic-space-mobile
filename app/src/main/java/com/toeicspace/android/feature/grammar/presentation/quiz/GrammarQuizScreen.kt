package com.toeicspace.android.feature.grammar.presentation.quiz

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.WindowWidth
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.MascotView
import com.toeicspace.android.core.ui.components.NotebookMarginInset
import com.toeicspace.android.core.ui.components.NotebookPage
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicSnackbarHost
import com.toeicspace.android.core.ui.currentWindowWidth
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.CardSurface
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.QuietFill
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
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
import com.toeicspace.android.feature.grammar.presentation.components.CorrectTone
import com.toeicspace.android.feature.grammar.presentation.components.GrammarBackground
import com.toeicspace.android.feature.grammar.presentation.components.GrammarErrorState
import com.toeicspace.android.feature.grammar.presentation.components.GrammarTopBar
import com.toeicspace.android.feature.grammar.presentation.components.PixelProgressBar
import com.toeicspace.android.feature.grammar.presentation.components.PixelStars
import com.toeicspace.android.feature.grammar.presentation.components.WrongTone
import com.toeicspace.android.feature.grammar.presentation.components.starsFor

private val ContentMaxWidth = 680.dp
private val PalettePaneWidth = 280.dp
private val PaletteCell = 32.dp
private const val SECONDS_PER_MINUTE = 60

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
    val onMessageShown: () -> Unit,
)

@Composable
internal fun GrammarQuizRoute(
    onBackClick: () -> Unit,
    onSignInClick: () -> Unit,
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
                onMessageShown = viewModel::onMessageShown,
            ),
    )
}

/**
 * One round of questions, one question at a time on a notebook page with a pixel progress bar
 * and a palette of questions. Practice grades each answer at once; tests are submitted, scored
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
                    compact = true,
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
                    state.phase == QuizPhase.INTRO -> TestIntro(state, actions)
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
        AlertDialog(
            onDismissRequest = { confirmSubmit = false },
            title = { Text(stringResource(R.string.grammar_title_submit_confirm)) },
            text = {
                Text(
                    if (unanswered > 0) {
                        stringResource(R.string.grammar_body_submit_unanswered, unanswered)
                    } else {
                        stringResource(R.string.grammar_body_submit_ready)
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmSubmit = false
                    actions.onSubmit()
                }) { Text(stringResource(R.string.grammar_action_submit)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    confirmSubmit = false
                }) { Text(stringResource(R.string.grammar_action_keep_working)) }
            },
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
    val fill = tone?.container ?: QuietFill
    val ink = tone?.content ?: MaterialTheme.colorScheme.onSurfaceVariant
    val currentColor = MaterialTheme.colorScheme.primary
    Box(
        modifier =
            Modifier
                .size(PaletteCell)
                .drawBehind {
                    drawRect(fill)
                    if (current) {
                        drawRect(currentColor, style = Stroke(width = Dimens.strokeThin.toPx()))
                    }
                }.clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = number.toString(), style = MaterialTheme.typography.labelMedium, color = ink)
    }
}

/** Phone: a row of numbered pixel cells above the question. */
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
    val done =
        if (state.mode == QuizMode.TEST && state.phase == QuizPhase.ANSWERING) {
            state.questions.size - state.unansweredCount
        } else {
            state.questions.count { state.isGraded(it) || state.reveal(it).isNotEmpty() }
        }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            text =
                stringResource(
                    R.string.grammar_label_question_of,
                    state.index + 1,
                    state.questions.size,
                ),
            style = AppTextStyles.KickerLabel,
            color = MaterialTheme.colorScheme.onBackground,
        )
        PixelProgressBar(
            progress = if (state.questions.isEmpty()) 0f else done.toFloat() / state.questions.size,
            cells = state.questions.size.coerceIn(1, MAX_PROGRESS_CELLS),
        )
    }
}

private const val MAX_PROGRESS_CELLS = 30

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
        NotebookPage(modifier = Modifier.fillMaxWidth(), ruleTop = Spacing.space36) {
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
                modifier =
                    Modifier.padding(
                        start = NotebookMarginInset,
                        end = Spacing.md,
                        top = Spacing.md,
                        bottom = Spacing.md,
                    ),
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
        modifier = Modifier.fillMaxWidth(),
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

/** The answer and the full explanation, on a pearl card. */
@Composable
private fun RevealCard(
    question: GrammarQuestion,
    reveals: List<Reveal>,
) {
    val main = reveals.first()
    Surface(
        shape = MaterialTheme.shapes.small,
        color = QuietFill,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.smd),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(
                text = stringResource(R.string.grammar_label_answer),
                style = AppTextStyles.HeroTagline,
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
    val question = state.current
    val inQuestion = state.phase == QuizPhase.ANSWERING || state.phase == QuizPhase.REVIEW
    if (!inQuestion || question == null) return
    Surface(color = CardSurface, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = Spacing.md, vertical = Spacing.sm)
                    .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
                        modifier = Modifier.weight(1f),
                    )
                    if (isLast) {
                        PrimaryButton(
                            text = stringResource(R.string.grammar_action_submit),
                            onClick = onSubmitClick,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        PrimaryButton(
                            text = stringResource(R.string.grammar_action_next),
                            onClick = actions.onNext,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                correct || revealed -> {
                    if (state.phase == QuizPhase.REVIEW) {
                        SecondaryButton(
                            text = stringResource(R.string.grammar_action_finish),
                            onClick = actions.onBackToResult,
                            modifier = Modifier.weight(1f),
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
                        modifier = Modifier.weight(1f),
                    )
                }
                else -> {
                    SecondaryButton(
                        text = stringResource(R.string.grammar_action_reveal),
                        onClick = actions.onReveal,
                        isLoading = question.id in state.revealing,
                        modifier = Modifier.weight(1f),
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
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** Tests: what the round is, its timer and pass mark; a locked stage test says how to open it. */
@Composable
private fun TestIntro(
    state: GrammarQuizUiState,
    actions: GrammarQuizActions,
) {
    val status = state.stageStatus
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
        MascotView(
            mascotResId = if (state.isLocked) R.drawable.oy2_locked else R.drawable.oy2_determined,
            size = Dimens.mascotMd,
        )
        NotebookPage(modifier = Modifier.fillMaxWidth(), ruleTop = Spacing.xxl) {
            Column(
                modifier =
                    Modifier.padding(
                        start = NotebookMarginInset,
                        end = Spacing.md,
                        top = Spacing.md,
                        bottom = Spacing.md,
                    ),
                verticalArrangement = Arrangement.spacedBy(Spacing.smd),
            ) {
                Text(
                    text = state.title,
                    style = AppTextStyles.Editorial,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text =
                        stringResource(
                            R.string.grammar_label_test_meta,
                            state.total,
                            state.timeMinutes ?: 0,
                            state.passMark ?: 0,
                        ),
                    style = AppTextStyles.ListItemTitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                when {
                    state.isLocked && !state.isSignedIn -> {
                        Text(
                            text = stringResource(R.string.grammar_title_stage_locked),
                            style = AppTextStyles.SectionTitle,
                            color = WrongTone.content,
                        )
                        Text(
                            text = stringResource(R.string.grammar_body_stage_guest),
                            style = AppTextStyles.ReadingBody,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        PrimaryButton(
                            text = stringResource(R.string.grammar_action_sign_in),
                            onClick = actions.onSignInClick,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    state.isLocked && status != null -> {
                        Text(
                            text = stringResource(R.string.grammar_title_stage_locked),
                            style = AppTextStyles.SectionTitle,
                            color = WrongTone.content,
                        )
                        Text(
                            text =
                                stringResource(
                                    R.string.grammar_body_stage_locked,
                                    status.completedTopics,
                                    status.topicCount,
                                    status.requiredTopics,
                                ),
                            style = AppTextStyles.ReadingBody,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        PixelProgressBar(
                            progress =
                                if (status.requiredTopics ==
                                    0
                                ) {
                                    0f
                                } else {
                                    status.completedTopics.toFloat() / status.requiredTopics
                                },
                            cells = status.requiredTopics.coerceAtLeast(1),
                        )
                    }
                    else -> {
                        status?.best?.let {
                            Text(
                                text =
                                    stringResource(
                                        R.string.grammar_label_best,
                                        it,
                                        status.total,
                                    ),
                                style = AppTextStyles.Caption,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = stringResource(R.string.grammar_label_test_intro),
                            style = AppTextStyles.ReadingBody,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        PrimaryButton(
                            text = stringResource(R.string.grammar_action_start_test),
                            onClick = actions.onStartTest,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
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
        MascotView(
            mascotResId =
                when {
                    stars >= 3 -> R.drawable.oy2_success
                    stars >= 2 || passed -> R.drawable.oy2_cheer
                    else -> R.drawable.oy2_determined
                },
            size = Dimens.mascotMd,
        )
        NotebookPage(modifier = Modifier.fillMaxWidth(), ruleTop = Spacing.xxl) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            start = NotebookMarginInset,
                            end = Spacing.md,
                            top = Spacing.md,
                            bottom = Spacing.md,
                        ),
                verticalArrangement = Arrangement.spacedBy(Spacing.smd),
            ) {
                Text(
                    text = stringResource(titleRes),
                    style = AppTextStyles.Editorial,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    Text(
                        text = stringResource(R.string.grammar_label_score, score, total),
                        style = AppTextStyles.StreakCount,
                        color =
                            if (state.mode == QuizMode.TEST &&
                                !passed
                            ) {
                                WrongTone.content
                            } else {
                                CorrectTone.content
                            },
                    )
                    PixelStars(stars = stars, starSize = Spacing.lg)
                }
                PixelProgressBar(
                    progress =
                        if (total ==
                            0
                        ) {
                            0f
                        } else {
                            score.toFloat() / total
                        },
                    cells = total.coerceIn(1, MAX_PROGRESS_CELLS),
                )
                Text(
                    text = stringResource(bodyRes),
                    style = AppTextStyles.ReadingBody,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (state.mode == QuizMode.TEST && passMark != null) {
                    Text(
                        text = stringResource(R.string.grammar_label_pass_mark, passMark),
                        style = AppTextStyles.Caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                attempt?.best?.let {
                    Text(
                        text = stringResource(R.string.grammar_label_best, it, attempt.total),
                        style = AppTextStyles.Caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state.mode == QuizMode.MISTAKES) {
                    Text(
                        text =
                            stringResource(
                                R.string.grammar_label_fixed_count,
                                state.fixedCount,
                                state.questions.size,
                            ),
                        style = AppTextStyles.Caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state.saveFailed) {
                    Text(
                        text = stringResource(R.string.grammar_msg_submit_failed),
                        style = AppTextStyles.Caption,
                        color = WrongTone.content,
                    )
                } else if (!state.isSignedIn && state.mode != QuizMode.MISTAKES) {
                    Text(
                        text = stringResource(R.string.grammar_msg_guest_not_saved),
                        style = AppTextStyles.Caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (state.mode == QuizMode.TEST) {
            PrimaryButton(
                text = stringResource(R.string.grammar_action_review_answers),
                onClick = actions.onReview,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (state.mode != QuizMode.MISTAKES) {
            SecondaryButton(
                text = stringResource(R.string.grammar_action_retake),
                onClick = actions.onRetake,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_rotate_cw),
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconSm),
                    )
                },
            )
        }
        SecondaryButton(
            text = stringResource(R.string.grammar_action_back_to_topic),
            onClick = actions.onBackClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// ---- Previews ----

private val PreviewActions =
    GrammarQuizActions({}, {}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})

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
