package com.toeicspace.android.feature.grammar.domain

import kotlinx.serialization.Serializable

/*
 * Learner progress on the roadmap. Signed in, it comes from `GET me/progress`; a guest keeps the
 * same shape on the device (stage tests stay locked), as the web keeps it in localStorage.
 */

@Serializable
data class ScorePair(
    val correct: Int,
    val total: Int,
)

/** [correct] is null when the unit was never submitted, which is not the same as 0 points. */
@Serializable
data class UnitScore(
    val correct: Int?,
    val total: Int,
)

@Serializable
data class LessonProgress(
    val theoryDone: Boolean = false,
    val vocabDone: Boolean = false,
    val quickCheck: ScorePair? = null,
    /** Quick check best per unit number ("1", "2"…). */
    val quickCheckUnits: Map<String, UnitScore> = emptyMap(),
    val miniTest: ScorePair? = null,
    val miniTestPassed: Boolean = false,
    val passMark: Int? = null,
    /** Theory and words confirmed and the mini test passed; kept once reached. */
    val completed: Boolean = false,
) {
    /** A part confirmed or a block submitted, 0 points included. */
    val isStarted: Boolean
        get() = theoryDone || vocabDone || miniTestPassed || quickCheck != null || miniTest != null

    /** Parts done out of three: theory, words, mini test passed. */
    val partsDone: Int
        get() = listOf(theoryDone, vocabDone, miniTestPassed).count { it }

    fun isDone(part: LessonPart): Boolean =
        when (part) {
            LessonPart.THEORY -> theoryDone
            LessonPart.VOCAB -> vocabDone
            LessonPart.EXERCISES -> miniTestPassed
        }

    /** Same rule as the server: completion needs all three parts and is never taken back. */
    fun withCompletion(): LessonProgress =
        copy(completed = completed || (theoryDone && vocabDone && miniTestPassed))
}

data class StageProgress(
    val unlocked: Boolean = false,
    val best: Int? = null,
    val passed: Boolean = false,
    val total: Int = 0,
    val passMark: Int? = null,
    /** Topics of the stage completed, needed to unlock the test, and in the stage. */
    val completedTopics: Int = 0,
    val requiredTopics: Int = 0,
    val topicCount: Int = 0,
)

@Serializable
data class StudyPosition(
    /** "04". */
    val topic: String,
    val part: String,
    val anchor: String = "",
) {
    val topicNumber: Int? get() = topic.toIntOrNull()
    val lessonPart: LessonPart get() = LessonPart.fromApi(part)
}

data class GrammarProgress(
    /** False until the first load for the current session finished. */
    val isLoaded: Boolean = false,
    val isSignedIn: Boolean = false,
    val completedTopics: Int = 0,
    /** Questions in the mistake book. */
    val reviewCount: Int = 0,
    val progressPercent: Int = 0,
    val current: StudyPosition? = null,
    /** Keyed by topic, "04". */
    val lessons: Map<String, LessonProgress> = emptyMap(),
    /** Keyed by stage, "01". */
    val stages: Map<String, StageProgress> = emptyMap(),
) {
    fun lesson(topic: Int): LessonProgress? = lessons[topicKey(topic)]

    fun stage(number: String): StageProgress =
        stages[number] ?: GrammarRules.stageOf(number, lessons)
}

/** The server's roadmap rules (toeic-space-be GrammarUnlockRules), for progress kept on the device. */
object GrammarRules {
    private const val UNLOCK_NUMERATOR = 4
    private const val UNLOCK_DENOMINATOR = 5
    private const val PARTS_PER_TOPIC = 3
    private const val PERCENT = 100

    /** Topics needed to unlock a stage test: 80% rounded up (9 topics → 8). */
    fun requiredTopics(topicCount: Int): Int =
        (topicCount * UNLOCK_NUMERATOR + UNLOCK_DENOMINATOR - 1) / UNLOCK_DENOMINATOR

    /** Stage status from the lessons alone. Guests never unlock a stage test. */
    fun stageOf(
        number: String,
        lessons: Map<String, LessonProgress>,
        signedIn: Boolean = false,
        previous: StageProgress? = null,
    ): StageProgress {
        val topics = GrammarCurriculum.stage(number)?.topics.orEmpty()
        val done = topics.count { lessons[it.key]?.completed == true }
        return StageProgress(
            unlocked = signedIn && done * UNLOCK_DENOMINATOR >= topics.size * UNLOCK_NUMERATOR,
            best = previous?.best,
            passed = previous?.passed ?: false,
            total = previous?.total ?: 0,
            passMark = previous?.passMark,
            completedTopics = done,
            requiredTopics = requiredTopics(topics.size),
            topicCount = topics.size,
        )
    }

    /** Stats and stage locks recomputed from the lessons, as the server would. */
    fun recompute(progress: GrammarProgress): GrammarProgress {
        val lessons = progress.lessons
        val partsDone = lessons.values.sumOf { it.partsDone }
        return progress.copy(
            completedTopics = lessons.values.count { it.completed },
            progressPercent =
                partsDone * PERCENT / (GrammarCurriculum.topicCount * PARTS_PER_TOPIC),
            stages =
                GrammarCurriculum.stages.associate { stage ->
                    stage.number to
                        stageOf(
                            stage.number,
                            lessons,
                            progress.isSignedIn,
                            progress.stages[stage.number],
                        )
                },
        )
    }

    /** A guest's lesson after submitting a block: best scores kept, as the server keeps them. */
    fun guestLessonAfter(
        previous: LessonProgress?,
        blockKey: String,
        score: Int,
        total: Int,
        passMark: Int?,
    ): LessonProgress {
        val prev = previous ?: LessonProgress()
        val next =
            if (blockKey == GrammarBlock.MINI_TEST) {
                val best = maxOf(prev.miniTest?.correct ?: 0, score)
                prev.copy(
                    miniTest = ScorePair(best, total),
                    passMark = passMark,
                    miniTestPassed = prev.miniTestPassed || (passMark != null && best >= passMark),
                )
            } else {
                val unit = blockKey.removePrefix(GrammarBlock.QUICK_CHECK_PREFIX)
                val units =
                    prev.quickCheckUnits +
                        (
                            unit to
                                UnitScore(
                                    maxOf(prev.quickCheckUnits[unit]?.correct ?: 0, score),
                                    total,
                                )
                        )
                prev.copy(
                    quickCheckUnits = units,
                    quickCheck =
                        ScorePair(
                            correct = units.values.sumOf { it.correct ?: 0 },
                            total = units.values.sumOf { it.total },
                        ),
                )
            }
        return next.withCompletion()
    }
}
