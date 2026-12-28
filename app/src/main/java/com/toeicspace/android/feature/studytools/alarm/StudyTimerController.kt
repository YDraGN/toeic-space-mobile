package com.toeicspace.android.feature.studytools.alarm

import com.toeicspace.android.core.database.GUEST_OWNER_ID
import com.toeicspace.android.core.database.OfflineOwner
import com.toeicspace.android.feature.studytools.data.StudyToolsStore
import com.toeicspace.android.feature.studytools.data.TimerDefaults
import com.toeicspace.android.feature.studytools.domain.DeviceClock
import com.toeicspace.android.feature.studytools.domain.DeviceTime
import com.toeicspace.android.feature.studytools.domain.StudyContent
import com.toeicspace.android.feature.studytools.domain.StudyTimer
import com.toeicspace.android.feature.studytools.domain.TimerPhase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * The study timer of this phone. Every change goes through here, whether it comes from a page,
 * the notification or an alarm, and leaves the saved timer, the alarm and the notification in step.
 */
@Singleton
class StudyTimerController
    @Inject
    constructor(
        private val store: StudyToolsStore,
        private val owner: OfflineOwner,
        private val alarms: StudyAlarms,
        private val notifier: StudyNotifier,
        private val clock: DeviceClock,
    ) {
        private val mutex = Mutex()
        private val _timer = MutableStateFlow<StudyTimer?>(null)

        /** Null when no timer is set. */
        val timer: StateFlow<StudyTimer?> = _timer.asStateFlow()

        /** A guest times without a lesson. */
        val isGuest: Flow<Boolean> = owner.isGuest

        fun now(): DeviceTime = clock.now()

        /**
         * Runs for as long as the app does. While the app is alive the end is on time to the second
         * without the alarm, which Android may hold back.
         */
        suspend fun follow() {
            sync()
            _timer.collectLatest { timer ->
                if (timer?.phase != TimerPhase.RUNNING) return@collectLatest
                // Rounded up, and asked again: this delay stands still while the phone sleeps.
                while (true) {
                    val left = timer.remaining(clock.now())
                    if (left <= Duration.ZERO) break
                    delay(left + 1.milliseconds)
                }
                sync()
            }
        }

        /** What an account was going to study is not for another account, nor for a guest. */
        suspend fun followOwner() =
            owner.id.collect { ownerId ->
                update { timer, _ ->
                    val isTheirs = timer?.ownerId == ownerId && ownerId != GUEST_OWNER_ID
                    if (timer?.content != null && !isTheirs) {
                        timer.copy(content = null)
                    } else {
                        timer
                    }
                }
            }

        suspend fun start(
            length: Duration,
            content: StudyContent?,
            hasAlert: Boolean,
        ) {
            store.saveTimerDefaults(TimerDefaults(length = length, hasAlert = hasAlert))
            val ownerId = owner.currentId()
            val allowedContent = content.takeUnless { ownerId == GUEST_OWNER_ID }
            update { _, now ->
                StudyTimer.start(length, now, allowedContent, hasAlert, ownerId = ownerId)
            }
        }

        suspend fun pause() = update { timer, now -> timer?.paused(now) }

        suspend fun resume() = update { timer, now -> timer?.resumed(now) }

        /** "Thêm 5 phút" while it runs or is paused. */
        suspend fun addTime() = update { timer, now -> timer?.extended(StudyTimer.ShortStep, now) }

        /** Ends it early, or puts away the finished one ("Tắt chuông" on the page). */
        suspend fun end() = update { _, _ -> null }

        /** "Học thêm 5 phút". */
        suspend fun studyMore() = startShort(isBreak = false)

        /** "Nghỉ 5 phút". */
        suspend fun takeBreak() = startShort(isBreak = true)

        private suspend fun startShort(isBreak: Boolean) =
            update { last, now ->
                if (last?.phase != TimerPhase.FINISHED) {
                    last
                } else {
                    StudyTimer.start(
                        length = StudyTimer.ShortStep,
                        now = now,
                        content = last.content,
                        hasAlert = last.hasAlert,
                        isBreak = isBreak,
                        ownerId = last.ownerId,
                    )
                }
            }

        /** After the alarm, a restart, a clock change or the app starting. */
        suspend fun sync() = update { timer, now -> timer?.resynced(now) }

        /** The ringing notification timed out: what it said stays, without the noise. */
        suspend fun onRingTimeout() =
            mutex.withLock {
                val timer = _timer.value ?: store.timer()
                if (timer?.phase ==
                    TimerPhase.FINISHED
                ) {
                    notifier.showTimerEnd(timer, isLoud = false)
                }
            }

        private suspend fun update(change: (StudyTimer?, DeviceTime) -> StudyTimer?) =
            mutex.withLock {
                val now = clock.now()
                val saved = _timer.value ?: store.timer()
                val before = saved?.settled(now)?.takeUnless { it.isStale(now) }
                // Too late to pause or extend: the end came first.
                val after = change(before, now)?.settled(now)
                if (after != saved) store.saveTimer(after)
                _timer.value = after
                announce(saved, after, now)
            }

        private fun StudyTimer.settled(now: DeviceTime): StudyTimer =
            if (phase == TimerPhase.RUNNING && remaining(now) == Duration.ZERO) finished() else this

        private fun announce(
            saved: StudyTimer?,
            after: StudyTimer?,
            now: DeviceTime,
        ) {
            when (after?.phase) {
                null -> {
                    alarms.setTimerEnd(null)
                    if (saved != null) notifier.dismissTimer()
                }
                TimerPhase.RUNNING -> {
                    alarms.setTimerEnd(after.endsAtElapsed)
                    notifier.showTimer(after)
                }
                TimerPhase.PAUSED -> {
                    alarms.setTimerEnd(null)
                    notifier.showTimer(after)
                }
                TimerPhase.FINISHED -> {
                    alarms.setTimerEnd(null)
                    if (saved?.phase != TimerPhase.FINISHED) {
                        notifier.showTimerEnd(after, isLoud = after.ringsAt(now))
                    }
                }
            }
        }
    }
