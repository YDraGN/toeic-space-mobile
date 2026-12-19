package com.toeicspace.android.feature.exam.domain

/** Models of the TOEIC practice and mock exam flow (Assessment service, spec of 18/11/2026). */

enum class AttemptMode { FULL_TEST, PRACTICE }

enum class AttemptStatus { IN_PROGRESS, COMPLETED, ABANDONED }

enum class AttemptSourceKind { TEST, PRACTICE_SET }

enum class AnswerOption { A, B, C, D }

/** How a practice-set attempt picks its questions. */
enum class PracticeSelection { ALL, CONTINUE, RANDOM, MISTAKES }

/** "Luyện lại câu sai" (wrong + skipped) or "Làm lại tất cả". */
enum class RetakeScope { WRONG, ALL }

enum class TestProgressStatus { NOT_STARTED, IN_PROGRESS, COMPLETED }

enum class PracticeSetKind { LEVEL, TOPIC, PART_DRILL }

/** A published full test (`GET tests`). */
data class ToeicTest(
    val id: String,
    val code: String,
    val title: String,
    val description: String?,
    val category: String?,
    val year: Int?,
    val totalQuestions: Int,
    val durationMinutes: Int,
)

/** Overview of one test with the question count of each part. */
data class ToeicTestDetail(
    val test: ToeicTest,
    val partCounts: Map<Int, Int>,
)

/** A published part practice set (`GET practice-sets`). */
data class PracticeSet(
    val id: String,
    val code: String,
    val title: String,
    val description: String?,
    val kind: PracticeSetKind,
    val part: Int,
    val level: Int?,
    val targetScore: Int?,
    val durationMinutes: Int,
    val orderIndex: Int,
    val questionCount: Int,
)

data class AttemptSource(
    val kind: AttemptSourceKind,
    val id: String,
    val code: String,
    val title: String,
    val part: Int?,
)

data class AttemptQuestion(
    /** Snapshot question id, the one answers, flags and checks use. */
    val id: String,
    val sourceQuestionId: String,
    val passageId: String?,
    val part: Int,
    val orderIndex: Int,
    val questionNumber: Int?,
    val questionText: String?,
    val options: Map<AnswerOption, String>,
    val audioUrl: String?,
    val imageUrl: String?,
    val userAnswer: AnswerOption?,
    val revision: Long,
    val flagged: Boolean,
    val checked: Boolean,
    val timeSpentSeconds: Int,
)

data class AttemptPassage(
    val id: String,
    val part: Int,
    val passageType: String?,
    val title: String?,
    val content: String?,
    val audioUrl: String?,
    val imageUrl: String?,
    val orderIndex: Int,
)

data class QuestionReveal(
    val questionId: String,
    val correctAnswer: AnswerOption,
    val userAnswer: AnswerOption?,
    /** Null = skipped. */
    val isCorrect: Boolean?,
    val explanation: String?,
    val transcript: String?,
)

data class PassageReveal(
    val id: String,
    val content: String?,
    val translation: String?,
)

data class Reveal(
    val questions: List<QuestionReveal> = emptyList(),
    val passages: List<PassageReveal> = emptyList(),
) {
    /** Rows of [other] replace rows with the same id. */
    operator fun plus(other: Reveal): Reveal {
        val byQuestion =
            questions.associateBy { it.questionId } + other.questions.associateBy { it.questionId }
        val byPassage = passages.associateBy { it.id } + other.passages.associateBy { it.id }
        return Reveal(byQuestion.values.toList(), byPassage.values.toList())
    }
}

data class Attempt(
    val id: String,
    val mode: AttemptMode,
    val status: AttemptStatus,
    val title: String,
    val source: AttemptSource,
    val parts: List<Int>,
    /** Epoch millis. */
    val deadlineMillis: Long?,
    val timeLimitSeconds: Int?,
    /** Server clock minus device clock when the attempt was read, in millis. */
    val serverOffsetMillis: Long,
    val questions: List<AttemptQuestion>,
    val passages: List<AttemptPassage>,
    val reveal: Reveal,
) {
    val isTimed: Boolean get() = mode == AttemptMode.FULL_TEST && deadlineMillis != null
}

data class SavedAnswer(
    val questionId: String,
    val userAnswer: AnswerOption?,
    val revision: Long,
)

data class Cefr(
    val level: String,
    val title: String,
)

data class AttemptScore(
    val questionCount: Int,
    val answered: Int,
    val correct: Int,
    val listeningCorrect: Int,
    val listeningTotal: Int,
    val readingCorrect: Int,
    val readingTotal: Int,
    val listeningScaled: Int?,
    val readingScaled: Int?,
    val totalScaled: Int?,
    val cefr: Cefr?,
)

data class PartScore(
    val part: Int,
    val total: Int,
    val answered: Int,
    val correct: Int,
)

data class AnswerResult(
    val questionId: String,
    val questionNumber: Int?,
    val part: Int,
    val orderIndex: Int,
    val userAnswer: AnswerOption?,
    val correctAnswer: AnswerOption,
    val isCorrect: Boolean?,
)

data class AttemptResult(
    val attemptId: String,
    val mode: AttemptMode,
    val title: String,
    val source: AttemptSource,
    val parts: List<Int>,
    val durationSeconds: Int,
    val score: AttemptScore,
    val byPart: List<PartScore>,
    val answers: List<AnswerResult>,
)

data class AttemptSummary(
    val id: String,
    val mode: AttemptMode,
    val status: AttemptStatus,
    val title: String,
    val source: AttemptSource,
    val parts: List<Int>,
    /** Epoch millis. */
    val startedAtMillis: Long,
    val durationSeconds: Int,
    val questionCount: Int,
    val answered: Int,
    val correct: Int,
    val listeningScaled: Int?,
    val readingScaled: Int?,
    val totalScaled: Int?,
)

data class AttemptPage(
    val items: List<AttemptSummary>,
    val page: Int,
    val hasNextPage: Boolean,
)

data class TestProgress(
    val testId: String,
    val status: TestProgressStatus,
    val activeAttemptId: String?,
    val activeMode: AttemptMode?,
    val answeredCount: Int,
    val totalQuestions: Int,
    val completedCount: Int,
    val bestTotalScaled: Int?,
    val lastCompletedAttemptId: String?,
)

data class SetProgress(
    val setId: String,
    val totalQuestions: Int,
    val answeredQuestions: Int,
    val correctQuestions: Int,
    val wrongQuestions: Int,
    val activeAttemptId: String?,
)

data class PartStats(
    val part: Int,
    val answered: Int,
    val correct: Int,
)

data class PracticeStats(
    val testsCompleted: Int,
    val testsTotal: Int,
    val questionsAnswered: Int,
    /** 0..1 */
    val correctRate: Double,
    val byPart: List<PartStats>,
    /** Totals of the last full tests, oldest first. */
    val scoreTrend: List<Int>,
)

/** In-progress attempt of a test (`GET tests/{id}/attempts/active`). */
data class ActiveTestAttempt(
    val attemptId: String?,
    val mode: AttemptMode?,
    val parts: List<Int>,
    val answeredCount: Int,
    val totalQuestions: Int,
)

/** In-progress attempt of a practice set plus the fence generation a start must send. */
data class ActiveSetAttempt(
    val generation: Long,
    val attemptId: String?,
)
