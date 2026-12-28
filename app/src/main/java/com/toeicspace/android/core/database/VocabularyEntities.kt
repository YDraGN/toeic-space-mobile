package com.toeicspace.android.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A roadmap stage. The same for everyone, so it has no owner. */
@Entity(tableName = "vocabulary_stages")
data class VocabularyStageEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String?,
    val position: Int,
    val toeicTarget: Int?,
    val setCount: Int,
    val wordCount: Int,
)

/** A lesson as listed under its stage. The same for everyone, so it has no owner. */
@Entity(tableName = "vocabulary_sets", indices = [Index("stageId")])
data class VocabularySetEntity(
    @PrimaryKey val id: String,
    val stageId: String,
    val title: String,
    val position: Int,
    val wordCount: Int,
    val previewWords: List<String>,
    val lastWord: String?,
)

/**
 * A lesson the reader has opened. The server mixes the learner's own edits into its words, so it
 * belongs to one [ownerId] (see [OfflineOwner]).
 */
@Entity(tableName = "vocabulary_opened_sets", primaryKeys = ["ownerId", "setId"])
data class OpenedSetEntity(
    val ownerId: String,
    val setId: String,
    val stageId: String,
    val stageTitle: String,
    val title: String,
    val position: Int,
    val previousSetId: String?,
    val nextSetId: String?,
    val openedAtMillis: Long,
)

/** A word of an [OpenedSetEntity]; deleted with it. */
@Entity(
    tableName = "vocabulary_opened_words",
    primaryKeys = ["ownerId", "setId", "position"],
    foreignKeys = [
        ForeignKey(
            entity = OpenedSetEntity::class,
            parentColumns = ["ownerId", "setId"],
            childColumns = ["ownerId", "setId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class OpenedWordEntity(
    val ownerId: String,
    val setId: String,
    val position: Int,
    val wordId: String,
    val headword: String,
    val phonetic: String?,
    val partOfSpeech: String?,
    val meaningVi: String,
    val definitionEn: String?,
    val example: String?,
    val exampleVi: String?,
)

data class OpenedSetWithWords(
    val set: OpenedSetEntity,
    val words: List<OpenedWordEntity>,
)
