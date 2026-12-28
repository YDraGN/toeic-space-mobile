package com.toeicspace.android.testing

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.vocabulary.domain.AiFillResult
import com.toeicspace.android.feature.vocabulary.domain.LibraryFilter
import com.toeicspace.android.feature.vocabulary.domain.LibraryFolder
import com.toeicspace.android.feature.vocabulary.domain.LibraryLookup
import com.toeicspace.android.feature.vocabulary.domain.LibraryPage
import com.toeicspace.android.feature.vocabulary.domain.LibraryRepository
import com.toeicspace.android.feature.vocabulary.domain.LibraryWord
import com.toeicspace.android.feature.vocabulary.domain.SetWords
import com.toeicspace.android.feature.vocabulary.domain.VocabularyLibrary
import com.toeicspace.android.feature.vocabulary.domain.WordDraft
import com.toeicspace.android.feature.vocabulary.domain.WordOrigin
import kotlinx.coroutines.CompletableDeferred

data class WordsRequest(
    val filter: LibraryFilter,
    val search: String,
    val page: Int,
)

/** Two words a page; every change is recorded in [changes]. Set [failure] to make changes fail. */
class FakeLibraryRepository : LibraryRepository {
    var library =
        VocabularyLibrary(
            total = 3,
            unfiled = 3,
            folders = listOf(LibraryFolder("f1", "Part 7", wordCount = 0)),
            mistakes = 1,
        )
    var words = listOf("w1", "w2", "w3").map { LibraryWord(testWord(it), savedWordId = "s-$it") }
    var wordsFailure: AppResult.Failure? = null
    var failure: AppResult.Failure? = null
    var lookupResult: AppResult<LibraryLookup> = AppResult.Failure(AppError.Network)
    var setWords: AppResult<SetWords> = AppResult.Success(SetWords())

    var aiFillResult: AppResult<AiFillResult> = AppResult.Failure(AppError.Network)

    /** Set to keep the AI fill waiting. */
    var aiFillGate: CompletableDeferred<Unit>? = null

    /** How often the whole book was read. */
    var bookLoads = 0
    var savedOrigin: WordOrigin? = null
    val requests = mutableListOf<WordsRequest>()
    val changes = mutableListOf<String>()
    var savedDraft: WordDraft? = null

    private fun <T> change(
        name: String,
        value: T,
    ): AppResult<T> {
        changes += name
        return failure ?: AppResult.Success(value)
    }

    private fun savedWord(id: String) = words.first { it.savedWordId == id }

    override suspend fun getLibrary() = AppResult.Success(library)

    override suspend fun getWords(
        filter: LibraryFilter,
        search: String,
        page: Int,
    ): AppResult<LibraryPage> {
        requests += WordsRequest(filter, search, page)
        return wordsFailure
            ?: AppResult.Success(
                LibraryPage(words.drop((page - 1) * 2).take(2), page, 2, words.size),
            )
    }

    override suspend fun getAllWords(): AppResult<List<LibraryWord>> {
        bookLoads++
        return wordsFailure ?: AppResult.Success(words)
    }

    override suspend fun createFolder(name: String) =
        change("create:$name", LibraryFolder("new", name, wordCount = 0))

    override suspend fun renameFolder(
        folderId: String,
        name: String,
    ) = change("rename:$folderId:$name", LibraryFolder(folderId, name, wordCount = 0))

    override suspend fun deleteFolder(folderId: String) = change("deleteFolder:$folderId", Unit)

    override suspend fun saveWord(
        wordId: String,
        folderId: String?,
        origin: WordOrigin,
    ): AppResult<LibraryWord> {
        savedOrigin = origin
        return change(
            "save:$wordId:$folderId",
            LibraryWord(testWord(wordId), "s-$wordId", folderId, origin = origin),
        )
    }

    override suspend fun addCustomWord(
        draft: WordDraft,
        origin: WordOrigin,
    ): AppResult<LibraryWord> {
        savedDraft = draft
        savedOrigin = origin
        return change("custom", LibraryWord(testWord("custom"), "s-custom", isCustom = true))
    }

    override suspend fun moveWord(
        savedWordId: String,
        folderId: String?,
    ) = change("move:$savedWordId:$folderId", savedWord(savedWordId).copy(folderId = folderId))

    override suspend fun updateNote(
        savedWordId: String,
        note: String,
    ) = change("note:$savedWordId:$note", savedWord(savedWordId).copy(note = note))

    override suspend fun removeWord(savedWordId: String) = change("remove:$savedWordId", Unit)

    override suspend fun aiFill(savedWordId: String): AppResult<AiFillResult> {
        changes += "aiFill:$savedWordId"
        aiFillGate?.await()
        return aiFillResult
    }

    override suspend fun lookup(text: String) = lookupResult

    override suspend fun getSetWords(setId: String) = setWords
}
