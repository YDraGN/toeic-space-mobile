package com.toeicspace.android.feature.studytools.domain

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/**
 * The clocks at one moment. [wallMillis] can be changed by the learner; [elapsedMillis] only runs
 * forward, but starts again with every boot, which [bootCount] tells apart.
 */
data class DeviceTime(
    val wallMillis: Long,
    val elapsedMillis: Long,
    val bootCount: Int,
)

fun interface DeviceClock {
    fun now(): DeviceTime
}

enum class TimerPhase { RUNNING, PAUSED, FINISHED }

/**
 * The study countdown. While it runs, the time left is worked out from the stored end and never
 * counted down, so it is right after the app was closed, killed or the phone restarted.
 */
@Serializable
data class StudyTimer(
    val phase: TimerPhase,
    val totalMillis: Long,
    /** Wall clock, to show. */
    val startedAt: Long,
    val endsAt: Long,
    /** Counts within the boot [bootCount]; after a restart [endsAt] takes over. */
    val endsAtElapsed: Long,
    val bootCount: Int,
    /** Only meaningful while paused. */
    val pausedLeftMillis: Long = 0,
    val content: StudyContent? = null,
    /** Whose [content] it is; another account on this phone does not get to see it. */
    val ownerId: String = "",
    /** Ring and vibrate at the end. */
    val hasAlert: Boolean = true,
    /** "Nghỉ 5 phút". */
    val isBreak: Boolean = false,
) {
    val total: Duration get() = totalMillis.milliseconds

    fun remaining(now: DeviceTime): Duration =
        when (phase) {
            TimerPhase.FINISHED -> Duration.ZERO
            TimerPhase.PAUSED -> pausedLeftMillis.milliseconds
            TimerPhase.RUNNING -> {
                val left =
                    if (now.bootCount == bootCount) {
                        endsAtElapsed - now.elapsedMillis
                    } else {
                        endsAt - now.wallMillis
                    }
                left.coerceIn(0, totalMillis).milliseconds
            }
        }

    fun paused(now: DeviceTime): StudyTimer =
        if (phase != TimerPhase.RUNNING) {
            this
        } else {
            copy(
                phase = TimerPhase.PAUSED,
                pausedLeftMillis = remaining(now).inWholeMilliseconds,
            )
        }

    fun resumed(now: DeviceTime): StudyTimer =
        if (phase != TimerPhase.PAUSED) this else runningFor(pausedLeftMillis.milliseconds, now)

    fun extended(
        by: Duration,
        now: DeviceTime,
    ): StudyTimer {
        val longer = copy(totalMillis = totalMillis + by.inWholeMilliseconds)
        return when (phase) {
            TimerPhase.RUNNING -> longer.runningFor(remaining(now) + by, now)
            TimerPhase.PAUSED ->
                longer.copy(pausedLeftMillis = pausedLeftMillis + by.inWholeMilliseconds)
            TimerPhase.FINISHED -> this
        }
    }

    /** The same time left, tied to the clocks as they are [now]: after a restart or a clock change. */
    fun resynced(now: DeviceTime): StudyTimer =
        if (phase != TimerPhase.RUNNING) this else runningFor(remaining(now), now)

    /**
     * Whether the end is still worth ringing for. Late within the same boot means Android held the
     * alarm back; after a restart it may have been hours ago.
     */
    fun ringsAt(now: DeviceTime): Boolean =
        hasAlert &&
            (
                now.bootCount == bootCount ||
                    now.wallMillis - endsAt <= RingLateLimit.inWholeMilliseconds
            )

    /** Nobody answered a finished timer for so long that it says nothing anymore. */
    fun isStale(now: DeviceTime): Boolean =
        phase == TimerPhase.FINISHED &&
            abs(now.wallMillis - endsAt) > KeepFinished.inWholeMilliseconds

    /** The end has come; [endsAt] stays the moment it should have rung. */
    fun finished(): StudyTimer = copy(phase = TimerPhase.FINISHED)

    private fun runningFor(
        left: Duration,
        now: DeviceTime,
    ): StudyTimer =
        copy(
            phase = TimerPhase.RUNNING,
            endsAt = now.wallMillis + left.inWholeMilliseconds,
            endsAtElapsed = now.elapsedMillis + left.inWholeMilliseconds,
            bootCount = now.bootCount,
            pausedLeftMillis = 0,
        )

    companion object {
        /** "Thêm 5 phút", "Học thêm 5 phút" and "Nghỉ 5 phút". */
        val ShortStep: Duration = 5.minutes

        val DefaultLength: Duration = 25.minutes

        /** The end is announced quietly when the phone was off for longer than this after it. */
        val RingLateLimit: Duration = 5.minutes

        /** A finished timer nobody answered is forgotten after this. */
        val KeepFinished: Duration = 1.hours

        fun start(
            length: Duration,
            now: DeviceTime,
            content: StudyContent?,
            hasAlert: Boolean,
            isBreak: Boolean = false,
            ownerId: String = "",
        ): StudyTimer =
            StudyTimer(
                phase = TimerPhase.RUNNING,
                totalMillis = length.inWholeMilliseconds,
                startedAt = now.wallMillis,
                endsAt = now.wallMillis + length.inWholeMilliseconds,
                endsAtElapsed = now.elapsedMillis + length.inWholeMilliseconds,
                bootCount = now.bootCount,
                content = content,
                ownerId = ownerId,
                hasAlert = hasAlert,
                isBreak = isBreak,
            )
    }
}
