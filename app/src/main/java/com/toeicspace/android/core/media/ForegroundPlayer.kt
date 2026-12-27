package com.toeicspace.android.core.media

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer

/**
 * An ExoPlayer for media heard while the app is on screen. It takes audio focus, so other apps go
 * quiet and a call pauses it, and it pauses when the headphones are unplugged.
 */
fun foregroundPlayer(
    context: Context,
    @C.AudioContentType contentType: Int,
): ExoPlayer =
    ExoPlayer
        .Builder(context)
        .setAudioAttributes(
            AudioAttributes
                .Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(contentType)
                .build(),
            // Audio focus is handled by the player.
            true,
        ).setHandleAudioBecomingNoisy(true)
        .build()
