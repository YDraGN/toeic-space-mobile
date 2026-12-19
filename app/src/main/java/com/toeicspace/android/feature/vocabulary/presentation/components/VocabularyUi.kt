package com.toeicspace.android.feature.vocabulary.presentation.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.AppTopBar
import com.toeicspace.android.core.ui.components.ToeicIconButton
import com.toeicspace.android.core.ui.theme.Spacing
import com.toeicspace.android.feature.vocabulary.domain.PartOfSpeech

@StringRes
internal fun PartOfSpeech.labelRes(): Int =
    when (this) {
        PartOfSpeech.NOUN -> R.string.vocab_pos_noun
        PartOfSpeech.VERB -> R.string.vocab_pos_verb
        PartOfSpeech.ADJECTIVE -> R.string.vocab_pos_adjective
        PartOfSpeech.ADVERB -> R.string.vocab_pos_adverb
        PartOfSpeech.PREPOSITION -> R.string.vocab_pos_preposition
        PartOfSpeech.CONJUNCTION -> R.string.vocab_pos_conjunction
        PartOfSpeech.PRONOUN -> R.string.vocab_pos_pronoun
        PartOfSpeech.DETERMINER -> R.string.vocab_pos_determiner
        PartOfSpeech.INTERJECTION -> R.string.vocab_pos_interjection
        PartOfSpeech.PHRASE -> R.string.vocab_pos_phrase
        PartOfSpeech.OTHER -> R.string.vocab_pos_other
    }

/** Back button and title for the full-screen vocabulary pages. */
@Composable
internal fun VocabularyTopBar(
    title: String,
    onBackClick: () -> Unit,
    trailing: @Composable () -> Unit = {},
) {
    AppTopBar(
        leadingContent = {
            ToeicIconButton(
                onClick = onBackClick,
                contentDescription = stringResource(id = R.string.common_action_back),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_left),
                    contentDescription = null,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = Spacing.smd),
            )
            trailing()
        },
    )
}
