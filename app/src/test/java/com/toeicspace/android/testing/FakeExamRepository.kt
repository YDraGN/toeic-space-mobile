package com.toeicspace.android.testing

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.exam.domain.ActiveSetAttempt
import com.toeicspace.android.feature.exam.domain.ActiveTestAttempt
import com.toeicspace.android.feature.exam.domain.AnswerOption
import com.toeicspace.android.feature.exam.domain.Attempt
import com.toeicspace.android.feature.exam.domain.AttemptMode
import com.toeicspace.android.feature.exam.domain.AttemptPage
import com.toeicspace.android.feature.exam.domain.AttemptResult
import com.toeicspace.android.feature.exam.domain.AttemptScore
import com.toeicspace.android.feature.exam.domain.AttemptStatus
import com.toeicspace.android.feature.exam.domain.ExamRepository
import com.toeicspace.android.feature.exam.domain.PracticeSelection
import com.toeicspace.android.feature.exam.domain.PracticeSet
import com.toeicspace.android.feature.exam.domain.PracticeSetKind
import com.toeicspace.android.feature.exam.domain.PracticeStats
import com.toeicspace.android.feature.exam.domain.RetakeScope
import com.toeicspace.android.feature.exam.domain.Reveal
import com.toeicspace.android.feature.exam.domain.SavedAnswer
import com.toeicspace.android.feature.exam.domain.SetProgress
import com.toeicspace.android.feature.exam.domain.TestProgress
import com.toeicspace.android.feature.exam.domain.ToeicParts
import com.toeicspace.android.feature.exam.domain.ToeicTest
import com.toeicspace.android.feature.exam.domain.ToeicTestDetail
import com.toeicspace.android.feature.exam.domain.testAttempt

/** In-memory [ExamRepository]: each call answers from a settable result and is recorded. */
class FakeExamRepository : ExamRepository {
    var tests: AppResult<List<ToeicTest>> =
        AppResult.Success(listOf(ToeicTest("t1", "T-01", "Test 1", null, "ETS", 2026, 200, 120)))
    var sets: AppResult<List<PracticeSet>> =
        AppResult.Success(
            listOf(
                PracticeSet(
                    "s1",
                    "P5-1",
                    "Part 5",
                    null,
                    PracticeSetKind.LEVEL,
                    5,
                    1,
                    450,
                    10,
                    0,
                    20,
                ),
            ),
        )
    var testsProgress: AppResult<Map<String, TestProgress>> = AppResult.Success(emptyMap())
    var setsProgress: AppResult<Map<String, SetProgress>> = AppResult.Success(emptyMap())
    var stats: AppResult<PracticeStats> =
        AppResult.Success(
            PracticeStats(0, 1, 0, 0.0, emptyList(), emptyList()),
        )
    var activeTest: AppResult<ActiveTestAttempt> =
        AppResult.Success(
            ActiveTestAttempt(null, null, emptyList(), 0, 0),
        )
    var activeSet: AppResult<ActiveSetAttempt> = AppResult.Success(ActiveSetAttempt(1, null))
    var attempt: AppResult<Attempt> = AppResult.Success(testAttempt())
    var review: AppResult<Attempt> =
        AppResult.Success(
            testAttempt().copy(status = AttemptStatus.COMPLETED),
        )
    var resume: AppResult<Attempt>? = null
    var started: AppResult<Attempt> = AppResult.Success(testAttempt().copy(id = "new"))

    /** Results for the next set-attempt starts, in order (then [started]). */
    val setStartQueue = ArrayDeque<AppResult<Attempt>>()

    /** Results for the next saves, in order; when empty a save succeeds with revision + 1. */
    val saveQueue = ArrayDeque<AppResult<SavedAnswer>>()
    var flag: AppResult<Boolean>? = null
    var check: AppResult<Reveal> = AppResult.Success(Reveal())
    var submit: AppResult<AttemptResult> = AppResult.Success(result())
    var result: AppResult<AttemptResult> = AppResult.Success(result())
    var history: AppResult<AttemptPage> = AppResult.Success(AttemptPage(emptyList(), 1, false))

    val calls = mutableListOf<String>()
    val saves = mutableListOf<SaveCall>()
    val testStarts = mutableListOf<TestStart>()
    val setStarts = mutableListOf<SetStart>()
    val retakes = mutableListOf<RetakeScope>()
    val checks = mutableListOf<List<String>>()
    val historyPages = mutableListOf<Int>()

    data class SaveCall(
        val questionId: String,
        val answer: AnswerOption,
        val expectedRevision: Long,
        val timeSpentSeconds: Int?,
    )

    data class TestStart(
        val mode: AttemptMode,
        val parts: List<Int>?,
        val restart: Boolean,
    )

    data class SetStart(
        val generation: Long,
        val selection: PracticeSelection,
        val count: Int?,
        val restart: Boolean,
    )

    override suspend fun getTests() = tests.also { calls += "tests" }

    override suspend fun getTest(testId: String): AppResult<ToeicTestDetail> =
        when (val t = tests) {
            is AppResult.Success ->
                t.data
                    .firstOrNull {
                        it.id == testId
                    }?.let { AppResult.Success(ToeicTestDetail(it, ToeicParts.FULL_TEST_COUNTS)) }
                    ?: AppResult.Failure(AppError.Server("NOT_FOUND", 404))
            is AppResult.Failure -> t
        }

    override suspend fun getPracticeSets(part: Int?) = sets.also { calls += "sets:$part" }

    override suspend fun getPracticeSet(setId: String): AppResult<PracticeSet> =
        when (val s = sets) {
            is AppResult.Success ->
                s.data.firstOrNull { it.id == setId }?.let { AppResult.Success(it) }
                    ?: AppResult.Failure(AppError.Unknown)
            is AppResult.Failure -> s
        }

    override suspend fun getTestsProgress() = testsProgress.also { calls += "testsProgress" }

    override suspend fun getSetsProgress(part: Int?) = setsProgress.also { calls += "setsProgress" }

    override suspend fun getStats() = stats.also { calls += "stats" }

    override suspend fun getActiveTestAttempt(testId: String) = activeTest

    override suspend fun getActiveSetAttempt(setId: String) =
        activeSet.also { calls += "activeSet" }

    override suspend fun startTestAttempt(
        testId: String,
        mode: AttemptMode,
        parts: List<Int>?,
        restart: Boolean,
    ): AppResult<Attempt> {
        testStarts += TestStart(mode, parts, restart)
        return started
    }

    override suspend fun startSetAttempt(
        setId: String,
        expectedGeneration: Long,
        selection: PracticeSelection,
        count: Int?,
        restart: Boolean,
    ): AppResult<Attempt> {
        setStarts += SetStart(expectedGeneration, selection, count, restart)
        return setStartQueue.removeFirstOrNull() ?: started
    }

    override suspend fun getAttempt(attemptId: String) = attempt.also { calls += "get" }

    override suspend fun resumeAttempt(attemptId: String) =
        (resume ?: attempt).also {
            calls +=
                "resume"
        }

    override suspend fun saveAnswer(
        attemptId: String,
        questionId: String,
        answer: AnswerOption,
        expectedRevision: Long,
        mutationId: String,
        timeSpentSeconds: Int?,
    ): AppResult<SavedAnswer> {
        saves += SaveCall(questionId, answer, expectedRevision, timeSpentSeconds)
        return saveQueue.removeFirstOrNull()
            ?: AppResult.Success(SavedAnswer(questionId, answer, expectedRevision + 1))
    }

    override suspend fun setFlag(
        attemptId: String,
        questionId: String,
        flagged: Boolean,
    ) = flag ?: AppResult.Success(flagged)

    override suspend fun checkAnswers(
        attemptId: String,
        questionIds: List<String>,
    ): AppResult<Reveal> {
        checks += questionIds
        return check
    }

    override suspend fun submitAttempt(attemptId: String) = submit.also { calls += "submit" }

    override suspend fun getResult(attemptId: String) = result

    override suspend fun getReview(attemptId: String) = review.also { calls += "review" }

    override suspend fun retakeAttempt(
        attemptId: String,
        scope: RetakeScope,
    ): AppResult<Attempt> {
        retakes += scope
        return started
    }

    override suspend fun getHistory(
        page: Int,
        mode: AttemptMode?,
        status: AttemptStatus?,
    ): AppResult<AttemptPage> {
        historyPages += page
        return history
    }

    companion object {
        fun result(
            mode: AttemptMode = AttemptMode.FULL_TEST,
            correct: Int = 150,
            answered: Int = 190,
        ) = AttemptResult(
            attemptId = "a1",
            mode = mode,
            title = "Test 1",
            source = testAttempt().source,
            parts = ToeicParts.ALL,
            durationSeconds = 6000,
            score = AttemptScore(200, answered, correct, 80, 100, 70, 100, 400, 350, 750, null),
            byPart = emptyList(),
            answers = emptyList(),
        )
    }
}

/** [com.toeicspace.android.feature.exam.presentation.player.ExamAudio] that records calls. */
class FakeExamAudio : com.toeicspace.android.feature.exam.presentation.player.ExamAudio {
    private val _state =
        kotlinx.coroutines.flow.MutableStateFlow(
            com.toeicspace.android.feature.exam.presentation.player
                .AudioState(),
        )
    override val state = _state
    val loads = mutableListOf<Pair<String?, Boolean>>()
    var paused = 0
    var released = false

    override fun load(
        url: String?,
        autoPlay: Boolean,
    ) {
        loads += url to autoPlay
    }

    override fun togglePlay() = Unit

    override fun seekBy(deltaMs: Long) = Unit

    override fun seekTo(positionMs: Long) = Unit

    override fun setSpeed(speed: Float) = Unit

    override fun pause() {
        paused++
    }

    override fun release() {
        released = true
    }
}
