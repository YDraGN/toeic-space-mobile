package com.toeicspace.android.feature.vocabulary.data.remote

import retrofit2.http.Body
import retrofit2.http.POST

private const val IMPORT = "content/api/v1/vocabulary/me/words/import"

/** Bulk import; its client waits longer than the default because the server looks words up. */
interface WordImportApiService {
    @POST("$IMPORT/parse")
    suspend fun parse(
        @Body body: ImportParseRequest,
    ): ImportPreviewDto

    @POST(IMPORT)
    suspend fun importWords(
        @Body body: ImportWordsRequest,
    ): ImportResultDto
}
