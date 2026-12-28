package com.toeicspace.android.feature.studytools.domain

import kotlinx.serialization.Serializable

/** The parts of the app a reminder or a timer can lead to. */
enum class StudyKind {
    DICTATION,
    NEWS,
    GRAMMAR,
    VOCABULARY,
    VIDEO,
    PART,
    EXAM,
    COURSE,
}

/**
 * What to study: one lesson, or the learner's next one in [kind], which is only worked out when it
 * is opened. "Time only" is no content at all (null where this is used).
 *
 * This is saved on the device, so it carries what is needed to name and open the lesson offline.
 */
@Serializable
data class StudyContent(
    val kind: StudyKind,
    /** The id the lesson opens with, or [NEXT_ID] or [DUE_WORDS_ID]. */
    val id: String,
    /** Dictation level, practice part or course the lesson belongs to. */
    val group: String = "",
    /** Dictation stage number; the other kinds are named by their [title]. */
    val order: Int = 0,
    val title: String = "",
) {
    /** "Bài tiếp theo của mình": follows the learner's progress. */
    val isNext: Boolean get() = id == NEXT_ID

    /** "Ôn từ đến hạn" of the vocabulary review. */
    val isDueWords: Boolean get() = kind == StudyKind.VOCABULARY && id == DUE_WORDS_ID

    companion object {
        const val NEXT_ID = "next"
        const val DUE_WORDS_ID = "due"

        fun next(kind: StudyKind) = StudyContent(kind = kind, id = NEXT_ID)

        val DueWords = StudyContent(kind = StudyKind.VOCABULARY, id = DUE_WORDS_ID)
    }
}
