package com.toeicspace.android.feature.news.presentation.article

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import java.util.Locale

/**
 * Reads English words aloud with the device's text-to-speech engine (en-US). [isReady] stays false
 * when the device has no engine or no English voice, so the speak button is hidden instead of dead.
 */
@Stable
internal class EnglishSpeaker(
    context: Context,
) {
    var isReady: Boolean by mutableStateOf(false)
        private set

    private var engine: TextToSpeech? = null

    init {
        engine =
            TextToSpeech(context.applicationContext) { status ->
                val tts = engine
                if (status == TextToSpeech.SUCCESS && tts != null) {
                    val result = tts.setLanguage(Locale.US)
                    isReady =
                        result != TextToSpeech.LANG_MISSING_DATA &&
                        result != TextToSpeech.LANG_NOT_SUPPORTED
                }
            }
    }

    fun speak(text: String) {
        if (!isReady) return
        engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID)
    }

    fun shutdown() {
        isReady = false
        engine?.stop()
        engine?.shutdown()
        engine = null
    }

    private companion object {
        const val UTTERANCE_ID = "news_word"
    }
}

/** One speaker for the screen, released when it leaves. Null in previews (no engine there). */
@Composable
internal fun rememberEnglishSpeaker(): EnglishSpeaker? {
    if (LocalInspectionMode.current) return null
    val context = LocalContext.current
    val speaker = remember { EnglishSpeaker(context) }
    DisposableEffect(speaker) { onDispose { speaker.shutdown() } }
    return speaker
}
