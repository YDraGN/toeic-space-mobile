package com.toeicspace.android.feature.notification.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.notification.domain.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The number on the bell, for the signed-in account. */
@HiltViewModel
class NotificationBadgeViewModel
    @Inject
    constructor(
        sessionRepository: SessionRepository,
        private val repository: NotificationRepository,
    ) : ViewModel() {
        val unreadCount: StateFlow<Int> = repository.unreadCount

        private var userId: String? = null
        private var refreshJob: Job? = null

        init {
            viewModelScope.launch {
                sessionRepository.session
                    .filterIsInstance<SessionState.Ready>()
                    .map { it.user?.id }
                    .distinctUntilChanged()
                    .collect { id ->
                        userId = id
                        refreshJob?.cancel()
                        repository.clearUnreadCount()
                        refresh()
                    }
            }
        }

        /** Also on the way back to the app, when new ones may have come in. */
        fun onResume() = refresh()

        private fun refresh() {
            if (userId == null) return
            refreshJob?.cancel()
            refreshJob = viewModelScope.launch { repository.refreshUnreadCount() }
        }
    }
