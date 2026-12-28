package com.toeicspace.android.feature.dictation.domain

import kotlinx.coroutines.flow.StateFlow

/** Plays one sentence clip at a time; a new [play] replaces the last one. */
interface DictationAudio {
    /** True while a clip is loading or playing. */
    val isPlaying: StateFlow<Boolean>

    /** Goes up each time a clip fails to load or play. */
    val failures: StateFlow<Int>

    fun play(
        url: String,
        speed: Float = NORMAL_SPEED,
    )

    fun stop()

    fun release()

    companion object {
        const val NORMAL_SPEED = 1f

        /** The web's "slow" button (SLOW_RATE). */
        const val SLOW_SPEED = 0.6f
    }
}
