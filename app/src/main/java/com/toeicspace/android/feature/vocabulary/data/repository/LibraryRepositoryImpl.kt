package com.toeicspace.android.feature.vocabulary.data.repository

import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.map
import com.toeicspace.android.core.network.safeApiCall
import com.toeicspace.android.feature.vocabulary.data.remote.FolderNameRequest
import com.toeicspace.android.feature.vocabulary.data.remote.LibraryApiService
import com.toeicspace.android.feature.vocabulary.data.remote.LookupRequest
import com.toeicspace.android.feature.vocabulary.data.remote.SaveWordRequest
import com.toeicspace.android.feature.vocabulary.data.remote.toDomain
import com.toeicspace.android.feature.vocabulary.data.remote.toRequest
import com.toeicspace.android.feature.vocabulary.domain.AiFillResult
import com.toeicspace.android.feature.vocabulary.domain.LibraryFilter
import com.toeicspace.android.feature.vocabulary.domain.LibraryFolder
import com.toeicspace.android.feature.vocabulary.domain.LibraryLookup
import com.toeicspace.android.feature.vocabulary.domain.LibraryPage
import com.toeicspace.android.feature.vocabulary.domain.LibraryRepository
import com.toeicspace.android.feature.vocabulary.domain.LibraryWord
import com.toeicspace.android.feature.vocabulary.domain.VocabularyLibrary
import com.toeicspace.android.feature.vocabulary.domain.WordDraft
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import javax.inject.Inject

private const val PAGE_SIZE = 30

internal class LibraryRepositoryImpl
    @Inject
    constructor(
        private val api: LibraryApiService,
        private val json: Json,
    ) : LibraryRepository {
        override suspend fun getLibrary(): AppResult<VocabularyLibrary> =
            safeApiCall(json) { api.getLibrary(currentTzOffsetMinutes()) }.map { it.toDomain() }

        override suspend fun getWords(
            filter: LibraryFilter,
            search: String,
            page: Int,
        ): AppResult<LibraryPage> {
            val tzOffset = currentTzOffsetMinutes()
            if (filter == LibraryFilter.Mistakes) {
                return safeApiCall(json) { api.getMistakes(page, PAGE_SIZE, tzOffset) }
                    .map { it.toDomain() }
            }
            return safeApiCall(json) {
                api.getWords(
                    folderId = (filter as? LibraryFilter.Folder)?.id,
                    unfiled = true.takeIf { filter == LibraryFilter.Unfiled },
                    search = search.trim().takeIf(String::isNotEmpty),
                    page = page,
                    pageSize = PAGE_SIZE,
                    tzOffset = tzOffset,
                )
            }.map { it.toDomain() }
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
        ): AppResult<LibraryWord> =
            safeApiCall(json) {
                api.saveWord(SaveWordRequest(wordId, currentTzOffsetMinutes(), folderId))
            }.map { it.toDomain() }

        override suspend fun addCustomWord(draft: WordDraft): AppResult<LibraryWord> =
            safeApiCall(json) { api.createCustomWord(draft.toRequest(currentTzOffsetMinutes())) }
                .map { it.toDomain() }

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
            safeApiCall(json) { api.removeWord(savedWordId) }

        override suspend fun aiFill(savedWordId: String): AppResult<AiFillResult> =
            safeApiCall(json) { api.aiFill(savedWordId, currentTzOffsetMinutes()) }
                .map { it.toDomain() }

        override suspend fun lookup(text: String): AppResult<LibraryLookup> =
            safeApiCall(json) { api.lookup(LookupRequest(text.trim())) }.map { it.toDomain() }

        override suspend fun getSavedWordIds(setId: String): AppResult<Map<String, String>> =
            safeApiCall(json) { api.getSetQueue(setId, currentTzOffsetMinutes()) }
                .map { items ->
                    items
                        .mapNotNull { item -> item.savedWordId?.let { item.word.id to it } }
                        .toMap()
                }

        private suspend fun update(
            savedWordId: String,
            field: String,
            value: JsonPrimitive,
        ): AppResult<LibraryWord> {
            val body =
                JsonObject(
                    mapOf(field to value, "tzOffset" to JsonPrimitive(currentTzOffsetMinutes())),
                )
            return safeApiCall(json) { api.updateWord(savedWordId, body) }.map { it.toDomain() }
        }
    }
