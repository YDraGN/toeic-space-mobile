package com.toeicspace.android.feature.studytools.presentation.entry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.Clock
import com.toeicspace.android.feature.studytools.alarm.ReminderManager
import com.toeicspace.android.feature.studytools.alarm.StudyTimerController
import com.toeicspace.android.feature.studytools.alarm.ZoneProvider
import com.toeicspace.android.feature.studytools.data.StudyToolsStore
import com.toeicspace.android.feature.studytools.domain.StudyTimer
import com.toeicspace.android.feature.studytools.domain.TimerPhase
import com.toeicspace.android.feature.studytools.domain.nextToRing
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import kotlin.time.Duration

data class StudyToolsKeyUiState(
    /** Reminders need an account. */
    val isGuest: Boolean = false,
    /** Null when no reminder is on. */
    val nextRing: Instant? = null,
    val now: Instant = Instant.EPOCH,
    val zone: ZoneId = ZoneId.systemDefault(),
    val timerLength: Duration = StudyTimer.DefaultLength,
    /** Running or paused. */
    val timer: StudyTimer? = null,
)

/** The key "Đặt giờ học" in the header of the tabs. */
@HiltViewModel
class StudyToolsKeyViewModel
    @Inject
    constructor(
        manager: ReminderManager,
        controller: StudyTimerController,
        store: StudyToolsStore,
        private val clock: Clock,
        private val zones: ZoneProvider,
    ) : ViewModel() {
        private val now = MutableStateFlow(readNow())

        val uiState: StateFlow<StudyToolsKeyUiState> =
            combine(
                manager.isGuest,
                manager.reminders,
                controller.timer,
                store.timerDefaults,
                now,
            ) { isGuest, reminders, timer, defaults, now ->
                val zone = zones.current()
                StudyToolsKeyUiState(
                    isGuest = isGuest,
                    nextRing = reminders.nextToRing(now, zone)?.second?.ringAt,
                    now = now,
                    zone = zone,
                    timerLength = defaults.length,
                    timer = timer?.takeIf { it.phase != TimerPhase.FINISHED },
                )
            }.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_MILLIS),
                StudyToolsKeyUiState(),
            )

        /** "Lần tới" is said from the moment the menu opens. */
        fun onMenuOpen() {
            now.value = readNow()
        }

        private fun readNow(): Instant = Instant.ofEpochMilli(clock.nowMillis())

        private companion object {
            const val STOP_MILLIS = 5_000L
        }
    }
