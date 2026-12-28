package com.toeicspace.android.feature.dictation.data.remote

import com.toeicspace.android.feature.dictation.domain.CheckedWord
import com.toeicspace.android.feature.dictation.domain.DictationCheck
import com.toeicspace.android.feature.dictation.domain.DictationConfig
import com.toeicspace.android.feature.dictation.domain.DictationExercise
import com.toeicspace.android.feature.dictation.domain.DictationExercises
import com.toeicspace.android.feature.dictation.domain.DictationHint
import com.toeicspace.android.feature.dictation.domain.DictationKeyword
import com.toeicspace.android.feature.dictation.domain.DictationLearnerState
import com.toeicspace.android.feature.dictation.domain.DictationLevel
import com.toeicspace.android.feature.dictation.domain.DictationNote
import com.toeicspace.android.feature.dictation.domain.DictationRoadmap
import com.toeicspace.android.feature.dictation.domain.DictationSkeleton
import com.toeicspace.android.feature.dictation.domain.DictationStage
import com.toeicspace.android.feature.dictation.domain.DictationVocabWord
import com.toeicspace.android.feature.dictation.domain.DictationVoice
import com.toeicspace.android.feature.dictation.domain.SkeletonWord
import com.toeicspace.android.feature.dictation.domain.StageState
import com.toeicspace.android.feature.dictation.domain.WordStatus
import kotlinx.serialization.Serializable

// DTOs of `content/api/v1/dictation` (JSON camelCase, enums as strings). Only what the app uses.

@Serializable
data class DictationVoiceDto(
    val key: String,
    val name: String = "",
    val accentLabel: String = "",
    val genderLabel: String = "",
)

@Serializable
data class DictationRulesDto(
    val cleanPassLevel: Int = 3,
    val supportGatedLevel: Int = 3,
)

@Serializable
data class DictationConfigDto(
    val voices: List<DictationVoiceDto> = emptyList(),
    val defaultVoice: String = "",
    val rules: DictationRulesDto = DictationRulesDto(),
)

@Serializable
data class DictationStageDto(
    val number: Int,
    val courseId: Int,
    val title: String = "",
    val itemCount: Int = 0,
    val passedCount: Int = 0,
    val stars: Int = 0,
    val state: String = "Locked",
    val wordsPerSentence: Double = 0.0,
    val vocabCount: Int = 0,
)

@Serializable
data class DictationRoadmapLevelDto(
    val level: Int,
    val name: String = "",
    val band: String = "",
    val cefr: String = "",
    val itemCount: Int = 0,
    val passedCount: Int = 0,
    val stagesCompleted: Int = 0,
    val stars: Int = 0,
    val stages: List<DictationStageDto> = emptyList(),
)

@Serializable
data class DictationRoadmapDto(
    val authenticated: Boolean = false,
    val itemCount: Int = 0,
    val passedCount: Int = 0,
    val levels: List<DictationRoadmapLevelDto> = emptyList(),
)

@Serializable
data class DictationCourseInfoDto(
    val id: Int,
    val title: String = "",
)

@Serializable
data class DictationExerciseDto(
    val id: Int,
    val wordCount: Int = 0,
    val unlocked: Boolean = false,
    val passed: Boolean = false,
    val passedClean: Boolean = false,
)

@Serializable
data class DictationExercisesDto(
    val level: Int = 1,
    val levelName: String = "",
    val levelBand: String = "",
    val course: DictationCourseInfoDto? = null,
    val authenticated: Boolean = false,
    val exercises: List<DictationExerciseDto> = emptyList(),
)

@Serializable
data class CourseVocabWordDto(
    val word: String,
    val lemma: String = "",
    val meaning: String = "",
    val partOfSpeech: String = "",
    val ipa: String = "",
    val sentence: Int = 0,
)

@Serializable
data class CourseVocabDto(
    val words: List<CourseVocabWordDto> = emptyList(),
)

@Serializable
data class SkeletonWordDto(
    val before: String = "",
    val length: Int = 0,
    val after: String = "",
)

@Serializable
data class DictationKeywordDto(
    val word: String,
    val meaning: String = "",
    val partOfSpeech: String = "",
    val ipa: String = "",
)

@Serializable
data class DictationNoteDto(
    val text: String = "",
    val explanation: String = "",
)

@Serializable
data class DictationSkeletonDto(
    val words: List<SkeletonWordDto> = emptyList(),
    val translation: String = "",
    val keywords: List<DictationKeywordDto> = emptyList(),
    val ipa: String = "",
    val notes: List<DictationNoteDto> = emptyList(),
)

/** Body of `POST hint`; nothing has a default, so the app's Json always sends every field. */
@Serializable
data class DictationHintRequest(
    val itemId: Int,
    val userText: String,
    val mode: String,
)

@Serializable
data class DictationHintDto(
    val index: Int = -1,
    val word: String? = null,
    val letter: String? = null,
)

/** Body of `POST check`. Nulls are left out by the app's Json. */
@Serializable
data class DictationCheckRequest(
    val itemId: Int,
    val userText: String,
    val voice: String? = null,
    val hintCount: Int? = null,
    val assisted: Boolean? = null,
)

@Serializable
data class CheckWordDto(
    val text: String = "",
    val status: String = "Wrong",
    val typed: String? = null,
)

@Serializable
data class DictationCheckDto(
    val accuracy: Double = 0.0,
    val isCorrect: Boolean = false,
    val correctCount: Int = 0,
    val totalCount: Int = 0,
    val words: List<CheckWordDto> = emptyList(),
    val correctText: String = "",
    val translation: String = "",
    val saved: Boolean = false,
    val unlocksNext: Boolean = false,
)

@Serializable
data class DictationLearnerStateDto(
    val stars: Map<String, Int> = emptyMap(),
    val dailySeconds: Map<String, Int> = emptyMap(),
    val voice: String = "",
)

/** Body of `PUT me/state`: every section optional, left out when null. */
@Serializable
data class DictationLearnerStatePatch(
    val stars: Map<String, Int>? = null,
    val dailySeconds: Map<String, Int>? = null,
    val voice: String? = null,
    val voiceUpdatedAt: Long? = null,
)

internal fun DictationConfigDto.toDomain() =
    DictationConfig(
        defaultVoice = defaultVoice,
        voices = voices.map { DictationVoice(it.key, it.name, it.accentLabel, it.genderLabel) },
        cleanPassLevel = rules.cleanPassLevel,
        supportGatedLevel = rules.supportGatedLevel,
    )

internal fun DictationRoadmapDto.toDomain() =
    DictationRoadmap(
        authenticated = authenticated,
        itemCount = itemCount,
        passedCount = passedCount,
        levels =
            levels
                .map { level ->
                    DictationLevel(
                        level = level.level,
                        name = level.name,
                        band = level.band,
                        cefr = level.cefr,
                        itemCount = level.itemCount,
                        passedCount = level.passedCount,
                        stagesCompleted = level.stagesCompleted,
                        stars = level.stars,
                        stages = level.stages.map { it.toDomain() }.sortedBy { it.number },
                    )
                }.sortedBy { it.level },
    )

private fun DictationStageDto.toDomain() =
    DictationStage(
        number = number,
        courseId = courseId,
        title = title,
        itemCount = itemCount,
        passedCount = passedCount,
        stars = stars,
        state =
            when (state.lowercase()) {
                "done" -> StageState.DONE
                "current" -> StageState.CURRENT
                else -> StageState.LOCKED
            },
        wordsPerSentence = wordsPerSentence,
        vocabCount = vocabCount,
    )

internal fun DictationExercisesDto.toDomain() =
    DictationExercises(
        level = level,
        levelName = levelName,
        levelBand = levelBand,
        courseTitle = course?.title?.takeIf { it.isNotBlank() },
        authenticated = authenticated,
        exercises =
            exercises.map {
                DictationExercise(it.id, it.wordCount, it.unlocked, it.passed, it.passedClean)
            },
    )

/** A lemma replaces an inflected form ("sold" is learned as "sell"), like the web's interlude. */
internal fun CourseVocabWordDto.toDomain() =
    DictationVocabWord(
        word = if (lemma.isNotBlank() && !word.equals(lemma, ignoreCase = true)) lemma else word,
        meaning = meaning,
        partOfSpeech = partOfSpeech,
        ipa = ipa,
        sentence = sentence,
    )

internal fun DictationSkeletonDto.toDomain() =
    DictationSkeleton(
        words = words.map { SkeletonWord(it.before, it.length, it.after) },
        translation = translation,
        keywords = keywords.map { DictationKeyword(it.word, it.meaning, it.partOfSpeech, it.ipa) },
        ipa = ipa,
        notes =
            notes.filter { it.text.isNotBlank() }.map {
                DictationNote(
                    it.text,
                    it.explanation,
                )
            },
    )

internal fun DictationHintDto.toDomain() =
    DictationHint(index = index, word = word, letter = letter)

internal fun DictationCheckDto.toDomain() =
    DictationCheck(
        accuracy = accuracy,
        isCorrect = isCorrect,
        correctCount = correctCount,
        totalCount = totalCount,
        words =
            words.map { word ->
                CheckedWord(
                    text = word.text,
                    status =
                        when (word.status.lowercase()) {
                            "correct" -> WordStatus.CORRECT
                            "missing" -> WordStatus.MISSING
                            "extra" -> WordStatus.EXTRA
                            else -> WordStatus.WRONG
                        },
                    typed = word.typed,
                )
            },
        correctText = correctText,
        translation = translation,
        saved = saved,
        unlocksNext = unlocksNext,
    )

internal fun DictationLearnerStateDto.toDomain() = DictationLearnerState(stars, dailySeconds, voice)
