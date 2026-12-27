package com.toeicspace.android.feature.exam.presentation.player

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class AudioState(
    val url: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val speed: Float = 1f,
    val hasError: Boolean = false,
)

/** The listening audio of the exam player: one track at a time (the current group's). */
interface ExamAudio {
    val state: StateFlow<AudioState>

    /** Loads [url] (null stops). The same url keeps its position. */
    fun load(
        url: String?,
        autoPlay: Boolean,
    )

    fun togglePlay()

    fun seekBy(deltaMs: Long)

    fun seekTo(positionMs: Long)

    fun setSpeed(speed: Float)

    fun pause()

    fun release()
}

/**
 * Media3 ExoPlayer behind [ExamAudio]. Owned by the player view model, so the audio carries on
 * across rotation and is released with the exam. Practice media are public, so no auth header.
 */
class ExoExamAudio
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) : ExamAudio {
        private val player: ExoPlayer =
            ExoPlayer
                .Builder(context)
                .setAudioAttributes(AudioAttributes.DEFAULT, true)
                .setHandleAudioBecomingNoisy(true)
                .build()
        private val handler = Handler(Looper.getMainLooper())
        private val _state = MutableStateFlow(AudioState())
        override val state: StateFlow<AudioState> = _state.asStateFlow()

        private val ticker =
            object : Runnable {
                override fun run() {
                    publish()
                    if (player.isPlaying) handler.postDelayed(this, TICK_MS)
                }
            }

        private val listener =
            object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    publish()
                    handler.removeCallbacks(ticker)
                    if (isPlaying) handler.post(ticker)
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) player.pause()
                    publish()
                }

                override fun onPlayerError(error: PlaybackException) {
                    _state.update {
                        it.copy(
                            hasError = true,
                            isPlaying = false,
                            isBuffering = false,
                        )
                    }
                }
            }

        init {
            player.addListener(listener)
        }

        override fun load(
            url: String?,
            autoPlay: Boolean,
        ) {
            if (url == _state.value.url) return
            player.stop()
            player.clearMediaItems()
            _state.update { AudioState(url = url, speed = it.speed) }
            if (url == null) return
            player.setMediaItem(MediaItem.fromUri(url))
            player.playWhenReady = autoPlay
            player.prepare()
        }

        override fun togglePlay() {
            if (_state.value.url == null) return
            if (_state.value.hasError) {
                // Retry a failed load.
                _state.update { it.copy(hasError = false) }
                player.prepare()
            }
            if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
            if (player.isPlaying) player.pause() else player.play()
        }

        override fun seekBy(deltaMs: Long) = seekTo(player.currentPosition + deltaMs)

        override fun seekTo(positionMs: Long) {
            val duration = player.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
            player.seekTo(positionMs.coerceIn(0, duration))
            publish()
        }

        override fun setSpeed(speed: Float) {
            player.playbackParameters = PlaybackParameters(speed)
            _state.update { it.copy(speed = speed) }
        }

        override fun pause() = player.pause()

        override fun release() {
            handler.removeCallbacks(ticker)
            player.removeListener(listener)
            player.release()
        }

        private fun publish() {
            _state.update {
                it.copy(
                    isPlaying = player.isPlaying,
                    isBuffering = player.playbackState == Player.STATE_BUFFERING,
                    positionMs = player.currentPosition.coerceAtLeast(0),
                    durationMs = player.duration.coerceAtLeast(0),
                )
            }
        }

        private companion object {
            const val TICK_MS = 250L
        }
    }

@Module
@InstallIn(ViewModelComponent::class)
internal abstract class ExamAudioModule {
    @Binds
    abstract fun bindExamAudio(impl: ExoExamAudio): ExamAudio
}
