package com.toeicspace.android.feature.grammar.data.repository

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.map
import com.toeicspace.android.core.di.ApplicationScope
import com.toeicspace.android.core.network.safeApiCall
import com.toeicspace.android.feature.grammar.data.local.GrammarLocalStore
import com.toeicspace.android.feature.grammar.data.local.GuestGrammarSnapshot
import com.toeicspace.android.feature.grammar.data.remote.AnswerRequest
import com.toeicspace.android.feature.grammar.data.remote.CompletePartRequest
import com.toeicspace.android.feature.grammar.data.remote.GrammarApiService
import com.toeicspace.android.feature.grammar.data.remote.KnownWordRequest
import com.toeicspace.android.feature.grammar.data.remote.PositionRequest
import com.toeicspace.android.feature.grammar.data.remote.RetryRequest
import com.toeicspace.android.feature.grammar.data.remote.RevealRequest
import com.toeicspace.android.feature.grammar.data.remote.SubmitStageRequest
import com.toeicspace.android.feature.grammar.data.remote.SubmitTopicRequest
import com.toeicspace.android.feature.grammar.data.remote.TopicPayloadDto
import com.toeicspace.android.feature.grammar.data.remote.toDomain
import com.toeicspace.android.feature.grammar.domain.AnswerResult
import com.toeicspace.android.feature.grammar.domain.AttemptResult
import com.toeicspace.android.feature.grammar.domain.Fetched
import com.toeicspace.android.feature.grammar.domain.GrammarProgress
import com.toeicspace.android.feature.grammar.domain.GrammarRepository
import com.toeicspace.android.feature.grammar.domain.GrammarRules
import com.toeicspace.android.feature.grammar.domain.GrammarStageTest
import com.toeicspace.android.feature.grammar.domain.GrammarTopicContent
import com.toeicspace.android.feature.grammar.domain.LessonPart
import com.toeicspace.android.feature.grammar.domain.LessonProgress
import com.toeicspace.android.feature.grammar.domain.MistakeGroup
import com.toeicspace.android.feature.grammar.domain.Reveal
import com.toeicspace.android.feature.grammar.domain.StudyPosition
import com.toeicspace.android.feature.grammar.domain.TrapStat
import com.toeicspace.android.feature.grammar.domain.topicKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import javax.inject.Inject

/** True for failures where the copy saved on the device is worth showing instead of an error. */
internal val AppError.isConnectivity: Boolean
    get() = this == AppError.Network || this == AppError.ServerUnreachable

/**
 * One instance for the app, so every grammar screen sees the same [progress]. Signed in, the
 * server's lesson replaces the optimistic copy after each action and the whole table is fetched
 * again shortly after a burst of answers (review count, stage locks), as the web store does.
 */
internal class GrammarRepositoryImpl
    @Inject
    constructor(
        private val api: GrammarApiService,
        private val store: GrammarLocalStore,
        private val json: Json,
        @ApplicationScope private val scope: CoroutineScope,
    ) : GrammarRepository {
        private val _progress = MutableStateFlow(GrammarProgress())
        override val progress: StateFlow<GrammarProgress> = _progress.asStateFlow()

        private var resyncJob: Job? = null

        override suspend fun refreshProgress(signedIn: Boolean): AppResult<Unit> {
            if (!signedIn) {
                val guest = readGuest()
                _progress.value =
                    GrammarRules.recompute(
                        GrammarProgress(
                            isLoaded = true,
                            isSignedIn = false,
                            current = guest.current,
                            lessons = guest.lessons,
                        ),
                    )
                return AppResult.Success(Unit)
            }
            val result = safeApiCall(json) { api.getProgress() }
            when (result) {
                is AppResult.Success -> _progress.value = result.data.toDomain()
                is AppResult.Failure ->
                    _progress.update {
                        // Keep what a signed-in learner already had; drop a guest's copy.
                        val base = if (it.isSignedIn) it else GrammarProgress()
                        GrammarRules.recompute(base.copy(isLoaded = true, isSignedIn = true))
                    }
            }
            return result.map { }
        }

        override suspend fun getTopic(number: Int): AppResult<Fetched<GrammarTopicContent>> {
            val key = topicKey(number)
            return when (val result = safeApiCall(json) { api.getTopic(key) }) {
                is AppResult.Success -> {
                    store.write(
                        TOPIC_PREFIX + key,
                        json.encodeToString(TopicPayloadDto.serializer(), result.data),
                    )
                    AppResult.Success(Fetched(result.data.toDomain()))
                }
                is AppResult.Failure -> {
                    val saved = if (result.error.isConnectivity) readTopic(key) else null
                    if (saved !=
                        null
                    ) {
                        AppResult.Success(Fetched(saved.toDomain(), fromCache = true))
                    } else {
                        result
                    }
                }
            }
        }

        override suspend fun getStageTest(stage: String): AppResult<GrammarStageTest> =
            safeApiCall(json) { api.getStageTest(stage) }.map { it.toDomain() }

        override suspend fun submitTopicBlock(
            topic: Int,
            blockKey: String,
            answers: Map<String, JsonElement>,
        ): AppResult<AttemptResult> {
            val result =
                safeApiCall(json) {
                    api.submitTopic(topicKey(topic), SubmitTopicRequest(blockKey, answers))
                }.map { it.toDomain() }
            if (result is AppResult.Success) recordTopicAttempt(topic, blockKey, result.data)
            return result
        }

        private suspend fun recordTopicAttempt(
            topic: Int,
            blockKey: String,
            attempt: AttemptResult,
        ) {
            val lesson = attempt.lesson
            if (lesson != null) {
                putLesson(topic, lesson)
                scheduleResync()
                return
            }
            // Guests are graded but nothing is stored, so the device keeps their best scores.
            if (attempt.saved || _progress.value.isSignedIn) return
            val next =
                GrammarRules.guestLessonAfter(
                    previous = _progress.value.lesson(topic),
                    blockKey = blockKey,
                    score = attempt.score,
                    total = attempt.total,
                    passMark = attempt.passMark,
                )
            putLesson(topic, next)
            writeGuest()
        }

        override suspend fun submitStageTest(
            stage: String,
            answers: Map<String, JsonElement>,
        ): AppResult<AttemptResult> {
            val result =
                safeApiCall(
                    json,
                ) { api.submitStage(stage, SubmitStageRequest(answers)) }.map { it.toDomain() }
            if (result is AppResult.Success) {
                result.data.stage?.let { status ->
                    _progress.update {
                        it.copy(
                            stages =
                                it.stages + (stage to status),
                        )
                    }
                }
                scheduleResync()
            }
            return result
        }

        override suspend fun retryAnswer(
            attemptId: String,
            questionId: String,
            value: JsonElement,
        ): AppResult<AnswerResult> =
            safeApiCall(json) { api.retryAnswer(attemptId, RetryRequest(questionId, value)) }
                .map { it.toDomain() }
                .also { if (it is AppResult.Success && it.data.saved) scheduleResync() }

        override suspend fun revealInAttempt(
            attemptId: String,
            questionId: String,
        ): AppResult<Reveal> =
            safeApiCall(json) {
                api.revealInAttempt(attemptId, RevealRequest(questionId))
            }.map { it.toDomain() }

        override suspend fun answerQuestion(
            questionId: String,
            value: JsonElement,
        ): AppResult<AnswerResult> =
            safeApiCall(json) { api.answerQuestion(questionId, AnswerRequest(value)) }
                .map { it.toDomain() }
                .also { if (it is AppResult.Success && it.data.saved) scheduleResync() }

        override suspend fun revealQuestion(questionId: String): AppResult<Reveal> =
            safeApiCall(
                json,
            ) { api.revealQuestion(questionId, JsonObject(emptyMap())) }.map { it.toDomain() }

        override suspend fun confirmPart(
            topic: Int,
            part: LessonPart,
        ): AppResult<Unit> {
            val previous = _progress.value.lesson(topic) ?: LessonProgress()
            if (previous.isDone(part) ||
                part == LessonPart.EXERCISES
            ) {
                return AppResult.Success(Unit)
            }
            val optimistic =
                when (part) {
                    LessonPart.THEORY -> previous.copy(theoryDone = true)
                    else -> previous.copy(vocabDone = true)
                }.withCompletion()
            putLesson(topic, optimistic)
            if (!_progress.value.isSignedIn) {
                writeGuest()
                return AppResult.Success(Unit)
            }
            val result =
                safeApiCall(json) {
                    api.completePart(topicKey(topic), CompletePartRequest(part.apiValue))
                }
            when (result) {
                is AppResult.Success -> {
                    putLesson(topic, result.data.lesson.toDomain())
                    scheduleResync()
                }
                is AppResult.Failure -> putLesson(topic, previous)
            }
            return result.map { }
        }

        override suspend fun rememberPosition(
            topic: Int,
            part: LessonPart,
        ) {
            val position = StudyPosition(topicKey(topic), part.apiValue)
            if (_progress.value.current == position) return
            _progress.update { it.copy(current = position) }
            if (!_progress.value.isSignedIn) {
                writeGuest()
                return
            }
            // Best effort: the roadmap still works from the copy kept here.
            safeApiCall(json) { api.savePosition(PositionRequest(position.topic, position.part)) }
        }

        override suspend fun getMistakes(): AppResult<List<MistakeGroup>> =
            safeApiCall(json) { api.getMistakes() }.map { list -> list.map { it.toDomain() } }

        override suspend fun getTraps(): AppResult<List<TrapStat>> =
            safeApiCall(json) { api.getTraps() }.map { list -> list.map { it.toDomain() } }

        override suspend fun getKnownWords(topic: Int): AppResult<Set<String>> =
            safeApiCall(json) { api.getKnownWords(topicKey(topic)) }.map { it.toSet() }

        override suspend fun setKnownWord(
            topic: Int,
            word: String,
            known: Boolean,
        ): AppResult<Unit> =
            safeApiCall(json) {
                api.setKnownWord(KnownWordRequest(topicKey(topic), word, known))
            }

        private fun putLesson(
            topic: Int,
            lesson: LessonProgress,
        ) {
            _progress.update {
                GrammarRules.recompute(
                    it.copy(
                        lessons =
                            it.lessons + (topicKey(topic) to lesson),
                    ),
                )
            }
        }

        /** Fetches the whole table again once a burst of answers is over (review count, stages). */
        private fun scheduleResync() {
            if (!_progress.value.isSignedIn) return
            resyncJob?.cancel()
            resyncJob =
                scope.launch {
                    delay(RESYNC_DELAY_MS)
                    val result = safeApiCall(json) { api.getProgress() }
                    if (result is AppResult.Success && _progress.value.isSignedIn) {
                        val fresh = result.data.toDomain()
                        _progress.update { fresh.copy(current = it.current ?: fresh.current) }
                    }
                }
        }

        private suspend fun readGuest(): GuestGrammarSnapshot =
            store.read(KEY_GUEST)?.let {
                decodeOrNull { json.decodeFromString(GuestGrammarSnapshot.serializer(), it) }
            }
                ?: GuestGrammarSnapshot()

        private suspend fun writeGuest() {
            val state = _progress.value
            if (state.isSignedIn) return
            store.write(
                KEY_GUEST,
                json.encodeToString(
                    GuestGrammarSnapshot.serializer(),
                    GuestGrammarSnapshot(state.lessons, state.current),
                ),
            )
        }

        private suspend fun readTopic(key: String): TopicPayloadDto? =
            store.read(TOPIC_PREFIX + key)?.let {
                decodeOrNull { json.decodeFromString(TopicPayloadDto.serializer(), it) }
            }

        /** A value saved by an older app version may no longer fit; it then reads as missing. */
        private inline fun <T> decodeOrNull(block: () -> T): T? =
            try {
                block()
            } catch (_: SerializationException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }

        private companion object {
            const val KEY_GUEST = "guest_progress"
            const val TOPIC_PREFIX = "topic_"
            const val RESYNC_DELAY_MS = 1_500L
        }
    }
