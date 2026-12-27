package com.toeicspace.android.testing

import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.vocabulary.domain.ImportFormat
import com.toeicspace.android.feature.vocabulary.domain.ImportItem
import com.toeicspace.android.feature.vocabulary.domain.ImportPreview
import com.toeicspace.android.feature.vocabulary.domain.ImportResult
import com.toeicspace.android.feature.vocabulary.domain.WordImportRepository

data class ImportCall(
    val headwords: List<String>,
    val folderId: String?,
    val foldersFromCategories: Boolean,
)

/** Saves everything as new unless [onImport] answers something else. */
class FakeWordImportRepository : WordImportRepository {
    var previewResult: AppResult<ImportPreview> =
        AppResult.Success(ImportPreview(emptyList(), emptyList()))
    var onImport: suspend (List<ImportItem>) -> AppResult<ImportResult> = {
        AppResult.Success(ImportResult(created = it.size, updated = 0, failed = emptyList()))
    }

    val previews = mutableListOf<Pair<String, ImportFormat>>()
    val imports = mutableListOf<ImportCall>()

    override suspend fun preview(
        text: String,
        format: ImportFormat,
    ): AppResult<ImportPreview> {
        previews += text to format
        return previewResult
    }

    override suspend fun importWords(
        items: List<ImportItem>,
        folderId: String?,
        foldersFromCategories: Boolean,
    ): AppResult<ImportResult> {
        imports += ImportCall(items.map { it.headword }, folderId, foldersFromCategories)
        return onImport(items)
    }
}
