package com.toeicspace.android.feature.exam.domain

import kotlin.math.roundToInt

/** TOEIC facts and score helpers shared by every exam screen. Pure, so they are unit tested. */
object ToeicParts {
    val LISTENING: List<Int> = listOf(1, 2, 3, 4)
    val READING: List<Int> = listOf(5, 6, 7)
    val ALL: List<Int> = LISTENING + READING

    /** Questions of each part in a full test. */
    val FULL_TEST_COUNTS: Map<Int, Int> =
        mapOf(1 to 6, 2 to 25, 3 to 39, 4 to 30, 5 to 30, 6 to 16, 7 to 54)

    fun isListening(part: Int): Boolean = part in LISTENING

    /** Part 2 has three options; every other part has four. */
    fun optionsOf(part: Int): List<AnswerOption> =
        if (part == 2) {
            listOf(AnswerOption.A, AnswerOption.B, AnswerOption.C)
        } else {
            AnswerOption.entries
        }
}

/** Same conversion as the server (`ToeicScoreConversion`), used for previews and fallbacks. */
object ToeicScoreConversion {
    private const val MIN = 5
    private const val MAX = 495
    private const val LOW_RATIO = 0.05
    private const val HIGH_RATIO = 0.96
    private const val SPAN = 490.0
    private const val STEP = 5.0

    /** Scaled 5..495 section score of [correct] out of [total]. */
    fun section(
        correct: Int,
        total: Int,
    ): Int {
        if (total <= 0) return MIN
        val ratio = correct.toDouble() / total
        if (ratio <= LOW_RATIO) return MIN
        if (ratio >= HIGH_RATIO) return MAX
        // Math.rint rounds half to even, like the server (and Python's round).
        val scaled = Math.rint((ratio * SPAN + STEP) / STEP) * STEP
        return scaled.toInt().coerceIn(MIN, MAX)
    }

    /** CEFR band of a total score, with the server's thresholds. */
    fun cefr(totalScaled: Int): Cefr =
        when {
            totalScaled >= 905 -> Cefr("C2", "Thành thạo cao cấp")
            totalScaled >= 785 -> Cefr("C1", "Vững vàng cao cấp")
            totalScaled >= 605 -> Cefr("B2", "Trung cấp trên")
            totalScaled >= 405 -> Cefr("B1", "Trung cấp cơ bản")
            totalScaled >= 255 -> Cefr("A2", "Sơ cấp")
            else -> Cefr("A1", "Cơ bản")
        }
}

/** Score band of a result, which picks the mascot and the comment of the result page. */
enum class ScoreBand { EXCELLENT, GOOD, FAIR, KEEP_GOING }

fun scoreBandOf(score: AttemptScore): ScoreBand {
    val total = score.totalScaled
    if (total != null) {
        return when {
            total >= 785 -> ScoreBand.EXCELLENT
            total >= 605 -> ScoreBand.GOOD
            total >= 405 -> ScoreBand.FAIR
            else -> ScoreBand.KEEP_GOING
        }
    }
    val percent = percentOf(score.correct, score.questionCount)
    return when {
        percent >= 85 -> ScoreBand.EXCELLENT
        percent >= 65 -> ScoreBand.GOOD
        percent >= 45 -> ScoreBand.FAIR
        else -> ScoreBand.KEEP_GOING
    }
}

/** Server CEFR when sent, else the local band; null when the total is not scaled. */
fun AttemptScore.cefrOrFallback(): Cefr? = cefr ?: totalScaled?.let(ToeicScoreConversion::cefr)

/** Rounded 0..100, 0 when [total] is 0. */
fun percentOf(
    value: Int,
    total: Int,
): Int = if (total > 0) (value * 100.0 / total).roundToInt().coerceIn(0, 100) else 0

data class ScoreCounts(
    val correct: Int,
    val wrong: Int,
    val skipped: Int,
)

fun AttemptScore.counts(): ScoreCounts =
    ScoreCounts(
        correct = correct,
        wrong = (answered - correct).coerceAtLeast(0),
        skipped = (questionCount - answered).coerceAtLeast(0),
    )

/** "mm:ss", or "h:mm:ss" from one hour. Negative input counts as 0. */
fun formatClock(seconds: Long): String {
    val s = seconds.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    val mmss = "${two(m)}:${two(sec)}"
    return if (h > 0) "$h:$mmss" else mmss
}

private fun two(value: Long): String = value.toString().padStart(2, '0')

/** Seconds left before [Attempt.deadlineMillis] at device time [nowMillis], or null if untimed. */
fun Attempt.remainingSeconds(nowMillis: Long): Long? =
    deadlineMillis?.let { deadline ->
        ((deadline - (nowMillis + serverOffsetMillis)) / MILLIS_PER_SECOND).coerceAtLeast(0)
    }

private const val MILLIS_PER_SECOND = 1000
