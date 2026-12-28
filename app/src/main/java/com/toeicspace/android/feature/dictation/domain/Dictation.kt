package com.toeicspace.android.feature.dictation.domain

/** Where a stage sits on the TOEIC roadmap. Locked stages are only "not reached yet": they still play. */
enum class StageState {
    DONE,
    CURRENT,
    LOCKED,
}

/** One stage of the roadmap, which is one course of a level pack. No sentence text. */
data class DictationStage(
    val number: Int,
    val courseId: Int,
    val title: String,
    val itemCount: Int,
    val passedCount: Int,
    val stars: Int,
    val state: StageState,
    val wordsPerSentence: Double,
    val vocabCount: Int,
)

data class DictationLevel(
    val level: Int,
    val name: String,
    val band: String,
    val cefr: String,
    val itemCount: Int,
    val passedCount: Int,
    val stagesCompleted: Int,
    val stars: Int,
    val stages: List<DictationStage>,
)

/** The 5 TOEIC levels. [authenticated] is false for guests, whose progress is never saved. */
data class DictationRoadmap(
    val authenticated: Boolean,
    val itemCount: Int,
    val passedCount: Int,
    val levels: List<DictationLevel>,
) {
    /**
     * The stage to carry on with: the current stage of the lowest level the learner has started,
     * else the current stage of level 1. Null when every stage is done.
     */
    val continueStage: Pair<DictationLevel, DictationStage>?
        get() {
            val started =
                levels.firstOrNull { level ->
                    level.passedCount in 1 until level.itemCount
                }
            val level =
                started ?: levels.firstOrNull { level ->
                    level.stages.any { it.state != StageState.DONE }
                }
            val stage = level?.stages?.firstOrNull { it.state == StageState.CURRENT }
            return if (level != null && stage != null) level to stage else null
        }
}

/** The learner flow: "Cơ bản" learns the new words in between sentences, "Nâng cao" goes straight to writing. */
enum class DictationMode(
    /** Wrong submissions before the answer opens by itself (web `revealAfter`). */
    val revealAfter: Int,
) {
    BASIC(revealAfter = 3),
    PRO(revealAfter = 5),
}

data class DictationVoice(
    val key: String,
    val name: String,
    val accentLabel: String,
    val genderLabel: String,
)

data class DictationConfig(
    val defaultVoice: String,
    val voices: List<DictationVoice>,
    /** From this level a pass helped by hints does not unlock the next sentence. */
    val cleanPassLevel: Int,
    /** From this level keywords and meaning open only after the first submission. */
    val supportGatedLevel: Int,
) {
    companion object {
        /** The server's rules, used when the config cannot be loaded. */
        val Default =
            DictationConfig(
                defaultVoice = "",
                voices = emptyList(),
                cleanPassLevel = 3,
                supportGatedLevel = 3,
            )
    }
}

data class DictationExercise(
    val id: Int,
    val wordCount: Int,
    val unlocked: Boolean,
    val passed: Boolean,
    val passedClean: Boolean,
)

data class DictationExercises(
    val level: Int,
    val levelName: String,
    val levelBand: String,
    val courseTitle: String?,
    val authenticated: Boolean,
    val exercises: List<DictationExercise>,
)

/** One word slot of a sentence: punctuation around it and the number of letters, never the letters. */
data class SkeletonWord(
    val before: String,
    val length: Int,
    val after: String,
)

data class DictationKeyword(
    val word: String,
    val meaning: String,
    val partOfSpeech: String,
    val ipa: String,
)

data class DictationNote(
    val text: String,
    val explanation: String,
)

data class DictationSkeleton(
    val words: List<SkeletonWord>,
    val translation: String,
    val keywords: List<DictationKeyword>,
    val ipa: String,
    val notes: List<DictationNote>,
)

/** A word to learn before the next few sentences in basic mode. */
data class DictationVocabWord(
    val word: String,
    val meaning: String,
    val partOfSpeech: String,
    val ipa: String,
    /** 1-based sentence number in the course. */
    val sentence: Int,
)

enum class HintMode(
    val apiValue: String,
) {
    FIRST_LETTER("FirstLetter"),
    REVEAL_WORD("RevealWord"),
}

/** The first wrong or missing word ([index], 0-based): its first [letter] or the whole [word]. */
data class DictationHint(
    val index: Int,
    val word: String?,
    val letter: String?,
)

enum class WordStatus {
    CORRECT,
    WRONG,
    MISSING,
    EXTRA,
}

data class CheckedWord(
    val text: String,
    val status: WordStatus,
    val typed: String?,
)

data class DictationCheck(
    val accuracy: Double,
    /** Every word is right. */
    val isCorrect: Boolean,
    val correctCount: Int,
    val totalCount: Int,
    val words: List<CheckedWord>,
    val correctText: String,
    val translation: String,
    /** The server kept the attempt (signed-in learners only). */
    val saved: Boolean,
    val unlocksNext: Boolean,
)

/** Signed-in learner state kept by the server: best stars per stage key and study seconds per day. */
data class DictationLearnerState(
    val stars: Map<String, Int>,
    val dailySeconds: Map<String, Int>,
    val voice: String,
)

/** Stage key of the TOEIC roadmap, the same as the web's so stars land on the same stage. */
fun dictationStageKey(
    level: Int,
    stage: Int,
    courseId: Int,
): String = "toeic-L$level-S$stage-C$courseId"

/** Stars of a finished stage from its share of clean sentences (web `starsFor`). */
fun starsFor(
    cleanCount: Int,
    total: Int,
): Int {
    if (total <= 0) return 1
    val ratio = cleanCount.toDouble() / total
    return when {
        ratio >= THREE_STAR_RATIO -> 3
        ratio >= TWO_STAR_RATIO -> 2
        else -> 1
    }
}

private const val THREE_STAR_RATIO = 0.8
private const val TWO_STAR_RATIO = 0.5

/**
 * Puts a hint into what the learner typed. The hint points at the first wrong or missing word, so
 * every word before it is right: that word becomes the revealed word (followed by a space, ready
 * for the next one) or starts with the revealed first letter, and anything after it is dropped.
 */
fun applyHint(
    typed: String,
    hint: DictationHint,
): String {
    if (hint.index < 0) return typed
    val words = typed.trim().split(WhitespaceRegex).filter { it.isNotEmpty() }
    val kept = words.take(hint.index)
    val current = words.getOrNull(hint.index).orEmpty()
    return when {
        hint.word != null -> (kept + hint.word).joinToString(" ") + " "
        hint.letter != null -> {
            val start =
                if (current.startsWith(
                        hint.letter,
                        ignoreCase = true,
                    )
                ) {
                    current
                } else {
                    hint.letter
                }
            (kept + start).joinToString(" ")
        }
        else -> typed
    }
}

private val WhitespaceRegex = Regex("\\s+")
