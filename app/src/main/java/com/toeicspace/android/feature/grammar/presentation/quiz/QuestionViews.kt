package com.toeicspace.android.feature.grammar.presentation.quiz

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.ToeicTextField
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.CardBorder
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.PaperRow
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.grammar.domain.GrammarAnswer
import com.toeicspace.android.feature.grammar.domain.GrammarQuestion
import com.toeicspace.android.feature.grammar.domain.QuestionKind
import com.toeicspace.android.feature.grammar.presentation.components.CorrectTone
import com.toeicspace.android.feature.grammar.presentation.components.WrongTone

/** The gap of a Part 5 sentence, as on the test paper. */
private const val PROMPT_BLANK = "-------"
private val ChipMinWidth = 40.dp

/** How a pick is drawn: plain, picked, picked and right, picked and wrong, or the revealed answer. */
internal enum class PickState {
    IDLE,
    SELECTED,
    CORRECT,
    WRONG,
    ANSWER,
}

/**
 * What a question view needs: the answer so far, whether it may change, and how its parts were
 * graded ([graded] is null until checked).
 */
internal data class QuestionViewState(
    val question: GrammarQuestion,
    val answer: GrammarAnswer?,
    val enabled: Boolean,
    val graded: Boolean?,
    /** Graded gaps of a passage, by gap id. */
    val blankResults: Map<String, Boolean> = emptyMap(),
    /** The revealed answer as text entries, empty until revealed. */
    val revealed: List<String> = emptyList(),
    /** Revealed answer per gap id. */
    val revealedBlanks: Map<String, String> = emptyMap(),
)

@StringRes
internal fun QuestionKind.instructionRes(): Int =
    when (this) {
        QuestionKind.CHOICE -> R.string.grammar_kind_choice
        QuestionKind.WORD_FORM -> R.string.grammar_kind_word_form
        QuestionKind.TRANSFORM -> R.string.grammar_kind_transform
        QuestionKind.ERROR -> R.string.grammar_kind_error
        QuestionKind.ORDER -> R.string.grammar_kind_order
        QuestionKind.PARSE -> R.string.grammar_kind_parse
        QuestionKind.MATCH -> R.string.grammar_kind_match
        QuestionKind.JUDGE -> R.string.grammar_kind_judge
        QuestionKind.CLOZE -> R.string.grammar_kind_cloze
    }

@Composable
internal fun QuestionView(
    state: QuestionViewState,
    onAnswer: (GrammarAnswer) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        Text(
            text = stringResource(state.question.kind.instructionRes()),
            style = AppTextStyles.Caption,
            fontStyle = FontStyle.Italic,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        when (state.question.kind) {
            QuestionKind.CHOICE -> ChoiceQuestion(state, onAnswer)
            QuestionKind.WORD_FORM, QuestionKind.TRANSFORM -> TypedQuestion(state, onAnswer)
            QuestionKind.ERROR -> ErrorQuestion(state, onAnswer)
            QuestionKind.ORDER -> OrderQuestion(state, onAnswer)
            QuestionKind.PARSE ->
                SlotsQuestion(
                    state,
                    onAnswer,
                    state.question.segments,
                    GrammarAnswer.PARSE_LABELS,
                )
            QuestionKind.MATCH -> MatchQuestion(state, onAnswer)
            QuestionKind.JUDGE -> JudgeQuestion(state, onAnswer)
            QuestionKind.CLOZE -> ClozeQuestion(state, onAnswer)
        }
    }
}

@Composable
private fun Stem(text: String) {
    Text(
        text = text,
        style = AppTextStyles.SectionTitle,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

/** The tone of a pick: graded picks turn mint or blush, the revealed answer mint. */
@Composable
private fun PickState.tone(): TagTone =
    when (this) {
        PickState.IDLE -> TagTone(PaperRow, MaterialTheme.colorScheme.onSurface)
        PickState.SELECTED -> SkyTone
        PickState.CORRECT, PickState.ANSWER -> CorrectTone
        PickState.WRONG -> WrongTone
    }

@Composable
private fun PickState.description(): String =
    when (this) {
        PickState.IDLE -> stringResource(R.string.grammar_state_not_selected)
        PickState.SELECTED -> stringResource(R.string.grammar_state_selected)
        PickState.CORRECT, PickState.ANSWER -> stringResource(R.string.grammar_state_correct)
        PickState.WRONG -> stringResource(R.string.grammar_state_wrong)
    }

/** The state of an option the learner may pick, given the grading of the whole question. */
private fun pickState(
    selected: Boolean,
    graded: Boolean?,
    isAnswer: Boolean = false,
): PickState =
    when {
        selected && graded == true -> PickState.CORRECT
        selected && graded == false -> PickState.WRONG
        isAnswer -> PickState.ANSWER
        selected -> PickState.SELECTED
        else -> PickState.IDLE
    }

/** A full-width option row: "(A) greets". */
@Composable
private fun OptionRow(
    letter: String,
    text: String,
    state: PickState,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val tone = state.tone()
    val description = state.description()
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .selectable(
                    selected = state != PickState.IDLE,
                    enabled = enabled,
                    role = Role.RadioButton,
                    onClick = onClick,
                ).semantics { stateDescription = description },
        shape = MaterialTheme.shapes.extraSmall,
        color = tone.container,
        border =
            BorderStroke(
                if (state ==
                    PickState.IDLE
                ) {
                    Dimens.borderHairline
                } else {
                    Dimens.strokeThin
                },
                if (state ==
                    PickState.IDLE
                ) {
                    CardBorder
                } else {
                    tone.content
                },
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.smd, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(text = "($letter)", style = AppTextStyles.SectionTitle, color = tone.content)
            Text(
                text = text,
                style = AppTextStyles.ReadingBody,
                color = tone.content,
                modifier = Modifier.weight(1f),
            )
            when (state) {
                PickState.CORRECT, PickState.ANSWER -> PickIcon(R.drawable.ic_check, tone)
                PickState.WRONG -> PickIcon(R.drawable.ic_x, tone)
                else -> Unit
            }
        }
    }
}

@Composable
private fun PickIcon(
    icon: Int,
    tone: TagTone,
) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        tint = tone.content,
        modifier = Modifier.size(Dimens.iconSm),
    )
}

/** A small square chip: a letter, a label or a piece of a sentence. */
@Composable
private fun PickChip(
    text: String,
    state: PickState,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tone = state.tone()
    val description = state.description()
    Surface(
        modifier =
            modifier
                .widthIn(min = ChipMinWidth)
                .selectable(
                    selected = state != PickState.IDLE,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ).semantics { stateDescription = description },
        shape = MaterialTheme.shapes.extraSmall,
        color = tone.container,
        border =
            BorderStroke(
                if (state ==
                    PickState.IDLE
                ) {
                    Dimens.borderHairline
                } else {
                    Dimens.strokeThin
                },
                if (state ==
                    PickState.IDLE
                ) {
                    CardBorder
                } else {
                    tone.content
                },
            ),
    ) {
        Text(
            text = text,
            style = AppTextStyles.ListItemTitle,
            color = tone.content,
            modifier = Modifier.padding(horizontal = Spacing.smd, vertical = Spacing.sm),
        )
    }
}

@Composable
private fun ChoiceQuestion(
    state: QuestionViewState,
    onAnswer: (GrammarAnswer) -> Unit,
) {
    val q = state.question
    val picked = (state.answer as? GrammarAnswer.Choice)?.letter
    val pickedText = picked?.let { q.options.getOrNull(GrammarAnswer.LETTERS.indexOf(it)) }
    Stem(if (pickedText != null) q.prompt.replace(PROMPT_BLANK, "[$pickedText]") else q.prompt)
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        q.options.forEachIndexed { i, option ->
            val letter = GrammarAnswer.LETTERS[i]
            OptionRow(
                letter = letter,
                text = option,
                state =
                    pickState(
                        letter == picked,
                        state.graded,
                        isAnswer =
                            letter in state.revealed,
                    ),
                enabled = state.enabled,
                onClick = { onAnswer(GrammarAnswer.Choice(letter)) },
            )
        }
    }
}

@Composable
private fun TypedQuestion(
    state: QuestionViewState,
    onAnswer: (GrammarAnswer) -> Unit,
) {
    val q = state.question
    val text = (state.answer as? GrammarAnswer.Typed)?.text.orEmpty()
    Stem(q.prompt)
    q.baseWord?.let {
        Text(
            text = "($it)",
            style = AppTextStyles.SectionTitle,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
    q.hint?.let {
        Text(
            text = "→ $it",
            style = AppTextStyles.SectionTitle,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
    ToeicTextField(
        value = text,
        onValueChange = { onAnswer(GrammarAnswer.Typed(it)) },
        label =
            stringResource(
                if (q.kind ==
                    QuestionKind.WORD_FORM
                ) {
                    R.string.grammar_hint_type_word
                } else {
                    R.string.grammar_hint_type_sentence
                },
            ),
        enabled = state.enabled,
        singleLine = q.kind == QuestionKind.WORD_FORM,
        imeAction = ImeAction.Done,
        isValid = state.graded == true,
        errorText =
            if (state.graded ==
                false
            ) {
                stringResource(R.string.grammar_state_wrong)
            } else {
                null
            },
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ErrorQuestion(
    state: QuestionViewState,
    onAnswer: (GrammarAnswer) -> Unit,
) {
    val q = state.question
    val answer = state.answer as? GrammarAnswer.ErrorFix ?: GrammarAnswer.ErrorFix()
    Stem(q.prompt)
    Text(
        text = stringResource(R.string.grammar_label_pick_wrong_part),
        style = AppTextStyles.KickerLabel,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        q.underlines.forEach { part ->
            OptionRow(
                letter = part.label,
                text = part.text,
                state =
                    pickState(
                        part.label == answer.label,
                        state.graded,
                        isAnswer =
                            part.label in state.revealed,
                    ),
                enabled = state.enabled,
                onClick = { onAnswer(answer.copy(label = part.label)) },
            )
        }
    }
    ToeicTextField(
        value = answer.correction,
        onValueChange = { onAnswer(answer.copy(correction = it)) },
        label = stringResource(R.string.grammar_hint_correction),
        enabled = state.enabled,
        imeAction = ImeAction.Done,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Tap pieces in order to build the sentence; tap a placed piece to take it back. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderQuestion(
    state: QuestionViewState,
    onAnswer: (GrammarAnswer) -> Unit,
) {
    val q = state.question
    val order = (state.answer as? GrammarAnswer.Order)?.indexes.orEmpty()
    Stem(q.prompt)
    Text(
        text = stringResource(R.string.grammar_label_your_sentence),
        style = AppTextStyles.KickerLabel,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val lineState = pickState(order.isNotEmpty(), state.graded)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraSmall,
        color = lineState.tone().container,
        border = BorderStroke(Dimens.borderHairline, CardBorder),
    ) {
        FlowRow(
            modifier = Modifier.padding(Spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            if (order.isEmpty()) {
                Text(
                    text = "…",
                    style = AppTextStyles.ReadingBody,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            order.forEach { index ->
                PickChip(
                    text = q.pieces.getOrElse(index) { "" },
                    state = PickState.SELECTED,
                    enabled = state.enabled,
                    onClick = { onAnswer(GrammarAnswer.Order(order - index)) },
                )
            }
        }
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        q.pieces.forEachIndexed { index, piece ->
            if (index !in order) {
                PickChip(
                    text = piece,
                    state = PickState.IDLE,
                    enabled = state.enabled,
                    onClick = { onAnswer(GrammarAnswer.Order(order + index)) },
                )
            }
        }
    }
}

/** PARSE: a label for each segment. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SlotsQuestion(
    state: QuestionViewState,
    onAnswer: (GrammarAnswer) -> Unit,
    items: List<String>,
    choices: List<String>,
) {
    val values = (state.answer as? GrammarAnswer.Slots)?.values ?: List(items.size) { null }
    Stem(state.question.prompt)
    items.forEachIndexed { i, item ->
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = item,
                style = AppTextStyles.ListItemTitle,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                choices.forEach { choice ->
                    PickChip(
                        text = choice,
                        state =
                            pickState(
                                values.getOrNull(i) == choice,
                                state.graded,
                                isAnswer =
                                    state.revealed.getOrNull(i) == choice,
                            ),
                        enabled = state.enabled,
                        onClick = {
                            val next =
                                values.toMutableList().also { list ->
                                    while (list.size <
                                        items.size
                                    ) {
                                        list += null
                                    }
                                }
                            next[i] = choice
                            onAnswer(GrammarAnswer.Slots(next))
                        },
                    )
                }
            }
        }
    }
}

/** MATCH: the right-hand list lettered, then a letter for each left item. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MatchQuestion(
    state: QuestionViewState,
    onAnswer: (GrammarAnswer) -> Unit,
) {
    val q = state.question
    val letters = GrammarAnswer.LETTERS.take(q.right.size)
    val values = (state.answer as? GrammarAnswer.Slots)?.values ?: List(q.left.size) { null }
    Stem(q.prompt)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        q.right.forEachIndexed { i, item ->
            Text(
                text = "(${letters[i]}) $item",
                style = AppTextStyles.ReadingBody,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
    // The reveal lists pairs "1-C".
    val revealedLetters =
        state.revealed.associate {
            it.substringBefore('-') to
                it.substringAfter('-')
        }
    q.left.forEachIndexed { i, item ->
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = stringResource(R.string.grammar_label_match_item, i + 1, item),
                style = AppTextStyles.ListItemTitle,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                letters.forEach { letter ->
                    PickChip(
                        text = letter,
                        state =
                            pickState(
                                values.getOrNull(i) == letter,
                                state.graded,
                                isAnswer =
                                    revealedLetters["${i + 1}"] == letter,
                            ),
                        enabled = state.enabled,
                        onClick = {
                            val next =
                                values.toMutableList().also { list ->
                                    while (list.size <
                                        q.left.size
                                    ) {
                                        list += null
                                    }
                                }
                            next[i] = letter
                            onAnswer(GrammarAnswer.Slots(next))
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun JudgeQuestion(
    state: QuestionViewState,
    onAnswer: (GrammarAnswer) -> Unit,
) {
    val q = state.question
    val answer = state.answer as? GrammarAnswer.Verdict ?: GrammarAnswer.Verdict()
    Stem(q.prompt)
    Row(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        listOf(
            GrammarAnswer.VERDICT_CORRECT to R.string.grammar_label_verdict_correct,
            GrammarAnswer.VERDICT_INCORRECT to R.string.grammar_label_verdict_incorrect,
        ).forEach { (value, label) ->
            PickChip(
                text = stringResource(label),
                state =
                    pickState(
                        answer.verdict == value,
                        state.graded,
                        isAnswer =
                            value in state.revealed,
                    ),
                enabled = state.enabled,
                onClick = { onAnswer(answer.copy(verdict = value)) },
                modifier = Modifier.weight(1f),
            )
        }
    }
    Text(
        text = stringResource(R.string.grammar_label_pick_reason),
        style = AppTextStyles.KickerLabel,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        q.reasons.forEachIndexed { i, reason ->
            val letter = GrammarAnswer.LETTERS[i]
            OptionRow(
                letter = letter,
                text = reason,
                state = pickState(answer.reason == letter, state.graded, isAnswer = false),
                enabled = state.enabled,
                onClick = { onAnswer(answer.copy(reason = letter)) },
            )
        }
    }
}

/** A Part 6 passage: the gaps are numbered in the text, each picked below it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClozeQuestion(
    state: QuestionViewState,
    onAnswer: (GrammarAnswer) -> Unit,
) {
    val q = state.question
    val picks = (state.answer as? GrammarAnswer.Cloze)?.picks.orEmpty()
    Stem(q.prompt)
    var passage = q.passage.orEmpty()
    q.blanks.forEach { blank ->
        val pick = picks[blank.position]
        val text =
            if (pick != null && !blank.isSentence) {
                blank.options.getOrNull(GrammarAnswer.LETTERS.indexOf(pick))
            } else {
                null
            }
        passage =
            passage.replace(
                "{{${blank.position}}}",
                if (text !=
                    null
                ) {
                    "[${blank.position}: $text]"
                } else {
                    "[${blank.position}] ______"
                },
            )
    }
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = PaperRow,
        border = BorderStroke(Dimens.borderHairline, CardBorder),
    ) {
        Text(
            text = passage,
            style = AppTextStyles.ReadingBody,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(Spacing.smd),
        )
    }
    q.blanks.forEach { blank ->
        Text(
            text = stringResource(R.string.grammar_label_blank, blank.position),
            style = AppTextStyles.KickerLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val graded = state.blankResults[blank.id]
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            blank.options.forEachIndexed { i, option ->
                val letter = GrammarAnswer.LETTERS[i]
                OptionRow(
                    letter = letter,
                    text = option,
                    state =
                        pickState(
                            picks[blank.position] == letter,
                            graded,
                            isAnswer =
                                state.revealedBlanks[blank.id] == letter,
                        ),
                    enabled = state.enabled,
                    onClick = { onAnswer(GrammarAnswer.Cloze(picks + (blank.position to letter))) },
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ChoiceQuestionPreview() {
    ToeicSpaceTheme {
        QuestionView(
            state =
                QuestionViewState(
                    question =
                        GrammarQuestion(
                            id = "q1",
                            kind = QuestionKind.CHOICE,
                            prompt = "The receptionist ------- visitors every morning.",
                            options = listOf("greeting", "to greet", "greets", "greeter"),
                        ),
                    answer = GrammarAnswer.Choice("A"),
                    enabled = true,
                    graded = false,
                    revealed = listOf("C"),
                ),
            onAnswer = {},
            modifier = Modifier.padding(Spacing.md),
        )
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun OrderQuestionPreview() {
    ToeicSpaceTheme {
        QuestionView(
            state =
                QuestionViewState(
                    question =
                        GrammarQuestion(
                            id = "q2",
                            kind = QuestionKind.ORDER,
                            prompt = "Máy sưởi mới giữ cho sảnh luôn ấm.",
                            pieces = listOf("warm", "keeps", "the lobby", "The new heater"),
                        ),
                    answer = GrammarAnswer.Order(listOf(3, 1)),
                    enabled = true,
                    graded = null,
                ),
            onAnswer = {},
            modifier = Modifier.padding(Spacing.md),
        )
    }
}
