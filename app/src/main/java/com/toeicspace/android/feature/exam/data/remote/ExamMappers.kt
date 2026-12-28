package com.toeicspace.android.feature.exam.data.remote

import com.toeicspace.android.feature.exam.domain.ActiveSetAttempt
import com.toeicspace.android.feature.exam.domain.ActiveTestAttempt
import com.toeicspace.android.feature.exam.domain.AnswerOption
import com.toeicspace.android.feature.exam.domain.AnswerResult
import com.toeicspace.android.feature.exam.domain.Attempt
import com.toeicspace.android.feature.exam.domain.AttemptMode
import com.toeicspace.android.feature.exam.domain.AttemptPage
import com.toeicspace.android.feature.exam.domain.AttemptPassage
import com.toeicspace.android.feature.exam.domain.AttemptQuestion
import com.toeicspace.android.feature.exam.domain.AttemptResult
import com.toeicspace.android.feature.exam.domain.AttemptScore
import com.toeicspace.android.feature.exam.domain.AttemptSource
import com.toeicspace.android.feature.exam.domain.AttemptSourceKind
import com.toeicspace.android.feature.exam.domain.AttemptStatus
import com.toeicspace.android.feature.exam.domain.AttemptSummary
import com.toeicspace.android.feature.exam.domain.Cefr
import com.toeicspace.android.feature.exam.domain.PartScore
import com.toeicspace.android.feature.exam.domain.PartStats
import com.toeicspace.android.feature.exam.domain.PassageReveal
import com.toeicspace.android.feature.exam.domain.PracticeSelection
import com.toeicspace.android.feature.exam.domain.PracticeSet
import com.toeicspace.android.feature.exam.domain.PracticeSetKind
import com.toeicspace.android.feature.exam.domain.PracticeStats
import com.toeicspace.android.feature.exam.domain.QuestionReveal
import com.toeicspace.android.feature.exam.domain.RetakeScope
import com.toeicspace.android.feature.exam.domain.Reveal
import com.toeicspace.android.feature.exam.domain.SavedAnswer
import com.toeicspace.android.feature.exam.domain.SetProgress
import com.toeicspace.android.feature.exam.domain.TestProgress
import com.toeicspace.android.feature.exam.domain.TestProgressStatus
import com.toeicspace.android.feature.exam.domain.ToeicTest
import com.toeicspace.android.feature.exam.domain.ToeicTestDetail
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

/** Resolves a relative media path (`/assessment/api/v1/practice-media/…`) against the API host. */
fun interface MediaUrlResolver {
    fun resolve(url: String?): String?
}

/** ISO date from .NET, with or without an offset (a missing one means UTC). */
internal fun parseInstantMillis(value: String?): Long? {
    if (value.isNullOrBlank()) return null
    return try {
        Instant.parse(value).toEpochMilli()
    } catch (_: DateTimeParseException) {
        try {
            LocalDateTime.parse(value).toInstant(ZoneOffset.UTC).toEpochMilli()
        } catch (_: DateTimeParseException) {
            null
        }
    }
}

internal fun String?.toAnswerOption(): AnswerOption? =
    AnswerOption.entries.firstOrNull {
        it.name ==
            this
    }

internal fun String?.toAttemptMode(): AttemptMode =
    if (this == "FullTest") AttemptMode.FULL_TEST else AttemptMode.PRACTICE

internal fun String?.toAttemptStatus(): AttemptStatus =
    when (this) {
        "Completed" -> AttemptStatus.COMPLETED
        "Abandoned" -> AttemptStatus.ABANDONED
        else -> AttemptStatus.IN_PROGRESS
    }

internal val AttemptMode.wire: String
    get() = if (this == AttemptMode.FULL_TEST) "FullTest" else "Practice"

internal val AttemptStatus.wire: String
    get() =
        when (this) {
            AttemptStatus.IN_PROGRESS -> "InProgress"
            AttemptStatus.COMPLETED -> "Completed"
            AttemptStatus.ABANDONED -> "Abandoned"
        }

internal val PracticeSelection.wire: String
    get() =
        when (this) {
            PracticeSelection.ALL -> "All"
            PracticeSelection.CONTINUE -> "Continue"
            PracticeSelection.RANDOM -> "Random"
            PracticeSelection.MISTAKES -> "Mistakes"
        }

internal val RetakeScope.wire: String
    get() = if (this == RetakeScope.WRONG) "Wrong" else "All"

/** "Part3" / "3" → 3; 0 when unknown. */
internal fun partNumberOf(value: String?): Int =
    value
        ?.filter(Char::isDigit)
        ?.toIntOrNull()
        ?.takeIf { it in 1..7 } ?: 0

internal fun TestDto.toDomain() =
    ToeicTest(
        id = id,
        code = code,
        title = title,
        description = description,
        category = category,
        year = year,
        totalQuestions = totalQuestions,
        durationMinutes = durationMinutes,
    )

internal fun TestDetailDto.toDomain() =
    ToeicTestDetail(
        test =
            ToeicTest(
                id = id,
                code = code,
                title = title,
                description = description,
                category = category,
                year = year,
                totalQuestions = totalQuestions,
                durationMinutes = durationMinutes,
            ),
        partCounts =
            parts
                .associate { partNumberOf(it.part) to it.questionCount }
                .filterKeys { it != 0 },
    )

internal fun PracticeSetDto.toDomain() =
    PracticeSet(
        id = id,
        code = code,
        title = title,
        description = description,
        kind =
            when (kind) {
                "Level" -> PracticeSetKind.LEVEL
                "PartDrill" -> PracticeSetKind.PART_DRILL
                else -> PracticeSetKind.TOPIC
            },
        part = partNumberOf(part),
        level = level,
        targetScore = targetScore,
        durationMinutes = durationMinutes,
        orderIndex = orderIndex,
        // The detail endpoint lists its items instead of a count.
        questionCount = if (questionCount > 0) questionCount else items?.size ?: 0,
    )

internal fun AttemptSourceDto.toDomain() =
    AttemptSource(
        kind =
            if (kind ==
                "PracticeSet"
            ) {
                AttemptSourceKind.PRACTICE_SET
            } else {
                AttemptSourceKind.TEST
            },
        id = id,
        code = code,
        title = title,
        part = part,
    )

internal fun RevealDto.toDomain() =
    Reveal(
        questions =
            questions.mapNotNull { row ->
                val correct = row.correctAnswer.toAnswerOption() ?: return@mapNotNull null
                QuestionReveal(
                    questionId = row.questionId,
                    correctAnswer = correct,
                    userAnswer = row.userAnswer.toAnswerOption(),
                    isCorrect = row.isCorrect,
                    explanation = row.explanation,
                    transcript = row.transcript,
                )
            },
        passages = passages.map { PassageReveal(it.id, it.content, it.translation) },
    )

internal fun AttemptDto.toDomain(
    media: MediaUrlResolver,
    nowMillis: Long,
): Attempt {
    val serverNowMillis = parseInstantMillis(serverNow)
    return Attempt(
        id = id,
        mode = mode.toAttemptMode(),
        status = status.toAttemptStatus(),
        title = title,
        source = source.toDomain(),
        parts = parts,
        deadlineMillis = parseInstantMillis(deadline),
        timeLimitSeconds = timeLimitSeconds,
        serverOffsetMillis = serverNowMillis?.let { it - nowMillis } ?: 0L,
        questions = questions.map { it.toDomain(media) },
        passages = passages.map { it.toDomain(media) },
        reveal = reveal.toDomain(),
    )
}

private fun AttemptQuestionDto.toDomain(media: MediaUrlResolver) =
    AttemptQuestion(
        id = id,
        sourceQuestionId = sourceQuestionId,
        passageId = passageId,
        part = part,
        orderIndex = orderIndex,
        questionNumber = questionNumber,
        questionText = questionText,
        options =
            buildMap {
                put(AnswerOption.A, optionA)
                put(AnswerOption.B, optionB)
                put(AnswerOption.C, optionC)
                optionD?.let { put(AnswerOption.D, it) }
            },
        audioUrl = media.resolve(audioUrl),
        imageUrl = resolveImages(imageUrl, media),
        userAnswer = userAnswer.toAnswerOption(),
        revision = revision,
        flagged = flagged,
        checked = checked,
        timeSpentSeconds = timeSpentSeconds,
    )

private fun AttemptPassageDto.toDomain(media: MediaUrlResolver) =
    AttemptPassage(
        id = id,
        part = part,
        passageType = passageType,
        title = title,
        content = content,
        audioUrl = media.resolve(audioUrl),
        imageUrl = resolveImages(imageUrl, media),
        orderIndex = orderIndex,
    )

private const val IMAGE_SPLIT = "<image_split>"

/** Resolves every page of an `<image_split>` list, keeping the separator. */
private fun resolveImages(
    value: String?,
    media: MediaUrlResolver,
): String? =
    value
        ?.split(Regex("<\\s*image_split\\s*/?\\s*>", RegexOption.IGNORE_CASE))
        ?.mapNotNull { media.resolve(it.trim().ifEmpty { null }) }
        ?.takeIf { it.isNotEmpty() }
        ?.joinToString(IMAGE_SPLIT)

internal fun SavedAnswerDto.toDomain() =
    SavedAnswer(questionId, userAnswer.toAnswerOption(), revision)

internal fun AttemptScoreDto.toDomain() =
    AttemptScore(
        questionCount = questionCount,
        answered = answered,
        correct = correct,
        listeningCorrect = listeningCorrect,
        listeningTotal = listeningTotal,
        readingCorrect = readingCorrect,
        readingTotal = readingTotal,
        listeningScaled = listeningScaled,
        readingScaled = readingScaled,
        totalScaled = totalScaled,
        cefr = cefr?.let { Cefr(it.level, it.title) },
    )

internal fun AttemptResultDto.toDomain() =
    AttemptResult(
        attemptId = attemptId,
        mode = mode.toAttemptMode(),
        title = title,
        source = source.toDomain(),
        parts = parts,
        durationSeconds = durationSeconds,
        score = score.toDomain(),
        byPart =
            byPart
                .map {
                    PartScore(
                        it.part,
                        it.total,
                        it.answered,
                        it.correct,
                    )
                }.sortedBy { it.part },
        answers =
            answers.mapNotNull { row ->
                val correct = row.correctAnswer.toAnswerOption() ?: return@mapNotNull null
                AnswerResult(
                    questionId = row.questionId,
                    questionNumber = row.questionNumber,
                    part = row.part,
                    orderIndex = row.orderIndex,
                    userAnswer = row.userAnswer.toAnswerOption(),
                    correctAnswer = correct,
                    isCorrect = row.isCorrect,
                )
            },
    )

internal fun AttemptSummaryDto.toDomain() =
    AttemptSummary(
        id = id,
        mode = mode.toAttemptMode(),
        status = status.toAttemptStatus(),
        title = title,
        source = source.toDomain(),
        parts = parts,
        startedAtMillis = parseInstantMillis(startTime) ?: 0L,
        durationSeconds = durationSeconds,
        questionCount = questionCount,
        answered = answered,
        correct = correct,
        listeningScaled = listeningScaled,
        readingScaled = readingScaled,
        totalScaled = totalScaled,
    )

internal fun PageDto<AttemptSummaryDto>.toDomain() =
    AttemptPage(items = items.map { it.toDomain() }, page = pageIndex, hasNextPage = hasNextPage)

internal fun TestProgressDto.toDomain() =
    TestProgress(
        testId = testId,
        status =
            when (status) {
                "InProgress" -> TestProgressStatus.IN_PROGRESS
                "Completed" -> TestProgressStatus.COMPLETED
                else -> TestProgressStatus.NOT_STARTED
            },
        activeAttemptId = activeAttemptId,
        activeMode = activeMode?.toAttemptMode(),
        answeredCount = answeredCount,
        totalQuestions = totalQuestions,
        completedCount = completedCount,
        bestTotalScaled = bestTotalScaled,
        lastCompletedAttemptId = lastCompletedAttemptId,
    )

internal fun SetProgressDto.toDomain() =
    SetProgress(
        setId = practiceSetId,
        totalQuestions = totalQuestions,
        answeredQuestions = answeredQuestions,
        correctQuestions = correctQuestions,
        wrongQuestions = wrongQuestions,
        activeAttemptId = activeAttemptId,
    )

internal fun PracticeStatsDto.toDomain() =
    PracticeStats(
        testsCompleted = testsCompleted,
        testsTotal = testsTotal,
        questionsAnswered = questionsAnswered,
        correctRate = correctRate.coerceIn(0.0, 1.0),
        byPart = byPart.map { PartStats(it.part, it.answered, it.correct) }.sortedBy { it.part },
        // Oldest first, as the server sends them.
        scoreTrend = scoreTrend.mapNotNull { it.totalScaled },
    )

internal fun ActiveTestAttemptDto.toDomain() =
    ActiveTestAttempt(
        attemptId = attemptId,
        mode = mode?.toAttemptMode(),
        parts = parts,
        answeredCount = answeredCount,
        totalQuestions = totalQuestions,
    )

internal fun ActiveSetAttemptDto.toDomain() = ActiveSetAttempt(generation, attemptId)
