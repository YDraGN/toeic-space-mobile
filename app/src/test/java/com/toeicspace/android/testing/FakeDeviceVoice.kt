package com.toeicspace.android.testing

import com.toeicspace.android.feature.news.domain.DeviceVoice
import kotlinx.coroutines.flow.MutableStateFlow

class FakeDeviceVoice : DeviceVoice {
    override val isSpeaking = MutableStateFlow(false)
    override val failures = MutableStateFlow(0)
    val spoken = mutableListOf<Pair<String, Float>>()
    var released = false
        private set

    override fun speak(
        text: String,
        speed: Float,
    ) {
        spoken += text to speed
        isSpeaking.value = true
    }

    fun fail() {
        isSpeaking.value = false
        failures.value++
    }

    override fun stop() {
        isSpeaking.value = false
    }

    override fun release() {
        released = true
    }
}
