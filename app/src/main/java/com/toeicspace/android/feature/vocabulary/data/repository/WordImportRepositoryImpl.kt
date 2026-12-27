package com.toeicspace.android.feature.vocabulary.data.repository

import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.map
import com.toeicspace.android.core.network.safeApiCall
import com.toeicspace.android.feature.vocabulary.data.remote.ImportParseRequest
import com.toeicspace.android.feature.vocabulary.data.remote.ImportWordsRequest
import com.toeicspace.android.feature.vocabulary.data.remote.WordImportApiService
import com.toeicspace.android.feature.vocabulary.data.remote.toDomain
import com.toeicspace.android.feature.vocabulary.data.remote.toDto
import com.toeicspace.android.feature.vocabulary.domain.ImportFormat
import com.toeicspace.android.feature.vocabulary.domain.ImportItem
import com.toeicspace.android.feature.vocabulary.domain.ImportPreview
import com.toeicspace.android.feature.vocabulary.domain.ImportResult
import com.toeicspace.android.feature.vocabulary.domain.WordImportRepository
import kotlinx.serialization.json.Json
import javax.inject.Inject

internal class WordImportRepositoryImpl
    @Inject
    constructor(
        private val api: WordImportApiService,
        private val json: Json,
    ) : WordImportRepository {
        override suspend fun preview(
            text: String,
            format: ImportFormat,
        ): AppResult<ImportPreview> {
            val body =
                when (format) {
                    ImportFormat.LIST -> ImportParseRequest(text = text)
                    ImportFormat.JSON -> ImportParseRequest(json = text)
                }
            return safeApiCall(json) { api.parse(body) }.map { it.toDomain() }
        }

        override suspend fun importWords(
            items: List<ImportItem>,
            folderId: String?,
            foldersFromCategories: Boolean,
        ): AppResult<ImportResult> =
            safeApiCall(json) {
                api.importWords(
                    ImportWordsRequest(
                        items = items.map { it.toDto() },
                        tzOffset = currentTzOffsetMinutes(),
                        folderId = folderId,
                        createFoldersFromCategories = foldersFromCategories,
                    ),
                )
            }.map { it.toDomain() }
    }
