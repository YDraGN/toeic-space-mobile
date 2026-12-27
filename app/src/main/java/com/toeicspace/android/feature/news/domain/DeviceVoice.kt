package com.toeicspace.android.feature.news.domain

import kotlinx.coroutines.flow.StateFlow

/** Reads English with the device's own text-to-speech; a new [speak] replaces the last one. */
interface DeviceVoice {
    /** True from [speak] until the text is read, stopped or has failed. */
    val isSpeaking: StateFlow<Boolean>

    /** Goes up each time a text could not be read (no engine, no English voice, engine error). */
    val failures: StateFlow<Int>

    fun speak(
        text: String,
        speed: Float,
    )

    fun stop()

    fun release()
}
