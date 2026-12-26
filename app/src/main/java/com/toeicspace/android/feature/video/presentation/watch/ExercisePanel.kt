package com.toeicspace.android.feature.video.presentation.watch

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicFilterChip
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.video.domain.BlankResult
import com.toeicspace.android.feature.video.domain.ClozeTurn
import com.toeicspace.android.feature.video.domain.MISSES_TO_SHOW_ANSWER
import com.toeicspace.android.feature.video.domain.MISSES_TO_SHOW_MEANING
import com.toeicspace.android.feature.video.domain.RewriteStatus
import com.toeicspace.android.feature.video.domain.RewriteTurn
import com.toeicspace.android.feature.video.domain.TranscriptLine
import com.toeicspace.android.feature.video.domain.spokenWords
import com.toeicspace.android.feature.video.domain.tokenParts

/** Average letter width relative to the text size, to make a blank as wide as its word. */
private const val LETTER_WIDTH = 0.62f
private const val EXTRA_LETTERS = 2

/** Typing room in a blank beyond the word itself. */
private const val EXTRA_TYPING = 4
private const val HIDDEN_LETTER = "•"

/** No suggestions from the keyboard: they would give the word away. */
private val ExerciseKeyboard =
    KeyboardOptions(
        capitalization = KeyboardCapitalization.None,
        autoCorrectEnabled = false,
        imeAction = ImeAction.Done,
    )

data class ExerciseActions(
    val onModeSelect: (ReaderMode) -> Unit = {},
    val onListen: (slow: Boolean) -> Unit = {},
    val onPreviousSentence: () -> Unit = {},
    val onNextSentence: () -> Unit = {},
    val onBlankChange: (blank: Int, text: String) -> Unit = { _, _ -> },
    val onRewriteChange: (String) -> Unit = {},
    val onCheck: () -> Unit = {},
    val onHint: () -> Unit = {},
    val onReveal: () -> Unit = {},
    val onRetrySentence: () -> Unit = {},
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReaderModeRow(
    selected: ReaderMode,
    onSelect: (ReaderMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        ReaderMode.entries.forEach { mode ->
            ToeicFilterChip(
                text =
                    stringResource(
                        when (mode) {
                            ReaderMode.READ -> R.string.video_label_transcript
                            ReaderMode.CLOZE -> R.string.video_mode_cloze
                            ReaderMode.REWRITE -> R.string.video_mode_rewrite
                        },
                    ),
                selected = mode == selected,
                onClick = { onSelect(mode) },
            )
        }
    }
}

/** One sentence to listen to and complete, in place of the transcript. */
@Composable
internal fun ExercisePanel(
    exercise: ExerciseState,
    line: TranscriptLine?,
    showTranslation: Boolean,
    actions: ExerciseActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.md)
                .testTag(TestTags.VIDEO_EXERCISE),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        if (line == null) {
            Text(
                text = stringResource(R.string.video_body_no_exercise),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        SentenceHeader(exercise = exercise, actions = actions)
        ToeicCard(modifier = Modifier.fillMaxWidth()) {
            // A new sentence or a new try starts with fresh text fields.
            if (exercise.mode == ReaderMode.CLOZE) {
                key(line.index, exercise.clozeTurn.round) {
                    ClozeSentence(exercise = exercise, line = line, actions = actions)
                }
            } else {
                key(line.index, exercise.rewriteTurn.round) {
                    RewriteSentence(
                        turn = exercise.rewriteTurn,
                        answer = line.spokenWords(),
                        actions = actions,
                    )
                }
            }
            val isMeaningShown =
                showTranslation ||
                    exercise.isLineDone ||
                    (
                        exercise.mode == ReaderMode.REWRITE &&
                            exercise.rewriteTurn.attempts >= MISSES_TO_SHOW_MEANING
                    )
            if (isMeaningShown && line.translation != null) {
                Text(
                    text = line.translation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        exercise.feedbackText()?.let { (text, tone) ->
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = tone.content,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        ExerciseButtons(exercise = exercise, actions = actions)
    }
}

@Composable
private fun SentenceHeader(
    exercise: ExerciseState,
    actions: ExerciseActions,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ToeicIconButton(
            onClick = actions.onPreviousSentence,
            enabled = exercise.previousIndex != null,
            contentDescription = stringResource(R.string.video_cd_previous_sentence),
        ) {
            Icon(painterResource(R.drawable.ic_chevron_left), contentDescription = null)
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text =
                    stringResource(
                        R.string.video_label_sentence,
                        exercise.position + 1,
                        exercise.lineIndexes.size,
                    ),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text =
                    stringResource(
                        if (exercise.mode == ReaderMode.CLOZE) {
                            R.string.video_label_cloze_score
                        } else {
                            R.string.video_label_rewrite_score
                        },
                        exercise.score,
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ToeicIconButton(
            onClick = actions.onNextSentence,
            enabled = exercise.nextIndex != null,
            contentDescription = stringResource(R.string.video_cd_next_line),
        ) {
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClozeSentence(
    exercise: ExerciseState,
    line: TranscriptLine,
    actions: ExerciseActions,
) {
    val turn = exercise.clozeTurn
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        line.words.forEachIndexed { index, token ->
            if (index !in exercise.currentBlanks) {
                PlainWord(token)
                return@forEachIndexed
            }
            val parts = token.tokenParts()
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (parts.before.isNotEmpty()) PlainWord(parts.before)
                when (val result = turn.results[index]) {
                    BlankResult.CORRECT -> TonedWord(parts.word, MintTone)
                    BlankResult.SHOWN -> TonedWord(parts.word, LilacTone)
                    BlankResult.WRONG, null ->
                        Blank(
                            word = parts.word,
                            initial = turn.typed[index].orEmpty(),
                            isWrong = result == BlankResult.WRONG,
                            onChange = { actions.onBlankChange(index, it) },
                            onDone = actions.onCheck,
                        )
                }
                if (parts.after.isNotEmpty()) PlainWord(parts.after)
            }
        }
    }
}

@Composable
private fun PlainWord(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun TonedWord(
    text: String,
    tone: TagTone,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        color = tone.content,
        modifier =
            Modifier
                .clip(MaterialTheme.shapes.extraSmall)
                .background(tone.container)
                .padding(horizontal = Spacing.xs),
    )
}

@Composable
private fun Blank(
    word: String,
    initial: String,
    isWrong: Boolean,
    onChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    var value by remember { mutableStateOf(initial) }
    val tone = if (isWrong) BlushTone else SkyTone
    val style = MaterialTheme.typography.bodyLarge
    val width =
        with(LocalDensity.current) {
            (style.fontSize * LETTER_WIDTH * (word.length + EXTRA_LETTERS)).toDp()
        }
    val description = stringResource(R.string.video_cd_blank, word.length)
    BasicTextField(
        value = value,
        onValueChange = {
            value = it.take(word.length + EXTRA_TYPING)
            onChange(value)
        },
        modifier = Modifier.width(width).semantics { contentDescription = description },
        textStyle =
            style.copy(
                color = tone.content,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            ),
        cursorBrush = SolidColor(tone.content),
        singleLine = true,
        keyboardOptions = ExerciseKeyboard,
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        decorationBox = { field ->
            Box(
                modifier =
                    Modifier
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(tone.container)
                        .padding(vertical = Spacing.xs),
                contentAlignment = Alignment.Center,
            ) { field() }
        },
    )
}

/** The field to write in, then the words heard so far; the others show only how long they are. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RewriteSentence(
    turn: RewriteTurn,
    answer: List<String>,
    actions: ExerciseActions,
) {
    if (!turn.isDone) {
        var value by remember { mutableStateOf(turn.typed) }
        OutlinedTextField(
            value = value,
            onValueChange = {
                value = it
                actions.onRewriteChange(it)
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.video_label_rewrite)) },
            textStyle = MaterialTheme.typography.bodyLarge,
            keyboardOptions = ExerciseKeyboard,
            keyboardActions = KeyboardActions(onDone = { actions.onCheck() }),
        )
    }
    if (turn.attempts == 0 && turn.hinted.isEmpty() && !turn.isDone) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        answer.forEachIndexed { index, word ->
            when {
                index in turn.heard -> TonedWord(word, MintTone)
                index in turn.hinted -> TonedWord(word, SkyTone)
                turn.isDone -> TonedWord(word, LilacTone)
                else -> PlainWord(HIDDEN_LETTER.repeat(word.tokenParts().word.length))
            }
        }
    }
}

@Composable
private fun ExerciseState.feedbackText(): Pair<String, TagTone>? =
    when (mode) {
        ReaderMode.READ -> null
        ReaderMode.CLOZE -> {
            val wrong = clozeTurn.results.values.count { it == BlankResult.WRONG }
            when {
                wrong > 0 -> stringResource(R.string.video_msg_cloze_wrong, wrong) to BlushTone
                !isLineDone -> null
                BlankResult.SHOWN in clozeTurn.results.values ->
                    stringResource(R.string.video_msg_shown) to LilacTone
                else -> stringResource(R.string.video_msg_correct) to MintTone
            }
        }
        ReaderMode.REWRITE -> {
            val turn = rewriteTurn
            when {
                turn.status == RewriteStatus.CORRECT ->
                    stringResource(R.string.video_msg_correct) to MintTone
                turn.status == RewriteStatus.SHOWN ->
                    stringResource(R.string.video_msg_shown) to LilacTone
                turn.attempts > 0 ->
                    stringResource(
                        R.string.video_msg_rewrite_wrong,
                        MISSES_TO_SHOW_ANSWER - turn.attempts,
                    ) to BlushTone
                else -> null
            }
        }
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseButtons(
    exercise: ExerciseState,
    actions: ExerciseActions,
) {
    val isRewrite = exercise.mode == ReaderMode.REWRITE
    if (!exercise.isLineDone) {
        val hasText =
            if (isRewrite) {
                exercise.rewriteTurn.typed.isNotBlank()
            } else {
                exercise.clozeTurn.typed.values
                    .any { it.isNotBlank() }
            }
        PrimaryButton(
            text = stringResource(R.string.video_action_check),
            onClick = actions.onCheck,
            enabled = hasText,
            modifier = Modifier.fillMaxWidth(),
        )
    } else if (exercise.nextIndex != null) {
        PrimaryButton(
            text = stringResource(R.string.video_cd_next_line),
            onClick = actions.onNextSentence,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        ExerciseAction(R.drawable.ic_volume, R.string.video_cd_replay_line) {
            actions.onListen(false)
        }
        ExerciseAction(R.drawable.ic_snail, R.string.video_action_slow) { actions.onListen(true) }
        if (exercise.isLineDone) {
            ExerciseAction(
                R.drawable.ic_rotate_ccw,
                R.string.video_action_redo,
                onClick = actions.onRetrySentence,
            )
        } else {
            if (isRewrite) {
                ExerciseAction(
                    R.drawable.ic_lightbulb,
                    R.string.video_action_hint,
                    onClick = actions.onHint,
                )
            }
            ExerciseAction(
                R.drawable.ic_eye,
                R.string.video_action_reveal,
                // Writing a sentence is tried once before its answer is given away.
                enabled = !isRewrite || exercise.rewriteTurn.attempts > 0,
                onClick = actions.onReveal,
            )
        }
    }
}

@Composable
private fun ExerciseAction(
    iconRes: Int,
    textRes: Int,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    TextButton(onClick = onClick, enabled = enabled) {
        Icon(painter = painterResource(iconRes), contentDescription = null)
        Text(text = stringResource(textRes), modifier = Modifier.padding(start = Spacing.xs))
    }
}

private val PreviewLine =
    TranscriptLine(
        index = 0,
        start = 0.0,
        end = 3.0,
        text = "Today we are going to order coffee at the station.",
        translation = "Hôm nay chúng ta sẽ gọi cà phê ở nhà ga.",
    )

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ClozePanelPreview() {
    ToeicSpaceTheme {
        ExercisePanel(
            exercise =
                ExerciseState(
                    mode = ReaderMode.CLOZE,
                    index = 0,
                    lineIndexes = listOf(0, 1),
                    blanks = mapOf(0 to listOf(6, 9)),
                    clozeTurns =
                        mapOf(
                            0 to
                                ClozeTurn(
                                    typed = mapOf(6 to "coffee", 9 to "stasion"),
                                    results =
                                        mapOf(
                                            6 to BlankResult.CORRECT,
                                            9 to BlankResult.WRONG,
                                        ),
                                ),
                        ),
                ),
            line = PreviewLine,
            showTranslation = true,
            actions = ExerciseActions(),
        )
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun RewritePanelPreview() {
    ToeicSpaceTheme {
        ExercisePanel(
            exercise =
                ExerciseState(
                    mode = ReaderMode.REWRITE,
                    index = 0,
                    lineIndexes = listOf(0, 1),
                    rewriteTurns =
                        mapOf(
                            0 to
                                RewriteTurn(
                                    typed = "Today we are going order coffee",
                                    attempts = 1,
                                    heard = setOf(0, 1, 2, 3, 5, 6),
                                    hinted = setOf(4),
                                ),
                        ),
                ),
            line = PreviewLine,
            showTranslation = false,
            actions = ExerciseActions(),
        )
    }
}
