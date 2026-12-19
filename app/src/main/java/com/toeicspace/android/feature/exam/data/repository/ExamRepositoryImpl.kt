package com.toeicspace.android.feature.exam.data.repository

import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.map
import com.toeicspace.android.core.network.safeApiCall
import com.toeicspace.android.feature.exam.data.remote.AttemptDto
import com.toeicspace.android.feature.exam.data.remote.CheckAnswersRequest
import com.toeicspace.android.feature.exam.data.remote.ExamApiService
import com.toeicspace.android.feature.exam.data.remote.MediaUrlResolver
import com.toeicspace.android.feature.exam.data.remote.RetakeRequest
import com.toeicspace.android.feature.exam.data.remote.SaveAnswerRequest
import com.toeicspace.android.feature.exam.data.remote.SetFlagRequest
import com.toeicspace.android.feature.exam.data.remote.StartSetAttemptRequest
import com.toeicspace.android.feature.exam.data.remote.StartTestAttemptRequest
import com.toeicspace.android.feature.exam.data.remote.toDomain
import com.toeicspace.android.feature.exam.data.remote.wire
import com.toeicspace.android.feature.exam.domain.ActiveSetAttempt
import com.toeicspace.android.feature.exam.domain.ActiveTestAttempt
import com.toeicspace.android.feature.exam.domain.AnswerOption
import com.toeicspace.android.feature.exam.domain.Attempt
import com.toeicspace.android.feature.exam.domain.AttemptMode
import com.toeicspace.android.feature.exam.domain.AttemptPage
import com.toeicspace.android.feature.exam.domain.AttemptResult
import com.toeicspace.android.feature.exam.domain.AttemptStatus
import com.toeicspace.android.feature.exam.domain.ExamRepository
import com.toeicspace.android.feature.exam.domain.PracticeSelection
import com.toeicspace.android.feature.exam.domain.PracticeSet
import com.toeicspace.android.feature.exam.domain.PracticeStats
import com.toeicspace.android.feature.exam.domain.RetakeScope
import com.toeicspace.android.feature.exam.domain.Reveal
import com.toeicspace.android.feature.exam.domain.SavedAnswer
import com.toeicspace.android.feature.exam.domain.SetProgress
import com.toeicspace.android.feature.exam.domain.TestProgress
import com.toeicspace.android.feature.exam.domain.ToeicTest
import com.toeicspace.android.feature.exam.domain.ToeicTestDetail
import com.toeicspace.android.feature.exam.domain.inDisplayOrder
import kotlinx.serialization.json.Json
import javax.inject.Inject

/** Network only: attempts are live server state, so nothing here is cached on the device. */
internal class ExamRepositoryImpl
    @Inject
    constructor(
        private val api: ExamApiService,
        private val json: Json,
        private val media: MediaUrlResolver,
        private val clock: ExamClock,
    ) : ExamRepository {
        override suspend fun getTests(): AppResult<List<ToeicTest>> =
            safeApiCall(json) { api.getTests() }.map { page -> page.items.map { it.toDomain() } }

        override suspend fun getTest(testId: String): AppResult<ToeicTestDetail> =
            safeApiCall(json) { api.getTest(testId) }.map { it.toDomain() }

        override suspend fun getPracticeSets(part: Int?): AppResult<List<PracticeSet>> =
            safeApiCall(json) { api.getPracticeSets(part = part?.let { "Part$it" }) }
                .map { page -> page.items.map { it.toDomain() }.inDisplayOrder() }

        override suspend fun getPracticeSet(setId: String): AppResult<PracticeSet> =
            safeApiCall(json) { api.getPracticeSet(setId) }.map { it.toDomain() }

        override suspend fun getTestsProgress(): AppResult<Map<String, TestProgress>> =
            safeApiCall(json) { api.getTestsProgress() }
                .map { rows -> rows.map { it.toDomain() }.associateBy { it.testId } }

        override suspend fun getSetsProgress(part: Int?): AppResult<Map<String, SetProgress>> =
            safeApiCall(json) { api.getSetsProgress(part) }
                .map { rows -> rows.map { it.toDomain() }.associateBy { it.setId } }

        override suspend fun getStats(): AppResult<PracticeStats> =
            safeApiCall(json) { api.getStats() }.map { it.toDomain() }

        override suspend fun getActiveTestAttempt(testId: String): AppResult<ActiveTestAttempt> =
            safeApiCall(json) { api.getActiveTestAttempt(testId) }.map { it.toDomain() }

        override suspend fun getActiveSetAttempt(setId: String): AppResult<ActiveSetAttempt> =
            safeApiCall(json) { api.getActiveSetAttempt(setId) }.map { it.toDomain() }

        override suspend fun startTestAttempt(
            testId: String,
            mode: AttemptMode,
            parts: List<Int>?,
            restart: Boolean,
        ): AppResult<Attempt> =
            attempt {
                api.startTestAttempt(
                    testId,
                    StartTestAttemptRequest(
                        mode = mode.wire,
                        parts = parts?.takeIf { mode == AttemptMode.PRACTICE }?.sorted(),
                        restart = restart,
                    ),
                )
            }

        override suspend fun startSetAttempt(
            setId: String,
            expectedGeneration: Long,
            selection: PracticeSelection,
            count: Int?,
            restart: Boolean,
        ): AppResult<Attempt> =
            attempt {
                api.startSetAttempt(
                    setId,
                    StartSetAttemptRequest(expectedGeneration, selection.wire, count, restart),
                )
            }

        override suspend fun getAttempt(attemptId: String): AppResult<Attempt> =
            attempt { api.getAttempt(attemptId) }

        override suspend fun resumeAttempt(attemptId: String): AppResult<Attempt> =
            attempt { api.resumeAttempt(attemptId) }

        override suspend fun saveAnswer(
            attemptId: String,
            questionId: String,
            answer: AnswerOption,
            expectedRevision: Long,
            mutationId: String,
            timeSpentSeconds: Int?,
        ): AppResult<SavedAnswer> =
            safeApiCall(json) {
                api.saveAnswer(
                    attemptId,
                    questionId,
                    SaveAnswerRequest(
                        answer = answer.name,
                        expectedRevision = expectedRevision,
                        mutationId = mutationId,
                        timeSpentSeconds =
                            timeSpentSeconds?.takeIf { it > 0 }?.coerceAtMost(MAX_TIME_SPENT),
                    ),
                )
            }.map { it.toDomain() }

        override suspend fun setFlag(
            attemptId: String,
            questionId: String,
            flagged: Boolean,
        ): AppResult<Boolean> =
            safeApiCall(json) { api.setFlag(attemptId, questionId, SetFlagRequest(flagged)) }
                .map { it.flagged }

        override suspend fun checkAnswers(
            attemptId: String,
            questionIds: List<String>,
        ): AppResult<Reveal> =
            safeApiCall(json) {
                api.checkAnswers(attemptId, CheckAnswersRequest(questionIds.take(MAX_CHECK)))
            }.map { it.toDomain() }

        override suspend fun submitAttempt(attemptId: String): AppResult<AttemptResult> =
            safeApiCall(json) { api.submitAttempt(attemptId) }.map { it.toDomain() }

        override suspend fun getResult(attemptId: String): AppResult<AttemptResult> =
            safeApiCall(json) { api.getResult(attemptId) }.map { it.toDomain() }

        override suspend fun getReview(attemptId: String): AppResult<Attempt> =
            attempt { api.getReview(attemptId) }

        override suspend fun retakeAttempt(
            attemptId: String,
            scope: RetakeScope,
        ): AppResult<Attempt> = attempt { api.retakeAttempt(attemptId, RetakeRequest(scope.wire)) }

        override suspend fun getHistory(
            page: Int,
            mode: AttemptMode?,
            status: AttemptStatus?,
        ): AppResult<AttemptPage> =
            safeApiCall(json) {
                api.getHistory(
                    page = page,
                    pageSize = ExamApiService.HISTORY_PAGE_SIZE,
                    mode = mode?.wire,
                    status = status?.wire,
                )
            }.map { it.toDomain() }

        private suspend fun attempt(call: suspend () -> AttemptDto): AppResult<Attempt> =
            safeApiCall(json, call).map { it.toDomain(media, clock.nowMillis()) }

        private companion object {
            /** Server limits of `timeSpentSeconds` and of one `check` call. */
            const val MAX_TIME_SPENT = 3600
            const val MAX_CHECK = 60
        }
    }

/** Device clock, injectable so the server offset can be tested. */
fun interface ExamClock {
    fun nowMillis(): Long
}
