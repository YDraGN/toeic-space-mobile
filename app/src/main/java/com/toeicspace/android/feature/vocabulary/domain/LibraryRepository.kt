package com.toeicspace.android.feature.vocabulary.domain

import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.map

/** "Sổ từ của tôi": the signed-in learner's saved words and folders. Every call needs a session. */
interface LibraryRepository {
    suspend fun getLibrary(): AppResult<VocabularyLibrary>

    /** Newest first; [search] matches the headword or meaning and is ignored for mistakes. */
    suspend fun getWords(
        filter: LibraryFilter,
        search: String,
        page: Int,
    ): AppResult<LibraryPage>

    /** The whole word book, newest first. */
    suspend fun getAllWords(): AppResult<List<LibraryWord>>

    /** A name already used by another folder fails with a `FOLDER_NAME_TAKEN` server error. */
    suspend fun createFolder(name: String): AppResult<LibraryFolder>

    suspend fun renameFolder(
        folderId: String,
        name: String,
    ): AppResult<LibraryFolder>

    /** The folder's words stay in the library, unfiled. */
    suspend fun deleteFolder(folderId: String): AppResult<Unit>

    /** Saves a roadmap word; saving it again is harmless. A null [folderId] leaves it where it is. */
    suspend fun saveWord(
        wordId: String,
        folderId: String? = null,
        origin: WordOrigin = WordOrigin.VOCABULARY,
    ): AppResult<LibraryWord>

    /** A private word the learner already has fails with a `CUSTOM_WORD_EXISTS` server error. */
    suspend fun addCustomWord(
        draft: WordDraft,
        origin: WordOrigin = WordOrigin.CUSTOM,
    ): AppResult<LibraryWord>

    /** Moves a saved word; a null [folderId] takes it out of its folder. */
    suspend fun moveWord(
        savedWordId: String,
        folderId: String?,
    ): AppResult<LibraryWord>

    suspend fun updateNote(
        savedWordId: String,
        note: String,
    ): AppResult<LibraryWord>

    suspend fun removeWord(savedWordId: String): AppResult<Unit>

    /** Lets AI fill the blank fields of a private word; what the learner typed never changes. */
    suspend fun aiFill(savedWordId: String): AppResult<AiFillResult>

    suspend fun lookup(text: String): AppResult<LibraryLookup>

    /** What the learner has done with the words of one lesson. */
    suspend fun getSetWords(setId: String): AppResult<SetWords>
}

/**
 * Saves a word, or takes it out of the book when it has a [savedWordId]. The answer is its saved
 * word id from now on, null once it is out.
 */
suspend fun LibraryRepository.toggleSaved(
    wordId: String,
    savedWordId: String?,
): AppResult<String?> =
    if (savedWordId == null) {
        saveWord(wordId).map { it.savedWordId }
    } else {
        removeWord(savedWordId).map { null }
    }
