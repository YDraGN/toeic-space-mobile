package com.toeicspace.android.feature.vocabulary.data.remote

import com.toeicspace.android.feature.vocabulary.domain.ImportFailure
import com.toeicspace.android.feature.vocabulary.domain.ImportItem
import com.toeicspace.android.feature.vocabulary.domain.ImportPreview
import com.toeicspace.android.feature.vocabulary.domain.ImportPreviewItem
import com.toeicspace.android.feature.vocabulary.domain.ImportProblem
import com.toeicspace.android.feature.vocabulary.domain.ImportRejection
import com.toeicspace.android.feature.vocabulary.domain.ImportResult
import kotlinx.serialization.Serializable

/** Exactly one of the two is sent. */
@Serializable
data class ImportParseRequest(
    val text: String? = null,
    val json: String? = null,
)

@Serializable
data class ImportPreviewItemDto(
    val headword: String,
    val meaningVi: String? = null,
    val phonetic: String? = null,
    val partOfSpeech: String? = null,
    val example: String? = null,
    val exampleVi: String? = null,
    val category: String? = null,
    val duplicate: Boolean = false,
    val existing: Boolean = false,
)

@Serializable
data class ImportRejectedLineDto(
    val line: Int,
    val text: String = "",
    val code: String? = null,
)

@Serializable
data class ImportPreviewDto(
    val items: List<ImportPreviewItemDto> = emptyList(),
    val rejected: List<ImportRejectedLineDto> = emptyList(),
)

@Serializable
data class ImportItemDto(
    val headword: String,
    val meaningVi: String? = null,
    val phonetic: String? = null,
    val partOfSpeech: String? = null,
    val example: String? = null,
    val exampleVi: String? = null,
    val category: String? = null,
)

@Serializable
data class ImportWordsRequest(
    val items: List<ImportItemDto>,
    val tzOffset: Int,
    val folderId: String? = null,
    val createFoldersFromCategories: Boolean = false,
)

@Serializable
data class ImportFailureDto(
    val index: Int,
    val code: String? = null,
)

/** `ImportResultDto`; the saved words it also lists are read again by the notebook. */
@Serializable
data class ImportResultDto(
    val created: Int = 0,
    val updated: Int = 0,
    val failed: List<ImportFailureDto> = emptyList(),
)

private fun String?.toProblem(): ImportProblem =
    ImportProblem.entries.firstOrNull { it.name.equals(this, ignoreCase = true) }
        ?: ImportProblem.OTHER

internal fun ImportPreviewDto.toDomain() =
    ImportPreview(
        items =
            items.map {
                ImportPreviewItem(
                    item =
                        ImportItem(
                            headword = it.headword,
                            meaningVi = it.meaningVi,
                            phonetic = it.phonetic,
                            partOfSpeech = it.partOfSpeech?.toPartOfSpeech(),
                            example = it.example,
                            exampleVi = it.exampleVi,
                            category = it.category,
                        ),
                    isDuplicate = it.duplicate,
                    isExisting = it.existing,
                )
            },
        rejected = rejected.map { ImportRejection(it.line, it.text, it.code.toProblem()) },
    )

internal fun ImportItem.toDto() =
    ImportItemDto(
        headword = headword,
        meaningVi = meaningVi,
        phonetic = phonetic,
        partOfSpeech = partOfSpeech?.apiName,
        example = example,
        exampleVi = exampleVi,
        category = category,
    )

internal fun ImportResultDto.toDomain() =
    ImportResult(created, updated, failed.map { ImportFailure(it.index, it.code.toProblem()) })
