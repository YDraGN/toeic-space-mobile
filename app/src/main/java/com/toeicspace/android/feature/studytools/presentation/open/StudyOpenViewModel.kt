package com.toeicspace.android.feature.studytools.presentation.open

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.database.OfflineOwner
import com.toeicspace.android.feature.studytools.alarm.StudyNotifier
import com.toeicspace.android.feature.studytools.alarm.StudyTapExtras
import com.toeicspace.android.feature.studytools.alarm.StudyTimerController
import com.toeicspace.android.feature.studytools.data.StudyToolsStore
import com.toeicspace.android.feature.studytools.domain.StudyCatalog
import com.toeicspace.android.feature.studytools.domain.StudyContent
import com.toeicspace.android.feature.studytools.domain.StudyTimer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

/** Nobody waits longer than this for the app to work out the next lesson. */
private val NextLessonTimeout = 4.seconds

sealed interface StudyOpenRequest {
    data object Timer : StudyOpenRequest

    /** Still [StudyContent.isNext] when the next lesson could not be found out. */
    data class Lesson(
        val content: StudyContent,
    ) : StudyOpenRequest
}

data class StudyOpenUiState(
    /** Waits until the app is past the splash screen and signing in. */
    val request: StudyOpenRequest? = null,
    val isFindingLesson: Boolean = false,
)

/** Belongs to the activity: takes taps on the study notifications and opens lessons over any page. */
@HiltViewModel
class StudyOpenViewModel
    @Inject
    constructor(
        private val store: StudyToolsStore,
        private val owner: OfflineOwner,
        private val catalog: StudyCatalog,
        private val notifier: StudyNotifier,
        private val controller: StudyTimerController,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(StudyOpenUiState())
        val uiState: StateFlow<StudyOpenUiState> = _uiState.asStateFlow()

        val timer: StateFlow<StudyTimer?> = controller.timer

        private var job: Job? = null

        /** [data] reads the extras of an intent; those of other notifications have none of ours. */
        fun onTapped(data: (key: String) -> String?) {
            if (data(StudyTapExtras.TIMER) != null) {
                job?.cancel()
                _uiState.value = StudyOpenUiState(request = StudyOpenRequest.Timer)
                return
            }
            val reminderId = data(StudyTapExtras.REMINDER_ID) ?: return
            // The action button, unlike the notification itself, does not put it away.
            notifier.dismissReminder(reminderId)
            job?.cancel()
            job =
                viewModelScope.launch {
                    // Of whoever uses the app now: one from another account just opens the app.
                    val reminders = store.reminders(owner.currentId()).first()
                    val content = reminders.firstOrNull { it.id == reminderId }?.content
                    if (content != null) find(content)
                }
        }

        fun open(content: StudyContent) {
            job?.cancel()
            job = viewModelScope.launch { find(content) }
        }

        private suspend fun find(content: StudyContent) {
            val lesson =
                if (content.isNext) {
                    _uiState.value = StudyOpenUiState(isFindingLesson = true)
                    withTimeoutOrNull(NextLessonTimeout) {
                        catalog.next(content.kind, content.group)
                    } ?: content
                } else {
                    content
                }
            _uiState.value = StudyOpenUiState(request = StudyOpenRequest.Lesson(lesson))
        }

        fun onOpened() = _uiState.update { it.copy(request = null) }

        /** Notifications may have been allowed since, and the countdown belongs in the shade. */
        fun onResume() {
            viewModelScope.launch { controller.sync() }
        }

        fun onTimerDone() {
            viewModelScope.launch { controller.end() }
        }

        fun onStudyMore() {
            viewModelScope.launch { controller.studyMore() }
        }

        fun onTakeBreak() {
            viewModelScope.launch { controller.takeBreak() }
        }
    }
