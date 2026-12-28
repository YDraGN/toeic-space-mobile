package com.toeicspace.android.feature.studytools.presentation.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.feature.studytools.alarm.StudyPermissionChecker
import com.toeicspace.android.feature.studytools.alarm.StudyTimerController
import com.toeicspace.android.feature.studytools.data.StudyToolsStore
import com.toeicspace.android.feature.studytools.domain.PermissionNotice
import com.toeicspace.android.feature.studytools.domain.StudyContent
import com.toeicspace.android.feature.studytools.domain.StudyTimer
import com.toeicspace.android.feature.studytools.domain.TimerPhase
import com.toeicspace.android.feature.studytools.domain.notice
import com.toeicspace.android.feature.studytools.domain.shouldAskForNotifications
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration

data class TimerUiState(
    /** Choosing a lesson needs an account. */
    val isGuest: Boolean = false,
    /** What the wheels say. */
    val length: Duration = StudyTimer.DefaultLength,
    val hasAlert: Boolean = true,
    /** Opened as the timer starts; null just counts. */
    val content: StudyContent? = null,
    /** Running or paused; a finished one is shown over whatever page is open. */
    val timer: StudyTimer? = null,
    val notice: PermissionNotice? = null,
    val isAskingForNotifications: Boolean = false,
    /** To open now, once. */
    val contentToOpen: StudyContent? = null,
) {
    val canStart: Boolean get() = length > Duration.ZERO
}

/** Sets the study timer and follows the one that runs. */
@HiltViewModel
class TimerViewModel
    @Inject
    constructor(
        private val controller: StudyTimerController,
        private val store: StudyToolsStore,
        private val permissions: StudyPermissionChecker,
    ) : ViewModel() {
        private val _uiState =
            MutableStateFlow(TimerUiState(notice = permissions.forTimer().notice()))
        val uiState: StateFlow<TimerUiState> = _uiState.asStateFlow()

        private var isLessonWaiting = false

        init {
            viewModelScope.launch {
                val defaults = store.timerDefaults.first()
                _uiState.update { it.copy(length = defaults.length, hasAlert = defaults.hasAlert) }
            }
            viewModelScope.launch {
                controller.isGuest.collect { isGuest ->
                    _uiState.update {
                        it.copy(isGuest = isGuest, content = it.content.takeUnless { isGuest })
                    }
                }
            }
            viewModelScope.launch {
                controller.timer.collect { timer ->
                    _uiState.update {
                        it.copy(timer = timer?.takeIf { t -> t.phase != TimerPhase.FINISHED })
                    }
                }
            }
        }

        fun onResume() {
            // Back from Android's question about notifications.
            val opensLesson = isLessonWaiting
            isLessonWaiting = false
            _uiState.update {
                it.copy(
                    notice = permissions.forTimer().notice(),
                    contentToOpen = if (opensLesson) it.timer?.content else it.contentToOpen,
                )
            }
        }

        fun onLengthChange(length: Duration) = _uiState.update { it.copy(length = length) }

        fun onAlertChange(hasAlert: Boolean) = _uiState.update { it.copy(hasAlert = hasAlert) }

        fun onContentChange(content: StudyContent?) =
            _uiState.update { it.copy(content = content.takeUnless { _ -> it.isGuest }) }

        /** Counts from the tap on; the question about notifications must not hold it up. */
        fun onStartClick() {
            val state = _uiState.value
            if (!state.canStart || state.timer != null) return
            viewModelScope.launch {
                controller.start(state.length, state.content, state.hasAlert)
                val isAsking =
                    permissions
                        .forTimer()
                        .shouldAskForNotifications(store.wasNotificationAsked())
                _uiState.update {
                    it.copy(
                        isAskingForNotifications = isAsking,
                        contentToOpen = state.content.takeUnless { isAsking },
                    )
                }
            }
        }

        /** The lesson waits for the answer, or Android's question would come up over it. */
        fun onNotificationsAnswered(isAllowed: Boolean) {
            isLessonWaiting = isAllowed
            _uiState.update {
                it.copy(
                    isAskingForNotifications = false,
                    contentToOpen = it.content.takeUnless { isAllowed },
                )
            }
            viewModelScope.launch { store.setNotificationAsked() }
        }

        fun onStudyClick() = _uiState.update { it.copy(contentToOpen = it.timer?.content) }

        fun onContentOpened() = _uiState.update { it.copy(contentToOpen = null) }

        fun onPauseClick() {
            viewModelScope.launch { controller.pause() }
        }

        fun onResumeClick() {
            viewModelScope.launch { controller.resume() }
        }

        fun onAddTimeClick() {
            viewModelScope.launch { controller.addTime() }
        }

        fun onEndClick() {
            viewModelScope.launch { controller.end() }
        }
    }
