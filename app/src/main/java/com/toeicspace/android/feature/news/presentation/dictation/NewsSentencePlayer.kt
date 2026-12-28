package com.toeicspace.android.feature.news.presentation.dictation

import com.toeicspace.android.feature.dictation.domain.DictationAudio
import com.toeicspace.android.feature.news.domain.DeviceVoice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * Reads one sentence at a time. Articles have no recording, so the server's neural speech reads
 * them; the device's voice (what the web uses) takes over when the sentence is too long for the
 * server or its clip fails. [onFailed] is called when neither can read it.
 */
internal class NewsSentencePlayer(
    private val clips: DictationAudio,
    private val voice: DeviceVoice,
    scope: CoroutineScope,
    onFailed: () -> Unit,
) {
    private data class Request(
        val text: String,
        val speed: Float,
    )

    /** The sentence whose clip is playing, to be read by [voice] if the clip fails. */
    private var clip: Request? = null

    val isPlaying: Flow<Boolean> =
        combine(clips.isPlaying, voice.isSpeaking) { clip, speech -> clip || speech }

    init {
        scope.launch {
            clips.failures.drop(1).collect {
                val failed = clip ?: return@collect
                clip = null
                voice.speak(failed.text, failed.speed)
            }
        }
        scope.launch { voice.failures.drop(1).collect { onFailed() } }
    }

    /** [url] is the server's clip of [text], null when it has none. */
    fun play(
        text: String,
        url: String?,
        speed: Float,
    ) {
        stop()
        if (url == null) {
            voice.speak(text, speed)
        } else {
            clip = Request(text, speed)
            clips.play(url, speed)
        }
    }

    fun stop() {
        clip = null
        clips.stop()
        voice.stop()
    }

    fun release() {
        clip = null
        clips.release()
        voice.release()
    }
}
