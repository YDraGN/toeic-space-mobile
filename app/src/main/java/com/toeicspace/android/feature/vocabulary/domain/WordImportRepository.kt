package com.toeicspace.android.feature.vocabulary.domain

import com.toeicspace.android.core.common.AppResult

/** Adds many words to the signed-in learner's notebook at once. */
interface WordImportRepository {
    /** Reads the pasted text; nothing is saved. Bad JSON fails with `INVALID_IMPORT_JSON`. */
    suspend fun preview(
        text: String,
        format: ImportFormat,
    ): AppResult<ImportPreview>

    /**
     * Saves up to [ImportLimits.BATCH] words. The server finds words and folders it already has,
     * so sending the same items again adds nothing twice. With [foldersFromCategories] an item
     * goes to the folder named like its category, the others to [folderId].
     */
    suspend fun importWords(
        items: List<ImportItem>,
        folderId: String?,
        foldersFromCategories: Boolean,
    ): AppResult<ImportResult>
}
