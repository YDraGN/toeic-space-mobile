package com.toeicspace.android.feature.studytools.presentation.reminder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.Clock
import com.toeicspace.android.feature.studytools.alarm.ReminderManager
import com.toeicspace.android.feature.studytools.alarm.StudyPermissionChecker
import com.toeicspace.android.feature.studytools.alarm.ZoneProvider
import com.toeicspace.android.feature.studytools.data.StudyToolsStore
import com.toeicspace.android.feature.studytools.domain.PermissionNotice
import com.toeicspace.android.feature.studytools.domain.Reminder
import com.toeicspace.android.feature.studytools.domain.ReminderOccurrence
import com.toeicspace.android.feature.studytools.domain.nextToRing
import com.toeicspace.android.feature.studytools.domain.notice
import com.toeicspace.android.feature.studytools.domain.shouldAskForNotifications
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject

data class ReminderUiState(
    val isLoading: Boolean = true,
    /** A guest is asked to sign in instead. */
    val isGuest: Boolean = false,
    /** By time of day. */
    val reminders: List<Reminder> = emptyList(),
    val next: Pair<Reminder, ReminderOccurrence>? = null,
    /** The form on screen, if any. */
    val editor: ReminderEditor? = null,
    val now: Instant = Instant.EPOCH,
    val zone: ZoneId = ZoneId.systemDefault(),
    /** What stands between the reminders and the learner. */
    val notice: PermissionNotice? = null,
    val isAskingForNotifications: Boolean = false,
)

/** The reminders and the form to change one, side by side on tablets and in turn on phones. */
@HiltViewModel
class ReminderViewModel
    @Inject
    constructor(
        private val manager: ReminderManager,
        private val store: StudyToolsStore,
        private val permissions: StudyPermissionChecker,
        private val clock: Clock,
        private val zones: ZoneProvider,
    ) : ViewModel() {
        private val _uiState =
            MutableStateFlow(ReminderUiState(now = now(), zone = zones.current()))
        val uiState: StateFlow<ReminderUiState> = _uiState.asStateFlow()

        init {
            viewModelScope.launch {
                val access = combine(manager.isGuest, manager.reminders, ::Pair)
                access.collect { (isGuest, reminders) ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isGuest = isGuest,
                            reminders =
                                reminders.sortedWith(
                                    compareBy({ r -> r.time }, { r -> r.id }),
                                ),
                            // Gone with the account it belongs to.
                            editor =
                                it.editor?.takeIf { e ->
                                    !isGuest && (e.isNew || reminders.any { r -> r.id == e.id })
                                },
                        )
                    }
                    refresh()
                }
            }
        }

        /** The day, the time zone and the phone's settings may have changed since. */
        fun onResume() = refresh()

        private fun refresh() =
            _uiState.update {
                val now = now()
                val zone = zones.current()
                it.copy(
                    now = now,
                    zone = zone,
                    next = it.reminders.nextToRing(now, zone),
                    notice = permissions.forReminders().notice(),
                )
            }

        fun onAddClick(time: LocalTime = DefaultStudyTime) {
            if (_uiState.value.isGuest) return
            refresh()
            _uiState.update {
                val today = it.now.atZone(it.zone).toLocalDate()
                it.copy(editor = ReminderEditor.new(today, time))
            }
        }

        fun onReminderClick(id: String) {
            refresh()
            _uiState.update { state ->
                val reminder = state.reminders.firstOrNull { it.id == id } ?: return@update state
                state.copy(editor = ReminderEditor.of(reminder))
            }
        }

        fun onEditorChange(editor: ReminderEditor) {
            _uiState.update { it.copy(editor = editor) }
            refresh()
        }

        fun onCloseEditor() = _uiState.update { it.copy(editor = null) }

        fun onSaveClick() {
            val editor = _uiState.value.editor ?: return
            // The time may have passed while the form was open; the form says so from here on.
            refresh()
            if (editor.firstRing(now(), zones.current()) == null) return
            _uiState.update { it.copy(editor = null) }
            viewModelScope.launch {
                manager.save(editor.toReminder(editor.id ?: UUID.randomUUID().toString()))
                val isAsking =
                    permissions
                        .forReminders()
                        .shouldAskForNotifications(store.wasNotificationAsked())
                _uiState.update { it.copy(isAskingForNotifications = isAsking) }
            }
        }

        fun onDeleteClick() {
            val id = _uiState.value.editor?.id ?: return
            _uiState.update { it.copy(editor = null) }
            viewModelScope.launch { manager.delete(id) }
        }

        fun onEnabledChange(
            id: String,
            isEnabled: Boolean,
        ) {
            viewModelScope.launch { manager.setEnabled(id, isEnabled) }
        }

        fun onNotificationsAnswered() {
            _uiState.update { it.copy(isAskingForNotifications = false) }
            viewModelScope.launch { store.setNotificationAsked() }
        }

        private fun now(): Instant = Instant.ofEpochMilli(clock.nowMillis())
    }
