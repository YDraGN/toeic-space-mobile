package com.toeicspace.android.feature.news.domain

/** Backend limit of the text of one dictation attempt (`NewsRules.DictationInputMaxLength`). */
const val DICTATION_INPUT_MAX = 2_000

/** One word of the answer and whether the learner wrote it in the right place. */
data class NewsDictationWord(
    val text: String,
    val correct: Boolean,
)

/** The server's grade of one attempt; [words] follow the answer, [extra] counts surplus words. */
data class NewsDictationGrade(
    val correct: Boolean,
    val words: List<NewsDictationWord>,
    val correctCount: Int,
    val total: Int,
    val extra: Int,
    /** Saved to the learner's account; false for guests. */
    val recorded: Boolean,
)

/** Dictation progress of one sentence. A passed sentence stays passed. */
data class NewsDictationRecord(
    val passed: Boolean = false,
    /** Passed without opening the answer first. */
    val unaided: Boolean = false,
    val revealed: Boolean = false,
    val attempts: Int = 0,
    val input: String? = null,
    /** Grade of [input]; not kept on the device, so null after a guest comes back. */
    val grade: NewsDictationGrade? = null,
) {
    /** Same rule as the backend's `NewsReading.RecordDictationAttempt`. */
    fun afterAttempt(
        text: String,
        grade: NewsDictationGrade,
    ): NewsDictationRecord =
        copy(
            passed = passed || grade.correct,
            unaided = if (grade.correct && !passed) !revealed else unaided,
            attempts = attempts + 1,
            input = text,
            grade = grade,
        )
}

/**
 * The words the server grades: split on spaces, without tokens that are only punctuation
 * (`NewsDictationGrader`), so the blanks line up with the grade.
 */
fun NewsSentence.dictationWords(): List<String> =
    text.split(Whitespace).filter { token -> token.any(::isLetterOrDigit) }

/** "Rest," becomes "____,": the length and the punctuation, never the letters. */
fun maskedWord(word: String): String =
    word.map { if (isLetterOrDigit(it) || it == '\'' || it == '’') '_' else it }.joinToString("")

private val Whitespace = Regex("\\s+")

private fun isLetterOrDigit(char: Char): Boolean =
    char in 'a'..'z' || char in 'A'..'Z' || char in '0'..'9'
