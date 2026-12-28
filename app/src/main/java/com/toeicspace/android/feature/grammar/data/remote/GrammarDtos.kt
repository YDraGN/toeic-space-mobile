package com.toeicspace.android.feature.grammar.data.remote

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/*
 * Wire shapes of `content/api/v1/grammar` (toeic-space-be docs/grammar.md). Diagrams keep their
 * raw JSON because each of the ten kinds has its own fields; the mapper reads what it draws.
 */

@Serializable
data class TopicPayloadDto(
    val topic: String,
    val stage: String = "",
    val title: String = "",
    val knowledge: KnowledgeDto = KnowledgeDto(),
    val vocab: VocabDto = VocabDto(),
    val exercises: ExercisesDto = ExercisesDto(),
)

@Serializable
data class KnowledgeDto(
    val goals: List<String> = emptyList(),
    val units: List<KnowledgeUnitDto> = emptyList(),
    val summary: List<String> = emptyList(),
)

@Serializable
data class KnowledgeUnitDto(
    val code: String,
    val number: String = "",
    val title: String = "",
    val mainIdea: String = "",
    val signals: List<String>? = null,
    val formula: String? = null,
    val examples: List<KnowledgeExampleDto>? = null,
    val toeicTraps: List<KnowledgeTrapDto>? = null,
    val diagram: JsonObject? = null,
    val tip: String? = null,
    val recall: KnowledgeRecallDto? = null,
    val subItems: List<KnowledgeUnitDto>? = null,
)

@Serializable
data class KnowledgeExampleDto(
    val sentence: String = "",
    val translation: String = "",
    val label: String = "",
    val caption: String? = null,
)

@Serializable
data class KnowledgeTrapDto(
    val trap: String = "",
    val why: String = "",
    val avoid: String = "",
    val part: String? = null,
)

@Serializable
data class KnowledgeRecallDto(
    val code: List<String> = emptyList(),
    val note: String = "",
)

@Serializable
data class VocabDto(
    val entries: List<VocabEntryDto> = emptyList(),
)

@Serializable
data class VocabEntryDto(
    val id: String,
    val word: String,
    val ipa: String = "",
    val partOfSpeech: String = "",
    val countability: String? = null,
    val meaning: String = "",
    val collocations: List<String>? = null,
    val example: VocabExampleDto? = null,
    val wordFamily: List<WordFamilyDto>? = null,
    val trapNote: String? = null,
    val isReview: Boolean = false,
)

@Serializable
data class VocabExampleDto(
    val sentence: String = "",
    val translation: String = "",
)

@Serializable
data class WordFamilyDto(
    val word: String,
    val partOfSpeech: String = "",
)

@Serializable
data class ExercisesDto(
    val quickChecks: Map<String, List<QuestionDto>> = emptyMap(),
    val miniTest: MiniTestDto = MiniTestDto(),
)

@Serializable
data class MiniTestDto(
    val questionCount: Int = 0,
    val timeMinutes: Int = 0,
    val passMark: Int = 0,
    val questions: List<QuestionDto> = emptyList(),
)

@Serializable
data class QuestionDto(
    val id: String,
    val kind: String,
    val prompt: String = "",
    val unitCodes: List<String>? = null,
    val options: List<String>? = null,
    val baseWord: String? = null,
    val hint: String? = null,
    val underlines: List<UnderlineDto>? = null,
    val pieces: List<String>? = null,
    val segments: List<String>? = null,
    val left: List<String>? = null,
    val right: List<String>? = null,
    val reasons: List<String>? = null,
    val passage: String? = null,
    val subQuestions: List<SubQuestionDto>? = null,
)

@Serializable
data class UnderlineDto(
    val label: String,
    val text: String,
)

@Serializable
data class SubQuestionDto(
    val id: String,
    val position: Int,
    val kind: String? = null,
    val options: List<String> = emptyList(),
)

@Serializable
data class StageTestDto(
    val stage: String,
    val title: String = "",
    val questionCount: Int = 0,
    val timeMinutes: Int = 0,
    val passMark: Int = 0,
    val questions: List<QuestionDto> = emptyList(),
    val status: StageProgressDto = StageProgressDto(),
)

@Serializable
data class ScorePairDto(
    val correct: Int,
    val total: Int,
)

@Serializable
data class UnitScoreDto(
    val correct: Int? = null,
    val total: Int = 0,
)

@Serializable
data class LessonProgressDto(
    val theoryDone: Boolean = false,
    val vocabDone: Boolean = false,
    val quickCheck: ScorePairDto? = null,
    val quickCheckUnits: Map<String, UnitScoreDto> = emptyMap(),
    val miniTest: ScorePairDto? = null,
    val miniTestPassed: Boolean = false,
    val passMark: Int? = null,
    val completed: Boolean = false,
)

@Serializable
data class StageRequirementDto(
    val completed: Int = 0,
    val required: Int = 0,
    val total: Int = 0,
)

@Serializable
data class StageProgressDto(
    val unlocked: Boolean = false,
    val best: Int? = null,
    val passed: Boolean = false,
    val total: Int = 0,
    val passMark: Int? = null,
    val requirement: StageRequirementDto = StageRequirementDto(),
)

@Serializable
data class StudyPositionDto(
    val topic: String,
    val part: String,
    val anchor: String = "",
)

@Serializable
data class ProgressStatsDto(
    val completedTopics: Int = 0,
    val reviewCount: Int = 0,
    val progressPercent: Int = 0,
)

@Serializable
data class ProgressDto(
    val stats: ProgressStatsDto = ProgressStatsDto(),
    val current: StudyPositionDto? = null,
    val lessons: Map<String, LessonProgressDto> = emptyMap(),
    val stages: Map<String, StageProgressDto> = emptyMap(),
)

@Serializable
data class ExplanationDto(
    val signal: String = "",
    val rule: String = "",
)

@Serializable
data class QuestionResultDto(
    val correct: Boolean,
    val explanation: ExplanationDto? = null,
)

@Serializable
data class AttemptResultDto(
    val attemptId: String,
    val results: Map<String, QuestionResultDto> = emptyMap(),
    val score: Int = 0,
    val total: Int = 0,
    val passMark: Int? = null,
    val best: Int? = null,
    val saved: Boolean = false,
    val lesson: LessonProgressDto? = null,
    val stage: StageProgressDto? = null,
)

@Serializable
data class AnswerResultDto(
    val correct: Boolean,
    val explanation: ExplanationDto? = null,
    val saved: Boolean = false,
)

@Serializable
data class WhyWrongDto(
    val option: String = "",
    val reason: String = "",
)

@Serializable
data class RevealExplanationDto(
    val signal: String? = null,
    val rule: String? = null,
    val whyWrong: List<WhyWrongDto>? = null,
    val trap: String? = null,
    val quickNote: String? = null,
)

@Serializable
data class RevealDto(
    val questionId: String,
    val answer: JsonElement? = null,
    val explanation: RevealExplanationDto? = null,
    val correction: String? = null,
    val acceptedAnswers: List<String>? = null,
    val correctReason: String? = null,
)

@Serializable
data class MistakeQuestionDto(
    val questionId: String,
    val block: String = "",
    val wrongCount: Int = 0,
    val topic: String? = null,
    val stage: String? = null,
)

@Serializable
data class MistakeGroupDto(
    val unitCode: String,
    val unitTitle: String = "",
    val topic: String = "",
    val questions: List<MistakeQuestionDto> = emptyList(),
)

@Serializable
data class TrapDto(
    val trapCode: String,
    val description: String = "",
    val unitCode: String = "",
    val wrongCount: Int = 0,
    val questionCount: Int = 0,
)

@Serializable
data class CompleteResultDto(
    val lesson: LessonProgressDto,
)

// ---- Requests ----

@Serializable
data class SubmitTopicRequest(
    val block: String,
    val answers: Map<String, JsonElement>,
)

@Serializable
data class SubmitStageRequest(
    val answers: Map<String, JsonElement>,
)

@Serializable
data class RetryRequest(
    val questionId: String,
    val value: JsonElement,
)

@Serializable
data class RevealRequest(
    val questionId: String,
)

@Serializable
data class AnswerRequest(
    val value: JsonElement,
)

@Serializable
data class CompletePartRequest(
    val part: String,
)

@Serializable
data class PositionRequest(
    val topic: String,
    val part: String,
    val anchor: String = "",
)

@Serializable
data class KnownWordRequest(
    val topic: String,
    val word: String,
    val known: Boolean,
)
