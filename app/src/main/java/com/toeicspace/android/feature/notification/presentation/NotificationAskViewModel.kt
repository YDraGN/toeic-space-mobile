package com.toeicspace.android.feature.notification.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toeicspace.android.core.datastore.UserPreferencesDataSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Asks for notifications once per install; after that the switch on the Profile tab decides. */
@HiltViewModel
class NotificationAskViewModel
    @Inject
    constructor(
        private val preferences: UserPreferencesDataSource,
    ) : ViewModel() {
        val shouldAsk: StateFlow<Boolean> =
            preferences.isNotificationsAsked
                .map { !it }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

        fun onAnswered() {
            viewModelScope.launch { preferences.setNotificationsAsked() }
        }
    }
