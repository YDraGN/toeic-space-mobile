package com.toeicspace.android.feature.vocabulary.presentation.review

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.components.ListenButton
import com.toeicspace.android.core.ui.components.MascotTip
import com.toeicspace.android.core.ui.components.PreviewTheme
import com.toeicspace.android.core.ui.components.ScreenPreviews
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToneLabel
import com.toeicspace.android.core.ui.theme.AccentBlue
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.LocalToeicColors
import com.toeicspace.android.core.ui.theme.OceanicInk
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.vocabulary.domain.PartOfSpeech
import com.toeicspace.android.feature.vocabulary.domain.QuizQuestion
import com.toeicspace.android.feature.vocabulary.domain.RecallWord
import com.toeicspace.android.feature.vocabulary.presentation.components.labelRes

private val SlotShape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
private val SlotWidth = 32.dp
private val SlotHeight = 46.dp
private val SlotLine = 4.dp

data class RecallActions(
    val onType: (String) -> Unit = {},
    val onHint: () -> Unit = {},
    val onListen: () -> Unit = {},
    val onReveal: () -> Unit = {},
)

/** "Tự nhớ": the meaning is given, the word is typed letter by letter from memory. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RecallContent(
    question: QuizQuestion,
    word: RecallWord,
    recall: RecallState,
    actions: RecallActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        ToeicCard(modifier = Modifier.fillMaxWidth()) {
            ToneLabel(text = stringResource(question.partOfSpeech.labelRes()), tone = LilacTone)
            Text(
                text = question.prompt,
                style = MaterialTheme.typography.headlineMedium,
                color = OceanicInk,
            )
            LetterField(
                word = word,
                recall = recall,
                label = stringResource(R.string.vocab_label_type_word),
                onType = actions.onType,
            )
            if (recall.isWrong) {
                Text(
                    text = stringResource(R.string.vocab_msg_recall_wrong),
                    style = MaterialTheme.typography.titleSmall,
                    color = BlushTone.content,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
        MascotTip(text = stringResource(R.string.vocab_msg_recall_tip))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            ListenButton(
                text = stringResource(R.string.vocab_action_recall_listen),
                onClick = actions.onListen,
                compact = true,
                modifier = Modifier.weight(1f),
            )
            HelpKey(R.string.vocab_action_recall_hint, R.drawable.ic_lightbulb, actions.onHint)
            HelpKey(R.string.vocab_action_recall_reveal, R.drawable.ic_eye, actions.onReveal)
        }
    }
}

@Composable
private fun RowScope.HelpKey(
    @StringRes textRes: Int,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
) {
    SecondaryButton(
        text = stringResource(textRes),
        onClick = onClick,
        compact = true,
        modifier = Modifier.weight(1f),
        leadingIcon = {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(Dimens.iconSm),
            )
        },
    )
}

/** One text field drawn as a line of slots, so the keyboard and a screen reader see one word. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LetterField(
    word: RecallWord,
    recall: RecallState,
    label: String,
    onType: (String) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(word) { focusRequester.requestFocus() }
    BasicTextField(
        // The cursor stays behind the last letter, also after a hint has added one.
        value = TextFieldValue(recall.typed, selection = TextRange(recall.typed.length)),
        onValueChange = { onType(it.text) },
        singleLine = true,
        // No suggestions: they would give the word away.
        keyboardOptions =
            KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
        modifier =
            Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .testTag(TestTags.VOCAB_RECALL_FIELD)
                .semantics { contentDescription = label },
        decorationBox = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                var position = 0
                word.headword.forEach { char ->
                    if (char.isLetterOrDigit()) {
                        LetterSlot(
                            letter = recall.typed.getOrNull(position),
                            isCurrent = position == recall.typed.length,
                            isWrong = recall.isWrong,
                        )
                        position++
                    } else {
                        GivenMark(char)
                    }
                }
            }
        },
    )
}

@Composable
private fun LetterSlot(
    letter: Char?,
    isCurrent: Boolean,
    isWrong: Boolean,
) {
    val line =
        when {
            isWrong -> BlushTone.content
            isCurrent -> AccentBlue
            else -> OceanicInk
        }
    Box(
        modifier =
            Modifier
                .widthIn(min = SlotWidth)
                .heightIn(min = SlotHeight)
                .then(
                    if (letter == null) {
                        Modifier
                    } else {
                        Modifier.background(LocalToeicColors.current.tint, SlotShape)
                    },
                ).drawBehind {
                    drawRect(
                        color = line,
                        topLeft = Offset(0f, size.height - SlotLine.toPx()),
                        size = Size(size.width, SlotLine.toPx()),
                    )
                }.padding(bottom = SlotLine),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = letter?.toString().orEmpty(),
            style = MaterialTheme.typography.headlineMedium,
            color = if (isWrong) BlushTone.content else OceanicInk,
        )
    }
}

/** A space or a hyphen of the word, which the learner does not type. */
@Composable
private fun GivenMark(char: Char) {
    Box(
        modifier = Modifier.heightIn(min = SlotHeight).padding(horizontal = Spacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = char.toString(),
            style = MaterialTheme.typography.headlineMedium,
            color = OceanicInk,
        )
    }
}

@ScreenPreviews
@Composable
private fun RecallContentPreview() {
    PreviewTheme {
        RecallContent(
            question =
                QuizQuestion(
                    wordId = "w1",
                    prompt = "quả chuối",
                    partOfSpeech = PartOfSpeech.NOUN,
                    options = emptyList(),
                ),
            word = RecallWord("banana"),
            recall = RecallState(typed = "ba"),
            actions = RecallActions(),
            modifier = Modifier.padding(Spacing.md),
        )
    }
}
