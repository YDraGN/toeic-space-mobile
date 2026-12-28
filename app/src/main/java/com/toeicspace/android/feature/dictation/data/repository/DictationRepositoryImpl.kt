package com.toeicspace.android.feature.dictation.data.repository

import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.Clock
import com.toeicspace.android.core.common.map
import com.toeicspace.android.core.network.safeApiCall
import com.toeicspace.android.feature.dictation.data.remote.DictationApiService
import com.toeicspace.android.feature.dictation.data.remote.DictationCheckRequest
import com.toeicspace.android.feature.dictation.data.remote.DictationHintRequest
import com.toeicspace.android.feature.dictation.data.remote.DictationLearnerStatePatch
import com.toeicspace.android.feature.dictation.data.remote.toDomain
import com.toeicspace.android.feature.dictation.domain.DictationCheck
import com.toeicspace.android.feature.dictation.domain.DictationConfig
import com.toeicspace.android.feature.dictation.domain.DictationExercises
import com.toeicspace.android.feature.dictation.domain.DictationHint
import com.toeicspace.android.feature.dictation.domain.DictationLearnerState
import com.toeicspace.android.feature.dictation.domain.DictationRepository
import com.toeicspace.android.feature.dictation.domain.DictationRoadmap
import com.toeicspace.android.feature.dictation.domain.DictationSkeleton
import com.toeicspace.android.feature.dictation.domain.DictationVocabWord
import com.toeicspace.android.feature.dictation.domain.HintMode
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Named

/** Most screens read the network directly: progress changes with every checked sentence. */
internal class DictationRepositoryImpl
    @Inject
    constructor(
        private val api: DictationApiService,
        private val json: Json,
        private val clock: Clock,
        @param:Named(API_BASE_URL) private val baseUrl: String,
    ) : DictationRepository {
        private val configMutex = Mutex()
        private var config: DictationConfig? = null

        private val _learnerStateSaved =
            MutableSharedFlow<Unit>(
                extraBufferCapacity = 1,
                onBufferOverflow = BufferOverflow.DROP_OLDEST,
            )
        override val learnerStateSaved: SharedFlow<Unit> = _learnerStateSaved.asSharedFlow()

        override suspend fun getConfig(): AppResult<DictationConfig> =
            configMutex.withLock {
                config?.let { return@withLock AppResult.Success(it) }
                safeApiCall(json) { api.getConfig() }
                    .map { it.toDomain() }
                    .also { if (it is AppResult.Success) config = it.data }
            }

        override suspend fun getRoadmap(): AppResult<DictationRoadmap> =
            safeApiCall(json) { api.getRoadmap() }.map { it.toDomain() }

        override suspend fun getExercises(
            level: Int,
            courseId: Int,
        ): AppResult<DictationExercises> =
            safeApiCall(json) { api.getExercises(level, courseId) }.map { it.toDomain() }

        override suspend fun getCourseVocab(courseId: Int): AppResult<List<DictationVocabWord>> =
            safeApiCall(json) { api.getCourseVocab(courseId) }
                .map { vocab -> vocab.words.map { it.toDomain() } }

        override suspend fun getSkeleton(
            itemId: Int,
            voice: String?,
            next: List<Int>,
        ): AppResult<DictationSkeleton> =
            safeApiCall(json) {
                api.getSkeleton(
                    itemId = itemId,
                    voice = voice?.takeIf { it.isNotBlank() },
                    next = next.take(MAX_PRERENDER).takeIf { it.isNotEmpty() }?.joinToString(","),
                )
            }.map { it.toDomain() }

        override suspend fun hint(
            itemId: Int,
            userText: String,
            mode: HintMode,
        ): AppResult<DictationHint> =
            safeApiCall(json) {
                api.hint(DictationHintRequest(itemId, userText.trim(), mode.apiValue))
            }.map { it.toDomain() }

        override suspend fun check(
            itemId: Int,
            userText: String,
            voice: String?,
            hintCount: Int,
            assisted: Boolean,
        ): AppResult<DictationCheck> =
            safeApiCall(json) {
                api.check(
                    DictationCheckRequest(
                        itemId = itemId,
                        userText = userText.trim(),
                        voice = voice?.takeIf { it.isNotBlank() },
                        hintCount = hintCount,
                        assisted = assisted,
                    ),
                )
            }.map { it.toDomain() }

        override suspend fun getLearnerState(): AppResult<DictationLearnerState> =
            safeApiCall(json) { api.getLearnerState() }.map { it.toDomain() }

        override suspend fun saveLearnerState(
            stars: Map<String, Int>,
            dailySeconds: Map<String, Int>,
            voice: String?,
        ): AppResult<Unit> =
            safeApiCall(json) {
                api.putLearnerState(
                    DictationLearnerStatePatch(
                        stars = stars.takeIf { it.isNotEmpty() },
                        dailySeconds = dailySeconds.takeIf { it.isNotEmpty() },
                        voice = voice,
                        voiceUpdatedAt = voice?.let { clock.nowMillis() },
                    ),
                )
            }.map { }
                .also { result ->
                    val isProgress = stars.isNotEmpty() || dailySeconds.isNotEmpty()
                    if (isProgress && result is AppResult.Success) _learnerStateSaved.tryEmit(Unit)
                }

        override fun audioUrl(
            itemId: Int,
            voice: String?,
        ): String {
            val query =
                voice
                    ?.takeIf { it.isNotBlank() }
                    ?.let { "?voice=" + URLEncoder.encode(it, Charsets.UTF_8.name()) }
                    .orEmpty()
            return "${baseUrl}content/api/v1/dictation/exercises/$itemId/audio$query"
        }

        companion object {
            /** Qualifier of the API base URL (ends with "/"), so tests can point it elsewhere. */
            const val API_BASE_URL = "dictationApiBaseUrl"

            /** The server pre-renders the audio of at most this many following sentences. */
            const val MAX_PRERENDER = 4
        }
    }
