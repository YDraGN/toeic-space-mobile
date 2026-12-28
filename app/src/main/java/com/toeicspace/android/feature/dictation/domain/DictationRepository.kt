package com.toeicspace.android.feature.dictation.domain

import com.toeicspace.android.core.common.AppResult
import kotlinx.coroutines.flow.SharedFlow

/**
 * Content service dictation game (`content/api/v1/dictation`). Everything but the learner state
 * works for guests; a signed-in learner's token makes the server add and save their progress.
 * The server keeps the answers: a sentence is a frame of letter counts until it is checked.
 */
interface DictationRepository {
    /**
     * The server took the stars or the study time of a stage. They are sent after the learner
     * left the stage, so a page that shows them reads them again when this fires.
     */
    val learnerStateSaved: SharedFlow<Unit>

    /** Voices and unlock rules; read once and kept for the session of the app. */
    suspend fun getConfig(): AppResult<DictationConfig>

    suspend fun getRoadmap(): AppResult<DictationRoadmap>

    /** The sentences of one course of [level], with the learner's progress and unlocks. */
    suspend fun getExercises(
        level: Int,
        courseId: Int,
    ): AppResult<DictationExercises>

    /** Words to learn in basic mode, in sentence order. */
    suspend fun getCourseVocab(courseId: Int): AppResult<List<DictationVocabWord>>

    /** [next] are the following sentences, which the server renders in [voice] ahead of time. */
    suspend fun getSkeleton(
        itemId: Int,
        voice: String?,
        next: List<Int>,
    ): AppResult<DictationSkeleton>

    suspend fun hint(
        itemId: Int,
        userText: String,
        mode: HintMode,
    ): AppResult<DictationHint>

    suspend fun check(
        itemId: Int,
        userText: String,
        voice: String?,
        hintCount: Int,
        assisted: Boolean,
    ): AppResult<DictationCheck>

    /** Signed-in only. */
    suspend fun getLearnerState(): AppResult<DictationLearnerState>

    /**
     * Signed-in only. Stars and seconds merge with the server's by the larger value; the voice
     * replaces the stored one (stamped with the current time).
     */
    suspend fun saveLearnerState(
        stars: Map<String, Int> = emptyMap(),
        dailySeconds: Map<String, Int> = emptyMap(),
        voice: String? = null,
    ): AppResult<Unit>

    /** The neural-voice mp3 of a sentence, generated and cached by the server. */
    fun audioUrl(
        itemId: Int,
        voice: String?,
    ): String
}
