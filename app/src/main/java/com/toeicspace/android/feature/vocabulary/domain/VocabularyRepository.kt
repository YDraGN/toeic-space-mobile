package com.toeicspace.android.feature.vocabulary.domain

import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.Loaded
import kotlinx.coroutines.flow.Flow

/**
 * The public roadmap: anyone can browse and study it. The flows emit the copy saved on this device
 * at once, when there is one, then the server's answer, and end. When the server cannot answer they
 * emit the copy again as stale ([Loaded.staleError]), or fail when there is none.
 */
interface VocabularyRepository {
    fun getStages(): Flow<AppResult<Loaded<List<VocabularyStage>>>>

    fun getStageSets(stageId: String): Flow<AppResult<Loaded<List<VocabularySet>>>>

    /** A set that is hidden or does not exist fails with a 404 server error. */
    fun getSet(setId: String): Flow<AppResult<Loaded<VocabularySetDetail>>>

    /**
     * Signed-in only: the learner's progress in the sets of one stage, keyed by set id. Sets
     * without progress are missing from the map.
     */
    suspend fun getStageProgress(stageId: String): AppResult<Map<String, SetProgress>>

    /** Signed-in only: the learner's progress in every stage, keyed by stage id. */
    suspend fun getStagesProgress(): AppResult<Map<String, StageProgress>>
}
