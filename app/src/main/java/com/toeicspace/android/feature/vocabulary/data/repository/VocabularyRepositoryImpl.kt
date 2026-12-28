package com.toeicspace.android.feature.vocabulary.data.repository

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.Clock
import com.toeicspace.android.core.common.Loaded
import com.toeicspace.android.core.common.map
import com.toeicspace.android.core.data.mapData
import com.toeicspace.android.core.data.offlineFirst
import com.toeicspace.android.core.database.OfflineOwner
import com.toeicspace.android.core.database.VocabularyDao
import com.toeicspace.android.core.network.safeApiCall
import com.toeicspace.android.feature.vocabulary.data.local.toDto
import com.toeicspace.android.feature.vocabulary.data.local.toEntity
import com.toeicspace.android.feature.vocabulary.data.remote.VocabularyApiService
import com.toeicspace.android.feature.vocabulary.data.remote.toDomain
import com.toeicspace.android.feature.vocabulary.domain.SetProgress
import com.toeicspace.android.feature.vocabulary.domain.StageProgress
import com.toeicspace.android.feature.vocabulary.domain.VocabularyRepository
import com.toeicspace.android.feature.vocabulary.domain.VocabularySet
import com.toeicspace.android.feature.vocabulary.domain.VocabularySetDetail
import com.toeicspace.android.feature.vocabulary.domain.VocabularyStage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/** Minutes east of UTC on this device right now, the `tzOffset` the backend counts days with. */
internal fun currentTzOffsetMinutes(): Int =
    ZoneId
        .systemDefault()
        .rules
        .getOffset(Instant.now())
        .totalSeconds / SECONDS_PER_MINUTE

private const val SECONDS_PER_MINUTE = 60

/** True for failures where the last saved copy is worth showing instead of an error. */
internal val AppError.isConnectivity: Boolean
    get() = this == AppError.Network || this == AppError.ServerUnreachable

/** Lessons of up to 50 words kept per reader, last opened first; about 1 MB of text in all. */
internal const val MAX_OPENED_SETS = 60

/**
 * The roadmap from the device first, then from the server, which replaces the saved copy. Stages
 * and set lists are the same for everyone; an opened set carries the learner's own edits, so it
 * is saved per reader. Progress is never saved here: it always comes from the server.
 */
internal class VocabularyRepositoryImpl
    @Inject
    constructor(
        private val api: VocabularyApiService,
        private val dao: VocabularyDao,
        private val owner: OfflineOwner,
        private val clock: Clock,
        private val json: Json,
    ) : VocabularyRepository {
        override fun getStages(): Flow<AppResult<Loaded<List<VocabularyStage>>>> =
            offlineFirst(
                read = { dao.stages().map { it.toDto() }.ifEmpty { null } },
                fetch = { safeApiCall(json) { api.getStages() } },
                save = { stages -> dao.replaceStages(stages.map { it.toEntity() }) },
                discard = { dao.replaceStages(emptyList()) },
            ).mapData { stages -> stages.map { it.toDomain() }.sortedBy { it.order } }

        override fun getStageSets(stageId: String): Flow<AppResult<Loaded<List<VocabularySet>>>> =
            offlineFirst(
                read = { dao.setsOf(stageId).map { it.toDto() }.ifEmpty { null } },
                fetch = { safeApiCall(json) { api.getStageSets(stageId) } },
                save = { sets -> dao.replaceSetsOf(stageId, sets.map { it.toEntity() }) },
                discard = { dao.replaceSetsOf(stageId, emptyList()) },
            ).mapData { sets -> sets.map { it.toDomain() }.sortedBy { it.order } }

        override fun getSet(setId: String): Flow<AppResult<Loaded<VocabularySetDetail>>> =
            flow {
                val ownerId = owner.currentId()
                emitAll(
                    offlineFirst(
                        read = {
                            dao.openedSet(ownerId, setId)?.toDto()?.also {
                                dao.markSetOpened(ownerId, setId, clock.nowMillis())
                            }
                        },
                        fetch = { safeApiCall(json) { api.getSet(setId) } },
                        save = { set ->
                            // Signed out meanwhile: the answer may belong to neither account.
                            if (owner.currentId() == ownerId) {
                                dao.saveOpenedSet(
                                    set.toEntity(ownerId, clock.nowMillis()),
                                    keep = MAX_OPENED_SETS,
                                )
                            }
                        },
                        discard = { dao.deleteOpenedSet(ownerId, setId) },
                    ),
                )
            }.mapData { it.toDomain() }

        override suspend fun getStageProgress(
            stageId: String,
        ): AppResult<Map<String, SetProgress>> =
            safeApiCall(json) { api.getStageProgress(stageId, currentTzOffsetMinutes()) }
                .map { list -> list.map { it.toDomain() }.associateBy { it.setId } }

        override suspend fun getStagesProgress(): AppResult<Map<String, StageProgress>> =
            safeApiCall(json) { api.getSummaryStages(currentTzOffsetMinutes()) }
                .map { summary -> summary.stages.map { it.toDomain() }.associateBy { it.stageId } }
    }
