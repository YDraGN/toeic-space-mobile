package com.toeicspace.android.feature.studytools.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.toeicspace.android.feature.studytools.alarm.AndroidDeviceClock
import com.toeicspace.android.feature.studytools.domain.StudyTimer
import com.toeicspace.android.feature.studytools.domain.TimerPhase
import kotlinx.coroutines.delay
import kotlin.time.Duration

private const val SECOND_MILLIS = 1_000L

/**
 * What is left of [timer], read again as each second ends while the app is on screen. It is worked
 * out from the stored end every time, so a slow frame or a pause never adds up.
 */
@Composable
internal fun rememberTimeLeft(timer: StudyTimer?): Duration {
    if (timer == null) return Duration.ZERO
    val context = LocalContext.current
    val clock = remember(context) { AndroidDeviceClock(context.applicationContext ?: context) }
    var left by remember(timer) { mutableStateOf(timer.remaining(clock.now())) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(timer, lifecycle) {
        if (timer.phase != TimerPhase.RUNNING) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                left = timer.remaining(clock.now())
                if (left <= Duration.ZERO) break
                delay((left.inWholeMilliseconds - 1) % SECOND_MILLIS + 1)
            }
        }
    }
    return left
}
