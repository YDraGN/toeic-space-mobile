package com.toeicspace.android.feature.studytools.domain

import com.toeicspace.android.core.common.AppResult
import kotlinx.coroutines.flow.Flow

enum class StudyStatus {
    TODO,
    DOING,
    DONE,

    /** Not reached yet: it cannot be chosen. */
    LOCKED,
}

/** One lesson of the picker. Which numbers are filled in depends on the kind. */
data class StudyItem(
    val content: StudyContent,
    /** Null when the app does not know, such as for a guest or a course lesson. */
    val status: StudyStatus? = null,
    /** Sentences, words, parts or questions. */
    val done: Int = 0,
    val total: Int = 0,
    val stars: Int = 0,
    val minutes: Int = 0,
    /** Course module, or the test series. */
    val note: String = "",
)

/** A chip above the list: a dictation level, a practice part, a course. */
data class StudyGroup(
    val id: String,
    /** Named by its number when blank. */
    val title: String = "",
    val order: Int = 0,
)

data class StudyLessons(
    val groups: List<StudyGroup>,
    val selectedGroup: String?,
    val items: List<StudyItem>,
)

/** The number on a tile, such as 3 of 100 stages; [total] is null when only [done] is known. */
data class StudyCount(
    val done: Int,
    val total: Int? = null,
)

/** The lessons of the other features, as the reminder and the timer offer them. */
interface StudyCatalog {
    /** Fills up as the features answer; one that cannot is left out. */
    fun counts(): Flow<Map<StudyKind, StudyCount>>

    /** The lessons of [groupId], or of the group the learner is in when it is null. */
    suspend fun lessons(
        kind: StudyKind,
        groupId: String? = null,
    ): AppResult<StudyLessons>

    /** The learner's next lesson for a [StudyContent.isNext] of [kind]; null when it is unknown. */
    suspend fun next(
        kind: StudyKind,
        group: String = "",
    ): StudyContent?
}

/** A course has no progress in the app, so there is no next lesson to follow. */
val StudyKind.hasNextLesson: Boolean get() = this != StudyKind.COURSE
