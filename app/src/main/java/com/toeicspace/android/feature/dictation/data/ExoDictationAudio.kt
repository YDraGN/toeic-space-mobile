package com.toeicspace.android.feature.dictation.data

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.toeicspace.android.core.media.foregroundPlayer
import com.toeicspace.android.feature.dictation.domain.DictationAudio
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/**
 * Media3 player for the sentence clips. Created lazily on the first [play] (on the main thread,
 * where the view model calls it), so a screen that never plays costs nothing; one per play screen.
 */
internal class ExoDictationAudio
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : DictationAudio {
        private val _isPlaying = MutableStateFlow(false)
        override val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

        private val _failures = MutableStateFlow(0)
        override val failures: StateFlow<Int> = _failures.asStateFlow()

        private var player: ExoPlayer? = null
        private var currentUrl: String? = null

        private val listener =
            object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED || playbackState == Player.STATE_IDLE) {
                        _isPlaying.value = false
                    }
                }

                // Headphones unplugged or another app took the audio: the clip stopped by itself.
                override fun onPlayWhenReadyChanged(
                    playWhenReady: Boolean,
                    reason: Int,
                ) {
                    if (!playWhenReady) _isPlaying.value = false
                }

                override fun onPlayerError(error: PlaybackException) {
                    _isPlaying.value = false
                    currentUrl = null
                    _failures.update { it + 1 }
                }
            }

        private fun player(): ExoPlayer =
            player ?: foregroundPlayer(context, C.AUDIO_CONTENT_TYPE_SPEECH).also {
                it.addListener(listener)
                player = it
            }

        override fun play(
            url: String,
            speed: Float,
        ) {
            val exo = player()
            // The same clip replays from the start without downloading it again.
            if (url != currentUrl) {
                exo.setMediaItem(MediaItem.fromUri(url))
                exo.prepare()
                currentUrl = url
            } else if (exo.playbackState == Player.STATE_IDLE) {
                exo.prepare()
            }
            exo.playbackParameters = PlaybackParameters(speed)
            exo.seekTo(0)
            exo.playWhenReady = true
            // Stays false when audio focus is refused (during a call).
            _isPlaying.value = exo.playWhenReady
        }

        override fun stop() {
            player?.pause()
            _isPlaying.value = false
        }

        override fun release() {
            player?.removeListener(listener)
            player?.release()
            player = null
            currentUrl = null
            _isPlaying.value = false
        }
    }
