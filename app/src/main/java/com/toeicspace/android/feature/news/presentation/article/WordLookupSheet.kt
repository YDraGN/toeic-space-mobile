package com.toeicspace.android.feature.news.presentation.article

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LocalReaderPaper
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.news.presentation.components.PaperButton
import com.toeicspace.android.feature.news.presentation.components.PaperSheet
import com.toeicspace.android.feature.news.presentation.components.labelRes
import com.toeicspace.android.feature.news.presentation.components.paperHeadline
import com.toeicspace.android.feature.vocabulary.domain.WordSaveState

/** What the learner can do with the word on the sheet. */
internal data class WordLookupActions(
    val onSpeak: (String) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onToggleKnown: (String) -> Unit = {},
    val onSignInClick: () -> Unit = {},
    val onDismiss: () -> Unit = {},
)

@Composable
internal fun WordLookupSheet(
    state: WordLookupUiState,
    canSpeak: Boolean,
    isSignedIn: Boolean,
    isKnown: Boolean,
    actions: WordLookupActions,
) {
    PaperSheet(
        onDismiss = actions.onDismiss,
        modifier = Modifier.testTag(TestTags.NEWS_WORD_SHEET),
    ) {
        WordLookupContent(state, canSpeak, isSignedIn, isKnown, actions)
    }
}

private const val HEADWORD_SIZE = 15

/** Headword, pronunciation, part of speech, meaning and an example; the article's entry as fallback. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WordLookupContent(
    state: WordLookupUiState,
    canSpeak: Boolean,
    isSignedIn: Boolean,
    isKnown: Boolean,
    actions: WordLookupActions,
    modifier: Modifier = Modifier,
) {
    val paper = LocalReaderPaper.current
    val result = state.result
    val vocabulary = state.vocabulary
    val headword = result?.headword ?: state.word
    val phonetic = result?.phonetic ?: vocabulary?.ipa?.takeIf(String::isNotBlank)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.smd),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.smd),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = headword,
                    style = paper.paperHeadline(HEADWORD_SIZE),
                )
                val sound =
                    listOfNotNull(
                        phonetic,
                        result?.partOfSpeech?.let { stringResource(it.labelRes) },
                    )
                if (sound.isNotEmpty()) {
                    Text(
                        text = sound.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = paper.inkSoft,
                    )
                }
            }
            if (canSpeak) {
                IconButton(
                    onClick = { actions.onSpeak(headword) },
                    modifier = Modifier.testTag(TestTags.NEWS_SPEAK),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_volume),
                        contentDescription = stringResource(R.string.news_cd_speak, headword),
                        tint = paper.ink,
                    )
                }
            }
            IconButton(onClick = actions.onDismiss) {
                Icon(
                    painter = painterResource(R.drawable.ic_x),
                    contentDescription = stringResource(R.string.common_action_close),
                    tint = paper.ink,
                )
            }
        }
        when {
            state.isLoading -> LookupLoading()
            result != null && result.hasMeaning -> LookupResultBody(state)
            vocabulary != null && vocabulary.meaning.isNotBlank() -> MeaningText(vocabulary.meaning)
            state.error != null ->
                ErrorState(
                    error = state.error,
                    onRetry = actions.onRetry,
                    fullScreen = false,
                    title = stringResource(R.string.news_lookup_error),
                )
            else ->
                Text(
                    text = stringResource(R.string.news_lookup_no_meaning),
                    style = AppTextStyles.ReadingBody,
                    color = paper.inkSoft,
                )
        }
        val hasMeaning = result?.hasMeaning == true || !vocabulary?.meaning.isNullOrBlank()
        if (hasMeaning) WordActions(state, isSignedIn, isKnown, actions)
    }
}

/** Save it, or say it is known (only words of the article's list; the server keeps no others). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordActions(
    state: WordLookupUiState,
    isSignedIn: Boolean,
    isKnown: Boolean,
    actions: WordLookupActions,
) {
    val word = state.vocabulary?.word
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        PaperButton(
            text =
                stringResource(
                    when (state.save) {
                        WordSaveState.SAVED -> R.string.news_action_word_saved
                        WordSaveState.SAVING -> R.string.news_action_word_saving
                        else -> R.string.news_action_save_word
                    },
                ),
            onClick = if (isSignedIn) actions.onSave else actions.onSignInClick,
            isFilled = true,
            enabled = state.save == WordSaveState.IDLE || state.save == WordSaveState.FAILED,
            modifier = Modifier.weight(1f),
        )
        if (isSignedIn && word != null) {
            PaperButton(
                text = stringResource(R.string.news_action_known),
                onClick = { actions.onToggleKnown(word) },
                iconRes = if (isKnown) R.drawable.ic_check else null,
            )
        }
    }
    if (state.save == WordSaveState.FAILED) {
        Text(
            text = stringResource(R.string.news_msg_save_word_failed),
            style = AppTextStyles.Caption,
            color = LocalReaderPaper.current.kicker,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun LookupLoading() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(Dimens.progressSm),
            strokeWidth = Dimens.strokeThin,
        )
        Text(
            text = stringResource(R.string.news_lookup_loading),
            style = AppTextStyles.ReadingBody,
            color = LocalReaderPaper.current.inkSoft,
        )
    }
}

@Composable
private fun LookupResultBody(state: WordLookupUiState) {
    val result = state.result ?: return
    val paper = LocalReaderPaper.current
    result.meaningVi?.let { MeaningText(it) }
    result.definitionEn?.let {
        Text(text = it, style = AppTextStyles.ReadingBody, color = paper.inkSoft)
    }
    if (result.example != null) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = stringResource(R.string.news_lookup_example),
                style = AppTextStyles.KickerLabel,
                color = paper.mark,
            )
            Text(
                text = result.example,
                style = AppTextStyles.ReadingBody,
                fontStyle = FontStyle.Italic,
                color = paper.ink,
            )
            result.exampleVi?.let {
                Text(text = it, style = AppTextStyles.ReadingBody, color = paper.inkSoft)
            }
        }
    }
}

@Composable
private fun MeaningText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = LocalReaderPaper.current.ink,
    )
}
