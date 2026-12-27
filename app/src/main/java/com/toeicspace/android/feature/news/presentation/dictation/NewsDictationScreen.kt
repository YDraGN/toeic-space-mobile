package com.toeicspace.android.feature.news.presentation.dictation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.components.AppTopBar
import com.toeicspace.android.core.ui.components.EmptyState
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.LoadingState
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.SecondaryButton
import com.toeicspace.android.core.ui.components.ToeicCard
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.components.toErrorStateContent
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.BlushTone
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.PeachTone
import com.toeicspace.android.core.ui.theme.QuietFill
import com.toeicspace.android.core.ui.theme.SkyTone
import com.toeicspace.android.core.ui.theme.SoftPageGradientBrush
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.TagTone
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.news.domain.DICTATION_INPUT_MAX
import com.toeicspace.android.feature.news.domain.NewsDictationGrade
import com.toeicspace.android.feature.news.domain.NewsDictationRecord
import com.toeicspace.android.feature.news.domain.NewsDictationWord
import com.toeicspace.android.feature.news.domain.NewsSentence
import com.toeicspace.android.feature.news.domain.dictationWords
import com.toeicspace.android.feature.news.domain.maskedWord
import com.toeicspace.android.feature.news.presentation.article.GuestCard
import com.toeicspace.android.feature.news.presentation.components.PreviewNewsArticle

private val ContentMaxWidth = 720.dp

data class NewsDictationActions(
    val onBackClick: () -> Unit = {},
    val onSignInClick: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onRetryProgress: () -> Unit = {},
    val onPlay: () -> Unit = {},
    val onPlaySlow: () -> Unit = {},
    val onTypedChange: (String) -> Unit = {},
    val onCheck: () -> Unit = {},
    val onReveal: () -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onContinue: () -> Unit = {},
    val onReview: () -> Unit = {},
    val onRestart: () -> Unit = {},
)

@Composable
internal fun NewsDictationRoute(
    onBackClick: () -> Unit,
    onSignInClick: () -> Unit,
    viewModel: NewsDictationViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Leaving the screen or the app silences the sentence.
    LifecycleStartEffect(viewModel) {
        viewModel.onScreenStarted()
        onStopOrDispose { viewModel.onScreenStopped() }
    }
    NewsDictationScreen(
        state = state,
        actions =
            NewsDictationActions(
                onBackClick = onBackClick,
                onSignInClick = onSignInClick,
                onRetry = viewModel::onRetry,
                onRetryProgress = viewModel::onRetryProgress,
                onPlay = viewModel::onPlay,
                onPlaySlow = viewModel::onPlaySlow,
                onTypedChange = viewModel::onTypedChange,
                onCheck = viewModel::onCheck,
                onReveal = viewModel::onReveal,
                onPrevious = viewModel::onPreviousSentence,
                onNext = viewModel::onNextSentence,
                onContinue = viewModel::onContinue,
                onReview = viewModel::onReview,
                onRestart = viewModel::onRestart,
            ),
    )
}

@Composable
internal fun NewsDictationScreen(
    state: NewsDictationUiState,
    actions: NewsDictationActions,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.background(SoftPageGradientBrush),
        containerColor = Color.Transparent,
        topBar = {
            AppTopBar(
                leadingContent = {
                    ToeicIconButton(
                        onClick = actions.onBackClick,
                        contentDescription = stringResource(R.string.common_action_back),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_left),
                            contentDescription = null,
                        )
                    }
                    Text(
                        text = stringResource(R.string.news_dictation_title),
                        style = AppTextStyles.CourseTitle,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(start = Spacing.smd),
                    )
                },
            )
        },
    ) { padding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            when {
                state.error != null -> ErrorState(error = state.error, onRetry = actions.onRetry)
                state.isLoading ->
                    LoadingState(message = stringResource(R.string.news_dictation_loading))
                state.isEmpty ->
                    EmptyState(
                        title = stringResource(R.string.news_dictation_title_empty),
                        body = null,
                        actionText = stringResource(R.string.news_dictation_action_back),
                        onAction = actions.onBackClick,
                    )
                else -> DictationContent(state, actions)
            }
        }
    }
}

@Composable
private fun DictationContent(
    state: NewsDictationUiState,
    actions: NewsDictationActions,
) {
    Column(
        modifier =
            Modifier
                .widthIn(max = ContentMaxWidth)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.md)
                .padding(top = Spacing.sm, bottom = Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Progress(state)
        if (state.progressFailed) ProgressFailed(onRetry = actions.onRetryProgress)
        val sentence = state.current
        if (state.showSummary) {
            SummaryCard(state, actions)
            if (!state.isSignedIn) GuestCard(onSignInClick = actions.onSignInClick)
        } else if (sentence != null) {
            SentenceNavigation(state, actions)
            // A new sentence starts with its own text field.
            key(sentence.id) { SentenceCard(sentence, state, actions) }
        }
    }
}

@Composable
private fun Progress(state: NewsDictationUiState) {
    val total = state.sentences.size
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            text =
                stringResource(
                    R.string.news_dictation_label_progress,
                    state.passedCount,
                    total,
                    state.unaidedCount,
                ),
            style = AppTextStyles.Caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LinearProgressIndicator(
            progress = { state.passedCount.toFloat() / total.coerceAtLeast(1) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ProgressFailed(onRetry: () -> Unit) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(PeachTone.container, MaterialTheme.shapes.small)
                .padding(start = Spacing.md, end = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.news_dictation_msg_progress_failed),
            style = AppTextStyles.Caption,
            color = PeachTone.content,
            modifier = Modifier.weight(1f).padding(vertical = Spacing.sm),
        )
        TextButton(onClick = onRetry) { Text(stringResource(R.string.common_action_retry)) }
    }
}

@Composable
private fun SentenceNavigation(
    state: NewsDictationUiState,
    actions: NewsDictationActions,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToeicIconButton(
            onClick = actions.onPrevious,
            enabled = state.index > 0,
            contentDescription = stringResource(R.string.news_dictation_cd_previous),
        ) {
            Icon(painterResource(R.drawable.ic_chevron_left), contentDescription = null)
        }
        Text(
            text =
                stringResource(
                    R.string.news_dictation_label_position,
                    state.index + 1,
                    state.sentences.size,
                ),
            style = AppTextStyles.SectionTitle,
            color = MaterialTheme.colorScheme.onBackground,
        )
        ToeicIconButton(
            onClick = actions.onNext,
            enabled = state.index < state.sentences.lastIndex,
            contentDescription = stringResource(R.string.news_dictation_cd_next),
        ) {
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
        }
    }
}

@Composable
private fun SentenceCard(
    sentence: NewsSentence,
    state: NewsDictationUiState,
    actions: NewsDictationActions,
) {
    val record = state.record
    ToeicCard(modifier = Modifier.fillMaxWidth(), itemSpacing = Spacing.md) {
        if (sentence.translation.isNotBlank()) {
            Text(
                text = sentence.translation,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        ListenButtons(state.isPlaying, actions)
        if (state.audioFailed) {
            Message(stringResource(R.string.news_dictation_msg_audio_failed), PeachTone)
        }
        if (record.passed) {
            Text(
                text = sentence.text,
                style = MaterialTheme.typography.titleMedium,
                color = MintTone.content,
            )
        } else {
            WordSlots(sentence, record)
            AnswerField(state, actions)
        }
        Feedback(state)
        if (record.passed) {
            PrimaryButton(
                text =
                    stringResource(
                        if (state.allPassed) {
                            R.string.dictation_action_finish
                        } else {
                            R.string.dictation_action_next
                        },
                    ),
                onClick = actions.onContinue,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            PrimaryButton(
                text = stringResource(R.string.dictation_action_check),
                onClick = actions.onCheck,
                enabled = state.canCheck,
                isLoading = state.isChecking,
                modifier = Modifier.fillMaxWidth(),
            )
            if (!record.revealed) {
                SecondaryButton(
                    text = stringResource(R.string.dictation_action_reveal),
                    onClick = actions.onReveal,
                    enabled = !state.isChecking,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { SmallIcon(R.drawable.ic_eye) },
                )
            }
        }
    }
}

@Composable
private fun ListenButtons(
    isPlaying: Boolean,
    actions: NewsDictationActions,
) {
    val playing = stringResource(R.string.dictation_cd_listening)
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        SecondaryButton(
            text = stringResource(R.string.dictation_action_listen),
            onClick = actions.onPlay,
            modifier =
                Modifier.weight(1f).semantics {
                    if (isPlaying) contentDescription = playing
                },
            leadingIcon = {
                SmallIcon(if (isPlaying) R.drawable.ic_volume else R.drawable.ic_headphones)
            },
        )
        SecondaryButton(
            text = stringResource(R.string.dictation_action_slow),
            onClick = actions.onPlaySlow,
            modifier = Modifier.weight(1f),
            leadingIcon = { SmallIcon(R.drawable.ic_snail) },
        )
    }
}

/**
 * One slot per word of the answer. Until a word is right only its length and punctuation show;
 * opening the answer fills the rest in.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordSlots(
    sentence: NewsSentence,
    record: NewsDictationRecord,
) {
    val graded = record.grade?.words.orEmpty()
    val words =
        remember(sentence, record.grade) {
            graded.map { it.text }.ifEmpty { sentence.dictationWords() }
        }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        words.forEachIndexed { i, word ->
            val correct = graded.getOrNull(i)?.correct
            val shown = correct == true || record.revealed
            val description =
                when {
                    correct == true ->
                        stringResource(R.string.news_dictation_cd_word_right, i + 1, word)
                    record.revealed ->
                        stringResource(R.string.news_dictation_cd_word_revealed, i + 1, word)
                    correct == false ->
                        stringResource(R.string.news_dictation_cd_word_wrong, i + 1)
                    else -> null
                }
            Text(
                text = if (shown) word else maskedWord(word),
                style = MaterialTheme.typography.titleMedium,
                color =
                    when (correct) {
                        true -> MintTone.content
                        false -> BlushTone.content
                        null -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                modifier =
                    Modifier
                        .background(
                            when (correct) {
                                true -> MintTone.container
                                false -> BlushTone.container
                                null -> QuietFill
                            },
                            MaterialTheme.shapes.extraSmall,
                        ).padding(horizontal = Spacing.sm, vertical = Spacing.xs)
                        .clearAndSetSemantics {
                            if (description != null) contentDescription = description
                        },
            )
        }
    }
}

@Composable
private fun AnswerField(
    state: NewsDictationUiState,
    actions: NewsDictationActions,
) {
    // Local, so the cursor never waits for the state to come back.
    var value by remember {
        mutableStateOf(TextFieldValue(state.typed, TextRange(state.typed.length)))
    }
    OutlinedTextField(
        value = value,
        onValueChange = {
            if (it.text.length <= DICTATION_INPUT_MAX) {
                value = it
                actions.onTypedChange(it.text)
            }
        },
        modifier = Modifier.fillMaxWidth().testTag(TestTags.NEWS_DICTATION_INPUT),
        label = { Text(stringResource(R.string.news_dictation_label_input)) },
        minLines = 2,
        textStyle = MaterialTheme.typography.bodyLarge,
        keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
            ),
        keyboardActions = KeyboardActions(onDone = { actions.onCheck() }),
    )
}

@Composable
private fun Feedback(state: NewsDictationUiState) {
    val record = state.record
    val grade = record.grade
    val error = state.checkError
    when {
        error != null -> Message(stringResource(error.toErrorStateContent().bodyRes), PeachTone)
        record.passed && record.unaided ->
            Message(stringResource(R.string.news_dictation_msg_unaided), MintTone)
        record.passed -> Message(stringResource(R.string.news_dictation_msg_helped), SkyTone)
        grade != null && grade.extra > 0 ->
            Message(
                stringResource(
                    R.string.news_dictation_msg_wrong_extra,
                    grade.correctCount,
                    grade.total,
                    grade.extra,
                ),
                BlushTone,
            )
        grade != null ->
            Message(
                stringResource(
                    R.string.news_dictation_msg_wrong,
                    grade.correctCount,
                    grade.total,
                ),
                BlushTone,
            )
        record.revealed -> Message(stringResource(R.string.news_dictation_msg_revealed), SkyTone)
    }
}

@Composable
private fun SummaryCard(
    state: NewsDictationUiState,
    actions: NewsDictationActions,
) {
    val colors = MaterialTheme.colorScheme
    val helped = state.passedCount - state.unaidedCount
    ToeicCard(modifier = Modifier.fillMaxWidth(), itemSpacing = Spacing.smd) {
        Image(
            painter = painterResource(R.drawable.oy2_cheer),
            contentDescription = null,
            modifier = Modifier.size(Dimens.mascotMd).align(Alignment.CenterHorizontally),
        )
        Text(
            text = stringResource(R.string.news_dictation_summary_title),
            style = AppTextStyles.SectionTitle,
            color = colors.onSurface,
        )
        Text(
            text =
                stringResource(
                    R.string.news_dictation_summary_unaided,
                    state.unaidedCount,
                    state.sentences.size,
                ),
            style = AppTextStyles.CourseTitle,
            color = colors.primary,
        )
        if (helped > 0) {
            Text(
                text = stringResource(R.string.news_dictation_summary_helped, helped),
                style = AppTextStyles.ReadingBody,
                color = colors.onSurfaceVariant,
            )
        }
        state.restartError?.let {
            Message(stringResource(it.toErrorStateContent().bodyRes), PeachTone)
        }
        PrimaryButton(
            text = stringResource(R.string.news_dictation_action_back),
            onClick = actions.onBackClick,
            modifier = Modifier.fillMaxWidth(),
        )
        SecondaryButton(
            text = stringResource(R.string.news_dictation_action_review),
            onClick = actions.onReview,
            enabled = !state.isRestarting,
            modifier = Modifier.fillMaxWidth(),
        )
        SecondaryButton(
            text = stringResource(R.string.news_dictation_action_restart),
            onClick = actions.onRestart,
            isLoading = state.isRestarting,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = { SmallIcon(R.drawable.ic_rotate_ccw) },
        )
    }
}

@Composable
private fun Message(
    text: String,
    tone: TagTone,
) {
    Text(
        text = text,
        style = AppTextStyles.ReadingBody,
        color = tone.content,
        modifier =
            Modifier
                .fillMaxWidth()
                .background(tone.container, MaterialTheme.shapes.small)
                .padding(horizontal = Spacing.smd, vertical = Spacing.sm)
                .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun SmallIcon(res: Int) {
    Icon(
        painter = painterResource(res),
        contentDescription = null,
        modifier = Modifier.size(Dimens.iconSm),
    )
}

private val PreviewState =
    NewsDictationUiState(
        isLoading = false,
        sentences = PreviewNewsArticle.paragraphs.flatMap { it.sentences },
    )

private val PreviewWrong =
    NewsDictationRecord(
        attempts = 1,
        input = "Workers say they fill tired",
        grade =
            NewsDictationGrade(
                correct = false,
                words =
                    listOf("Workers", "say", "they", "feel", "less", "tired.").map {
                        NewsDictationWord(it, correct = it != "feel" && it != "less")
                    },
                correctCount = 4,
                total = 6,
                extra = 1,
                recorded = false,
            ),
    )

private val PreviewPassed = NewsDictationRecord(passed = true, unaided = true, attempts = 1)

@Composable
private fun PreviewScreen(state: NewsDictationUiState) {
    ToeicSpaceTheme { NewsDictationScreen(state, NewsDictationActions()) }
}

@Preview(name = "Writing - Phone", showBackground = true, widthDp = 360, heightDp = 760)
@Preview(name = "Writing - Tablet", showBackground = true, widthDp = 1000, heightDp = 760)
@Composable
private fun NewsDictationWritingPreview() = PreviewScreen(PreviewState)

@Preview(name = "Checked, rate limited", showBackground = true, widthDp = 360, heightDp = 860)
@Composable
private fun NewsDictationWrongPreview() =
    PreviewScreen(
        PreviewState.copy(
            index = 1,
            records = mapOf("p1s1" to PreviewPassed, "p1s2" to PreviewWrong),
            typed = PreviewWrong.input.orEmpty(),
            checkError = AppError.Server(code = "rate_limited", status = 429),
            progressFailed = true,
        ),
    )

@Preview(name = "Answer opened", showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun NewsDictationRevealedPreview() =
    PreviewScreen(
        PreviewState.copy(index = 1, records = mapOf("p1s2" to PreviewWrong.copy(revealed = true))),
    )

@Preview(name = "Summary, guest", showBackground = true, widthDp = 360, heightDp = 860)
@Composable
private fun NewsDictationSummaryPreview() =
    PreviewScreen(
        PreviewState.copy(
            showSummary = true,
            records =
                PreviewState.sentences.associate { it.id to PreviewPassed } +
                    ("p1s2" to PreviewPassed.copy(unaided = false, revealed = true)),
        ),
    )
