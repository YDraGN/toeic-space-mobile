package com.toeicspace.android.feature.dictation.presentation.play

import com.toeicspace.android.feature.dictation.domain.DictationKeyword
import com.toeicspace.android.feature.dictation.domain.DictationVocabWord
import com.toeicspace.android.feature.vocabulary.domain.LookedUpWord
import com.toeicspace.android.feature.vocabulary.domain.PartOfSpeech

/** As a word for the word book, without the sentence: that is what the learner is writing. */
internal fun DictationKeyword.toLookedUp() = lookedUp(word, meaning, partOfSpeech, ipa)

internal fun DictationVocabWord.toLookedUp() = lookedUp(word, meaning, partOfSpeech, ipa)

private fun lookedUp(
    word: String,
    meaning: String,
    partOfSpeech: String,
    ipa: String,
) = LookedUpWord(
    word = word,
    phonetic = ipa.ifBlank { null },
    meaningVi = meaning,
    partOfSpeech =
        PartOfSpeech.entries.firstOrNull { it.name.equals(partOfSpeech, ignoreCase = true) },
)
