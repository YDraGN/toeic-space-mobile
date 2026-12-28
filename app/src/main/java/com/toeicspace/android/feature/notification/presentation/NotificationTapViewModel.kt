package com.toeicspace.android.feature.notification.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.notification.domain.NotificationRepository
import com.toeicspace.android.feature.notification.domain.NotificationTarget
import com.toeicspace.android.feature.notification.domain.notificationTarget
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** A null [target] is news without a page of its own; it opens the notification list. */
data class NotificationTap(
    val target: NotificationTarget?,
)

/** Holds the push notification the learner tapped until the app is past the splash screen. */
@HiltViewModel
class NotificationTapViewModel
    @Inject
    constructor(
        private val sessionRepository: SessionRepository,
        private val repository: NotificationRepository,
    ) : ViewModel() {
        private val _pending = MutableStateFlow<NotificationTap?>(null)
        val pending: StateFlow<NotificationTap?> = _pending.asStateFlow()

        /** [data] is what the backend attached to the push; other intents carry no notification id. */
        fun onTapped(data: (key: String) -> String?) {
            val id = data(KEY_NOTIFICATION_ID) ?: return
            val target =
                notificationTarget(
                    type = data(KEY_TYPE).orEmpty(),
                    path = data(KEY_NAVIGATION_PATH),
                    relatedId = data(KEY_RELATED_ENTITY_ID),
                )
            viewModelScope.launch {
                val session =
                    sessionRepository.session.filterIsInstance<SessionState.Ready>().first()
                // Left over from an account that has signed out since.
                if (session.user == null) return@launch
                _pending.value = NotificationTap(target)
                if (repository.markRead(id) is AppResult.Success) repository.refreshUnreadCount()
            }
        }

        fun onOpened() {
            _pending.value = null
        }

        private companion object {
            const val KEY_NOTIFICATION_ID = "notificationId"
            const val KEY_TYPE = "type"
            const val KEY_RELATED_ENTITY_ID = "relatedEntityId"
            const val KEY_NAVIGATION_PATH = "navigationPath"
        }
    }
