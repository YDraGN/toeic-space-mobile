package com.toeicspace.android.feature.vocabulary.presentation.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import com.toeicspace.android.R
import com.toeicspace.android.core.ui.components.SceneAppBar
import com.toeicspace.android.core.ui.components.ToeicScene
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
    compact: Boolean = false,
    scene: ToeicScene = ToeicScene.WATCHTOWER,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    SceneAppBar(
        title = title,
        onBackClick = onBackClick,
        scene = scene,
        compact = compact,
        actions = trailing,
    )
}
