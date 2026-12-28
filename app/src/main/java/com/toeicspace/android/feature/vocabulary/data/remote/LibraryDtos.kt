package com.toeicspace.android.feature.vocabulary.data.remote

import com.toeicspace.android.feature.vocabulary.domain.AiFillResult
import com.toeicspace.android.feature.vocabulary.domain.FlashcardMark
import com.toeicspace.android.feature.vocabulary.domain.LibraryFolder
import com.toeicspace.android.feature.vocabulary.domain.LibraryLookup
import com.toeicspace.android.feature.vocabulary.domain.LibraryPage
import com.toeicspace.android.feature.vocabulary.domain.LibraryWord
import com.toeicspace.android.feature.vocabulary.domain.PartOfSpeech
import com.toeicspace.android.feature.vocabulary.domain.SetWords
import com.toeicspace.android.feature.vocabulary.domain.VocabularyLibrary
import com.toeicspace.android.feature.vocabulary.domain.WordDraft
import com.toeicspace.android.feature.vocabulary.domain.WordField
import com.toeicspace.android.feature.vocabulary.domain.WordStatus
import kotlinx.serialization.Serializable

@Serializable
data class LibraryCountsDto(
    val wordCount: Int = 0,
)

@Serializable
data class FolderDto(
    val id: String,
    val name: String,
    val order: Int = 0,
    val wordCount: Int = 0,
    val due: Int = 0,
)

@Serializable
data class LibraryDto(
    val total: Int = 0,
    val unfiled: LibraryCountsDto = LibraryCountsDto(),
    val folders: List<FolderDto> = emptyList(),
    val mistakes: Int = 0,
)

/** `ProgressDto` (only what a row shows). */
@Serializable
data class WordProgressDto(
    val status: String? = null,
    val isDue: Boolean = false,
    /** Right answers in a row; a wrong one takes it back to 0. */
    val repetitions: Int = 0,
)

@Serializable
data class SavedWordDto(
    val id: String,
    val folderId: String? = null,
    val note: String? = null,
    val isCustom: Boolean = false,
    val word: WordDto,
    val progress: WordProgressDto = WordProgressDto(),
)

/** The updated `SavedWordDto` with the names of the filled fields; only what can have changed. */
@Serializable
data class AiFillResultDto(
    val word: WordDto,
    val filled: List<String> = emptyList(),
)

@Serializable
data class SavedWordPageDto(
    val items: List<SavedWordDto> = emptyList(),
    val page: Int = 1,
    val pageSize: Int = 0,
    val totalCount: Int = 0,
)

@Serializable
data class MistakeItemDto(
    val word: WordDto,
    val progress: WordProgressDto = WordProgressDto(),
    val savedWordId: String? = null,
    val mistakeCount: Int = 0,
)

@Serializable
data class MistakePageDto(
    val items: List<MistakeItemDto> = emptyList(),
    val page: Int = 1,
    val pageSize: Int = 0,
    val totalCount: Int = 0,
)

/** `StudyItemDto`, read only for whether the word is saved and how well it is known. */
@Serializable
data class SavedStateDto(
    val word: WordDto,
    val savedWordId: String? = null,
    val progress: WordProgressDto = WordProgressDto(),
)

/** Null for a word the learner has not studied yet. */
internal fun WordProgressDto.toMark(): FlashcardMark? =
    when {
        status.toWordStatus() == WordStatus.NEW -> null
        isDue || repetitions == 0 -> FlashcardMark.LEARNING
        else -> FlashcardMark.KNOWN
    }

internal fun List<SavedStateDto>.toSetWords() =
    SetWords(
        savedWordIds =
            mapNotNull { item -> item.savedWordId?.let { item.word.id to it } }.toMap(),
        marks =
            mapNotNull { item -> item.progress.toMark()?.let { item.word.id to it } }.toMap(),
    )

@Serializable
data class FolderNameRequest(
    val name: String,
)

@Serializable
data class SaveWordRequest(
    val wordId: String,
    val tzOffset: Int,
    val folderId: String? = null,
)

@Serializable
data class CustomWordRequest(
    val headword: String,
    val partOfSpeech: String,
    val meaningVi: String,
    val tzOffset: Int,
    val phonetic: String? = null,
    val definitionEn: String? = null,
    val example: String? = null,
    val exampleVi: String? = null,
    val folderId: String? = null,
)

/** The AI tier stays off (the server default): it is slower and the learner can edit the fields. */
@Serializable
data class LookupRequest(
    val text: String,
)

@Serializable
data class ExistingWordDto(
    val savedWordId: String,
)

@Serializable
data class WordLookupDto(
    val headword: String,
    val phonetic: String? = null,
    val partOfSpeech: String? = null,
    val meaningVi: String? = null,
    val definitionEn: String? = null,
    val example: String? = null,
    val exampleVi: String? = null,
    val existing: ExistingWordDto? = null,
    val officialWordId: String? = null,
)

private fun String?.orNull(): String? = this?.takeIf(String::isNotBlank)

/** Enum names go out as the backend writes them ("Noun"). */
internal val PartOfSpeech.apiName: String
    get() = name.lowercase().replaceFirstChar(Char::uppercaseChar)

private fun String?.toWordStatus(): WordStatus =
    WordStatus.entries.firstOrNull { it.name.equals(this, ignoreCase = true) } ?: WordStatus.NEW

internal fun FolderDto.toDomain() =
    LibraryFolder(id = id, name = name, wordCount = wordCount, due = due)

internal fun LibraryDto.toDomain() =
    VocabularyLibrary(
        total = total,
        unfiled = unfiled.wordCount,
        folders = folders.sortedBy { it.order }.map { it.toDomain() },
        mistakes = mistakes,
    )

internal fun SavedWordDto.toDomain() =
    LibraryWord(
        word = word.toDomain(),
        savedWordId = id,
        folderId = folderId,
        note = note.orNull(),
        isCustom = isCustom,
        status = progress.status.toWordStatus(),
        isDue = progress.isDue,
    )

internal fun AiFillResultDto.toDomain() =
    AiFillResult(
        word = word.toDomain(),
        filled =
            WordField.entries.filter { field ->
                filled.any { it.equals(field.name.replace("_", ""), ignoreCase = true) }
            },
    )

internal fun MistakeItemDto.toDomain() =
    LibraryWord(
        word = word.toDomain(),
        savedWordId = savedWordId,
        status = progress.status.toWordStatus(),
        isDue = progress.isDue,
        mistakeCount = mistakeCount,
    )

internal fun SavedWordPageDto.toDomain() =
    LibraryPage(items.map { it.toDomain() }, page, pageSize, totalCount)

internal fun MistakePageDto.toDomain() =
    LibraryPage(items.map { it.toDomain() }, page, pageSize, totalCount)

internal fun WordLookupDto.toDomain() =
    LibraryLookup(
        headword = headword,
        phonetic = phonetic.orNull(),
        partOfSpeech = partOfSpeech.orNull()?.toPartOfSpeech(),
        meaningVi = meaningVi.orNull(),
        definitionEn = definitionEn.orNull(),
        example = example.orNull(),
        exampleVi = exampleVi.orNull(),
        officialWordId = officialWordId,
        isAlreadySaved = existing != null,
    )

internal fun WordDraft.toRequest(tzOffset: Int) =
    CustomWordRequest(
        headword = headword.trim(),
        partOfSpeech = partOfSpeech.apiName,
        meaningVi = meaningVi.trim(),
        tzOffset = tzOffset,
        phonetic = phonetic.orNull(),
        definitionEn = definitionEn.orNull(),
        example = example.orNull(),
        exampleVi = exampleVi.orNull(),
        folderId = folderId,
    )
