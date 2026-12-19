package com.toeicspace.android.feature.grammar.domain

import com.toeicspace.android.core.common.AppResult
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.JsonElement

/**
 * The grammar roadmap (Content service, `content/api/v1/grammar`). Guests can read and practise:
 * they are graded but nothing is stored on the server, so their progress stays on the device.
 * Progress is shared by every grammar screen through [progress].
 */
interface GrammarRepository {
    /** Progress of the current session; every submit and confirmation updates it. */
    val progress: StateFlow<GrammarProgress>

    /** Loads progress for the session: `me/progress` when signed in, the device copy for a guest. */
    suspend fun refreshProgress(signedIn: Boolean): AppResult<Unit>

    /** A topic without answers; falls back to the copy saved on the device when offline. */
    suspend fun getTopic(number: Int): AppResult<Fetched<GrammarTopicContent>>

    /** A stage test without answers and the viewer's status (guests: locked). */
    suspend fun getStageTest(stage: String): AppResult<GrammarStageTest>

    /** Grades a topic block; signed in, the server keeps the score and the lesson is updated. */
    suspend fun submitTopicBlock(
        topic: Int,
        blockKey: String,
        answers: Map<String, JsonElement>,
    ): AppResult<AttemptResult>

    /** Grades a stage test (signed in and unlocked only). */
    suspend fun submitStageTest(
        stage: String,
        answers: Map<String, JsonElement>,
    ): AppResult<AttemptResult>

    /** Fixes one answer of an attempt in place; the score of the attempt never changes. */
    suspend fun retryAnswer(
        attemptId: String,
        questionId: String,
        value: JsonElement,
    ): AppResult<AnswerResult>

    suspend fun revealInAttempt(
        attemptId: String,
        questionId: String,
    ): AppResult<Reveal>

    /** One question outside an attempt (practice, mistake book). */
    suspend fun answerQuestion(
        questionId: String,
        value: JsonElement,
    ): AppResult<AnswerResult>

    suspend fun revealQuestion(questionId: String): AppResult<Reveal>

    /** "Tôi đã hiểu bài" / "Đã học qua các từ". */
    suspend fun confirmPart(
        topic: Int,
        part: LessonPart,
    ): AppResult<Unit>

    /** Where the learner is, so the roadmap can offer to continue there. */
    suspend fun rememberPosition(
        topic: Int,
        part: LessonPart,
    )

    /** Signed in: the mistake book, grouped by unit. */
    suspend fun getMistakes(): AppResult<List<MistakeGroup>>

    /** Signed in: the traps the learner falls into most. */
    suspend fun getTraps(): AppResult<List<TrapStat>>

    /** Signed in: words of a topic marked as known. */
    suspend fun getKnownWords(topic: Int): AppResult<Set<String>>

    suspend fun setKnownWord(
        topic: Int,
        word: String,
        known: Boolean,
    ): AppResult<Unit>
}
