package com.toeicspace.android.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

@Dao
interface VocabularyDao {
    @Query("SELECT * FROM vocabulary_stages ORDER BY position")
    suspend fun stages(): List<VocabularyStageEntity>

    @Transaction
    suspend fun replaceStages(stages: List<VocabularyStageEntity>) {
        deleteStages()
        insertStages(stages)
        deleteSetsWithoutStage()
    }

    @Query("SELECT * FROM vocabulary_sets WHERE stageId = :stageId ORDER BY position")
    suspend fun setsOf(stageId: String): List<VocabularySetEntity>

    @Transaction
    suspend fun replaceSetsOf(
        stageId: String,
        sets: List<VocabularySetEntity>,
    ) {
        deleteSetsOf(stageId)
        insertSets(sets)
    }

    @Transaction
    suspend fun openedSet(
        ownerId: String,
        setId: String,
    ): OpenedSetWithWords? =
        findOpenedSet(ownerId, setId)?.let { OpenedSetWithWords(it, openedWords(ownerId, setId)) }

    /** Saves [opened] and keeps only the [keep] lessons its owner opened last. */
    @Transaction
    suspend fun saveOpenedSet(
        opened: OpenedSetWithWords,
        keep: Int,
    ) {
        val set = opened.set
        upsertOpenedSet(set)
        deleteOpenedWords(set.ownerId, set.setId)
        insertOpenedWords(opened.words)
        trimOpenedSets(set.ownerId, keep)
    }

    @Query(
        "UPDATE vocabulary_opened_sets SET openedAtMillis = :openedAtMillis " +
            "WHERE ownerId = :ownerId AND setId = :setId",
    )
    suspend fun markSetOpened(
        ownerId: String,
        setId: String,
        openedAtMillis: Long,
    )

    @Query("DELETE FROM vocabulary_opened_sets WHERE ownerId = :ownerId AND setId = :setId")
    suspend fun deleteOpenedSet(
        ownerId: String,
        setId: String,
    )

    /** Removes what every other account opened on this device. */
    @Query("DELETE FROM vocabulary_opened_sets WHERE ownerId != :ownerId")
    suspend fun deleteOpenedSetsExceptOf(ownerId: String)

    // Steps of the transactions above.

    @Query("DELETE FROM vocabulary_stages")
    suspend fun deleteStages()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStages(stages: List<VocabularyStageEntity>)

    @Query("DELETE FROM vocabulary_sets WHERE stageId NOT IN (SELECT id FROM vocabulary_stages)")
    suspend fun deleteSetsWithoutStage()

    @Query("DELETE FROM vocabulary_sets WHERE stageId = :stageId")
    suspend fun deleteSetsOf(stageId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSets(sets: List<VocabularySetEntity>)

    @Query("SELECT * FROM vocabulary_opened_sets WHERE ownerId = :ownerId AND setId = :setId")
    suspend fun findOpenedSet(
        ownerId: String,
        setId: String,
    ): OpenedSetEntity?

    @Query(
        "SELECT * FROM vocabulary_opened_words " +
            "WHERE ownerId = :ownerId AND setId = :setId ORDER BY position",
    )
    suspend fun openedWords(
        ownerId: String,
        setId: String,
    ): List<OpenedWordEntity>

    @Upsert
    suspend fun upsertOpenedSet(set: OpenedSetEntity)

    @Query("DELETE FROM vocabulary_opened_words WHERE ownerId = :ownerId AND setId = :setId")
    suspend fun deleteOpenedWords(
        ownerId: String,
        setId: String,
    )

    @Insert
    suspend fun insertOpenedWords(words: List<OpenedWordEntity>)

    @Query(
        "DELETE FROM vocabulary_opened_sets WHERE ownerId = :ownerId AND setId NOT IN (" +
            "SELECT setId FROM vocabulary_opened_sets WHERE ownerId = :ownerId " +
            "ORDER BY openedAtMillis DESC LIMIT :keep)",
    )
    suspend fun trimOpenedSets(
        ownerId: String,
        keep: Int,
    )
}
