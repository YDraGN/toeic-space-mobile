package com.toeicspace.android.feature.vocabulary.domain

import java.text.Normalizer

private val AccentMarks = Regex("\\p{M}+")

/**
 * A headword to be typed from memory. Only its [letters] are typed: spaces and hyphens are given,
 * and neither capitals nor accents count.
 */
data class RecallWord(
    val headword: String,
) {
    val letters: String = headword.toLetters()

    /** [input] cut down to what fits: letters only, never more than the word has. */
    fun accept(input: String): String = input.toLetters().take(letters.length)

    fun isComplete(typed: String): Boolean = typed.length == letters.length

    fun isRight(typed: String): Boolean = typed == letters

    /** What is right so far with one more letter: a wrong letter and all after it are replaced. */
    fun withNextLetter(typed: String): String {
        val right = letters.commonPrefixWith(typed).length
        return letters.take(right + 1)
    }
}

private fun String.toLetters(): String =
    Normalizer
        .normalize(this, Normalizer.Form.NFD)
        .replace(AccentMarks, "")
        .filter(Char::isLetterOrDigit)
        .lowercase()
