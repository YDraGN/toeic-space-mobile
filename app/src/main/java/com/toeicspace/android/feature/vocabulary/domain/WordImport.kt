package com.toeicspace.android.feature.vocabulary.domain

/** How the pasted text is read: one word per line, or the JSON an AI chat answers with. */
enum class ImportFormat {
    LIST,
    JSON,
}

/** One word to import; whatever is null is looked up by the server. */
data class ImportItem(
    val headword: String,
    val meaningVi: String? = null,
    val phonetic: String? = null,
    val partOfSpeech: PartOfSpeech? = null,
    val example: String? = null,
    val exampleVi: String? = null,
    val category: String? = null,
) {
    /** The preview does not check these lengths, but one such item makes the whole import fail. */
    val isTooLong: Boolean
        get() =
            meaningVi.isLongerThan(LibraryLimits.MEANING) ||
                phonetic.isLongerThan(LibraryLimits.PHONETIC) ||
                example.isLongerThan(LibraryLimits.EXAMPLE) ||
                exampleVi.isLongerThan(LibraryLimits.EXAMPLE)

    private fun String?.isLongerThan(max: Int) = this != null && length > max
}

data class ImportPreviewItem(
    val item: ImportItem,
    /** Written more than once in the pasted text; the first one is not marked. */
    val isDuplicate: Boolean = false,
    /** Already in the notebook: importing it only fills blanks and files it if it has no folder. */
    val isExisting: Boolean = false,
)

enum class ImportProblem {
    NO_LATIN_LETTER,
    TOO_MANY_WORDS,
    TOO_LONG,
    MEANING_MISSING,
    OTHER,
}

/** A piece of the pasted text the server could not read as a word. */
data class ImportRejection(
    val line: Int,
    val text: String,
    val problem: ImportProblem,
)

data class ImportPreview(
    val items: List<ImportPreviewItem>,
    val rejected: List<ImportRejection>,
)

/** [index] is the position in the items that were sent. */
data class ImportFailure(
    val index: Int,
    val problem: ImportProblem,
)

data class ImportResult(
    val created: Int,
    /** Words that were in the notebook before. */
    val updated: Int,
    val failed: List<ImportFailure>,
)

object ImportLimits {
    /** Longest text the preview takes. */
    const val TEXT = 20_000

    /** Most items in one import request. */
    const val BATCH = 50
}
