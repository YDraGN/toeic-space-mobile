package com.toeicspace.android.feature.vocabulary.domain

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import javax.inject.Inject

/** A word met while reading or watching, with what is already known about it. */
data class LookedUpWord(
    val word: String,
    val phonetic: String? = null,
    val meaningVi: String? = null,
    val definitionEn: String? = null,
    /** The sentence it was met in. */
    val example: String? = null,
    val exampleVi: String? = null,
    val partOfSpeech: PartOfSpeech? = null,
)

/** Putting a looked-up word into the learner's word book. */
enum class WordSaveState { IDLE, SAVING, SAVED, FAILED }

/** Puts a looked-up word into the word book: the roadmap's own word when there is one, else a private word. */
class WordSaver
    @Inject
    constructor(
        private val libraryRepository: LibraryRepository,
    ) {
        /** True when the word is in the book afterwards, also when it already was. */
        suspend fun save(
            word: LookedUpWord,
            origin: WordOrigin,
        ): Boolean {
            val found = (libraryRepository.lookup(word.word) as? AppResult.Success)?.data
            if (found?.isAlreadySaved == true) return true
            val officialId = found?.officialWordId
            val result =
                if (officialId != null) {
                    libraryRepository.saveWord(officialId, origin = origin)
                } else {
                    libraryRepository.addCustomWord(word.toDraft(found), origin)
                }
            return when (result) {
                is AppResult.Success -> true
                is AppResult.Failure ->
                    (result.error as? AppError.Server)?.code == CODE_WORD_EXISTS
            }
        }

        private fun LookedUpWord.toDraft(found: LibraryLookup?) =
            WordDraft(
                headword = found?.headword ?: word,
                phonetic = found?.phonetic ?: phonetic,
                partOfSpeech = found?.partOfSpeech ?: partOfSpeech ?: PartOfSpeech.OTHER,
                meaningVi =
                    (found?.meaningVi ?: meaningVi).orEmpty().take(LibraryLimits.MEANING),
                definitionEn = found?.definitionEn ?: definitionEn,
                example = (example ?: found?.example)?.take(LibraryLimits.EXAMPLE),
                exampleVi = if (example == null) found?.exampleVi else exampleVi,
                folderId = null,
            )

        private companion object {
            const val CODE_WORD_EXISTS = "CUSTOM_WORD_EXISTS"
        }
    }
