package com.toeicspace.android.feature.video.presentation.watch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.PrimaryButton
import com.toeicspace.android.core.ui.components.ToeicFilterChip
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.video.domain.MAX_PHRASE_WORDS
import com.toeicspace.android.feature.video.domain.TranscriptLine
import com.toeicspace.android.feature.video.domain.VideoWordInfo
import com.toeicspace.android.feature.video.domain.WordSense
import com.toeicspace.android.feature.video.presentation.components.VideoTag
import com.toeicspace.android.feature.vocabulary.domain.WordSaveState

/** The card shows at most this many English senses and synonyms. */
private const val MAX_SENSES = 3
private const val MAX_SYNONYMS = 6

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WordCardSheet(
    state: WordCardState,
    onWordClick: (position: Int) -> Unit,
    onRetry: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        WordCardContent(
            state = state,
            onWordClick = onWordClick,
            onRetry = onRetry,
            onSave = onSave,
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.xl),
        )
    }
}

/** Headword, IPA, part of speech, the Vietnamese meaning with an example, English senses and synonyms. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WordCardContent(
    state: WordCardState,
    onWordClick: (position: Int) -> Unit,
    onRetry: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val info = state.info
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        Text(
            text = info?.word ?: state.word,
            style = MaterialTheme.typography.headlineMedium,
            color = colors.onSurface,
        )
        if (info != null && (info.ipa.isNotBlank() || info.partOfSpeech.isNotBlank())) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                if (info.ipa.isNotBlank()) {
                    Text(
                        text = info.ipa,
                        style = AppTextStyles.Caption,
                        color = colors.onSurfaceVariant,
                    )
                }
                if (info.partOfSpeech.isNotBlank()) {
                    VideoTag(
                        text = info.partOfSpeech,
                        tone = LilacTone,
                    )
                }
            }
        }
        state.line?.let { SentenceWords(it, state.selection, onWordClick) }
        val error = state.error
        when {
            state.isLoading ->
                CircularProgressIndicator(
                    modifier = Modifier.size(Dimens.progressSm),
                )
            error != null ->
                ErrorState(
                    error = error,
                    onRetry = onRetry,
                    fullScreen = false,
                    title = stringResource(R.string.video_title_word_error),
                )
            info != null -> {
                WordDetails(info, state.isMeaningLoading)
                SaveWordButton(state.save, onSave)
            }
        }
    }
}

@Composable
private fun SaveWordButton(
    save: WordSaveState,
    onSave: () -> Unit,
) {
    if (save == WordSaveState.FAILED) {
        Text(
            text = stringResource(R.string.news_msg_save_word_failed),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
    PrimaryButton(
        text =
            stringResource(
                if (save == WordSaveState.SAVED) {
                    R.string.news_action_word_saved
                } else {
                    R.string.news_action_save_word
                },
            ),
        onClick = onSave,
        enabled = save != WordSaveState.SAVED,
        isLoading = save == WordSaveState.SAVING,
        modifier = Modifier.fillMaxWidth(),
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_bookmark),
                contentDescription = null,
                modifier = Modifier.size(Dimens.iconSm),
            )
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordDetails(
    info: VideoWordInfo,
    isMeaningLoading: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    when {
        info.meaning.isNotBlank() ->
            Text(
                text = info.meaning,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
        isMeaningLoading ->
            CircularProgressIndicator(
                modifier = Modifier.size(Dimens.iconSm),
                strokeWidth = Dimens.strokeThin,
            )
        else ->
            Text(
                text = stringResource(R.string.video_body_no_meaning),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
    }
    if (info.example.isNotBlank()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.space2)) {
            Text(
                text = info.example,
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
            )
            if (info.exampleTranslation.isNotBlank()) {
                Text(
                    text = info.exampleTranslation,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
    info.definitions.take(MAX_SENSES).forEach { SenseRow(it) }
    if (info.synonyms.isNotEmpty()) {
        Text(
            text = stringResource(R.string.video_label_synonyms),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            info.synonyms.take(MAX_SYNONYMS).forEach { VideoTag(text = it, tone = MintTone) }
        }
    }
}

/** The sentence the word was tapped in: tapping the words beside it looks up the whole phrase. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SentenceWords(
    line: TranscriptLine,
    selection: IntRange,
    onWordClick: (position: Int) -> Unit,
) {
    val words = line.words
    if (words.size < 2) return
    Text(
        text = stringResource(R.string.video_body_phrase_hint, MAX_PHRASE_WORDS),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        words.forEachIndexed { position, word ->
            ToeicFilterChip(
                text = word,
                selected = position in selection,
                onClick = { onWordClick(position) },
            )
        }
    }
}

@Composable
private fun SenseRow(sense: WordSense) {
    val colors = MaterialTheme.colorScheme
    val label = listOf(sense.partOfSpeech, sense.definition).filter { it.isNotBlank() }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.space2)) {
        Text(
            text = label.joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurface,
        )
        if (sense.example.isNotBlank()) {
            Text(
                text = sense.example,
                style = MaterialTheme.typography.bodySmall,
                fontStyle = FontStyle.Italic,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun WordCardPreview() {
    ToeicSpaceTheme {
        WordCardContent(
            state =
                WordCardState(
                    word = "order",
                    isLoading = false,
                    line = TranscriptLine(0, 0.0, 2.0, "Could I order a coffee, please?", null),
                    selection = 2..2,
                    info =
                        VideoWordInfo(
                            word = "order",
                            ipa = "/ˈɔːrdər/",
                            partOfSpeech = "verb",
                            meaning = "gọi (món), đặt hàng",
                            example = "Could I order a coffee?",
                            exampleTranslation = "Cho tôi gọi một ly cà phê được không?",
                            definitions =
                                listOf(
                                    WordSense(
                                        "verb",
                                        "To ask for food or drink in a restaurant.",
                                        "",
                                    ),
                                ),
                            synonyms = listOf("request", "book"),
                        ),
                ),
            onWordClick = {},
            onRetry = {},
            onSave = {},
            modifier = Modifier.padding(Spacing.lg),
        )
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun WordCardErrorPreview() {
    ToeicSpaceTheme {
        WordCardContent(
            state = WordCardState(word = "order", isLoading = false, error = AppError.Network),
            onWordClick = {},
            onRetry = {},
            onSave = {},
            modifier = Modifier.padding(Spacing.lg),
        )
    }
}
