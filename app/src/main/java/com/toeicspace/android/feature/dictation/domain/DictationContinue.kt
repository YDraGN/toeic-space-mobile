package com.toeicspace.android.feature.dictation.domain

/** The dictation stage to carry on with, shown once the learner has started the roadmap. */
data class DictationContinue(
    val level: Int,
    val stage: Int,
    val courseId: Int,
    val title: String,
    val passed: Int,
    val total: Int,
)

/** Null for a guest and for a learner who has not passed a sentence yet: nothing to go back to. */
fun DictationRoadmap.toContinue(): DictationContinue? {
    if (!authenticated || passedCount == 0) return null
    val (level, stage) = continueStage ?: return null
    return DictationContinue(
        level = level.level,
        stage = stage.number,
        courseId = stage.courseId,
        title = stage.title,
        passed = stage.passedCount,
        total = stage.itemCount,
    )
}
