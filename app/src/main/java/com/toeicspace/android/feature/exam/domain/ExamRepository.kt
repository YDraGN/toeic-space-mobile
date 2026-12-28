package com.toeicspace.android.feature.exam.domain

import com.toeicspace.android.core.common.AppResult

/**
 * Assessment endpoints of the practice and mock exam flow. Catalogues are public; everything about
 * attempts and progress needs a signed-in learner (role User).
 */
interface ExamRepository {
    suspend fun getTests(): AppResult<List<ToeicTest>>

    suspend fun getTest(testId: String): AppResult<ToeicTestDetail>

    /** Published sets of one part, or of every part when [part] is null. */
    suspend fun getPracticeSets(part: Int? = null): AppResult<List<PracticeSet>>

    suspend fun getPracticeSet(setId: String): AppResult<PracticeSet>

    suspend fun getTestsProgress(): AppResult<Map<String, TestProgress>>

    suspend fun getSetsProgress(part: Int? = null): AppResult<Map<String, SetProgress>>

    suspend fun getStats(): AppResult<PracticeStats>

    suspend fun getActiveTestAttempt(testId: String): AppResult<ActiveTestAttempt>

    suspend fun getActiveSetAttempt(setId: String): AppResult<ActiveSetAttempt>

    /** Returns the in-progress attempt of the test unless [restart]. */
    suspend fun startTestAttempt(
        testId: String,
        mode: AttemptMode,
        parts: List<Int>? = null,
        restart: Boolean = false,
    ): AppResult<Attempt>

    suspend fun startSetAttempt(
        setId: String,
        expectedGeneration: Long,
        selection: PracticeSelection,
        count: Int? = null,
        restart: Boolean = false,
    ): AppResult<Attempt>

    suspend fun getAttempt(attemptId: String): AppResult<Attempt>

    /** In-progress attempts: refreshes the last activity and returns the attempt. */
    suspend fun resumeAttempt(attemptId: String): AppResult<Attempt>

    suspend fun saveAnswer(
        attemptId: String,
        questionId: String,
        answer: AnswerOption,
        expectedRevision: Long,
        mutationId: String,
        timeSpentSeconds: Int? = null,
    ): AppResult<SavedAnswer>

    suspend fun setFlag(
        attemptId: String,
        questionId: String,
        flagged: Boolean,
    ): AppResult<Boolean>

    /** Practice only: grades and locks the questions and returns their reveal. */
    suspend fun checkAnswers(
        attemptId: String,
        questionIds: List<String>,
    ): AppResult<Reveal>

    suspend fun submitAttempt(attemptId: String): AppResult<AttemptResult>

    suspend fun getResult(attemptId: String): AppResult<AttemptResult>

    /** Completed attempts: every question revealed. */
    suspend fun getReview(attemptId: String): AppResult<Attempt>

    suspend fun retakeAttempt(
        attemptId: String,
        scope: RetakeScope,
    ): AppResult<Attempt>

    suspend fun getHistory(
        page: Int,
        mode: AttemptMode? = null,
        status: AttemptStatus? = null,
    ): AppResult<AttemptPage>
}
