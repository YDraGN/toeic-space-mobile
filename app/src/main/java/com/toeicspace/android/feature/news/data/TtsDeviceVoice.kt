package com.toeicspace.android.feature.news.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.toeicspace.android.feature.news.domain.DeviceVoice
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import javax.inject.Inject

/**
 * [TextToSpeech] in US English. The engine starts on the first [speak], and pauses other apps while
 * it reads (it does not ask for audio focus by itself, unlike the media player).
 */
internal class TtsDeviceVoice
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : DeviceVoice {
        private val _isSpeaking = MutableStateFlow(false)
        override val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

        private val _failures = MutableStateFlow(0)
        override val failures: StateFlow<Int> = _failures.asStateFlow()

        private val audioManager = context.getSystemService(AudioManager::class.java)
        private val attributes =
            AudioAttributes
                .Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        private val focusRequest =
            AudioFocusRequest
                .Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attributes)
                .setOnAudioFocusChangeListener { change ->
                    if (change < 0) stop()
                }.build()

        private var engine: TextToSpeech? = null
        private var ready = false
        private var initFailed = false
        private var pending: Pair<String, Float>? = null

        /** Callbacks of a replaced or stopped text come late and are ignored by this id. */
        @Volatile private var currentId: String? = null
        private var lastId = 0

        // Called on a binder thread.
        private val listener =
            object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit

                override fun onDone(utteranceId: String?) {
                    if (utteranceId == currentId) finish()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (utteranceId == currentId) fail()
                }

                override fun onError(
                    utteranceId: String?,
                    errorCode: Int,
                ) {
                    if (utteranceId == currentId) fail()
                }
            }

        override fun speak(
            text: String,
            speed: Float,
        ) {
            currentId = null
            _isSpeaking.value = true
            if (ready) {
                read(text, speed)
                return
            }
            pending = text to speed
            if (engine != null) return
            initFailed = false
            val tts = TextToSpeech(context, ::onEngineReady)
            // Without any engine installed the failure is reported before the constructor returns.
            if (!initFailed) engine = tts
        }

        private fun onEngineReady(status: Int) {
            val tts = engine
            ready = status == TextToSpeech.SUCCESS && tts != null && tts.configure()
            val waiting = pending
            pending = null
            when {
                ready -> waiting?.let { (text, speed) -> read(text, speed) }
                else -> {
                    // Dropped, so the next try sees a voice installed in the meantime.
                    initFailed = true
                    tts?.shutdown()
                    engine = null
                    if (waiting != null) fail()
                }
            }
        }

        private fun TextToSpeech.configure(): Boolean {
            setAudioAttributes(attributes)
            setOnUtteranceProgressListener(listener)
            return setLanguage(Locale.US) >= TextToSpeech.LANG_AVAILABLE
        }

        private fun read(
            text: String,
            speed: Float,
        ) {
            val tts = engine ?: return fail()
            val focus = audioManager.requestAudioFocus(focusRequest)
            if (focus != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return fail()
            val id = "news_sentence_${++lastId}"
            currentId = id
            tts.setSpeechRate(speed)
            if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) fail()
        }

        private fun finish() {
            currentId = null
            _isSpeaking.value = false
            audioManager.abandonAudioFocusRequest(focusRequest)
        }

        private fun fail() {
            finish()
            _failures.update { it + 1 }
        }

        override fun stop() {
            pending = null
            finish()
            engine?.stop()
        }

        override fun release() {
            stop()
            engine?.shutdown()
            engine = null
            ready = false
        }
    }
