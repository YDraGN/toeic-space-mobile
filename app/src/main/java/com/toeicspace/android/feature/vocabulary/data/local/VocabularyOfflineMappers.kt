package com.toeicspace.android.feature.vocabulary.data.local

import com.toeicspace.android.core.database.OpenedSetEntity
import com.toeicspace.android.core.database.OpenedSetWithWords
import com.toeicspace.android.core.database.OpenedWordEntity
import com.toeicspace.android.core.database.VocabularySetEntity
import com.toeicspace.android.core.database.VocabularyStageEntity
import com.toeicspace.android.feature.vocabulary.data.remote.SetDetailDto
import com.toeicspace.android.feature.vocabulary.data.remote.SetSummaryDto
import com.toeicspace.android.feature.vocabulary.data.remote.StageDto
import com.toeicspace.android.feature.vocabulary.data.remote.WordDto

/*
 * Database rows to and from the server's shapes, so a saved copy goes through the same
 * `toDomain()` as a fresh answer and looks the same on screen.
 */

internal fun StageDto.toEntity() =
    VocabularyStageEntity(
        id = id,
        title = title,
        description = description,
        position = order,
        toeicTarget = toeicTarget,
        setCount = setCount,
        wordCount = wordCount,
    )

internal fun VocabularyStageEntity.toDto() =
    StageDto(
        id = id,
        title = title,
        description = description,
        order = position,
        toeicTarget = toeicTarget,
        setCount = setCount,
        wordCount = wordCount,
    )

internal fun SetSummaryDto.toEntity() =
    VocabularySetEntity(
        id = id,
        stageId = stageId,
        title = title,
        position = order,
        wordCount = wordCount,
        previewWords = previewWords,
        lastWord = lastWord,
    )

internal fun VocabularySetEntity.toDto() =
    SetSummaryDto(
        id = id,
        stageId = stageId,
        title = title,
        order = position,
        wordCount = wordCount,
        previewWords = previewWords,
        lastWord = lastWord,
    )

internal fun SetDetailDto.toEntity(
    ownerId: String,
    openedAtMillis: Long,
) = OpenedSetWithWords(
    set =
        OpenedSetEntity(
            ownerId = ownerId,
            setId = id,
            stageId = stageId,
            stageTitle = stageTitle,
            title = title,
            position = order,
            previousSetId = previousSetId,
            nextSetId = nextSetId,
            openedAtMillis = openedAtMillis,
        ),
    words =
        words.mapIndexed { index, word ->
            OpenedWordEntity(
                ownerId = ownerId,
                setId = id,
                position = index,
                wordId = word.id,
                headword = word.headword,
                phonetic = word.phonetic,
                partOfSpeech = word.partOfSpeech,
                meaningVi = word.meaningVi,
                definitionEn = word.definitionEn,
                example = word.example,
                exampleVi = word.exampleVi,
            )
        },
)

internal fun OpenedSetWithWords.toDto() =
    SetDetailDto(
        id = set.setId,
        stageId = set.stageId,
        stageTitle = set.stageTitle,
        title = set.title,
        order = set.position,
        previousSetId = set.previousSetId,
        nextSetId = set.nextSetId,
        words =
            words.map { word ->
                WordDto(
                    id = word.wordId,
                    headword = word.headword,
                    phonetic = word.phonetic,
                    partOfSpeech = word.partOfSpeech,
                    meaningVi = word.meaningVi,
                    definitionEn = word.definitionEn,
                    example = word.example,
                    exampleVi = word.exampleVi,
                )
            },
    )
