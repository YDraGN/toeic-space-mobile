package com.toeicspace.android.feature.vocabulary.data.repository

import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.map
import com.toeicspace.android.core.network.safeApiCall
import com.toeicspace.android.feature.vocabulary.data.local.WordOriginStore
import com.toeicspace.android.feature.vocabulary.data.remote.FolderNameRequest
import com.toeicspace.android.feature.vocabulary.data.remote.LibraryApiService
import com.toeicspace.android.feature.vocabulary.data.remote.LookupRequest
import com.toeicspace.android.feature.vocabulary.data.remote.SaveWordRequest
import com.toeicspace.android.feature.vocabulary.data.remote.toDomain
import com.toeicspace.android.feature.vocabulary.data.remote.toRequest
import com.toeicspace.android.feature.vocabulary.data.remote.toSetWords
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import javax.inject.Inject

private const val PAGE_SIZE = 30

/** The most the server gives in one page, for reading the whole book in few calls. */
private const val MAX_PAGE_SIZE = 100

internal class LibraryRepositoryImpl
    @Inject
    constructor(
        private val api: LibraryApiService,
        private val origins: WordOriginStore,
        private val json: Json,
    ) : LibraryRepository {
        override suspend fun getLibrary(): AppResult<VocabularyLibrary> =
            safeApiCall(json) { api.getLibrary(currentTzOffsetMinutes()) }.map { it.toDomain() }

        override suspend fun getWords(
            filter: LibraryFilter,
            search: String,
            page: Int,
        ): AppResult<LibraryPage> = getPage(filter, search, page, PAGE_SIZE)

        override suspend fun getAllWords(): AppResult<List<LibraryWord>> {
            val words = mutableListOf<LibraryWord>()
            var page = 1
            while (true) {
                when (val result = getPage(LibraryFilter.All, "", page, MAX_PAGE_SIZE)) {
                    is AppResult.Failure -> return result
                    is AppResult.Success -> {
                        words += result.data.words
                        if (!result.data.hasMore || result.data.words.isEmpty()) {
                            // A word saved meanwhile shifts the pages: drop repeats.
                            return AppResult.Success(words.distinctBy { it.word.id })
                        }
                        page++
                    }
                }
            }
        }

        private suspend fun getPage(
            filter: LibraryFilter,
            search: String,
            page: Int,
            pageSize: Int,
        ): AppResult<LibraryPage> {
            val tzOffset = currentTzOffsetMinutes()
            val result =
                if (filter == LibraryFilter.Mistakes) {
                    safeApiCall(json) { api.getMistakes(page, pageSize, tzOffset) }
                        .map { it.toDomain() }
                } else {
                    safeApiCall(json) {
                        api.getWords(
                            folderId = (filter as? LibraryFilter.Folder)?.id,
                            unfiled = true.takeIf { filter == LibraryFilter.Unfiled },
                            search = search.trim().takeIf(String::isNotEmpty),
                            page = page,
                            pageSize = pageSize,
                            tzOffset = tzOffset,
                        )
                    }.map { it.toDomain() }
                }
            val known = origins.getAll()
            return result.map { found ->
                found.copy(words = found.words.map { it.withOrigin(known) })
            }
        }

        override suspend fun createFolder(name: String): AppResult<LibraryFolder> =
            safeApiCall(json) { api.createFolder(FolderNameRequest(name.trim())) }
                .map { it.toDomain() }

        override suspend fun renameFolder(
            folderId: String,
            name: String,
        ): AppResult<LibraryFolder> =
            safeApiCall(json) { api.renameFolder(folderId, FolderNameRequest(name.trim())) }
                .map { it.toDomain() }

        override suspend fun deleteFolder(folderId: String): AppResult<Unit> =
            safeApiCall(json) { api.deleteFolder(folderId) }

        override suspend fun saveWord(
            wordId: String,
            folderId: String?,
            origin: WordOrigin,
        ): AppResult<LibraryWord> =
            safeApiCall(json) {
                api.saveWord(SaveWordRequest(wordId, currentTzOffsetMinutes(), folderId))
            }.map { it.toDomain() }.remembering(origin)

        override suspend fun addCustomWord(
            draft: WordDraft,
            origin: WordOrigin,
        ): AppResult<LibraryWord> =
            safeApiCall(json) { api.createCustomWord(draft.toRequest(currentTzOffsetMinutes())) }
                .map { it.toDomain() }
                .remembering(origin)

        override suspend fun moveWord(
            savedWordId: String,
            folderId: String?,
        ): AppResult<LibraryWord> = update(savedWordId, "folderId", JsonPrimitive(folderId))

        override suspend fun updateNote(
            savedWordId: String,
            note: String,
        ): AppResult<LibraryWord> =
            update(savedWordId, "note", JsonPrimitive(note.trim().ifEmpty { null }))

        override suspend fun removeWord(savedWordId: String): AppResult<Unit> =
            safeApiCall(json) { api.removeWord(savedWordId) }.also {
                if (it is AppResult.Success) origins.forget(savedWordId)
            }

        override suspend fun aiFill(savedWordId: String): AppResult<AiFillResult> =
            safeApiCall(json) { api.aiFill(savedWordId, currentTzOffsetMinutes()) }
                .map { it.toDomain() }

        override suspend fun lookup(text: String): AppResult<LibraryLookup> =
            safeApiCall(json) { api.lookup(LookupRequest(text.trim())) }.map { it.toDomain() }

        override suspend fun getSetWords(setId: String): AppResult<SetWords> =
            safeApiCall(json) { api.getSetQueue(setId, currentTzOffsetMinutes()) }
                .map { it.toSetWords() }

        private suspend fun update(
            savedWordId: String,
            field: String,
            value: JsonPrimitive,
        ): AppResult<LibraryWord> {
            val body =
                JsonObject(
                    mapOf(field to value, "tzOffset" to JsonPrimitive(currentTzOffsetMinutes())),
                )
            val known = origins.getAll()
            return safeApiCall(json) { api.updateWord(savedWordId, body) }
                .map { it.toDomain().withOrigin(known) }
        }

        private suspend fun AppResult<LibraryWord>.remembering(
            origin: WordOrigin,
        ): AppResult<LibraryWord> {
            val savedWordId = (this as? AppResult.Success)?.data?.savedWordId ?: return this
            origins.record(savedWordId, origin)
            val known = origins.getAll()
            return map { it.withOrigin(known) }
        }

        /** Unknown for words saved on the web or another phone: told by what kind of word it is. */
        private fun LibraryWord.withOrigin(known: Map<String, WordOrigin>) =
            copy(
                origin =
                    known[savedWordId]
                        ?: if (isCustom) WordOrigin.CUSTOM else WordOrigin.VOCABULARY,
            )
    }
