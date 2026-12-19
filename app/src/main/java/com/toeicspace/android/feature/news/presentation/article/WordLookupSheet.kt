package com.toeicspace.android.feature.news.presentation.article

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import com.toeicspace.android.R
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.ui.TestTags
import com.toeicspace.android.core.ui.components.ErrorState
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.theme.AppTextStyles
import com.toeicspace.android.core.ui.theme.Dimens
import com.toeicspace.android.core.ui.theme.LilacTone
import com.toeicspace.android.core.ui.theme.MintTone
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.core.ui.theme.ToeicSpaceTheme
import com.toeicspace.android.feature.news.presentation.components.NewsTag
import com.toeicspace.android.feature.news.presentation.components.PreviewNewsArticle
import com.toeicspace.android.feature.news.presentation.components.PreviewWordLookup
import com.toeicspace.android.feature.news.presentation.components.labelRes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WordLookupSheet(
    state: WordLookupUiState,
    canSpeak: Boolean,
    onSpeak: (String) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag(TestTags.NEWS_WORD_SHEET),
    ) {
        WordLookupContent(
            state = state,
            canSpeak = canSpeak,
            onSpeak = onSpeak,
            onRetry = onRetry,
            modifier = Modifier.padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.xl),
        )
    }
}

/** Headword, pronunciation, part of speech, meaning and an example; the article's entry as fallback. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WordLookupContent(
    state: WordLookupUiState,
    canSpeak: Boolean,
    onSpeak: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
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
                    style = AppTextStyles.CourseTitleLarge,
                    color = colors.onSurface,
                )
                if (phonetic != null) {
                    Text(
                        text = phonetic,
                        style = AppTextStyles.Caption,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            if (canSpeak) {
                ToeicIconButton(
                    onClick = { onSpeak(headword) },
                    contentDescription = stringResource(R.string.news_cd_speak, headword),
                    modifier = Modifier.testTag(TestTags.NEWS_SPEAK),
                ) {
                    Icon(painter = painterResource(R.drawable.ic_volume), contentDescription = null)
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            result?.partOfSpeech?.let {
                NewsTag(
                    text = stringResource(it.labelRes),
                    tone = LilacTone,
                )
            }
            if (vocabulary != null) {
                NewsTag(text = stringResource(R.string.news_lookup_from_article), tone = MintTone)
            }
        }
        when {
            state.isLoading -> LookupLoading()
            result != null && result.hasMeaning -> LookupResultBody(state)
            vocabulary != null && vocabulary.meaning.isNotBlank() -> MeaningText(vocabulary.meaning)
            state.error != null ->
                ErrorState(
                    error = state.error,
                    onRetry = onRetry,
                    fullScreen = false,
                    title = stringResource(R.string.news_lookup_error),
                )
            else ->
                Text(
                    text = stringResource(R.string.news_lookup_no_meaning),
                    style = AppTextStyles.ReadingBody,
                    color = colors.onSurfaceVariant,
                )
        }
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
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LookupResultBody(state: WordLookupUiState) {
    val result = state.result ?: return
    val colors = MaterialTheme.colorScheme
    result.meaningVi?.let { MeaningText(it) }
    result.definitionEn?.let {
        Text(text = it, style = AppTextStyles.ReadingBody, color = colors.onSurfaceVariant)
    }
    if (result.example != null) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = stringResource(R.string.news_lookup_example),
                style = AppTextStyles.KickerLabel,
                color = colors.primary,
            )
            Text(
                text = result.example,
                style = AppTextStyles.ReadingBody,
                fontStyle = FontStyle.Italic,
                color = colors.onSurface,
            )
            result.exampleVi?.let {
                Text(text = it, style = AppTextStyles.ReadingBody, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MeaningText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Preview(name = "Phone", showBackground = true, widthDp = 360)
@Preview(name = "Tablet", showBackground = true, widthDp = 640)
@Composable
private fun WordLookupResultPreview() {
    ToeicSpaceTheme {
        WordLookupContent(
            state =
                WordLookupUiState(
                    word = "productivity",
                    context = null,
                    isLoading = false,
                    result = PreviewWordLookup,
                    vocabulary = PreviewNewsArticle.vocabulary.first(),
                ),
            canSpeak = true,
            onSpeak = {},
            onRetry = {},
            modifier = Modifier.padding(Spacing.lg),
        )
    }
}

@Preview(name = "Loading", showBackground = true, widthDp = 360)
@Composable
private fun WordLookupLoadingPreview() {
    ToeicSpaceTheme {
        WordLookupContent(
            state = WordLookupUiState(word = "workers", context = null),
            canSpeak = false,
            onSpeak = {},
            onRetry = {},
            modifier = Modifier.padding(Spacing.lg),
        )
    }
}

@Preview(name = "Error", showBackground = true, widthDp = 360)
@Composable
private fun WordLookupErrorPreview() {
    ToeicSpaceTheme {
        WordLookupContent(
            state =
                WordLookupUiState(
                    word = "workers",
                    context = null,
                    isLoading = false,
                    error = AppError.Network,
                ),
            canSpeak = true,
            onSpeak = {},
            onRetry = {},
            modifier = Modifier.padding(Spacing.lg),
        )
    }
}
