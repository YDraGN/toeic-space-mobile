package com.toeicspace.android.feature.exam.data.remote

import kotlinx.serialization.Serializable

/*
 * Assessment DTOs (camelCase, enums as strings, parts as integers in attempt DTOs and as
 * "Part1".."Part7" in practice-set DTOs). Enums stay strings here and are mapped leniently in
 * ExamMappers.kt, so a new server value never breaks decoding.
 */

@Serializable
data class PageDto<T>(
    val items: List<T> = emptyList(),
    val pageIndex: Int = 1,
    val totalCount: Int = 0,
    val hasNextPage: Boolean = false,
)

@Serializable
data class TestDto(
    val id: String,
    val code: String = "",
    val title: String = "",
    val description: String? = null,
    val category: String? = null,
    val year: Int? = null,
    val totalQuestions: Int = 0,
    val durationMinutes: Int = 0,
)

@Serializable
data class TestPartSummaryDto(
    val part: String,
    val questionCount: Int = 0,
)

@Serializable
data class TestDetailDto(
    val id: String,
    val code: String = "",
    val title: String = "",
    val description: String? = null,
    val category: String? = null,
    val year: Int? = null,
    val totalQuestions: Int = 0,
    val durationMinutes: Int = 0,
    val parts: List<TestPartSummaryDto> = emptyList(),
)

@Serializable
data class PracticeSetDto(
    val id: String,
    val code: String = "",
    val title: String = "",
    val description: String? = null,
    val kind: String = "",
    val part: String = "",
    val level: Int? = null,
    val targetScore: Int? = null,
    val durationMinutes: Int = 0,
    val orderIndex: Int = 0,
    val questionCount: Int = 0,
    /** Only on the detail endpoint. */
    val items: List<PracticeSetItemDto>? = null,
)

@Serializable
data class PracticeSetItemDto(
    val questionId: String,
)

@Serializable
data class AttemptSourceDto(
    val kind: String = "",
    val id: String = "",
    val code: String = "",
    val title: String = "",
    val part: Int? = null,
)

@Serializable
data class AttemptQuestionDto(
    val id: String,
    val sourceQuestionId: String = "",
    val passageId: String? = null,
    val part: Int,
    val orderIndex: Int = 0,
    val questionNumber: Int? = null,
    val questionText: String? = null,
    val optionA: String = "",
    val optionB: String = "",
    val optionC: String = "",
    val optionD: String? = null,
    val audioUrl: String? = null,
    val imageUrl: String? = null,
    val userAnswer: String? = null,
    val revision: Long = 0,
    val flagged: Boolean = false,
    val checked: Boolean = false,
    val timeSpentSeconds: Int = 0,
)

@Serializable
data class AttemptPassageDto(
    val id: String,
    val part: Int,
    val passageType: String? = null,
    val title: String? = null,
    val content: String? = null,
    val audioUrl: String? = null,
    val imageUrl: String? = null,
    val orderIndex: Int = 0,
)

@Serializable
data class QuestionRevealDto(
    val questionId: String,
    val correctAnswer: String,
    val userAnswer: String? = null,
    val isCorrect: Boolean? = null,
    val explanation: String? = null,
    val transcript: String? = null,
)

@Serializable
data class PassageRevealDto(
    val id: String,
    val content: String? = null,
    val translation: String? = null,
)

@Serializable
data class RevealDto(
    val questions: List<QuestionRevealDto> = emptyList(),
    val passages: List<PassageRevealDto> = emptyList(),
)

@Serializable
data class AttemptDto(
    val id: String,
    val mode: String,
    val status: String,
    val title: String = "",
    val source: AttemptSourceDto = AttemptSourceDto(),
    val parts: List<Int> = emptyList(),
    val deadline: String? = null,
    val timeLimitSeconds: Int? = null,
    val serverNow: String? = null,
    val questions: List<AttemptQuestionDto> = emptyList(),
    val passages: List<AttemptPassageDto> = emptyList(),
    val reveal: RevealDto = RevealDto(),
)

@Serializable
data class SavedAnswerDto(
    val questionId: String,
    val userAnswer: String? = null,
    val revision: Long = 0,
)

@Serializable
data class QuestionFlagDto(
    val questionId: String,
    val flagged: Boolean,
)

@Serializable
data class CefrDto(
    val level: String,
    val title: String = "",
)

@Serializable
data class AttemptScoreDto(
    val questionCount: Int = 0,
    val answered: Int = 0,
    val correct: Int = 0,
    val listeningCorrect: Int = 0,
    val listeningTotal: Int = 0,
    val readingCorrect: Int = 0,
    val readingTotal: Int = 0,
    val listeningScaled: Int? = null,
    val readingScaled: Int? = null,
    val totalScaled: Int? = null,
    val cefr: CefrDto? = null,
)

@Serializable
data class PartScoreDto(
    val part: Int,
    val total: Int = 0,
    val answered: Int = 0,
    val correct: Int = 0,
)

@Serializable
data class AnswerResultDto(
    val questionId: String,
    val questionNumber: Int? = null,
    val part: Int,
    val orderIndex: Int = 0,
    val userAnswer: String? = null,
    val correctAnswer: String,
    val isCorrect: Boolean? = null,
)

@Serializable
data class AttemptResultDto(
    val attemptId: String,
    val mode: String,
    val title: String = "",
    val source: AttemptSourceDto = AttemptSourceDto(),
    val parts: List<Int> = emptyList(),
    val durationSeconds: Int = 0,
    val score: AttemptScoreDto = AttemptScoreDto(),
    val byPart: List<PartScoreDto> = emptyList(),
    val answers: List<AnswerResultDto> = emptyList(),
)

@Serializable
data class AttemptSummaryDto(
    val id: String,
    val mode: String,
    val status: String,
    val title: String = "",
    val source: AttemptSourceDto = AttemptSourceDto(),
    val parts: List<Int> = emptyList(),
    val startTime: String? = null,
    val durationSeconds: Int = 0,
    val questionCount: Int = 0,
    val answered: Int = 0,
    val correct: Int = 0,
    val listeningScaled: Int? = null,
    val readingScaled: Int? = null,
    val totalScaled: Int? = null,
)

@Serializable
data class TestProgressDto(
    val testId: String,
    val status: String = "",
    val activeAttemptId: String? = null,
    val activeMode: String? = null,
    val answeredCount: Int = 0,
    val totalQuestions: Int = 0,
    val completedCount: Int = 0,
    val bestTotalScaled: Int? = null,
    val lastCompletedAttemptId: String? = null,
)

@Serializable
data class SetProgressDto(
    val practiceSetId: String,
    val totalQuestions: Int = 0,
    val answeredQuestions: Int = 0,
    val correctQuestions: Int = 0,
    val wrongQuestions: Int = 0,
    val activeAttemptId: String? = null,
)

@Serializable
data class PartStatsDto(
    val part: Int,
    val answered: Int = 0,
    val correct: Int = 0,
)

@Serializable
data class ScoreTrendPointDto(
    val attemptId: String,
    val totalScaled: Int? = null,
)

@Serializable
data class PracticeStatsDto(
    val testsCompleted: Int = 0,
    val testsTotal: Int = 0,
    val questionsAnswered: Int = 0,
    val correctRate: Double = 0.0,
    val byPart: List<PartStatsDto> = emptyList(),
    val scoreTrend: List<ScoreTrendPointDto> = emptyList(),
)

@Serializable
data class ActiveTestAttemptDto(
    val attemptId: String? = null,
    val mode: String? = null,
    val parts: List<Int> = emptyList(),
    val answeredCount: Int = 0,
    val totalQuestions: Int = 0,
)

@Serializable
data class ActiveSetAttemptDto(
    val generation: Long = 0,
    val attemptId: String? = null,
)

// ---- Request bodies ----

@Serializable
data class StartTestAttemptRequest(
    val mode: String,
    val parts: List<Int>? = null,
    val restart: Boolean = false,
)

@Serializable
data class StartSetAttemptRequest(
    val expectedGeneration: Long,
    val selection: String,
    val count: Int? = null,
    val restart: Boolean = false,
)

@Serializable
data class SaveAnswerRequest(
    val answer: String,
    val expectedRevision: Long,
    val mutationId: String,
    val timeSpentSeconds: Int? = null,
)

@Serializable
data class SetFlagRequest(
    val flagged: Boolean,
)

@Serializable
data class CheckAnswersRequest(
    val questionIds: List<String>,
)

@Serializable
data class RetakeRequest(
    val scope: String,
)
