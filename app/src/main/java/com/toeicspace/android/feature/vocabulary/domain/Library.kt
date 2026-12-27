package com.toeicspace.android.feature.vocabulary.domain

enum class WordStatus {
    NEW,
    LEARNING,
    MASTERED,
}

/** A learner's own folder of saved words. */
data class LibraryFolder(
    val id: String,
    val name: String,
    val wordCount: Int,
    val due: Int = 0,
)

/** The counts behind the filter chips of "Sổ từ của tôi". */
data class VocabularyLibrary(
    val total: Int,
    val unfiled: Int,
    val folders: List<LibraryFolder>,
    /** Words answered wrong and not remembered since, saved or not. */
    val mistakes: Int,
)

/** Which words the library page lists. */
sealed interface LibraryFilter {
    data object All : LibraryFilter

    data object Unfiled : LibraryFilter

    data object Mistakes : LibraryFilter

    data class Folder(
        val id: String,
    ) : LibraryFilter
}

/**
 * One row of the library. [savedWordId] is null only for a mistake that is not in the library.
 * [mistakeCount] is set in the mistakes list only.
 */
data class LibraryWord(
    val word: VocabularyWord,
    val savedWordId: String?,
    val folderId: String? = null,
    val note: String? = null,
    /** A private word the learner typed in; removing it also deletes its progress. */
    val isCustom: Boolean = false,
    val status: WordStatus = WordStatus.NEW,
    val isDue: Boolean = false,
    val mistakeCount: Int = 0,
) {
    /** AI only fills blanks, and only in the learner's private words. */
    val canAiFill: Boolean
        get() =
            isCustom &&
                savedWordId != null &&
                listOf(word.phonetic, word.definitionEn, word.example, word.exampleVi)
                    .any { it.isNullOrBlank() }
}

/** The fields AI can fill in a private word. */
enum class WordField {
    MEANING_VI,
    PHONETIC,
    DEFINITION_EN,
    EXAMPLE,
    EXAMPLE_VI,
}

data class AiFillResult(
    val word: VocabularyWord,
    /** Empty when AI had nothing to add, or was not available. */
    val filled: List<WordField>,
)

data class LibraryPage(
    val words: List<LibraryWord>,
    val page: Int,
    val pageSize: Int,
    val totalCount: Int,
) {
    val hasMore: Boolean get() = page * pageSize < totalCount
}

/** What the dictionary knows about a typed word; blank fields were not found. */
data class LibraryLookup(
    val headword: String,
    val phonetic: String?,
    val partOfSpeech: PartOfSpeech?,
    val meaningVi: String?,
    val definitionEn: String?,
    val example: String?,
    val exampleVi: String?,
    /** Set when this is a roadmap word: save it by id instead of creating a private copy. */
    val officialWordId: String?,
    val isAlreadySaved: Boolean,
)

/** A private word to add. */
data class WordDraft(
    val headword: String,
    val phonetic: String?,
    val partOfSpeech: PartOfSpeech,
    val meaningVi: String,
    val definitionEn: String?,
    val example: String?,
    val exampleVi: String?,
    val folderId: String?,
)

/** Backend limits of a private word, a folder name and a note. */
object LibraryLimits {
    const val HEADWORD = 80
    const val MEANING = 200
    const val EXAMPLE = 300
    const val PHONETIC = 100
    const val FOLDER_NAME = 60
    const val NOTE = 1_000
    const val SEARCH = 100
}
